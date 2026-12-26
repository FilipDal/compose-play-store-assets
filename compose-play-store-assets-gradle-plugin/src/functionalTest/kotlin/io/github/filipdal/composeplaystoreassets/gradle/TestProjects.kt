package io.github.filipdal.composeplaystoreassets.gradle

import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import java.io.File
import java.util.Properties

/**
 * Writes the temporary Gradle builds the functional tests run against.
 *
 * - `library-build`: an included build whose projects are the repository's runtime library and
 *   renderer modules, so consumers resolve `GROUP:compose-play-store-assets:VERSION` and
 *   `GROUP:compose-play-store-assets-renderer:VERSION` from local sources, never from a remote
 *   repository. Its outputs live under the work directory, not in the repository modules.
 * - consumer builds: Android projects that apply the plugin under test by id and version from the
 *   build-local Maven repository the functionalTest task publishes it to, and include
 *   `library-build`.
 */
object TestProjects {
    private val repoRoot = File(systemProperty("functionalTest.repoRoot")).canonicalFile
    val workDir = File(systemProperty("functionalTest.workDir")).canonicalFile
    private val pluginRepository = File(systemProperty("functionalTest.pluginRepository"))
    private val testKitDir = File(systemProperty("functionalTest.testKitDir"))
    private val pluginVersion =systemProperty("functionalTest.pluginVersion")
    private val agpVersion = systemProperty("functionalTest.agpVersion")
    private val kotlinVersion = systemProperty("functionalTest.kotlinVersion")
    private val composeBomVersion = systemProperty("functionalTest.composeBomVersion")
    private val junitVersion = systemProperty("functionalTest.junitVersion")
    private val libraryProperties = Properties().apply {
        File(repoRoot, "gradle.properties").reader().use(::load)
    }
    val libraryGroup: String = libraryProperties.getProperty("GROUP")

    private val libraryBuild: File by lazy { writeLibraryBuild() }

    /**
     * Creates an empty consumer build named [name], replacing any earlier copy, with `:app`
     * (`com.android.application`) and, if [withLibrary], `:lib` (`com.android.library`).
     */
    fun consumer(name: String, withLibrary: Boolean = true): File {
        val dir = File(workDir, name)
        dir.deleteRecursively()
        val included = libraryBuild.relativeTo(dir).invariantSeparatorsPath
        dir.write(
            "settings.gradle.kts",
            """
            pluginManagement {
                repositories {
                    // The plugin under test, published by the functionalTest task's dependency.
                    exclusiveContent {
                        forRepository { maven("${pluginRepository.toURI()}") }
                        filter {
                            includeGroup("$libraryGroup")
                            includeGroup("$PLUGIN_ID")
                        }
                    }
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }
            dependencyResolutionManagement {
                repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                repositories {
                    // The library and renderer must come from the included build only.
                    google { content { excludeGroup("$libraryGroup") } }
                    mavenCentral { content { excludeGroup("$libraryGroup") } }
                }
            }
            includeBuild("$included")
            rootProject.name = "$name"
            include(":app")
            ${if (withLibrary) "include(\":lib\")" else ""}
            """,
        )
        writeCommonFiles(dir)
        dir.write(
            "build.gradle.kts",
            """
            plugins {
                id("com.android.application") version "$agpVersion" apply false
                id("com.android.library") version "$agpVersion" apply false
                id("org.jetbrains.kotlin.plugin.compose") version "$kotlinVersion" apply false
                id("$PLUGIN_ID") version "$pluginVersion" apply false
            }
            """,
        )
        dir.write(
            "app/build.gradle.kts",
            androidBuildScript(
                pluginId = "com.android.application",
                namespace = "com.example.app",
                extraAndroid = """
                defaultConfig {
                    applicationId = "com.example.app"
                    targetSdk = 36
                }
                """,
            ),
        )
        dir.write("app/src/main/AndroidManifest.xml", "<manifest />")
        if (withLibrary) {
            dir.write(
                "lib/build.gradle.kts",
                androidBuildScript(pluginId = "com.android.library", namespace = "com.example.lib"),
            )
        }
        return dir
    }

    /** Writes a Kotlin file with one `@PlayStoreAsset` composable per entry of [assetNames]. */
    fun File.writeAssets(module: String, packageName: String, vararg assetNames: String, sourceSet: String = "main") {
        val functions = assetNames.mapIndexed { index, assetName ->
            """
            @PlayStoreAsset(name = "$assetName")
            @Composable
            fun Asset$index() {
                Box(Modifier.fillMaxSize().background(Color.Blue)) {
                    BasicText("$assetName")
                }
            }
            """.trimIndent()
        }
        write(
            "$module/src/$sourceSet/kotlin/${packageName.replace('.', '/')}/Assets.kt",
            """
            |package $packageName
            |
            |import androidx.compose.foundation.background
            |import androidx.compose.foundation.layout.Box
            |import androidx.compose.foundation.layout.fillMaxSize
            |import androidx.compose.foundation.text.BasicText
            |import androidx.compose.runtime.Composable
            |import androidx.compose.ui.Modifier
            |import androidx.compose.ui.graphics.Color
            |import io.github.filipdal.composeplaystoreassets.PlayStoreAsset
            |
            |${functions.joinToString("\n\n")}
            |""".trimMargin(),
        )
    }

    /** Writes one ordinary JUnit 4 test, standing in for the consumer's own tests. */
    fun File.writeConsumerTest(module: String, packageName: String) {
        write(
            "$module/src/test/kotlin/${packageName.replace('.', '/')}/ConsumerTest.kt",
            """
            |package $packageName
            |
            |import org.junit.Assert.assertEquals
            |import org.junit.Test
            |
            |class ConsumerTest {
            |    @Test
            |    fun consumerTestRuns() {
            |        assertEquals(4, 2 + 2)
            |    }
            |}
            |""".trimMargin(),
        )
    }

    fun runner(projectDir: File, vararg arguments: String): GradleRunner = GradleRunner.create()
        .withProjectDir(projectDir)
        .withTestKitDir(testKitDir)
        .withArguments(*arguments, "--stacktrace")

    fun build(projectDir: File, vararg arguments: String): BuildResult = runner(projectDir, *arguments).build()

    fun buildAndFail(projectDir: File, vararg arguments: String): BuildResult =
        runner(projectDir, *arguments).buildAndFail()

    private fun androidBuildScript(pluginId: String, namespace: String, extraAndroid: String = ""): String =
        """
        plugins {
            id("$pluginId")
            id("org.jetbrains.kotlin.plugin.compose")
            id("io.github.filipdal.composePlayStoreAssets")
        }

        android {
            namespace = "$namespace"
            compileSdk = 36
            defaultConfig {
                minSdk = 23
            }
            $extraAndroid
        }

        dependencies {
            implementation(platform("androidx.compose:compose-bom:$composeBomVersion"))
            implementation("androidx.compose.ui:ui")
            implementation("androidx.compose.foundation:foundation")
            testImplementation("junit:junit:$junitVersion")
        }
        """

    private fun writeLibraryBuild(): File {
        val dir = File(workDir, "library-build")
        val modules = listOf("compose-play-store-assets", "compose-play-store-assets-renderer")
        dir.write(
            "settings.gradle.kts",
            """
            pluginManagement {
                repositories {
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }
            dependencyResolutionManagement {
                repositories {
                    google()
                    mavenCentral()
                }
                versionCatalogs {
                    create("libs") {
                        from(files("${File(repoRoot, "gradle/libs.versions.toml").invariantSeparatorsPath}"))
                    }
                }
            }
            rootProject.name = "play-store-assets-library-build"
            ${modules.joinToString("\n") { "include(\":$it\")" }}
            ${modules.joinToString("\n") {
                "project(\":$it\").projectDir = file(\"${File(repoRoot, it).invariantSeparatorsPath}\")"
            }}
            """,
        )
        dir.write(
            "build.gradle.kts",
            """
            plugins {
                alias(libs.plugins.android.library) apply false
                alias(libs.plugins.kotlin.compose) apply false
            }
            // Keep outputs out of the repository's module directories.
            subprojects {
                layout.buildDirectory.set(rootProject.layout.buildDirectory.dir(name))
            }
            """,
        )
        File(repoRoot, "gradle.properties").copyTo(File(dir, "gradle.properties"), overwrite = true)
        File(dir, "gradle.properties").appendText("\norg.gradle.configuration-cache=true\n")
        writeLocalProperties(dir)
        return dir
    }

    private fun writeCommonFiles(dir: File) {
        dir.write(
            "gradle.properties",
            """
            org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
            org.gradle.configuration-cache=true
            android.useAndroidX=true
            """,
        )
        writeLocalProperties(dir)
    }

    private fun writeLocalProperties(dir: File) {
        // Properties.store escapes ':' and '\' as Android lint expects.
        val properties = Properties().apply { setProperty("sdk.dir", androidSdkDir().absolutePath) }
        File(dir, "local.properties").writer().use { properties.store(it, null) }
    }

    private fun androidSdkDir(): File {
        val fromEnv = listOf("ANDROID_HOME", "ANDROID_SDK_ROOT").firstNotNullOfOrNull { System.getenv(it) }
        if (!fromEnv.isNullOrBlank()) return File(fromEnv)
        val localProperties = File(repoRoot, "local.properties")
        val fromFile = localProperties.takeIf { it.isFile }
            ?.let { file -> Properties().apply { file.reader().use(::load) }.getProperty("sdk.dir") }
        return File(
            fromFile ?: error(
                "No Android SDK found. Set ANDROID_HOME or sdk.dir in ${localProperties.absolutePath}.",
            ),
        )
    }

    private fun File.write(path: String, content: String) {
        val file = File(this, path)
        file.parentFile.mkdirs()
        file.writeText(content.trimIndent() + "\n")
    }

    private const val PLUGIN_ID = "io.github.filipdal.composePlayStoreAssets"

    private fun systemProperty(name: String): String =
        System.getProperty(name) ?: error("System property '$name' is not set. Run the functionalTest task.")
}
