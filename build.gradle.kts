import kotlinx.validation.KotlinApiBuildTask
import kotlinx.validation.KotlinApiCompareTask
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

// Resolve the plugin's Maven coordinates to local projects during development.
val libraryGroup = property("GROUP")
subprojects {
    configurations.all {
        resolutionStrategy.dependencySubstitution {
            substitute(module("$libraryGroup:compose-play-store-assets"))
                .using(project(":compose-play-store-assets"))
            substitute(module("$libraryGroup:compose-play-store-assets-renderer"))
                .using(project(":compose-play-store-assets-renderer"))
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.maven.publish) apply false
    alias(libs.plugins.dokka) apply false
    alias(libs.plugins.binary.compatibility.validator) apply false
}

// Public API tracking for the Android libraries. The binary-compatibility-validator plugin only
// configures itself for the `kotlin-android` plugin, which AGP 9's built-in Kotlin no longer
// applies, and Kotlin's own ABI validation (still experimental) supports JVM and multiplatform
// projects only. So this wires the validator's own tasks to the release Kotlin classes, with the
// same task names (apiBuild, apiCheck, apiDump) and dump location (api/<module>.api) the plugin
// uses in the Gradle plugin build. apiCheck is part of `check`.
val bcvVersion = libs.versions.binaryCompatibilityValidator.get()
subprojects {
    pluginManager.withPlugin("com.android.library") {
        pluginManager.withPlugin("org.jetbrains.kotlinx.binary-compatibility-validator") {
            val bcvRuntime = configurations.dependencyScope("bcvRuntime")
            val bcvRuntimeClasspath = configurations.resolvable("bcvRuntimeClasspath") { extendsFrom(bcvRuntime.get()) }
            dependencies {
                // The validator's worker classpath, as the plugin itself declares it.
                "bcvRuntime"("org.ow2.asm:asm:9.6")
                "bcvRuntime"("org.ow2.asm:asm-tree:9.6")
                "bcvRuntime"("org.jetbrains.kotlin:kotlin-metadata-jvm:${libs.versions.kotlin.get()}")
                "bcvRuntime"("org.jetbrains.kotlinx:binary-compatibility-validator:$bcvVersion")
            }

            val dumpFile = layout.projectDirectory.file("api/${project.name}.api")
            val apiBuild = tasks.register<KotlinApiBuildTask>("apiBuild") {
                group = "verification"
                description = "Builds the public API dump of the release classes."
                inputClassesDirs.from(
                    tasks.withType<KotlinCompile>().named("compileReleaseKotlin").flatMap { it.destinationDirectory },
                )
                outputApiFile.set(layout.buildDirectory.file("api/${project.name}.api"))
                runtimeClasspath.from(bcvRuntimeClasspath)
            }
            val apiCheck = tasks.register<KotlinApiCompareTask>("apiCheck") {
                group = "verification"
                description = "Checks that the public API matches the checked-in dump in api/."
                projectApiFile.set(dumpFile)
                generatedApiFile.set(apiBuild.flatMap { it.outputApiFile })
            }
            tasks.register<Copy>("apiDump") {
                group = "other"
                description = "Writes the current public API dump to api/."
                from(apiBuild.flatMap { it.outputApiFile })
                into(dumpFile.asFile.parentFile)
            }
            tasks.named("check") { dependsOn(apiCheck) }
        }
    }
}
