package io.github.filipdal.composeplaystoreassets.gradle

import io.github.filipdal.composeplaystoreassets.gradle.TestProjects.writeAssets
import io.github.filipdal.composeplaystoreassets.gradle.TestProjects.writeConsumerTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DuplicateAssetNameFunctionalTest {

    @Test
    fun `duplicate asset name fails the build with a clear message`() {
        val project = TestProjects.consumer("duplicate-name", withLibrary = false).apply {
            writeAssets("app", "com.example.app", "same_name", "same_name")
            writeConsumerTest("app", "com.example.app")
        }

        val result = TestProjects.buildAndFail(project, "generatePlayStoreAssets")

        // The message names the asset, both declarations and the rule.
        val message = result.output.lineSequence()
            .firstOrNull { it.contains("Asset name 'same_name' is used more than once") }
        assertTrue(message != null, "No duplicate name message in:\n${result.output}")
        listOf(
            "com.example.app.AssetsKt.Asset0",
            "com.example.app.AssetsKt.Asset1",
            "Each @PlayStoreAsset name must be unique.",
        ).forEach { part -> assertTrue(message!!.contains(part), "Expected \"$part\" in: $message") }
    }
}
