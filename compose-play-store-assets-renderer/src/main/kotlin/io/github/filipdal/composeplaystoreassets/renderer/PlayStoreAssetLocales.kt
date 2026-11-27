package io.github.filipdal.composeplaystoreassets.renderer

import android.text.TextUtils
import android.view.View
import java.util.IllformedLocaleException
import java.util.Locale
import org.robolectric.RuntimeEnvironment

/**
 * The locales assets are rendered in, from the `playStoreAssets { locales }` list of the Gradle
 * plugin, which reaches the renderer as the comma-separated [PlayStoreAssetsRenderer.LOCALES_PROPERTY].
 *
 * A locale is applied to the whole Robolectric environment, before the asset's activity starts:
 * the Robolectric qualifiers (the resource configuration of the system, the application and every
 * activity started afterwards, so `stringResource`, `LocalConfiguration.locales` and the layout
 * direction follow it) and the JVM default [Locale] (number and date formatting).
 */
internal object PlayStoreAssetLocales {

    /**
     * Parses the value of [PlayStoreAssetsRenderer.LOCALES_PROPERTY]: BCP 47 tags separated by
     * commas. `null` or blank gives an empty list, which means "render once, without a locale".
     */
    fun parse(property: String?): List<String> {
        val tags = property.orEmpty().split(',').map(String::trim).filter(String::isNotEmpty)
        tags.forEach(::requireValidTag)
        return tags
    }

    /**
     * The Robolectric qualifiers for [tag]: the locale in the BCP 47 qualifier form
     * (`en-US` -> `b+en+US`) and its layout direction (`ldltr` or `ldrtl`).
     */
    fun qualifiers(tag: String): String {
        // The direction Android derives from the locale (Configuration.setLocale does the same).
        val locale = Locale.forLanguageTag(tag)
        val direction = if (TextUtils.getLayoutDirectionFromLocale(locale) == View.LAYOUT_DIRECTION_RTL) {
            "ldrtl"
        } else {
            "ldltr"
        }
        return "b+${tag.replace('-', '+')}-$direction"
    }

    /**
     * Runs [block] with [tag] applied to the Robolectric environment and as the default [Locale],
     * then restores both.
     */
    fun <T> withLocale(tag: String, block: () -> T): T {
        val previousQualifiers = RuntimeEnvironment.getQualifiers()
        val previousLocale = Locale.getDefault()
        try {
            RuntimeEnvironment.setQualifiers("+${qualifiers(tag)}")
            Locale.setDefault(Locale.forLanguageTag(tag))
            return block()
        } finally {
            Locale.setDefault(previousLocale)
            RuntimeEnvironment.setQualifiers(previousQualifiers)
        }
    }

    private fun requireValidTag(tag: String) {
        try {
            Locale.Builder().setLanguageTag(tag)
        } catch (e: IllformedLocaleException) {
            throw IllegalArgumentException("Invalid locale '$tag': not a BCP 47 language tag such as 'en-US'.", e)
        }
    }
}
