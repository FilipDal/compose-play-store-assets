plugins {
    `java-gradle-plugin`
    alias(libs.plugins.kotlin.jvm)
}

group = "com.github.filipdal.composeplaystoreassets"
version = "0.0.1"

dependencies {
    compileOnly(libs.android.gradle.plugin.api)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.ksp.gradle.plugin)
}

gradlePlugin {
    plugins {
        create("composePlayStoreAssets") {
            id = "com.github.filipdal.composePlayStoreAssets"
            implementationClass = "com.github.filipdal.composeplaystoreassets.gradle.ComposePlayStoreAssetsPlugin"
        }
    }
}
