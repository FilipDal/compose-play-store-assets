package io.github.filipdal.composeplaystoreassets.gradle

import org.gradle.testkit.runner.TaskOutcome
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.io.File
import javax.imageio.ImageIO

/**
 * Checks the Google Play rules after rendering: a 400x2000 screenshot (long side more than 2.3x
 * the short side) fails `generatePlayStoreAssets` by default, and only warns with
 * `playStoreAssets { failOnPlayStoreViolations.set(false) }`.
 *
 * The consumer build is shared by both tests; each one writes the app build script it needs.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PlayStoreChecksFunctionalTest {

    private lateinit var project: File
    private lateinit var appBuildScript: String

    @BeforeAll
    fun createProject() {
        project = TestProjects.consumer("play-store-checks", withLibrary = false)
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
                |@PlayStoreAsset(name = "$TOO_TALL")
                |@Preview(widthDp = 400, heightDp = 2000)
                |@Composable
                |fun TooTall() {
                |    Box(Modifier.fillMaxSize().background(Color.Blue))
                |}
                |
                |@PlayStoreAsset(name = "$VALID")
                |@Composable
                |fun Valid() {
                |    Box(Modifier.fillMaxSize().background(Color.Blue))
                |}
                |""".trimMargin(),
            )
        }
    }

    @Test
    fun `a Play Store violation fails generatePlayStoreAssets with the message`() {
        writeAppBuildScript(extra = "")

        val result = TestProjects.buildAndFail(project, "generatePlayStoreAssets")

        assertEquals(TaskOutcome.FAILED, result.task(":app:generatePlayStoreAssets")?.outcome, result.output)
        assertTrue(result.output.contains(" - $VIOLATION"), "Expected \"$VIOLATION\" in:\n${result.output}")
        assertTrue(result.output.contains("failOnPlayStoreViolations.set(false)"), result.output)
        assertFalse(result.output.contains("$VALID ("), "$VALID passes the rules:\n${result.output}")
    }

    @Test
    fun `failOnPlayStoreViolations false reports the violation as a warning`() {
        writeAppBuildScript(extra = "playStoreAssets { failOnPlayStoreViolations.set(false) }")

        val result = TestProjects.build(project, "generatePlayStoreAssets")

        assertEquals(TaskOutcome.SUCCESS, result.task(":app:generatePlayStoreAssets")?.outcome, result.output)
        val warning = result.output.lineSequence().dropWhile { !it.startsWith("Warning: 1 Play Store asset(s)") }
            .take(2).toList()
        assertEquals(" - $VIOLATION", warning.getOrNull(1), "No warning for $TOO_TALL in:\n${result.output}")

        // Both images are written; screenshots never have an alpha channel.
        val outputDir = File(project, "app/build/outputs/play-store-assets")
        mapOf(TOO_TALL to (400 to 2000), VALID to (1080 to 1920)).forEach { (name, size) ->
            val image = ImageIO.read(File(outputDir, "$name.png"))
            assertEquals(size, image.width to image.height, "Size of $name.png")
            assertFalse(image.colorModel.hasAlpha(), "$name.png has an alpha channel")
        }
    }

    private fun writeAppBuildScript(extra: String) {
        File(project, APP_BUILD_SCRIPT).writeText("$appBuildScript\n$extra\n")
    }

    private companion object {
        const val APP_BUILD_SCRIPT = "app/build.gradle.kts"
        const val TOO_TALL = "dashboard_phone"
        const val VALID = "valid_phone"
        const val VIOLATION = "$TOO_TALL (400x2000): long side is more than 2.3x the short side"
    }
}
