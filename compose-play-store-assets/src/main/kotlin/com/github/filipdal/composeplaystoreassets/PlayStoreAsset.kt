package com.github.filipdal.composeplaystoreassets

/**
 * Marks a Composable function as a Play Store asset definition.
 * The KSP processor generates a screenshot test for each annotated function.
 *
 * The annotated function must also have an [@Preview][androidx.compose.ui.tooling.preview.Preview]
 * annotation whose [widthDp][androidx.compose.ui.tooling.preview.Preview.widthDp] /
 * [heightDp][androidx.compose.ui.tooling.preview.Preview.heightDp] values define the output
 * image resolution. The annotation also enables IDE preview support.
 *
 * @param name Unique base name for the generated PNG file (e.g. "dashboard_phone_day"
 *   produces "dashboard_phone_day.png").
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.SOURCE)
annotation class PlayStoreAsset(val name: String)
