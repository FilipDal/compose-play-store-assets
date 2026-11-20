import org.jetbrains.kotlin.gradle.dsl.JvmTarget

group = "io.github.filipdal.composeplaystoreassets"
version = "0.0.1"

// Rendering entry point. The Gradle plugin adds this artifact to the consumer's isolated
// `testPlayStoreAssetsImplementation` only, so none of these dependencies reach the consumer's own
// test or release classpaths.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.filipdal.composeplaystoreassets.renderer"
    compileSdk = 36

    defaultConfig {
        minSdk = 23
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)

    implementation(libs.junit)
    implementation(libs.robolectric)
    implementation(libs.roborazzi)
    implementation(libs.roborazzi.compose)
    implementation(libs.classgraph)
    implementation(libs.kotlin.metadata.jvm)

    testImplementation(project(":compose-play-store-assets"))
    testImplementation(libs.compose.ui.tooling.preview)
}
