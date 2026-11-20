package io.github.filipdal.composeplaystoreassets

/**
 * Marks a top-level `@Composable` function (or one declared in an `object`) as a Play Store asset.
 *
 * `./gradlew generatePlayStoreAssets` finds every annotated function on the classpath and renders
 * it to `build/outputs/play-store-assets/<name>.png`. There is no code generation.
 *
 * The image size comes from the function's [@Preview][androidx.compose.ui.tooling.preview.Preview]
 * [widthDp][androidx.compose.ui.tooling.preview.Preview.widthDp] /
 * [heightDp][androidx.compose.ui.tooling.preview.Preview.heightDp] (1 dp = 1 px). Without a
 * `@Preview`, the image is 1080x1920.
 *
 * The function must not be private, and every parameter it has must have a default value.
 *
 * @param name Unique base name of the PNG file (e.g. "dashboard_phone_day" produces
 *   "dashboard_phone_day.png"). Letters, digits, '.', '_' and '-' only, starting with a letter or
 *   digit.
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
public annotation class PlayStoreAsset(val name: String)
