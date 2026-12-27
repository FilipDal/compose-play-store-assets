import com.vanniktech.maven.publish.AndroidSingleVariantLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

group = property("GROUP")!!
version = property("VERSION_NAME")!!

// Rendering entry point. The Gradle plugin adds this artifact to the consumer's isolated
// `testPlayStoreAssetsImplementation` only, so none of these dependencies reach the consumer's own
// test or release classpaths.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.dokka)
    alias(libs.plugins.binary.compatibility.validator)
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

    testOptions {
        unitTests.all { test ->
            // Roborazzi only renders when a task type is set (PlayStoreAssetLocalesTest renders).
            test.systemProperty("roborazzi.test.record", "true")
        }
    }
}

kotlin {
    explicitApi()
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

// Maven Central. Coordinates and POM come from gradle.properties (root and this module's).
mavenPublishing {
    configure(
        AndroidSingleVariantLibrary(
            javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationHtml"),
            sourcesJar = SourcesJar.Sources(),
            variant = "release",
        ),
    )
    publishToMavenCentral()
    // Sign only when a key is configured (see PUBLISHING.md), so local builds work without one.
    if (providers.gradleProperty("signingInMemoryKey").isPresent ||
        providers.gradleProperty("useReleaseGpg").orNull == "true"
    ) {
        signAllPublications()
    }
}

if (providers.gradleProperty("useReleaseGpg").orNull == "true") {
    extensions.configure<org.gradle.plugins.signing.SigningExtension> { useGpgCmd() }
}
