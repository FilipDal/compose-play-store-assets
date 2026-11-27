package io.github.filipdal.composeplaystoreassets.gradle

import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.io.File
import javax.imageio.ImageIO

/**
 * `playStoreAssets { locales }`: two locales give one folder per locale with every asset, each one
 * checked against the Google Play rules; an empty list keeps the flat layout; an invalid tag fails
 * the build. The list is a task input: unchanged, the configuration cache is reused and the render
 * task is up to date; changed, the render task runs again.
 *
 * The consumer build is shared by the tests; each one writes the app build script it needs.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LocalizationFunctionalTest {

    private lateinit var project: File
    private lateinit var appBuildScript: String
    private val outputDir: File get() = File(project, "app/build/outputs/play-store-assets")

    @BeforeAll
    fun createProject() {
        project = TestProjects.consumer("localization", withLibrary = false)
        appBuildScript = File(project, APP_BUILD_SCRIPT).readText() +
            """
            |
            |dependencies {
            |    implementation("androidx.compose.ui:ui-tooling-preview")
            |}
            |""".trimMargin()
        File(project, "app/src/main/kotlin/com/example/app/Assets.kt").apply {
            parentFile.mkdirs()
            writeText(
                """
                |package com.example.app
                |
                |import androidx.compose.foundation.background
                |import androidx.compose.foundation.layout.Box
                |import androidx.compose.foundation.layout.fillMaxSize
                |import androidx.compose.runtime.Composable
                |import androidx.compose.ui.Modifier
                |import androidx.compose.ui.graphics.Color
                |import androidx.compose.ui.tooling.preview.Preview
                |import io.github.filipdal.composeplaystoreassets.PlayStoreAsset
                |
                |@PlayStoreAsset(name = "$VALID")
                |@Composable
                |fun Valid() {
                |    Box(Modifier.fillMaxSize().background(Color.Blue))
                |}
                |
                |@PlayStoreAsset(name = "$TOO_TALL")
                |@Preview(widthDp = 400, heightDp = 2000)
                |@Composable
                |fun TooTall() {
                |    Box(Modifier.fillMaxSize().background(Color.Blue))
                |}
                |""".trimMargin(),
            )
        }
    }

    @Test
    fun `two locales render every asset into one folder per locale`() {
        writeAppBuildScript(locales = """listOf("en-US", "cs-CZ")""")

        val result = TestProjects.build(project, GENERATE_TASK)

        assertEquals(TaskOutcome.SUCCESS, result.task(":app:$RENDER_TASK")?.outcome, result.output)
        assertEquals(setOf("en-US", "cs-CZ"), outputDir.listFiles().orEmpty().map { it.name }.toSet())
        listOf("en-US", "cs-CZ").forEach { locale ->
            mapOf(VALID to (1080 to 1920), TOO_TALL to (400 to 2000)).forEach { (name, size) ->
                val png = File(outputDir, "$locale/$name.png")
                assertTrue(png.isFile, "Expected $png. Output:\n${result.output}")
                val image = ImageIO.read(png)
                assertEquals(size, image.width to image.height, "Size of $png")
            }
            // Every locale's images are checked, and the problem names the locale folder.
            assertTrue(
                result.output.contains(" - $locale/$TOO_TALL (400x2000): long side is more than 2.3x"),
                "No Play Store warning for $locale/$TOO_TALL in:\n${result.output}",
            )
        }

        // Unchanged list: the configuration cache is reused and the render task is up to date.
        val unchanged = TestProjects.build(project, GENERATE_TASK)
        assertTrue(unchanged.output.contains("Reusing configuration cache."), unchanged.output)
        assertEquals(TaskOutcome.UP_TO_DATE, unchanged.task(":app:$RENDER_TASK")?.outcome, unchanged.output)

        // Changed list: the render task runs again and writes only the new locale folders.
        writeAppBuildScript(locales = """listOf("de-DE")""")
        val changed = TestProjects.build(project, GENERATE_TASK)
        assertEquals(TaskOutcome.SUCCESS, changed.task(":app:$RENDER_TASK")?.outcome, changed.output)
        assertEquals(listOf("de-DE"), outputDir.listFiles().orEmpty().map { it.name })
        assertTrue(File(outputDir, "de-DE/$VALID.png").isFile, changed.output)
    }

    @Test
    fun `an empty locale list keeps the layout without locale folders`() {
        writeAppBuildScript(locales = null)

        val result = TestProjects.build(project, GENERATE_TASK)

        assertEquals(TaskOutcome.SUCCESS, result.task(":app:$RENDER_TASK")?.outcome, result.output)
        assertEquals(
            setOf("$VALID.png", "$TOO_TALL.png"),
            outputDir.listFiles().orEmpty().map { it.name }.toSet(),
            "Expected only PNG files in $outputDir",
        )
        assertTrue(result.output.contains(" - $TOO_TALL (400x2000): "), result.output)
    }

    @Test
    fun `an invalid locale fails the build naming the tag`() {
        writeAppBuildScript(locales = """listOf("en-US", "en_US")""")

        val result = TestProjects.buildAndFail(project, GENERATE_TASK)

        assertTrue(
            result.output.contains("Invalid locale 'en_US' in playStoreAssets.locales"),
            "Expected the invalid tag in:\n${result.output}",
        )
    }

    /** Writes the app build script, with `locales.set(<locales>)` unless [locales] is `null`. */
    private fun writeAppBuildScript(locales: String?) {
        val localesLine = locales?.let { "locales.set($it)" }.orEmpty()
        File(project, APP_BUILD_SCRIPT).writeText(
            """
            |$appBuildScript
            |playStoreAssets {
            |    failOnPlayStoreViolations.set(false)
            |    $localesLine
            |}
            |""".trimMargin(),
        )
    }

    private companion object {
        const val APP_BUILD_SCRIPT = "app/build.gradle.kts"
        const val GENERATE_TASK = "generatePlayStoreAssets"
        const val RENDER_TASK = "testPlayStoreAssetsUnitTest"
        const val VALID = "valid_phone"
        const val TOO_TALL = "too_tall_phone"
    }
}
