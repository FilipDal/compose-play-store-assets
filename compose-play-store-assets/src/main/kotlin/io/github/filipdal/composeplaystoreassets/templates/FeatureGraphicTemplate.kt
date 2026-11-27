package io.github.filipdal.composeplaystoreassets.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.filipdal.composeplaystoreassets.ui.components.DeviceMockup
import io.github.filipdal.composeplaystoreassets.ui.components.SystemNavigationBar
import io.github.filipdal.composeplaystoreassets.ui.components.SystemStatusBar
import io.github.filipdal.composeplaystoreassets.ui.components.deviceSize
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * A Google Play feature graphic: a landscape canvas with a [headline] (and an optional
 * [subtitle]) on the left and a [DeviceMockup] showing [screenContent] on the right, optionally
 * tilted or bleeding off the bottom edge. Call it as the whole body of a `@PlayStoreAsset`
 * function with the feature graphic size of 1024×500:
 *
 * ```
 * @PlayStoreAsset(name = "feature_graphic")
 * @Preview(widthDp = 1024, heightDp = 500)
 * @Composable
 * fun FeatureGraphicAsset() {
 *     FeatureGraphicTemplate(
 *         headline = "Keep your finances under control",
 *         subtitle = "Every account in one place",
 *         deviceRotation = 8f,
 *         deviceCropped = true,
 *         statusBar = { SystemStatusBar() },
 *     ) {
 *         DashboardScreen()
 *     }
 * }
 * ```
 *
 * The template fills the size it is given (the canvas). Everything is sized relative to the
 * shorter side of the canvas (its height for a feature graphic), so the layout looks the same at
 * any canvas size: the padding around the content and between the two sides is 8 % of it, the
 * headline font size 11 %, and the subtitle font size 6 %, unless [headlineStyle] or
 * [subtitleStyle] set a font size. The device side takes the right 40 % of the canvas width; the
 * texts take the rest, wrap, and are centered vertically and, by default, horizontally.
 *
 * By default the device is as large as fits on its side, centered, and never cropped, also when
 * [deviceRotation] tilts it: a tilted device is made smaller so that all of it stays inside the
 * padding. With [deviceCropped], the device is larger, starts at the top padding and is cut off by
 * the bottom edge, with about the top 60 % of it visible; a tilted cropped device keeps that size
 * and may also be cut off at the top or the sides when the angle is large.
 *
 * To use your own headline composable instead of text, such as a logo, use the overload with a
 * `headline` slot.
 *
 * @param headline Text on the left side of the canvas.
 * @param modifier Modifier applied to the canvas. The canvas clips its content to its bounds.
 * @param subtitle Optional smaller text below [headline]. `null` (the default) shows none.
 * @param background Brush that fills the whole canvas, for example `SolidColor(color)` or a
 *   `Brush.linearGradient`.
 * @param headlineStyle Style of [headline]. A font size of [TextUnit.Unspecified] (the default)
 *   means 11 % of the shorter canvas side.
 * @param subtitleStyle Style of [subtitle]. A font size of [TextUnit.Unspecified] (the default)
 *   means 6 % of the shorter canvas side.
 * @param deviceRotation Clockwise rotation of the device in degrees, around its center. `0f` (the
 *   default) keeps it upright.
 * @param deviceCropped `true` to show a larger device that bleeds off the bottom edge, `false`
 *   (the default) to fit the whole device on its side.
 * @param displayConfig Simulated display of the device, see [DeviceMockup].
 * @param frameConfig Device frame, see [DeviceMockup]. Defaults to a black phone frame; `null`
 *   draws the screen without a frame.
 * @param statusBar Optional status bar drawn on the device screen, such as [SystemStatusBar]. Passed
 *   to [DeviceMockup] unchanged; `null` (the default) draws nothing.
 * @param navigationBar Optional navigation bar drawn on the device screen, such as
 *   [SystemNavigationBar]. Passed to [DeviceMockup] unchanged; `null` (the default) draws nothing.
 *   With [deviceCropped] it is usually not visible.
 * @param screenContent Content of the device screen, usually one of your app's screens.
 */
@Composable
public fun FeatureGraphicTemplate(
    headline: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    background: Brush = ShowcaseTemplateDefaults.Background,
    headlineStyle: TextStyle = ShowcaseTemplateDefaults.HeadlineStyle,
    subtitleStyle: TextStyle = ShowcaseTemplateDefaults.SubtitleStyle,
    deviceRotation: Float = 0f,
    deviceCropped: Boolean = false,
    displayConfig: DisplayConfig = DisplayConfig.Phone,
    frameConfig: FrameConfig? = ShowcaseTemplateDefaults.PhoneFrame,
    statusBar: (@Composable () -> Unit)? = null,
    navigationBar: (@Composable () -> Unit)? = null,
    screenContent: @Composable BoxScope.() -> Unit,
) {
    FeatureGraphicLayout(
        modifier = modifier,
        background = background,
        deviceRotation = deviceRotation,
        deviceCropped = deviceCropped,
        displayConfig = displayConfig,
        frameConfig = frameConfig,
        statusBar = statusBar,
        navigationBar = navigationBar,
        headline = { canvasSize ->
            HeadlineTexts(
                headline = headline,
                subtitle = subtitle,
                headlineStyle = headlineStyle,
                subtitleStyle = subtitleStyle,
                headlineFontSize = canvasSize * FeatureHeadlineSizeRatio,
                subtitleFontSize = canvasSize * FeatureSubtitleSizeRatio,
                subtitleGap = canvasSize * FeatureSubtitleGapRatio,
            )
        },
        screenContent = screenContent,
    )
}

/**
 * A Google Play feature graphic with your own [headline] composable, such as a logo, on the left
 * and a [DeviceMockup] showing [screenContent] on the right. Same layout as the
 * [FeatureGraphicTemplate] overload that takes a `String`:
 *
 * ```
 * FeatureGraphicTemplate(
 *     headline = { Image(painterResource(R.drawable.logo), contentDescription = null) },
 *     deviceCropped = true,
 * ) {
 *     DashboardScreen()
 * }
 * ```
 *
 * [headline] is centered on the left side, inside a padding of 8 % of the shorter canvas side; it
 * gets the full width and height of that side and decides its own size.
 *
 * @param headline Content on the left side of the canvas.
 * @param modifier Modifier applied to the canvas. The canvas clips its content to its bounds.
 * @param background Brush that fills the whole canvas.
 * @param deviceRotation Clockwise rotation of the device in degrees, around its center. `0f` (the
 *   default) keeps it upright.
 * @param deviceCropped `true` to show a larger device that bleeds off the bottom edge, `false`
 *   (the default) to fit the whole device on its side.
 * @param displayConfig Simulated display of the device, see [DeviceMockup].
 * @param frameConfig Device frame, see [DeviceMockup]. Defaults to a black phone frame; `null`
 *   draws the screen without a frame.
 * @param statusBar Optional status bar drawn on the device screen, such as [SystemStatusBar]. Passed
 *   to [DeviceMockup] unchanged; `null` (the default) draws nothing.
 * @param navigationBar Optional navigation bar drawn on the device screen, such as
 *   [SystemNavigationBar]. Passed to [DeviceMockup] unchanged; `null` (the default) draws nothing.
 * @param screenContent Content of the device screen, usually one of your app's screens.
 */
@Composable
public fun FeatureGraphicTemplate(
    headline: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    background: Brush = ShowcaseTemplateDefaults.Background,
    deviceRotation: Float = 0f,
    deviceCropped: Boolean = false,
    displayConfig: DisplayConfig = DisplayConfig.Phone,
    frameConfig: FrameConfig? = ShowcaseTemplateDefaults.PhoneFrame,
    statusBar: (@Composable () -> Unit)? = null,
    navigationBar: (@Composable () -> Unit)? = null,
    screenContent: @Composable BoxScope.() -> Unit,
) {
    FeatureGraphicLayout(
        modifier = modifier,
        background = background,
        deviceRotation = deviceRotation,
        deviceCropped = deviceCropped,
        displayConfig = displayConfig,
        frameConfig = frameConfig,
        statusBar = statusBar,
        navigationBar = navigationBar,
        headline = { headline() },
        screenContent = screenContent,
    )
}

/**
 * Shared layout of both [FeatureGraphicTemplate] overloads: [background] over the whole canvas,
 * [headline] centered on the left and the device on the right. [headline] receives the shorter
 * canvas side, which every relative size is based on.
 */
@Composable
private fun FeatureGraphicLayout(
    modifier: Modifier,
    background: Brush,
    deviceRotation: Float,
    deviceCropped: Boolean,
    displayConfig: DisplayConfig,
    frameConfig: FrameConfig?,
    statusBar: (@Composable () -> Unit)?,
    navigationBar: (@Composable () -> Unit)?,
    headline: @Composable (canvasSize: Dp) -> Unit,
    screenContent: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(background),
    ) {
        val canvasSize = min(maxWidth, maxHeight)
        val padding = canvasSize * FeaturePaddingRatio
        val deviceAreaWidth = maxWidth * FeatureDeviceAreaRatio
        Row(modifier = Modifier.fillMaxSize().padding(start = padding, top = padding, end = padding)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(bottom = padding),
                contentAlignment = Alignment.Center,
            ) {
                headline(canvasSize)
            }
            Spacer(modifier = Modifier.width(padding))
            BoxWithConstraints(
                modifier = Modifier
                    .width(deviceAreaWidth)
                    .fillMaxHeight()
                    .padding(bottom = if (deviceCropped) 0.dp else padding),
            ) {
                val device = deviceSize(displayConfig, frameConfig)
                val aspectRatio = device.width / device.height
                if (deviceCropped) {
                    val deviceWidth = min(maxWidth, maxHeight / FeatureCroppedVisibleFraction * aspectRatio)
                    DeviceMockup(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .wrapContentHeight(align = Alignment.Top, unbounded = true)
                            .width(deviceWidth)
                            .rotate(deviceRotation),
                        displayConfig = displayConfig,
                        frameConfig = frameConfig,
                        statusBar = statusBar,
                        navigationBar = navigationBar,
                        screenContent = screenContent,
                    )
                } else {
                    // The largest device whose rotated bounding box fits into this side.
                    val radians = Math.toRadians(deviceRotation.toDouble())
                    val cos = abs(cos(radians)).toFloat()
                    val sin = abs(sin(radians)).toFloat()
                    val deviceHeight = min(
                        maxWidth / (aspectRatio * cos + sin),
                        maxHeight / (aspectRatio * sin + cos),
                    )
                    DeviceMockup(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(deviceHeight * aspectRatio)
                            .rotate(deviceRotation),
                        displayConfig = displayConfig,
                        frameConfig = frameConfig,
                        statusBar = statusBar,
                        navigationBar = navigationBar,
                        screenContent = screenContent,
                    )
                }
            }
        }
    }
}

// Sizes relative to the shorter canvas side: at 500 px (a 1024x500 feature graphic), 40 px
// padding, a 55 px headline, a 30 px subtitle and 15 px between them.
private const val FeaturePaddingRatio = 0.08f
private const val FeatureHeadlineSizeRatio = 0.11f
private const val FeatureSubtitleSizeRatio = 0.06f
private const val FeatureSubtitleGapRatio = 0.03f

// Share of the canvas width taken by the device side.
private const val FeatureDeviceAreaRatio = 0.4f

// Share of the device height that stays visible when the device is cropped.
private const val FeatureCroppedVisibleFraction = 0.6f

@Composable
private fun FeatureGraphicPreviewScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
    ) {
        BasicText(
            text = "Your app screen",
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Preview(widthDp = 1024, heightDp = 500)
@Composable
private fun FeatureGraphicTemplatePreview() {
    FeatureGraphicTemplate(
        headline = "Keep your finances under control",
        subtitle = "Every account and payment in one place",
        statusBar = { SystemStatusBar() },
        navigationBar = { SystemNavigationBar() },
    ) {
        FeatureGraphicPreviewScreen()
    }
}

@Preview(widthDp = 1024, heightDp = 500)
@Composable
private fun CroppedTiltedFeatureGraphicTemplatePreview() {
    FeatureGraphicTemplate(
        headline = {
            BasicText(
                text = "Custom headline slot",
                style = TextStyle(color = Color.White, fontSize = with(LocalDensity.current) { 64.dp.toSp() }),
            )
        },
        background = Brush.linearGradient(listOf(Color(0xFF1A237E), Color(0xFF3949AB))),
        deviceRotation = 10f,
        deviceCropped = true,
        displayConfig = DisplayConfig.Phone.copy(isDarkMode = true),
        statusBar = { SystemStatusBar() },
    ) {
        FeatureGraphicPreviewScreen()
    }
}
