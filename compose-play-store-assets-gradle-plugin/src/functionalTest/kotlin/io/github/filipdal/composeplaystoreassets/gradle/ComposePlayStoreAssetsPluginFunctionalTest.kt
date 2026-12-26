package io.github.filipdal.composeplaystoreassets.gradle

import io.github.filipdal.composeplaystoreassets.gradle.TestProjects.writeAssets
import io.github.filipdal.composeplaystoreassets.gradle.TestProjects.writeConsumerTest
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.io.File
import javax.imageio.ImageIO

/**
 * Runs the plugin against a temporary consumer build with an app module (`:app`) and a library
 * module (`:lib`). Each has one `@PlayStoreAsset` composable and one ordinary JUnit test.
 *
 * The consumer build is shared by the tests in this class to keep the suite fast. Each test
 * removes the outputs it asserts on first, so the tests do not depend on their order.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ComposePlayStoreAssetsPluginFunctionalTest {

    private lateinit var project: File

    @BeforeAll
    fun createProject() {
        project = TestProjects.consumer("consumer").apply {
            writeAssets("app", "com.example.app", APP_ASSET)
            writeConsumerTest("app", "com.example.app")
            writeAssets("lib", "com.example.lib", LIB_ASSET)
            writeConsumerTest("lib", "com.example.lib")
        }
    }

    @Test
    fun `generatePlayStoreAssets writes a PNG for app and library modules`() {
        val outputs = MODULES.associateWith { File(project, "$it/build/outputs/play-store-assets") }
        outputs.values.forEach { it.deleteRecursively() }

        val result = TestProjects.build(project, "generatePlayStoreAssets")

        mapOf("app" to APP_ASSET, "lib" to LIB_ASSET).forEach { (module, asset) ->
            assertEquals(TaskOutcome.SUCCESS, result.task(":$module:$RENDER_TASK")?.outcome, result.output)
            val png = File(outputs.getValue(module), "$asset.png")
            assertTrue(png.isFile, "Expected $png. Output:\n${result.output}")
            val image = ImageIO.read(png)
            assertEquals(1080 to 1920, image.width to image.height, "Size of $png")
        }
    }

    @Test
    fun `Roborazzi aggregates only include consumer tests`() {
        val consumer = TestProjects.consumer("roborazzi", withLibrary = false)
        val script = File(consumer, "app/build.gradle.kts")
        val plugin = """id("io.github.filipdal.composePlayStoreAssets")"""
        val roborazzi = """id("io.github.takahirom.roborazzi") version "1.82.0""""
        script.writeText(script.readText().replace(plugin, "$roborazzi\n    $plugin"))
        val aggregates = listOf("recordRoborazzi", "verifyRoborazzi", "compareRoborazzi", "verifyAndRecordRoborazzi")
        val graph = TestProjects.build(consumer, *aggregates.map { ":app:$it" }.toTypedArray(), "--dry-run").output
        aggregates.forEach { assertTrue(graph.contains(":app:${it}Debug "), graph) }
        assertTrue(graph.contains(":app:testDebugUnitTest "), graph)
        assertTrue(!graph.contains(":app:testPlayStoreAssetsUnitTest "), graph)
    }

    @Test
    fun `isolated assets render per flavor and locale without compiling into debug`() {
        val consumer = TestProjects.consumer("isolated-flavors", withLibrary = false).apply {
            writeAssets("app", "com.example.app", APP_ASSET, sourceSet = "playStoreAssets")
            File(this, "app/build.gradle.kts").appendText(
                """
                |
                |android {
                |    flavorDimensions += "edition"
                |    productFlavors {
                |        create("free") { dimension = "edition" }
                |        create("paid") { dimension = "edition" }
                |    }
                |}
                |playStoreAssets {
                |    includeInMain.set(false)
                |    locales.set(listOf("en-US", "cs-CZ", "ar-EG"))
                |}
                |""".trimMargin(),
            )
        }
        TestProjects.build(consumer, ":app:compileFreeDebugKotlin", ":app:generatePlayStoreAssets")
        val output = File(consumer, "app/build/outputs/play-store-assets")
        val expected = listOf("free", "paid").flatMap { flavor ->
            listOf("en-US", "cs-CZ", "ar-EG").map { locale -> "$flavor/$locale/$APP_ASSET.png" }
        }
        assertEquals(
            expected.toSet(),
            output.walk().filter { it.isFile }.map { it.relativeTo(output).invariantSeparatorsPath }.toSet(),
        )
    }

    @Test
    fun `generatePlayStoreAssets does not run the consumer's tests`() {
        val result = TestProjects.build(project, "generatePlayStoreAssets")

        MODULES.forEach { module ->
            assertEquals(null, result.task(":$module:$CONSUMER_TEST_TASK"), result.taskPaths())
            assertTrue(result.task(":$module:$RENDER_TASK") != null, result.taskPaths())
            // The render task's results hold the renderer only, never the consumer's test class.
            val reports = File(project, "$module/build/test-results/$RENDER_TASK")
                .listFiles { file -> file.extension == "xml" }.orEmpty().map { it.name }
            assertEquals(listOf("TEST-$RENDERER_CLASS.xml"), reports, "Render task results of :$module")
        }
    }

    @Test
    fun `test runs the consumer's tests and none of the PlayStoreAssets tasks`() {
        assertRunsOnlyConsumerTests("test")
    }

    @Test
    fun `check runs the consumer's tests and none of the PlayStoreAssets tasks`() {
        assertRunsOnlyConsumerTests("check")
    }

    @Test
    fun `configuration cache is reused on the second run`() {
        TestProjects.build(project, "generatePlayStoreAssets", "--configuration-cache")
        val second = TestProjects.build(project, "generatePlayStoreAssets", "--configuration-cache")

        assertTrue(second.output.contains("Reusing configuration cache."), second.output)
        MODULES.forEach { module ->
            assertTrue(second.task(":$module:$RENDER_TASK") != null, second.taskPaths())
        }
    }

    private fun assertRunsOnlyConsumerTests(task: String) {
        MODULES.forEach { File(project, "$it/build/test-results").deleteRecursively() }

        val result = TestProjects.build(project, task)

        MODULES.forEach { module ->
            assertEquals(TaskOutcome.SUCCESS, result.task(":$module:$CONSUMER_TEST_TASK")?.outcome, result.taskPaths())
            val report = File(project, "$module/build/test-results/$CONSUMER_TEST_TASK/TEST-com.example.$module.ConsumerTest.xml")
            assertTrue(report.isFile, "Expected the consumer test report $report")
        }
        val playStoreAssetsTasks = result.tasks.map { it.path }.filter { it.contains("PlayStoreAssets", ignoreCase = true) }
        assertEquals(emptyList<String>(), playStoreAssetsTasks, "`$task` must not run PlayStoreAssets tasks")
    }

    private fun BuildResult.taskPaths(): String = tasks.joinToString("\n") { "${it.path} ${it.outcome}" }

    private companion object {
        const val APP_ASSET = "app_asset"
        const val LIB_ASSET = "lib_asset"
        val MODULES = listOf("app", "lib")
        const val RENDER_TASK = "testPlayStoreAssetsUnitTest"
        const val CONSUMER_TEST_TASK = "testDebugUnitTest"
        const val RENDERER_CLASS = "io.github.filipdal.composeplaystoreassets.renderer.PlayStoreAssetsRenderer"
    }
}
