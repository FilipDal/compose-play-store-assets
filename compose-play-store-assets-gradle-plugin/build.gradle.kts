plugins {
    `java-gradle-plugin`
    alias(libs.plugins.kotlin.jvm)
}

group = "io.github.filipdal.composeplaystoreassets"
version = "0.0.1"

dependencies {
    compileOnly(libs.android.gradle.plugin.api)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.ksp.gradle.plugin)
}

gradlePlugin {
    plugins {
        create("composePlayStoreAssets") {
            id = "io.github.filipdal.composePlayStoreAssets"
            implementationClass = "io.github.filipdal.composeplaystoreassets.gradle.ComposePlayStoreAssetsPlugin"
        }
    }
}
