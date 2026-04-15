// Resolve the plugin's hardcoded Maven coordinates to local projects during development.
subprojects {
    configurations.all {
        resolutionStrategy.dependencySubstitution {
            substitute(module("com.github.filipdal.composeplaystoreassets:compose-play-store-assets"))
                .using(project(":compose-play-store-assets"))
            substitute(module("com.github.filipdal.composeplaystoreassets:compose-play-store-assets-processor"))
                .using(project(":compose-play-store-assets-processor"))
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
