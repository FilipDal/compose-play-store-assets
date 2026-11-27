import com.android.build.api.variant.HostTestBuilder
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("io.github.filipdal.composePlayStoreAssets")
}

android {
    namespace = "io.github.filipdal.composeplaystoreassets.sample"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.filipdal.composeplaystoreassets.app"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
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

// AGP 9 creates unit tests only for the tested build type (debug). The sample also runs them for
// release, to show that the Play Store assets plugin stays out of every variant's own tests.
androidComponents {
    beforeVariants(selector().withBuildType("release")) { variant ->
        variant.hostTests[HostTestBuilder.UNIT_TEST_TYPE]?.enable = true
    }
}

// Render every Play Store asset in English and Czech, to play-store-assets/en-US/ and cs-CZ/.
playStoreAssets {
    locales.set(listOf("en-US", "cs-CZ"))
}

dependencies {
    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    // The sample's own unit tests, standing in for a real consumer's tests.
    testImplementation(libs.junit)
}
