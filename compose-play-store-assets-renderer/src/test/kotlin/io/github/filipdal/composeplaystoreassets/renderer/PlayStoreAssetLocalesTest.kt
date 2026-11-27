package io.github.filipdal.composeplaystoreassets.renderer

import android.content.pm.ApplicationInfo
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.size
import io.github.filipdal.composeplaystoreassets.ui.components.DeviceMockup
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Checks that a locale from `playStoreAssets { locales }` reaches the whole render: the canvas and
 * the content of a [DeviceMockup] see it in `LocalConfiguration.locales`, in `stringResource`
 * (the framework's own translated `android.R.string.cancel`) and, for right-to-left languages, in
 * `LocalLayoutDirection`; the JVM default locale follows it; and everything is restored afterwards.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// A current API level, as the consumer's targetSdk usually is (the renderer's minSdk 23 has no
// Configuration.getLocales()).
@Config(sdk = [35])
class PlayStoreAssetLocalesTest {

    @Test
    fun parsesCommaSeparatedTags() {
        assertEquals(emptyList<String>(), PlayStoreAssetLocales.parse(null))
        assertEquals(emptyList<String>(), PlayStoreAssetLocales.parse(""))
        assertEquals(listOf("en-US", "cs-CZ", "es-419"), PlayStoreAssetLocales.parse("en-US, cs-CZ,es-419"))
    }

    @Test
    fun invalidTagFailsWithTheTag() {
        try {
            PlayStoreAssetLocales.parse("en-US,en_US")
            fail("Expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message, e.message!!.contains("'en_US'"))
        }
    }

    @Test
    fun qualifiersUseTheBcp47FormAndLayoutDirection() {
        assertEquals("b+en+US-ldltr", PlayStoreAssetLocales.qualifiers("en-US"))
        assertEquals("b+es+419-ldltr", PlayStoreAssetLocales.qualifiers("es-419"))
        assertEquals("b+ar-ldrtl", PlayStoreAssetLocales.qualifiers("ar"))
        assertEquals("b+he+IL-ldrtl", PlayStoreAssetLocales.qualifiers("he-IL"))
    }

    @Test
    fun localeReachesTheCanvasAndTheDeviceMockup() {
        val seen = render("cs-CZ")

        assertEquals(Seen("cs-CZ", "Zrušit", LayoutDirection.Ltr, "cs-CZ"), seen.canvas)
        assertEquals(seen.canvas, seen.mockup)
    }

    @Test
    fun rightToLeftLocaleSetsTheLayoutDirection() {
        // As on a device, views (and therefore Compose) only lay out right to left in apps that
        // declare android:supportsRtl="true".
        val applicationInfo = RuntimeEnvironment.getApplication().applicationInfo
        applicationInfo.flags = applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL

        val seen = render("ar")

        assertEquals("ar", seen.canvas.locale)
        assertEquals(LayoutDirection.Rtl, seen.canvas.layoutDirection)
        assertNotEquals("Cancel", seen.canvas.cancel)
        assertEquals(seen.canvas, seen.mockup)
    }

    @Test
    fun environmentIsRestoredAfterwards() {
        val qualifiers = RuntimeEnvironment.getQualifiers()
        val locale = Locale.getDefault()

        render("de-DE")

        assertEquals(qualifiers, RuntimeEnvironment.getQualifiers())
        assertEquals(locale, Locale.getDefault())
    }

    private data class Seen(
        val locale: String,
        val cancel: String,
        val layoutDirection: LayoutDirection,
        val defaultLocale: String,
    )

    private class Rendered(val canvas: Seen, val mockup: Seen)

    private fun render(tag: String): Rendered {
        var canvas: Seen? = null
        var mockup: Seen? = null
        val file = File("build/outputs/roborazzi/locale_$tag.png")
        file.delete()
        PlayStoreAssetLocales.withLocale(tag) {
            captureRoboImage(
                filePath = file.path,
                roborazziOptions = RoborazziOptions(captureType = RoborazziOptions.CaptureType.Screenshot()),
                roborazziComposeOptions = RoborazziComposeOptions.Builder().size(400, 840).build(),
            ) {
                canvas = seen()
                DeviceMockup(
                    modifier = Modifier.fillMaxWidth(),
                    displayConfig = DisplayConfig(screenWidth = 400.dp, screenHeight = 840.dp, densityDpi = 160),
                ) {
                    mockup = seen()
                }
            }
        }
        assertTrue("Roborazzi did not write ${file.absolutePath}", file.exists())
        return Rendered(checkNotNull(canvas), checkNotNull(mockup))
    }

    @Composable
    private fun seen() = Seen(
        locale = LocalConfiguration.current.locales[0].toLanguageTag(),
        cancel = stringResource(android.R.string.cancel),
        layoutDirection = LocalLayoutDirection.current,
        defaultLocale = Locale.getDefault().toLanguageTag(),
    )
}
