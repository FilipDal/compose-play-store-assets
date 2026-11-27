package io.github.filipdal.composeplaystoreassets.renderer

import androidx.compose.runtime.currentComposer
import androidx.compose.runtime.reflect.asComposableMethod
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.size
import java.io.File
import java.lang.reflect.Method
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowUiAutomation

/**
 * Image-generation entry point, not a real test.
 *
 * The Gradle plugin runs it only from the `generatePlayStoreAssets` task, on the isolated
 * `playStoreAssets` unit-test variant. It scans the classpath for `@PlayStoreAsset` functions and
 * renders each one with Robolectric + Roborazzi to `<outputDir>/<name>.png`, where `outputDir`
 * comes from the [OUTPUT_DIR_PROPERTY] system property. When [LOCALES_PROPERTY] lists locales,
 * every asset is rendered once per locale instead, to `<outputDir>/<locale>/<name>.png`, with the
 * locale applied to the whole Robolectric environment (see [PlayStoreAssetLocales]).
 *
 * Each PNG is then prepared for Google Play (see [PlayStoreAssetChecks]): icons (512×512) keep
 * their alpha, every other image is flattened onto white and written as a 24-bit PNG. Images that
 * still break a Play rule are written, one line per asset, to the file named by
 * [CHECK_REPORT_PROPERTY]. The plugin reads it and fails the build or warns.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PlayStoreAssetsRenderer {

    @Test
    public fun renderPlayStoreAssets() {
        val outputDir = System.getProperty(OUTPUT_DIR_PROPERTY)?.let(::File)
            ?: error("System property '$OUTPUT_DIR_PROPERTY' is not set. Run ./gradlew generatePlayStoreAssets.")
        val reportFile = System.getProperty(CHECK_REPORT_PROPERTY)?.let(::File)
            ?: error("System property '$CHECK_REPORT_PROPERTY' is not set. Run ./gradlew generatePlayStoreAssets.")
        val locales = PlayStoreAssetLocales.parse(System.getProperty(LOCALES_PROPERTY))
        ShadowUiAutomation.setAnimationScaleCompat(0f)

        val classLoader = javaClass.classLoader!!
        val assets = PlayStoreAssetScanner.scan(classLoader)
        val violations = if (locales.isEmpty()) {
            renderAll(assets, classLoader, outputDir, prefix = "")
        } else {
            // One folder per locale, named exactly as configured (Play Console codes, e.g. en-US).
            locales.flatMap { tag ->
                PlayStoreAssetLocales.withLocale(tag) {
                    renderAll(assets, classLoader, File(outputDir, tag), prefix = "$tag/")
                }
            }
        }
        reportFile.parentFile?.mkdirs()
        reportFile.writeText(violations.joinToString(separator = "") { "$it\n" })
    }

    /**
     * Renders every asset to `<dir>/<name>.png` and returns the Play Store violations, each one
     * starting with [prefix] and the asset name.
     */
    private fun renderAll(
        assets: List<PlayStoreAssetSpec>,
        classLoader: ClassLoader,
        dir: File,
        prefix: String,
    ): List<String> = assets.mapNotNull { asset ->
        val file = File(dir, "${asset.name}.png")
        val rendered = try {
            render(asset, classLoader, file)
            preparePlayStorePng("$prefix${asset.name}", file)
        } catch (e: Throwable) {
            throw IllegalStateException(
                "Failed to render @PlayStoreAsset '$prefix${asset.name}' (${asset.location}).", e
            )
        }
        PlayStoreAssetChecks.violation(rendered)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun render(asset: PlayStoreAssetSpec, classLoader: ClassLoader, file: File) {
        val declaringClass = Class.forName(asset.className, true, classLoader)
        val method = declaringClass.declaredMethods
            .single { it.name == asset.methodName && it.descriptor() == asset.methodDescriptor }
            .apply { isAccessible = true }
        val composable = checkNotNull(method.asComposableMethod()) { "${asset.location} is not @Composable." }
        val instance = if (asset.isStatic) null else declaringClass.getField("INSTANCE").get(null)

        captureRoboImage(
            filePath = file.absolutePath,
            roborazziOptions = RoborazziOptions(captureType = RoborazziOptions.CaptureType.Screenshot()),
            roborazziComposeOptions = RoborazziComposeOptions.Builder()
                .size(asset.widthPx, asset.heightPx)
                .build(),
        ) {
            // No arguments: every parameter (validated by the scanner) uses its default value.
            composable(currentComposer, instance)
        }
    }

    public companion object {
        /** System property with the absolute directory the PNG files are written to. */
        public const val OUTPUT_DIR_PROPERTY: String ="composeplaystoreassets.outputDir"

        /**
         * System property with the absolute path of the Play Store check report: one line per
         * asset that breaks a Google Play rule, empty when every asset passes.
         */
        public const val CHECK_REPORT_PROPERTY: String = "composeplaystoreassets.checkReport"

        /**
         * System property with the locales to render, as comma-separated BCP 47 tags (`en-US,cs-CZ`).
         * Not set or empty: every asset is rendered once, without a locale folder.
         */
        public const val LOCALES_PROPERTY: String = "composeplaystoreassets.locales"
    }
}

private fun Method.descriptor(): String =
    parameterTypes.joinToString(separator = "", prefix = "(", postfix = ")") { it.descriptor() } +
        returnType.descriptor()

private fun Class<*>.descriptor(): String = when {
    isArray -> "[" + componentType!!.descriptor()
    this == Void.TYPE -> "V"
    this == java.lang.Boolean.TYPE -> "Z"
    this == java.lang.Byte.TYPE -> "B"
    this == java.lang.Character.TYPE -> "C"
    this == java.lang.Short.TYPE -> "S"
    this == java.lang.Integer.TYPE -> "I"
    this == java.lang.Long.TYPE -> "J"
    this == java.lang.Float.TYPE -> "F"
    this == java.lang.Double.TYPE -> "D"
    else -> "L" + name.replace('.', '/') + ";"
}
