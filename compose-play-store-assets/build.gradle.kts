import com.vanniktech.maven.publish.AndroidSingleVariantLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

group = property("GROUP")!!
version = property("VERSION_NAME")!!

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.maven.publish)
    alias(libs.plugins.dokka)
    alias(libs.plugins.binary.compatibility.validator)
}

android {
    namespace = "io.github.filipdal.composeplaystoreassets"
    compileSdk = 36

    defaultConfig {
        minSdk = 23
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    testOptions {
        unitTests {
            // Robolectric screenshot tests need merged Android resources.
            isIncludeAndroidResources = true
            all { test ->
                // Roborazzi only renders and writes images when a task type is set.
                test.systemProperty("roborazzi.test.record", "true")
            }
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
    // Public API exposes Compose types, so these must reach consumers' compile classpath:
    // ui (Modifier, Dp, DpOffset, Color; brings runtime for @Composable and Composer as api),
    // foundation (BoxScope, the receiver of DeviceMockup's screenContent), and the BOM that versions them.
    api(platform(libs.compose.bom))
    api(libs.compose.ui)
    api(libs.compose.foundation)
    // WindowInsetsCompat / ViewCompat for the simulated window insets in DeviceMockup.
    implementation(libs.androidx.core)
    debugImplementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}

apiValidation {
    // Compose compiler output with hash-based member names; not API.
    ignoredClasses += "io.github.filipdal.composeplaystoreassets.ui.components.ComposableSingletons\$DeviceMockupKt"
    ignoredClasses += "io.github.filipdal.composeplaystoreassets.ui.components.ComposableSingletons\$SystemStatusBarKt"
    ignoredClasses += "io.github.filipdal.composeplaystoreassets.ui.components.ComposableSingletons\$SystemNavigationBarKt"
    ignoredClasses += "io.github.filipdal.composeplaystoreassets.templates.ComposableSingletons\$ShowcaseTemplateKt"
    ignoredClasses += "io.github.filipdal.composeplaystoreassets.templates.ComposableSingletons\$FeatureGraphicTemplateKt"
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
