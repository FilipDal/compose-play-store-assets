package io.github.filipdal.composeplaystoreassets.gradle

import io.github.filipdal.composeplaystoreassets.gradle.TestProjects.writeAssets
import io.github.filipdal.composeplaystoreassets.gradle.TestProjects.writeConsumerTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.io.File

/**
 * Guards against the renderer and its dependencies leaking into the consumer's own classpaths,
 * where they could change the versions the consumer's tests resolve or end up in an APK.
 *
 * The consumer build has an app module (`:app`) and a library module (`:lib`). The app's ordinary
 * tests declare their own Robolectric version, older than the renderer's; the library declares
 * none. One build resolves the dependency graphs of [CONFIGURATIONS] in both modules (graph only,
 * no artifacts) and writes every resolved module to `build/classpaths.txt`. The tests assert on
 * those reports.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ClasspathIsolationFunctionalTest {

    /** Resolved modules (`group:name:version`) per module, then per configuration. */
    private lateinit var classpaths: Map<String, Map<String, List<String>>>

    @BeforeAll
    fun resolveClasspaths() {
        val project = TestProjects.consumer("classpath-isolation").apply {
            MODULES.forEach { module ->
                val sourceSet = if (module == "lib") "playStoreAssets" else "main"
                writeAssets(module, "com.example.$module", "${module}_asset", sourceSet = sourceSet)
                writeConsumerTest(module, "com.example.$module")
            }
            File(this, "lib/build.gradle.kts").appendText("\nplayStoreAssets { includeInMain.set(false) }\n")
            File(this, "app/build.gradle.kts").appendText(
                """
                |
                |// The consumer's own Robolectric for its own tests, older than the renderer's.
                |dependencies {
                |    testImplementation("$CONSUMER_ROBOLECTRIC")
                |}
                |""".trimMargin(),
            )
            // AGP 9 creates unit tests for the tested build type (debug) only. Enable them for
            // release too, as some consumers do, so releaseUnitTestRuntimeClasspath is checked.
            File(this, "gradle.properties").appendText("android.onlyEnableUnitTestForTheTestedBuildType=false\n")
            File(this, INIT_SCRIPT).writeText(resolveClasspathsInitScript())
        }

        val result = TestProjects.build(
            project,
            "--init-script", INIT_SCRIPT,
            *MODULES.map { ":$it:$RESOLVE_TASK" }.toTypedArray(),
        )

        classpaths = MODULES.associateWith { module ->
            val report = File(project, "$module/build/classpaths.txt")
            assertTrue(report.isFile, "Expected $report. Output:\n${result.output}")
            val byConfiguration = report.readLines().filter { it.isNotBlank() }
                .groupBy({ it.substringBefore(' ') }, { it.substringAfter(' ') })
            CONFIGURATIONS.associateWith { byConfiguration[it].orEmpty() }
        }
    }

    @Test
    fun `renderer, Roborazzi, Robolectric and ClassGraph stay off the consumer's classpaths`() {
        forEachClasspath(CONSUMER_CONFIGURATIONS) { module, configuration, modules ->
            val leaked = modules.filter { coordinates ->
                RENDERER_ONLY_PREFIXES.any { coordinates.startsWith(it) } &&
                    // The app's own tests bring their own Robolectric, allowed at its own versions only.
                    !(module == "app" && configuration in UNIT_TEST_CONFIGURATIONS && coordinates.isConsumerRobolectric())
            }
            assertEquals(emptyList<String>(), leaked, "Renderer dependencies leaked into :$module:$configuration")
        }
    }

    @Test
    fun `asset variant supplies preview tooling without relying on debug dependencies`() {
        val tooling = "androidx.compose.ui:ui-tooling:"
        forEachClasspath(listOf(ASSET_RUNTIME)) { module, configuration, modules ->
            assertTrue(modules.any { it.startsWith(tooling) }, "Missing ComposeViewAdapter in :$module:$configuration")
        }
        forEachClasspath(listOf("releaseRuntimeClasspath")) { module, configuration, modules ->
            assertTrue(modules.none { it.startsWith(tooling) }, "Unexpected tooling in :$module:$configuration")
        }
    }

    @Test
    fun `playStoreAssets unit-test classpath contains the renderer`() {
        forEachClasspath(listOf(RENDER_CONFIGURATION)) { module, configuration, modules ->
            assertTrue(
                modules.any { it.startsWith(RENDERER_PREFIX) },
                "No renderer in :$module:$configuration:\n${modules.joinToString("\n")}",
            )
            assertTrue(
                modules.any { it.startsWith("androidx.activity:activity-compose:") },
                "Roborazzi needs ComponentActivity.setContent in :$module:$configuration",
            )
        }
    }

    @Test
    fun `runtime is available in main by default and isolated when requested`() {
        forEachClasspath(CONSUMER_CONFIGURATIONS) { module, configuration, modules ->
            val libraryModules = modules.filter { it.startsWith("${TestProjects.libraryGroup}:") }
                .map { it.substringBeforeLast(':') }
            val expected = if (module == "lib" || configuration == "debugAndroidTestRuntimeClasspath") {
                emptyList()
            } else {
                listOf(RUNTIME_LIBRARY)
            }
            assertEquals(expected, libraryModules, "Library modules in :$module:$configuration")
        }
        forEachClasspath(listOf("playStoreAssetsCompileClasspath")) { module, configuration, modules ->
            assertTrue(modules.any { it.startsWith("$RUNTIME_LIBRARY:") }, "Missing runtime in :$module:$configuration")
        }
    }

    @Test
    fun `consumer's unit tests keep their own Robolectric version`() {
        val consumerTests = classpaths.getValue("app").getValue(CONSUMER_TEST_CONFIGURATION)
        assertEquals(
            listOf(CONSUMER_ROBOLECTRIC),
            consumerTests.filter { it.startsWith("$ROBOLECTRIC:") },
            "Robolectric in :app:$CONSUMER_TEST_CONFIGURATION",
        )
        // Robolectric's own modules (sandbox, shadows, ...) are not upgraded either.
        val robolectricModules = consumerTests.filter { it.startsWith("org.robolectric:") }
        assertEquals(
            emptyList<String>(),
            robolectricModules.filterNot { it.isConsumerRobolectric() },
            "Robolectric modules not at the consumer's versions in :app:$CONSUMER_TEST_CONFIGURATION",
        )

        // The check above is only meaningful while the renderer brings a different version.
        val rendering = classpaths.getValue("app").getValue(RENDER_CONFIGURATION).filter { it.startsWith("$ROBOLECTRIC:") }
        assertEquals(1, rendering.size, "Robolectric in :app:$RENDER_CONFIGURATION: $rendering")
        assertNotEquals(CONSUMER_ROBOLECTRIC, rendering.single(), "Robolectric in :app:$RENDER_CONFIGURATION")
    }

    /** Whether this is a module of the consumer's own Robolectric graph, at the version it brings. */
    private fun String.isConsumerRobolectric(): Boolean {
        val (group, name, version) = split(':')
        return group == "org.robolectric" &&
            version == (CONSUMER_ROBOLECTRIC_OTHER_VERSIONS[name] ?: CONSUMER_ROBOLECTRIC_VERSION)
    }

    private fun forEachClasspath(
        configurations: List<String>,
        assertion: (module: String, configuration: String, modules: List<String>) -> Unit,
    ) {
        MODULES.forEach { module ->
            configurations.forEach { configuration ->
                val modules = classpaths.getValue(module).getValue(configuration)
                // An empty report would make every "contains none of" assertion pass vacuously.
                // Only an app's instrumented-test classpath is empty here: AGP leaves the tested
                // app's own dependencies off it, and the fixture declares no androidTest ones.
                if (module != "app" || configuration != "debugAndroidTestRuntimeClasspath") {
                    assertTrue(modules.isNotEmpty(), "Nothing resolved for :$module:$configuration")
                }
                assertion(module, configuration, modules)
            }
        }
    }

    /**
     * An init script that registers `resolveClasspaths` in every project except the root. The task resolves the
     * dependency graph of each configuration in [CONFIGURATIONS] (configuration cache compatible:
     * it captures only the lazy root components) and writes one `<configuration> <group:name:version>`
     * line per resolved module. An unresolved dependency fails the task.
     */
    private fun resolveClasspathsInitScript(): String =
        """
        |import org.gradle.api.artifacts.component.ComponentIdentifier
        |import org.gradle.api.artifacts.result.ResolvedComponentResult
        |import org.gradle.api.artifacts.result.ResolvedDependencyResult
        |import org.gradle.api.artifacts.result.UnresolvedDependencyResult
        |
        |abstract class ResolveClasspaths : DefaultTask() {
        |    @get:Internal
        |    abstract val rootComponents: MapProperty<String, ResolvedComponentResult>
        |
        |    @get:OutputFile
        |    abstract val reportFile: RegularFileProperty
        |
        |    init {
        |        outputs.upToDateWhen { false }
        |    }
        |
        |    @TaskAction
        |    fun write() {
        |        val lines = rootComponents.get().flatMap { (configuration, root) ->
        |            val seen = mutableSetOf<ComponentIdentifier>()
        |            val modules = sortedSetOf<String>()
        |            val queue = ArrayDeque(listOf(root))
        |            while (queue.isNotEmpty()) {
        |                val component = queue.removeFirst()
        |                if (!seen.add(component.id)) continue
        |                if (component !== root) {
        |                    component.moduleVersion?.let { modules += "${'$'}{it.group}:${'$'}{it.name}:${'$'}{it.version}" }
        |                }
        |                component.dependencies.forEach { dependency ->
        |                    when (dependency) {
        |                        is ResolvedDependencyResult -> queue += dependency.selected
        |                        is UnresolvedDependencyResult -> throw GradleException(
        |                            "${'$'}configuration: cannot resolve ${'$'}{dependency.requested}",
        |                            dependency.failure,
        |                        )
        |                    }
        |                }
        |            }
        |            modules.map { "${'$'}configuration ${'$'}it" }
        |        }
        |        reportFile.get().asFile.writeText(lines.joinToString("\n", postfix = "\n"))
        |    }
        |}
        |
        |allprojects {
        |    if (this == rootProject) return@allprojects
        |    tasks.register<ResolveClasspaths>("$RESOLVE_TASK") {
        |        // Composite builds can inherit tooling from the runtime's debug variant.
        |        // Published AARs cannot, so the plugin must supply it directly.
        |        check(project.configurations.getByName("playStoreAssetsImplementation").dependencies.any {
        |            it.group == "androidx.compose.ui" && it.name == "ui-tooling"
        |        }) { "Missing direct preview tooling dependency" }
        |        listOf(${CONFIGURATIONS.joinToString { "\"$it\"" }}).forEach { name ->
        |            rootComponents.put(name, project.configurations.named(name).flatMap { it.incoming.resolutionResult.rootComponent })
        |        }
        |        reportFile.set(layout.buildDirectory.file("classpaths.txt"))
        |    }
        |}
        |""".trimMargin()

    private companion object {
        val MODULES = listOf("app", "lib")
        const val INIT_SCRIPT = "resolve-classpaths.init.gradle.kts"
        const val RESOLVE_TASK = "resolveClasspaths"

        val RUNTIME_CONFIGURATIONS = listOf("debugRuntimeClasspath", "releaseRuntimeClasspath")
        const val CONSUMER_TEST_CONFIGURATION = "debugUnitTestRuntimeClasspath"
        val UNIT_TEST_CONFIGURATIONS = listOf(CONSUMER_TEST_CONFIGURATION, "releaseUnitTestRuntimeClasspath")
        val CONSUMER_CONFIGURATIONS = RUNTIME_CONFIGURATIONS + UNIT_TEST_CONFIGURATIONS + "debugAndroidTestRuntimeClasspath"
        const val RENDER_CONFIGURATION = "playStoreAssetsUnitTestRuntimeClasspath"
        const val ASSET_RUNTIME = "playStoreAssetsRuntimeClasspath"
        val CONFIGURATIONS = CONSUMER_CONFIGURATIONS + RENDER_CONFIGURATION + "playStoreAssetsCompileClasspath" + ASSET_RUNTIME

        val RUNTIME_LIBRARY = "${TestProjects.libraryGroup}:compose-play-store-assets"
        val RENDERER_PREFIX = "${TestProjects.libraryGroup}:compose-play-store-assets-renderer:"

        /** Group or module prefixes that only the renderer may bring. */
        val RENDERER_ONLY_PREFIXES = listOf(
            RENDERER_PREFIX,
            "io.github.takahirom.roborazzi:",
            "org.robolectric:",
            "io.github.classgraph:",
        )

        const val ROBOLECTRIC = "org.robolectric:robolectric"
        const val CONSUMER_ROBOLECTRIC_VERSION = "4.14.1"

        /** The consumer's own Robolectric: older than the renderer's, so a leak would upgrade it. */
        const val CONSUMER_ROBOLECTRIC = "$ROBOLECTRIC:$CONSUMER_ROBOLECTRIC_VERSION"

        /** Modules of Robolectric 4.14.1's own graph that are versioned separately. */
        val CONSUMER_ROBOLECTRIC_OTHER_VERSIONS = mapOf("nativeruntime-dist-compat" to "1.0.16")
    }
}
