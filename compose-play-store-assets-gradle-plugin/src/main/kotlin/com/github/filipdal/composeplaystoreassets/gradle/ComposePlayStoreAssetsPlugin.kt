package com.github.filipdal.composeplaystoreassets.gradle

import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.HasUnitTestBuilder
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.testing.Test

/**
 * Gradle plugin that wires everything needed for the `generatePlayStoreAssets` workflow:
 *
 * 1. Registers a `playStoreAssets` build type (extends `debug`) so generated screenshot tests
 *    live in a fully isolated variant that is never touched by `./gradlew test` or `check`.
 * 2. Auto-wires the KSP processor (`kspPlayStoreAssets`) and test runtime dependencies
 *    (Robolectric, Roborazzi, JUnit 4) for the isolated variant only.
 * 3. Registers the `generatePlayStoreAssets` task (group: "play store assets") that runs the
 *    screenshot tests and collects PNG files under `build/outputs/play-store-assets/`.
 * 4. Removes the new variant's unit-test task from the `test` / `check` lifecycle.
 * 5. Adds a safety-net class-name filter to all other `Test` tasks so the generated class
 *    never leaks into normal test runs even if the task graph is mis-configured.
 *
 * Consumer-side setup (minimal):
 * ```kotlin
 * // build.gradle.kts
 * plugins {
 *     id("com.android.application")
 *     id("com.google.devtools.ksp")
 *     id("com.github.filipdal.composePlayStoreAssets")
 * }
 * ```
 */
class ComposePlayStoreAssetsPlugin : Plugin<Project> {

    override fun apply(project: Project) {

        // finalizeDsl fires after the user's DSL is fully evaluated but before AGP processes
        // variants — the correct hook for adding build types from a plugin in AGP 8+/9+.
        project.pluginManager.withPlugin("com.android.application") {
            val androidComponents =
                project.extensions.getByType(ApplicationAndroidComponentsExtension::class.java)
            androidComponents.finalizeDsl { extension ->
                extension.buildTypes.maybeCreate("playStoreAssets").apply {
                    initWith(extension.buildTypes.getByName("debug"))
                    matchingFallbacks += "debug"
                }
                extension.testOptions.unitTests.isIncludeAndroidResources = true
            }
            androidComponents.beforeVariants { variantBuilder ->
                if (variantBuilder.name == "playStoreAssets") {
                    (variantBuilder as? HasUnitTestBuilder)?.enableUnitTest = true
                }
            }
        }
        project.pluginManager.withPlugin("com.android.library") {
            val androidComponents =
                project.extensions.getByType(LibraryAndroidComponentsExtension::class.java)
            androidComponents.finalizeDsl { extension ->
                extension.buildTypes.maybeCreate("playStoreAssets").apply {
                    initWith(extension.buildTypes.getByName("debug"))
                    matchingFallbacks += "debug"
                }
                extension.testOptions.unitTests.isIncludeAndroidResources = true
            }
            androidComponents.beforeVariants { variantBuilder ->
                if (variantBuilder.name == "playStoreAssets") {
                    (variantBuilder as? HasUnitTestBuilder)?.enableUnitTest = true
                }
            }
        }

        project.tasks.withType(Test::class.java).configureEach { test ->
            if (test.name != "testPlayStoreAssetsUnitTest") {
                test.filter.excludeTestsMatching("*PlayStoreAssetsGeneratorTest")
                test.filter.isFailOnNoMatchingTests = false
            }
        }

        // `@PlayStoreAsset` has SOURCE retention, so the test-variant KSP task never sees the
        // annotations (already stripped from .class files). The processor must run on the MAIN
        // source set via `kspPlayStoreAssets`. `configurations.all` fires synchronously when each
        // configuration is added, ensuring the dependency lands before KSP copies it internally.
        var kspProcessorAdded = false
        project.configurations.all { config ->
            if (!kspProcessorAdded && config.name == "kspPlayStoreAssets") {
                kspProcessorAdded = true
                project.dependencies.add("kspPlayStoreAssets", PROCESSOR_COORDINATES)
            }
        }

        // afterEvaluate is required: `playStoreAssetsImplementation` is created by AGP after
        // finalizeDsl, and the `test`/`check` task graph is assembled after evaluation.
        project.afterEvaluate {
            val isAndroid = project.pluginManager.hasPlugin("com.android.application") ||
                project.pluginManager.hasPlugin("com.android.library")

            if (isAndroid) {
                project.dependencies.add("implementation", RUNTIME_COORDINATES)
                // Test deps go on the playStoreAssets MAIN implementation because the KSP-generated
                // test class lives in the main source set for this variant. Never shipped in
                // debug/release builds.
                project.dependencies.add("playStoreAssetsImplementation", ROBOLECTRIC)
                project.dependencies.add("playStoreAssetsImplementation", ROBORAZZI)
                project.dependencies.add("playStoreAssetsImplementation", ROBORAZZI_COMPOSE)
                project.dependencies.add("playStoreAssetsImplementation", JUNIT)
            }

            if (isAndroid) {
                // The generated test class is compiled into the main Kotlin output directory,
                // not testClassesDirs, so we add it explicitly for JUnit to discover it.
                project.tasks.withType(Test::class.java).configureEach { testTask ->
                    if (testTask.name == "testPlayStoreAssetsUnitTest") {
                        val compileKotlin = project.tasks.named("compilePlayStoreAssetsKotlin")
                        testTask.dependsOn(compileKotlin)
                        testTask.testClassesDirs = testTask.testClassesDirs.plus(
                            project.files(compileKotlin.map { it.outputs.files })
                        )
                        // Only run the generated test — no other tests live in the main source set.
                        testTask.filter.includeTestsMatching("*PlayStoreAssetsGeneratorTest")
                        testTask.filter.isFailOnNoMatchingTests = false
                        // Roborazzi defaults to taskType=None (no-op) unless this property is set.
                        // The Roborazzi Gradle plugin sets it automatically; we must set it manually.
                        testTask.systemProperty("roborazzi.test.record", "true")
                        // Declare the PNG directory as a task output so Gradle re-runs the test
                        // whenever screenshots are stale or missing, not just when class files change.
                        testTask.outputs.dir(project.layout.buildDirectory.dir("playStoreAssets"))
                            .withPropertyName("playStoreAssetsPngs")
                    }
                }
            }

            // Prevent `./gradlew test` / `./gradlew check` from triggering screenshot capture.
            listOf("test", "check").forEach { lifecycleTaskName ->
                project.tasks.findByName(lifecycleTaskName)?.let { lifecycleTask ->
                    lifecycleTask.setDependsOn(
                        lifecycleTask.dependsOn.filterNot { dep ->
                            dep.toString().contains("PlayStoreAssets", ignoreCase = true)
                        }
                    )
                }
            }

            val outputDir = project.layout.buildDirectory.dir("outputs/play-store-assets")
            val collectTask = project.tasks.register("collectPlayStoreAssets", Copy::class.java) { task ->
                task.group = "play store assets"
                task.description = "Copy generated PNG files to build/outputs/play-store-assets/"
                task.from(project.layout.buildDirectory.dir("playStoreAssets"))
                task.into(outputDir)
                task.include("*.png")
            }
            project.tasks.register("generatePlayStoreAssets") { task ->
                task.group = "play store assets"
                task.description =
                    "Render all @PlayStoreAsset composables and save PNGs to build/outputs/play-store-assets/."
                task.dependsOn("testPlayStoreAssetsUnitTest")
                task.finalizedBy(collectTask)
                task.doLast {
                    task.logger.lifecycle(
                        "Play Store assets written to: ${outputDir.get().asFile.absolutePath}"
                    )
                }
            }
        }
    }

    companion object {
        private const val GROUP = "com.github.filipdal.composeplaystoreassets"
        private const val VERSION = "0.0.1"

        const val RUNTIME_COORDINATES = "$GROUP:compose-play-store-assets:$VERSION"
        const val PROCESSOR_COORDINATES = "$GROUP:compose-play-store-assets-processor:$VERSION"

        // Pinned versions — keep aligned with gradle/libs.versions.toml.
        const val ROBOLECTRIC = "org.robolectric:robolectric:4.16"
        const val ROBORAZZI = "io.github.takahirom.roborazzi:roborazzi:1.50.0"
        const val ROBORAZZI_COMPOSE = "io.github.takahirom.roborazzi:roborazzi-compose:1.50.0"
        const val JUNIT = "junit:junit:4.13.2"
    }
}
