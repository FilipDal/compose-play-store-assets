package io.github.filipdal.composeplaystoreassets.gradle

import com.android.build.api.dsl.BuildType
import com.android.build.api.variant.AndroidComponentsExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.HasHostTests
import com.android.build.api.variant.HasHostTestsBuilder
import com.android.build.api.variant.HostTest
import com.android.build.api.variant.HostTestBuilder
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.android.build.api.variant.Variant
import org.gradle.api.GradleException
import org.gradle.api.NamedDomainObjectContainer
import org.gradle.api.Plugin
import org.gradle.api.file.ArchiveOperations
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.attributes.Attribute
import org.gradle.api.logging.Logger
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskProvider
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.gradle.process.CommandLineArgumentProvider
import java.io.File
import java.util.IllformedLocaleException
import java.util.Locale
import javax.inject.Inject

/**
 * Renders every `@PlayStoreAsset` composable to `build/outputs/play-store-assets/<name>.png`, or to
 * `build/outputs/play-store-assets/<locale>/<name>.png` for each of `playStoreAssets.locales`.
 *
 * ```kotlin
 * plugins {
 *     id("com.android.application")
 *     id("org.jetbrains.kotlin.plugin.compose")
 *     id("io.github.filipdal.composePlayStoreAssets")
 * }
 * ```
 *
 * How it stays out of the consumer's own tests:
 *
 * - It adds a `playStoreAssets` build type (a copy of `debug`) and enables a unit-test component
 *   only for that variant, with Android resources included for that component only. The global
 *   `testOptions` are not touched.
 * - The renderer artifact (Robolectric, Roborazzi, JUnit, ClassGraph) goes on
 *   `testPlayStoreAssetsImplementation` only, so it never reaches `debugUnitTestRuntimeClasspath`,
 *   `releaseRuntimeClasspath` or any other variant.
 * - The variant's test task runs only the renderer class (its test classes dirs hold nothing else),
 *   and it is removed from the `test` lifecycle task, so `test` / `check` never render, and
 *   `generatePlayStoreAssets` never runs the consumer's tests.
 * - Other test tasks are not configured at all.
 *
 * After rendering, `generatePlayStoreAssets` reports images that break a Google Play upload rule
 * (see the renderer's `PlayStoreAssetChecks`). It fails by default; see [PlayStoreAssetsExtension].
 */
public abstract class ComposePlayStoreAssetsPlugin @Inject constructor(
    private val archives: ArchiveOperations,
) : Plugin<Project> {

    override fun apply(project: Project) {
        val extension = project.extensions.create(EXTENSION_NAME, PlayStoreAssetsExtension::class.java).apply {
            failOnPlayStoreViolations.convention(true)
            includeInMain.convention(true)
            locales.convention(emptyList())
        }
        project.pluginManager.withPlugin("com.android.application") {
            val components = project.extensions.getByType(ApplicationAndroidComponentsExtension::class.java)
            components.finalizeDsl { addBuildType(it.buildTypes) }
            configure(project, components, extension)
        }
        project.pluginManager.withPlugin("com.android.library") {
            val components = project.extensions.getByType(LibraryAndroidComponentsExtension::class.java)
            components.finalizeDsl { addBuildType(it.buildTypes) }
            configure(project, components, extension)
        }
    }

    private fun addBuildType(buildTypes: NamedDomainObjectContainer<out BuildType>) {
        buildTypes.maybeCreate(BUILD_TYPE).apply {
            initWith(buildTypes.getByName("debug"))
            matchingFallbacks += "debug"
        }
    }

    private fun configure(
        project: Project,
        components: AndroidComponentsExtension<*, *, *>,
        extension: PlayStoreAssetsExtension,
    ) {
        // Filled in by onVariants below, read when the task runs.
        val renderedVariants = mutableListOf<RenderedVariant>()
        val failOnViolations = extension.failOnPlayStoreViolations
        val generateTask = project.tasks.register(GENERATE_TASK) { task ->
            task.group = TASK_GROUP
            task.description =
                "Render all @PlayStoreAsset composables to PNG files in build/outputs/play-store-assets/ " +
                "and check them against the Google Play upload rules."
            task.doLast { reportRenderedVariants(it.logger, renderedVariants, failOnViolations) }
        }

        components.finalizeDsl {
            extension.includeInMain.finalizeValue()
            val configuration = if (extension.includeInMain.get()) "implementation" else "${BUILD_TYPE}Implementation"
            project.dependencies.add(configuration, RUNTIME_COORDINATES)
            // Roborazzi calls ComponentActivity.setContent. Its view-tree owners need Android
            // resources (including navigationevent.R) merged into the tested variant.
            project.dependencies.add("${BUILD_TYPE}Implementation", BuildConstants.ACTIVITY_COMPOSE)
            // initWith(debug) does not inherit debugImplementation. Studio needs
            // ComposeViewAdapter from ui-tooling, aligned by the runtime's Compose BOM.
            project.dependencies.add("${BUILD_TYPE}Implementation", "androidx.compose.ui:ui-tooling")
        }
        project.configurations.matching { it.name == RENDERER_CONFIGURATION }.configureEach { configuration ->
            configuration.dependencies.add(project.dependencies.create(RENDERER_COORDINATES))
        }

        components.beforeVariants(components.selector().withBuildType(BUILD_TYPE)) { variantBuilder ->
            (variantBuilder as HasHostTestsBuilder).hostTests[HostTestBuilder.UNIT_TEST_TYPE]?.apply {
                enable = true
                includeAndroidResources = true
            }
        }

        // Deliberate afterEvaluate. AGP 9.x wires every unit-test task into the `test` lifecycle
        // task in HostTestTaskManager.createRunHostTestTask, which runs inside AGP's own
        // afterEvaluate; the variant API has no public hook after that, and Gradle runs earlier
        // `test` configure actions before AGP's. This afterEvaluate is registered after AGP's, so
        // it runs after that wiring and removes only this plugin's own render tasks, by exact
        // name, so `test` and `check` never render.
        val renderTaskNames = mutableSetOf<String>()
        val renderVariants = mutableSetOf<String>()
        project.pluginManager.withPlugin("io.github.takahirom.roborazzi") {
            // Roborazzi registers an aggregate for each operation across all unit-test variants.
            // Preserve its regular variants while excluding only our synthetic build type.
            project.afterEvaluate {
                val aggregates = setOf("recordRoborazzi", "verifyRoborazzi", "compareRoborazzi", "verifyAndRecordRoborazzi")
                project.tasks.named { it in aggregates }.configureEach { aggregate ->
                    aggregate.setDependsOn(aggregate.dependsOn.filterNot { dep ->
                        renderVariants.any { dep.isTask(aggregate.name + it) }
                    })
                }
            }
        }
        project.afterEvaluate {
            project.tasks.named { it == "test" }.configureEach { lifecycle ->
                lifecycle.setDependsOn(lifecycle.dependsOn.filterNot { dep -> renderTaskNames.any { dep.isTask(it) } })
            }
        }

        components.onVariants(components.selector().withBuildType(BUILD_TYPE)) { variant ->
            val hostTest = (variant as HasHostTests).hostTests[HostTestBuilder.UNIT_TEST_TYPE]
                ?: return@onVariants
            val componentName = hostTest.name.replaceFirstChar(Char::uppercaseChar)
            val testTaskName = "test$componentName"
            val outputDir = project.layout.buildDirectory
                .dir(if (variant.flavorName.isNullOrEmpty()) OUTPUT_PATH else "$OUTPUT_PATH/${variant.flavorName}")
                .get().asFile
            val checkReport = project.layout.buildDirectory
                .file("$CHECK_REPORT_PATH/${variant.name}/play-store-checks.txt")
                .get().asFile

            hostTest.configureTestTask { test ->
                configureRenderTask(project, variant, hostTest, test, outputDir, checkReport, extension.locales)
            }

            renderTaskNames += testTaskName
            renderVariants += variant.name.replaceFirstChar(Char::uppercaseChar)

            // The consumer's `src/test` sources are part of this unit-test component too, but the
            // render task never runs them. Skip compiling them, so they cannot break rendering
            // (for example when they rely on `testDebugImplementation` dependencies).
            val testCompileTasks = setOf("compile${componentName}Kotlin", "compile${componentName}JavaWithJavac")
            project.tasks.named { it in testCompileTasks }.configureEach { it.enabled = false }

            renderedVariants += RenderedVariant(variant.flavorName.orEmpty(), outputDir, checkReport)
            generateTask.configure { task -> task.dependsOn(testTaskName) }
        }
    }

    private fun configureRenderTask(
        project: Project,
        variant: Variant,
        hostTest: HostTest,
        test: Test,
        outputDir: File,
        checkReport: File,
        locales: Provider<List<String>>,
    ) {
        test.description = "Renders @PlayStoreAsset composables of ${variant.name}. Use $GENERATE_TASK."

        // Discover only the renderer class: the test classes dirs are replaced by the renderer
        // jar, so the consumer's own test classes are never scanned or run here.
        val rendererJars = hostTest.runtimeConfiguration.incoming.artifactView { view ->
            view.attributes.attribute(ARTIFACT_TYPE, "android-classes-jar")
            view.componentFilter { id ->
                (id is ModuleComponentIdentifier && id.group == GROUP && id.module == RENDERER_MODULE) ||
                    (id is ProjectComponentIdentifier && id.projectName == RENDERER_MODULE)
            }
        }.files
        val archives = archives
        test.testClassesDirs = project.files(rendererJars.elements.map { jars -> jars.map { archives.zipTree(it.asFile) } })
        test.filter.includeTestsMatching(RENDERER_CLASS)

        // Roborazzi only writes images when recording is enabled.
        test.systemProperty("roborazzi.test.record", "true")
        test.systemProperty(OUTPUT_DIR_PROPERTY, outputDir.absolutePath)
        test.outputs.dir(outputDir).withPropertyName("playStoreAssets")
        test.systemProperty(CHECK_REPORT_PROPERTY, checkReport.absolutePath)
        test.outputs.file(checkReport).withPropertyName("playStoreChecks")
        // An @Input of the task: changing the list re-runs it, an unchanged list keeps it up to date.
        test.jvmArgumentProviders.add(LocalesArgumentProvider(locales))
        test.doFirst {
            // Start from an empty directory so renamed or removed assets do not linger.
            outputDir.deleteRecursively()
            outputDir.mkdirs()
            checkReport.delete()
        }

        // Report problems (duplicate names, private functions, ...) with their full message.
        test.testLogging { logging ->
            logging.events(TestLogEvent.FAILED)
            logging.exceptionFormat = TestExceptionFormat.FULL
        }

        // Robolectric and its dependencies trigger JDK 24+ warnings on every run; silence them for
        // this task only.
        val javaVersion = test.javaLauncher.get().metadata.languageVersion.asInt()
        if (javaVersion >= 24) {
            test.jvmArgs("--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow")
        }
    }

    private fun Any.isTask(name: String): Boolean = when (this) {
        is TaskProvider<*> -> this.name == name
        is Task -> this.name == name
        is String -> this == name
        else -> false
    }

    public companion object {
        private const val GROUP = BuildConstants.GROUP
        private const val VERSION = BuildConstants.VERSION
        private const val RENDERER_MODULE = "compose-play-store-assets-renderer"

        public const val RUNTIME_COORDINATES: String = "$GROUP:compose-play-store-assets:$VERSION"
        public const val RENDERER_COORDINATES: String = "$GROUP:$RENDERER_MODULE:$VERSION"

        public const val BUILD_TYPE: String = "playStoreAssets"
        public const val GENERATE_TASK: String = "generatePlayStoreAssets"
        private const val TASK_GROUP = "play store assets"
        private const val OUTPUT_PATH = "outputs/play-store-assets"
        private const val RENDERER_CONFIGURATION = "testPlayStoreAssetsImplementation"
        private const val RENDERER_CLASS = "io.github.filipdal.composeplaystoreassets.renderer.PlayStoreAssetsRenderer"
        private const val OUTPUT_DIR_PROPERTY = "composeplaystoreassets.outputDir"
        private const val CHECK_REPORT_PROPERTY = "composeplaystoreassets.checkReport"
        internal const val LOCALES_PROPERTY = "composeplaystoreassets.locales"
        private const val CHECK_REPORT_PATH = "intermediates/play-store-assets"
        private const val EXTENSION_NAME = "playStoreAssets"
        private val ARTIFACT_TYPE = Attribute.of("artifactType", String::class.java)
    }
}

/**
 * Passes `playStoreAssets.locales` to the renderer as the system property
 * [ComposePlayStoreAssetsPlugin.LOCALES_PROPERTY] (comma-separated tags), and fails with a clear
 * message on a tag that is not a well-formed BCP 47 language tag or is listed twice.
 */
internal class LocalesArgumentProvider(
    @get:Input val locales: Provider<List<String>>,
) : CommandLineArgumentProvider {

    override fun asArguments(): List<String> {
        val tags = locales.get()
        tags.forEach(::requireValidLocale)
        tags.groupingBy { it }.eachCount().filterValues { it > 1 }.keys.firstOrNull()?.let { duplicate ->
            throw GradleException("playStoreAssets.locales lists '$duplicate' more than once.")
        }
        return listOf("-D${ComposePlayStoreAssetsPlugin.LOCALES_PROPERTY}=${tags.joinToString(",")}")
    }
}

private fun requireValidLocale(tag: String) {
    val valid = tag.isNotBlank() && try {
        Locale.Builder().setLanguageTag(tag)
        true
    } catch (e: IllformedLocaleException) {
        false
    }
    if (!valid) {
        throw GradleException(
            "Invalid locale '$tag' in playStoreAssets.locales: use a BCP 47 language tag such as " +
                "'en-US', 'de-DE' or 'es-419'.",
        )
    }
}

/** One rendered variant: its output directory and the renderer's Play Store check report. */
private data class RenderedVariant(val flavorName: String, val outputDir: File, val checkReport: File)

/**
 * Logs where each variant's images are, then reports every Play Store violation in one message:
 * as a build failure, or as a warning when `failOnPlayStoreViolations` is false.
 */
private fun reportRenderedVariants(
    logger: Logger,
    variants: List<RenderedVariant>,
    failOnViolations: Provider<Boolean>,
) {
    val violations = variants.flatMap { variant ->
        logger.lifecycle("Play Store assets written to: ${variant.outputDir.absolutePath}")
        val lines = variant.checkReport.takeIf { it.isFile }?.readLines().orEmpty().filter { it.isNotBlank() }
        // With product flavors, asset names repeat per flavor: prefix them like the output folder.
        if (variant.flavorName.isEmpty()) lines else lines.map { "${variant.flavorName}/$it" }
    }
    if (violations.isEmpty()) return

    val message = buildString {
        appendLine("${violations.size} Play Store asset(s) break the Google Play upload rules:")
        violations.forEach { appendLine(" - $it") }
        append("Rules: $PLAY_STORE_RULES_URL")
    }
    if (failOnViolations.get()) {
        throw GradleException(
            "$message\nTo report these as warnings instead, set " +
                "playStoreAssets { failOnPlayStoreViolations.set(false) }.",
        )
    }
    logger.warn("Warning: $message")
}

// "Add preview assets to showcase your app" in the Play Console Help.
private const val PLAY_STORE_RULES_URL = "https://support.google.com/googleplay/android-developer/answer/9866151"
