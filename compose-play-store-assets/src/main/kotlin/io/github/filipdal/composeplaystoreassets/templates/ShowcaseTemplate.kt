package io.github.filipdal.composeplaystoreassets.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import io.github.filipdal.composeplaystoreassets.ui.components.DeviceMockup
import io.github.filipdal.composeplaystoreassets.ui.components.SystemNavigationBar
import io.github.filipdal.composeplaystoreassets.ui.components.SystemStatusBar
import io.github.filipdal.composeplaystoreassets.ui.components.deviceSize
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig

/**
 * Default values used by [ShowcaseTemplate], [CroppedShowcaseTemplate] and
 * [FeatureGraphicTemplate].
 *
 * Start from these to change one property and keep the rest, for example a white headline on a
 * dark background: `ShowcaseTemplateDefaults.HeadlineStyle.copy(color = Color.White)`.
 */
public object ShowcaseTemplateDefaults {

    /** Light neutral gray behind the whole canvas. */
    public val Background: Brush = SolidColor(Color(0xFFF1F3F4))

    /**
     * Bold, centered, black headline with a line height of 1.2 times the font size. The font size
     * is left unspecified, so the template sizes it relative to the canvas (see
     * [ShowcaseTemplate]).
     */
    public val HeadlineStyle: TextStyle = TextStyle(
        color = Color.Black,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        lineHeight = 1.2.em,
    )

    /**
     * Centered, dark gray subtitle with a line height of 1.3 times the font size. The font size is
     * left unspecified, so the template sizes it relative to the canvas.
     */
    public val SubtitleStyle: TextStyle = TextStyle(
        color = Color(0xFF3C4043),
        textAlign = TextAlign.Center,
        lineHeight = 1.3.em,
    )

    /** Black phone frame with rounded corners and a soft shadow, sized for [DisplayConfig.Phone]. */
    public val PhoneFrame: FrameConfig = FrameConfig(
        frameColor = Color.Black,
        frameThickness = 12.dp,
        frameCornerRadius = 36.dp,
        shadowSize = 24.dp,
        shadowOffset = DpOffset(4.dp, 4.dp),
        shadowColor = Color.Black.copy(alpha = 0.25f),
    )
}

/**
 * A store screenshot with a [headline] (and an optional [subtitle]) at the top and a
 * [DeviceMockup] showing [screenContent] in the rest of the canvas, the most common Play Store
 * layout. Call it as the whole body of a `@PlayStoreAsset` function:
 *
 * ```
 * @PlayStoreAsset(name = "dashboard_phone")
 * @Preview(widthDp = 1080, heightDp = 1920)
 * @Composable
 * fun DashboardPhoneAsset() {
 *     ShowcaseTemplate(
 *         headline = "Keep your finances under control",
 *         subtitle = "Every account in one place",
 *         statusBar = { SystemStatusBar() },
 *         navigationBar = { SystemNavigationBar() },
 *     ) {
 *         DashboardScreen()
 *     }
 * }
 * ```
 *
 * The template fills the size it is given (the canvas). Everything is sized relative to the
 * shorter side of the canvas, so the layout looks the same at any canvas size: the padding around
 * the content is 6 % of it, the headline font size 7.5 %, and the subtitle font size 4.2 %, unless
 * [headlineStyle] or [subtitleStyle] set a font size. The texts wrap and are centered by default.
 * Below them, the device is as large as fits in the remaining space, centered, and never cropped.
 * For a device that bleeds off the bottom edge, use [CroppedShowcaseTemplate].
 *
 * To use your own headline composable instead of text, use the overload with a `headline` slot.
 *
 * @param headline Text at the top of the canvas.
 * @param modifier Modifier applied to the canvas.
 * @param subtitle Optional smaller text below [headline]. `null` (the default) shows none.
 * @param background Brush that fills the whole canvas, for example `SolidColor(color)` or a
 *   `Brush.verticalGradient`.
 * @param headlineStyle Style of [headline]. A font size of [TextUnit.Unspecified] (the default)
 *   means 7.5 % of the shorter canvas side.
 * @param subtitleStyle Style of [subtitle]. A font size of [TextUnit.Unspecified] (the default)
 *   means 4.2 % of the shorter canvas side.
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
public fun ShowcaseTemplate(
    headline: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    background: Brush = ShowcaseTemplateDefaults.Background,
    headlineStyle: TextStyle = ShowcaseTemplateDefaults.HeadlineStyle,
    subtitleStyle: TextStyle = ShowcaseTemplateDefaults.SubtitleStyle,
    displayConfig: DisplayConfig = DisplayConfig.Phone,
    frameConfig: FrameConfig? = ShowcaseTemplateDefaults.PhoneFrame,
    statusBar: (@Composable () -> Unit)? = null,
    navigationBar: (@Composable () -> Unit)? = null,
    screenContent: @Composable BoxScope.() -> Unit,
) {
    ShowcaseLayout(
        modifier = modifier,
        background = background,
        cropped = false,
        displayConfig = displayConfig,
        frameConfig = frameConfig,
        statusBar = statusBar,
        navigationBar = navigationBar,
        headline = { canvasSize ->
            ShowcaseHeadlineTexts(headline, subtitle, headlineStyle, subtitleStyle, canvasSize)
        },
        screenContent = screenContent,
    )
}

/**
 * A store screenshot with your own [headline] composable at the top and a [DeviceMockup] showing
 * [screenContent] in the rest of the canvas. Same layout as the [ShowcaseTemplate] overload that
 * takes a `String`, for headlines that need more than plain text, such as a logo, mixed styles or
 * localized resources:
 *
 * ```
 * ShowcaseTemplate(
 *     headline = { Text(stringResource(R.string.store_headline), fontSize = 80.sp) },
 * ) {
 *     DashboardScreen()
 * }
 * ```
 *
 * The template fills the size it is given (the canvas), with a padding of 6 % of the shorter
 * canvas side around the content. [headline] is placed at the top, centered horizontally, with the
 * full width inside the padding; it decides its own height. The device is as large as fits in the
 * remaining space, centered, and never cropped.
 *
 * @param headline Content at the top of the canvas.
 * @param modifier Modifier applied to the canvas.
 * @param background Brush that fills the whole canvas.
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
public fun ShowcaseTemplate(
    headline: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    background: Brush = ShowcaseTemplateDefaults.Background,
    displayConfig: DisplayConfig = DisplayConfig.Phone,
    frameConfig: FrameConfig? = ShowcaseTemplateDefaults.PhoneFrame,
    statusBar: (@Composable () -> Unit)? = null,
    navigationBar: (@Composable () -> Unit)? = null,
    screenContent: @Composable BoxScope.() -> Unit,
) {
    ShowcaseLayout(
        modifier = modifier,
        background = background,
        cropped = false,
        displayConfig = displayConfig,
        frameConfig = frameConfig,
        statusBar = statusBar,
        navigationBar = navigationBar,
        headline = { headline() },
        screenContent = screenContent,
    )
}

/**
 * Like [ShowcaseTemplate], but the device is larger and bleeds off the bottom edge of the canvas,
 * a common Play Store layout that shows more of the screen at a readable size:
 *
 * ```
 * CroppedShowcaseTemplate(
 *     headline = "Never miss a payment",
 *     statusBar = { SystemStatusBar() },
 * ) {
 *     TransactionsScreen()
 * }
 * ```
 *
 * The headline, subtitle, padding and font sizes are the same as in [ShowcaseTemplate], except
 * that there is no padding at the bottom. The device starts below the texts, centered, and is sized
 * so that about the top 80 % of it is visible and the rest is cut off by the bottom edge. It is
 * never wider than the canvas minus the side padding, so a wide device (such as a tablet on a
 * portrait canvas) may end up fully visible. Because the bottom of the screen is cut off, a
 * [navigationBar] is usually not visible.
 *
 * @param headline Text at the top of the canvas.
 * @param modifier Modifier applied to the canvas. The canvas clips its content to its bounds.
 * @param subtitle Optional smaller text below [headline]. `null` (the default) shows none.
 * @param background Brush that fills the whole canvas.
 * @param headlineStyle Style of [headline]. A font size of [TextUnit.Unspecified] (the default)
 *   means 7.5 % of the shorter canvas side.
 * @param subtitleStyle Style of [subtitle]. A font size of [TextUnit.Unspecified] (the default)
 *   means 4.2 % of the shorter canvas side.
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
public fun CroppedShowcaseTemplate(
    headline: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    background: Brush = ShowcaseTemplateDefaults.Background,
    headlineStyle: TextStyle = ShowcaseTemplateDefaults.HeadlineStyle,
    subtitleStyle: TextStyle = ShowcaseTemplateDefaults.SubtitleStyle,
    displayConfig: DisplayConfig = DisplayConfig.Phone,
    frameConfig: FrameConfig? = ShowcaseTemplateDefaults.PhoneFrame,
    statusBar: (@Composable () -> Unit)? = null,
    navigationBar: (@Composable () -> Unit)? = null,
    screenContent: @Composable BoxScope.() -> Unit,
) {
    ShowcaseLayout(
        modifier = modifier,
        background = background,
        cropped = true,
        displayConfig = displayConfig,
        frameConfig = frameConfig,
        statusBar = statusBar,
        navigationBar = navigationBar,
        headline = { canvasSize ->
            ShowcaseHeadlineTexts(headline, subtitle, headlineStyle, subtitleStyle, canvasSize)
        },
        screenContent = screenContent,
    )
}

/**
 * Like the [ShowcaseTemplate] overload with a `headline` slot, but the device bleeds off the bottom
 * edge of the canvas as in the [CroppedShowcaseTemplate] overload that takes a `String`.
 *
 * @param headline Content at the top of the canvas, placed like in [ShowcaseTemplate].
 * @param modifier Modifier applied to the canvas. The canvas clips its content to its bounds.
 * @param background Brush that fills the whole canvas.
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
public fun CroppedShowcaseTemplate(
    headline: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    background: Brush = ShowcaseTemplateDefaults.Background,
    displayConfig: DisplayConfig = DisplayConfig.Phone,
    frameConfig: FrameConfig? = ShowcaseTemplateDefaults.PhoneFrame,
    statusBar: (@Composable () -> Unit)? = null,
    navigationBar: (@Composable () -> Unit)? = null,
    screenContent: @Composable BoxScope.() -> Unit,
) {
    ShowcaseLayout(
        modifier = modifier,
        background = background,
        cropped = true,
        displayConfig = displayConfig,
        frameConfig = frameConfig,
        statusBar = statusBar,
        navigationBar = navigationBar,
        headline = { headline() },
        screenContent = screenContent,
    )
}

/**
 * Shared layout of all templates: [background] over the whole canvas, [headline] at the top, and
 * the device below it, either fitted into the remaining space or, when [cropped], bleeding off the
 * bottom edge. [headline] receives the shorter canvas side, which every relative size is based on.
 */
@Composable
private fun ShowcaseLayout(
    modifier: Modifier,
    background: Brush,
    cropped: Boolean,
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
        val padding = canvasSize * PaddingRatio
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = padding,
                    top = padding,
                    end = padding,
                    bottom = if (cropped) 0.dp else padding,
                ),
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                headline(canvasSize)
            }
            Spacer(modifier = Modifier.height(canvasSize * DeviceGapRatio))
            if (cropped) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    val device = deviceSize(displayConfig, frameConfig)
                    val deviceWidth = min(maxWidth, maxHeight / CroppedVisibleFraction * (device.width / device.height))
                    DeviceMockup(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .wrapContentHeight(align = Alignment.Top, unbounded = true)
                            .width(deviceWidth),
                        displayConfig = displayConfig,
                        frameConfig = frameConfig,
                        statusBar = statusBar,
                        navigationBar = navigationBar,
                        screenContent = screenContent,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    // DeviceMockup keeps its aspect ratio and takes the largest size that fits.
                    DeviceMockup(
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

/** [HeadlineTexts] with the font sizes of the showcase templates, relative to [canvasSize]. */
@Composable
private fun ShowcaseHeadlineTexts(
    headline: String,
    subtitle: String?,
    headlineStyle: TextStyle,
    subtitleStyle: TextStyle,
    canvasSize: Dp,
) {
    HeadlineTexts(
        headline = headline,
        subtitle = subtitle,
        headlineStyle = headlineStyle,
        subtitleStyle = subtitleStyle,
        headlineFontSize = canvasSize * HeadlineSizeRatio,
        subtitleFontSize = canvasSize * SubtitleSizeRatio,
        subtitleGap = canvasSize * SubtitleGapRatio,
    )
}

/**
 * [headline] and the optional [subtitle] below it, [subtitleGap] apart, each the full available
 * width. [headlineFontSize] and [subtitleFontSize] are the default font sizes (in canvas dp) that a
 * font size in [headlineStyle] or [subtitleStyle] overrides.
 */
@Composable
internal fun HeadlineTexts(
    headline: String,
    subtitle: String?,
    headlineStyle: TextStyle,
    subtitleStyle: TextStyle,
    headlineFontSize: Dp,
    subtitleFontSize: Dp,
    subtitleGap: Dp,
) {
    val density = LocalDensity.current
    Column(modifier = Modifier.fillMaxWidth()) {
        BasicText(
            text = headline,
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(fontSize = with(density) { headlineFontSize.toSp() }).merge(headlineStyle),
        )
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(subtitleGap))
            BasicText(
                text = subtitle,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(fontSize = with(density) { subtitleFontSize.toSp() }).merge(subtitleStyle),
            )
        }
    }
}

// Sizes relative to the shorter canvas side: at 1080 px, 65 px padding, an 81 px headline, a
// 45 px subtitle, 22 px between them and 54 px above the device.
private const val PaddingRatio = 0.06f
private const val HeadlineSizeRatio = 0.075f
private const val SubtitleSizeRatio = 0.042f
private const val SubtitleGapRatio = 0.02f
private const val DeviceGapRatio = 0.05f

// Share of the device height that stays visible in the cropped template.
private const val CroppedVisibleFraction = 0.8f

@Composable
private fun PreviewScreen() {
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

@Preview(widthDp = 1080, heightDp = 1920)
@Composable
private fun ShowcaseTemplatePreview() {
    ShowcaseTemplate(
        headline = "Keep your finances under control",
        subtitle = "Every account and payment in one place",
        statusBar = { SystemStatusBar() },
        navigationBar = { SystemNavigationBar() },
    ) {
        PreviewScreen()
    }
}

@Preview(widthDp = 1080, heightDp = 1920)
@Composable
private fun ShowcaseTemplateSlotPreview() {
    ShowcaseTemplate(
        headline = {
            BasicText(
                text = "Custom headline slot",
                style = TextStyle(color = Color.White, fontSize = with(LocalDensity.current) { 96.dp.toSp() }),
            )
        },
        background = Brush.verticalGradient(listOf(Color(0xFF1A237E), Color(0xFF3949AB))),
        displayConfig = DisplayConfig.Phone.copy(isDarkMode = true),
        frameConfig = ShowcaseTemplateDefaults.PhoneFrame.copy(frameColor = Color.DarkGray),
        statusBar = { SystemStatusBar() },
    ) {
        PreviewScreen()
    }
}

@Preview(widthDp = 1080, heightDp = 1920)
@Composable
private fun CroppedShowcaseTemplatePreview() {
    CroppedShowcaseTemplate(
        headline = "Never miss a payment",
        subtitle = "Reminders before every bill is due",
        statusBar = { SystemStatusBar() },
    ) {
        PreviewScreen()
    }
}
