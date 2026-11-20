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
}
