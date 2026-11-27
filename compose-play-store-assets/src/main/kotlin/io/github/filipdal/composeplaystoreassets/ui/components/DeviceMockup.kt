package io.github.filipdal.composeplaystoreassets.ui.components

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.BlurMaskFilter
import android.view.LayoutInflater
import android.view.WindowInsets
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Renders [screenContent] inside a simulated device that matches [displayConfig], optionally
 * surrounded by a device frame described by [frameConfig].
 *
 * The mockup fills the width it is given and keeps the aspect ratio of the whole device (screen
 * plus frame on every side). Everything inside the mockup is measured in *device dp*:
 * [LocalDensity] is overridden so that the screen area is exactly [DisplayConfig.screenWidth] dp
 * wide and [DisplayConfig.screenHeight] dp tall, whatever the pixel size of the mockup is. The
 * frame thickness, corner radius and shadow of [frameConfig] use the same device dp, so they keep
 * their proportions relative to the screen.
 *
 * [screenContent] additionally sees the simulated device environment:
 * - [isSystemInDarkTheme] returns [DisplayConfig.isDarkMode];
 * - [LocalConfiguration] is a copy of the host configuration with the `uiMode` night bits,
 *   `densityDpi`, `screenWidthDp`, `screenHeightDp`, `smallestScreenWidthDp`, `orientation` and
 *   `fontScale` taken from [displayConfig] (see [DisplayConfig] for what each field affects);
 * - `LocalContext` wraps the host context with resources built from that configuration, so
 *   `stringResource`, `colorResource`, `painterResource` and other Android resources resolve with
 *   the qualifiers of the simulated device, for example `values-night` and `drawable-night` when
 *   [DisplayConfig.isDarkMode] is `true`. It still unwraps to the host Activity, and theme
 *   attributes of the host theme still resolve;
 * - window insets: `WindowInsets.statusBars` has a top inset of [DisplayConfig.statusBarHeight]
 *   and `WindowInsets.navigationBars` a bottom inset of [DisplayConfig.navigationBarHeight], in
 *   device dp, so `systemBars`, `safeDrawing` and `safeContent` cover both bars. Every other inset
 *   type (`ime`, `displayCutout`, gestures, left and right sides) is 0, and the insets of the host
 *   window never reach the content. Edge-to-edge screens therefore lay out as on a real phone,
 *   with their top and bottom bars inside the insets;
 * - when a frame is drawn, the content is clipped to the inner rounded corners of the frame.
 *
 * To receive its own insets, the screen content is hosted in a separate Android view inside the
 * mockup, whose composition inherits the composition locals of the caller. Apart from insets, the
 * simulated device is visible only through these composition locals: resources read from another
 * context, such as the host Activity or `LocalView.current.context`, still follow the host
 * configuration.
 *
 * Nothing is drawn in the status bar area unless [statusBar] is set, and nothing in the navigation
 * bar area unless [navigationBar] is set; each is then drawn there on top of the screen content,
 * for example the ready-made [SystemStatusBar] and [SystemNavigationBar]:
 *
 * ```
 * DeviceMockup(
 *     statusBar = { SystemStatusBar() },
 *     navigationBar = { SystemNavigationBar() },
 * ) {
 *     YourScreen()
 * }
 * ```
 *
 * @param modifier Modifier applied to the outer aspect-ratio container.
 * @param displayConfig Simulated screen size, density, dark mode and font scale.
 * @param frameConfig Optional device frame drawn around the screen content. Pass `null` to
 *   render screen content without any frame or shadow.
 * @param statusBar Optional status bar drawn on top of the screen content, such as
 *   [SystemStatusBar]. It is placed at the top of the screen, inside the screen clip, and gets
 *   constraints of exactly the full screen width and [DisplayConfig.statusBarHeight]. It sees the
 *   same simulated environment as [screenContent] (device dp, [isSystemInDarkTheme] following
 *   [DisplayConfig.isDarkMode]). It only overlays the area that the status bar inset already
 *   reserves, so the insets reported to the content do not change. `null` (the default) draws
 *   nothing.
 * @param navigationBar Optional navigation bar drawn on top of the screen content, such as
 *   [SystemNavigationBar]. It is placed at the bottom of the screen, inside the screen clip, and
 *   gets constraints of exactly the full screen width and [DisplayConfig.navigationBarHeight]. It
 *   sees the same simulated environment as [screenContent] and [statusBar]. It only overlays the
 *   area that the navigation bar inset already reserves, so the insets reported to the content do
 *   not change. `null` (the default) draws nothing.
 * @param screenContent Content rendered inside the simulated screen viewport.
 */
@Composable
public fun DeviceMockup(
    modifier: Modifier = Modifier,
    displayConfig: DisplayConfig = DisplayConfig.Phone,
    frameConfig: FrameConfig? = null,
    statusBar: (@Composable () -> Unit)? = null,
    navigationBar: (@Composable () -> Unit)? = null,
    screenContent: @Composable BoxScope.() -> Unit,
) {
    val deviceSize = deviceSize(displayConfig, frameConfig)
    BoxWithConstraints(
        modifier = modifier.aspectRatio(deviceSize.width / deviceSize.height)
    ) {
        val hostDensity = LocalDensity.current
        val requiredDensityScale =
            with(hostDensity) { this@BoxWithConstraints.maxWidth.toPx() } / deviceSize.width.value
        CompositionLocalProvider(
            LocalDensity provides Density(
                density = requiredDensityScale,
                fontScale = displayConfig.fontScale
            ),
        ) {
            if (frameConfig == null) {
                SimulatedScreen(
                    displayConfig = displayConfig,
                    modifier = Modifier.matchParentSize(),
                    statusBar = statusBar,
                    navigationBar = navigationBar,
                    content = screenContent,
                )
                return@CompositionLocalProvider
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .fakeShadow(
                        color = frameConfig.shadowColor,
                        cornersRadius = frameConfig.frameCornerRadius,
                        offset = frameConfig.shadowOffset,
                        blurRadius = frameConfig.shadowSize
                    )
                    .border(
                        width = frameConfig.frameThickness,
                        color = frameConfig.frameColor,
                        shape = RoundedCornerShape(frameConfig.frameCornerRadius)
                    )
                    .padding(frameConfig.frameThickness)
            ) {
                SimulatedScreen(
                    displayConfig = displayConfig,
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(innerCornerRadius(frameConfig))),
                    statusBar = statusBar,
                    navigationBar = navigationBar,
                    content = screenContent,
                )
            }
        }
    }
}

/**
 * Hosts [content] in the screen area and provides the [LocalConfiguration] (and therefore
 * [isSystemInDarkTheme]), a [LocalContext] whose resources follow that configuration
 * ([SimulatedConfigurationContext]) and the window insets of the simulated device. [statusBar], if any, is
 * drawn on top of [content] in the top [DisplayConfig.statusBarHeight] of the screen, and
 * [navigationBar], if any, in the bottom [DisplayConfig.navigationBarHeight].
 *
 * Compose reads window insets from the view in `LocalView`, so the content runs in its own
 * [SimulatedWindowView], a nested compose view that reports [simulatedWindowInsets] instead of the
 * insets of the host window. That view provides its own `LocalDensity`, `LocalConfiguration` and
 * `LocalContext`, so the simulated ones (the mockup's density, read here) are provided again inside
 * it. The view itself keeps the host context, so popups, insets dispatch and view interop work as
 * before. The status and navigation bars are composed inside that view too, so they see the same
 * density, configuration and context.
 */
@Composable
private fun SimulatedScreen(
    displayConfig: DisplayConfig,
    modifier: Modifier,
    statusBar: (@Composable () -> Unit)?,
    navigationBar: (@Composable () -> Unit)?,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val hostConfiguration = LocalConfiguration.current
    val hostContext = LocalContext.current
    val configuration = remember(hostConfiguration, displayConfig) {
        simulatedConfiguration(hostConfiguration, displayConfig)
    }
    val context = remember(hostContext, configuration) {
        SimulatedConfigurationContext(hostContext, configuration)
    }
    val insets = remember(displayConfig, density) { simulatedWindowInsets(displayConfig, density) }
    val parentComposition = rememberCompositionContext()
    val currentDensity by rememberUpdatedState(density)
    val currentConfiguration by rememberUpdatedState(configuration)
    val currentContext by rememberUpdatedState(context)
    val currentContent by rememberUpdatedState(content)
    val currentStatusBar by rememberUpdatedState(statusBar)
    val currentStatusBarHeight by rememberUpdatedState(displayConfig.statusBarHeight)
    val currentNavigationBar by rememberUpdatedState(navigationBar)
    val currentNavigationBarHeight by rememberUpdatedState(displayConfig.navigationBarHeight)
    AndroidView(
        modifier = modifier,
        factory = { context ->
            SimulatedWindowView(context).apply {
                setParentCompositionContext(parentComposition)
                setContent {
                    CompositionLocalProvider(
                        LocalDensity provides currentDensity,
                        LocalConfiguration provides currentConfiguration,
                        LocalContext provides currentContext,
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            currentContent()
                            currentStatusBar?.let { bar ->
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .fillMaxWidth()
                                        .height(currentStatusBarHeight),
                                    propagateMinConstraints = true,
                                ) {
                                    bar()
                                }
                            }
                            currentNavigationBar?.let { bar ->
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .height(currentNavigationBarHeight),
                                    propagateMinConstraints = true,
                                ) {
                                    bar()
                                }
                            }
                        }
                    }
                }
            }
        },
        update = { view -> view.simulatedInsets = insets },
    )
}

/**
 * Window insets of the device in [displayConfig]: the status bar at the top and the navigation bar
 * at the bottom, converted to pixels with [density], the density of the mockup (not of the host).
 * Every other inset type is empty.
 */
internal fun simulatedWindowInsets(displayConfig: DisplayConfig, density: Density): WindowInsetsCompat {
    val statusBars = Insets.of(0, with(density) { displayConfig.statusBarHeight.roundToPx() }, 0, 0)
    val navigationBars =
        Insets.of(0, 0, 0, with(density) { displayConfig.navigationBarHeight.roundToPx() })
    return WindowInsetsCompat.Builder()
        .setInsets(WindowInsetsCompat.Type.statusBars(), statusBars)
        .setInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars(), statusBars)
        .setInsets(WindowInsetsCompat.Type.navigationBars(), navigationBars)
        .setInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars(), navigationBars)
        .setVisible(WindowInsetsCompat.Type.systemBars(), true)
        .build()
}

/**
 * A compose view that acts as the window of the simulated device: whatever window insets the host
 * dispatches to it are replaced by [simulatedInsets] before they reach its content.
 */
private class SimulatedWindowView(context: Context) : AbstractComposeView(context) {

    private var windowContent: (@Composable () -> Unit)? by mutableStateOf(null)

    /** Insets dispatched to the content, in pixels. Setting them dispatches them right away. */
    var simulatedInsets: WindowInsetsCompat = WindowInsetsCompat.Builder().build()
        set(value) {
            field = value
            dispatchSimulatedInsets()
        }

    fun setContent(content: @Composable () -> Unit) {
        windowContent = content
        if (isAttachedToWindow) createComposition()
    }

    @Composable
    override fun Content() {
        windowContent?.invoke()
    }

    // Insets coming from the host window (or from the AndroidView holder, which re-dispatches them
    // when it moves) never reach the content.
    override fun dispatchApplyWindowInsets(insets: WindowInsets): WindowInsets =
        super.dispatchApplyWindowInsets(simulatedPlatformInsets())

    // Compose asks for insets (requestApplyInsets) when it starts listening for them. Answer right
    // away instead of asking the host window, which may dispatch late or not reach this view.
    @Suppress("OVERRIDE_DEPRECATION")
    override fun requestFitSystemWindows() {
        dispatchSimulatedInsets()
    }

    private fun dispatchSimulatedInsets() {
        super.dispatchApplyWindowInsets(simulatedPlatformInsets())
    }

    // Never null: toWindowInsets() only returns null below API 20, and minSdk is 23.
    private fun simulatedPlatformInsets(): WindowInsets = checkNotNull(simulatedInsets.toWindowInsets())
}

/**
 * The `LocalContext` of the screen content: a [ContextWrapper] around the host context [base],
 * so it still unwraps to the host Activity and delegates everything else to it, whose resources
 * come from `createConfigurationContext(configuration)`. Resources (`stringResource`,
 * `colorResource`, `painterResource`, ...) therefore resolve with the qualifiers of the simulated
 * device: `night`, density, screen width and height, orientation and font scale.
 *
 * The theme is a copy of the host theme on those resources, so theme attributes still resolve and
 * resources they reference follow the same qualifiers. Layout inflaters are cloned into this
 * context, so views inflated by the content use its resources and theme too.
 */
internal class SimulatedConfigurationContext(
    base: Context,
    configuration: Configuration,
) : ContextWrapper(base) {

    private val configurationResources: Resources =
        base.createConfigurationContext(configuration).resources

    private val configurationTheme: Resources.Theme by lazy(LazyThreadSafetyMode.NONE) {
        configurationResources.newTheme().apply { setTo(base.theme) }
    }

    private val layoutInflater: LayoutInflater by lazy(LazyThreadSafetyMode.NONE) {
        LayoutInflater.from(base).cloneInContext(this)
    }

    override fun getResources(): Resources = configurationResources

    override fun getAssets(): AssetManager = configurationResources.assets

    override fun getTheme(): Resources.Theme = configurationTheme

    override fun getSystemService(name: String): Any? =
        if (name == LAYOUT_INFLATER_SERVICE) layoutInflater else super.getSystemService(name)
}

/**
 * Returns a copy of [base] describing the device in [displayConfig]. [base] is not modified.
 */
internal fun simulatedConfiguration(base: Configuration, displayConfig: DisplayConfig): Configuration {
    val widthDp = displayConfig.screenWidth.value.roundToInt()
    val heightDp = displayConfig.screenHeight.value.roundToInt()
    return Configuration(base).apply {
        val nightBits = if (displayConfig.isDarkMode) {
            Configuration.UI_MODE_NIGHT_YES
        } else {
            Configuration.UI_MODE_NIGHT_NO
        }
        uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightBits
        densityDpi = displayConfig.densityDpi
        screenWidthDp = widthDp
        screenHeightDp = heightDp
        smallestScreenWidthDp = min(widthDp, heightDp)
        orientation = if (widthDp > heightDp) {
            Configuration.ORIENTATION_LANDSCAPE
        } else {
            Configuration.ORIENTATION_PORTRAIT
        }
        fontScale = displayConfig.fontScale
    }
}

/**
 * Outer size of the simulated device in device dp: the screen plus [FrameConfig.frameThickness]
 * on every side, or just the screen when [frameConfig] is `null`.
 */
internal fun deviceSize(displayConfig: DisplayConfig, frameConfig: FrameConfig?): DpSize {
    val frameThickness = frameConfig?.frameThickness ?: 0.dp
    return DpSize(
        width = displayConfig.screenWidth + frameThickness * 2,
        height = displayConfig.screenHeight + frameThickness * 2,
    )
}

/**
 * Corner radius of the screen area inside a frame: the outer radius minus the frame thickness,
 * so the clipped content follows the inner edge of the border.
 */
internal fun innerCornerRadius(frameConfig: FrameConfig): Dp =
    (frameConfig.frameCornerRadius - frameConfig.frameThickness).coerceAtLeast(0.dp)

/**
 * Draws a blurred, rounded-rectangle shadow behind the composable without affecting layout.
 *
 * This modifier was primarily created as a workaround for Roborazzi screenshot tests,
 * where standard Compose shadows (via `Modifier.shadow`) often fail to render properly.
 */
internal fun Modifier.fakeShadow(
    color: Color = Color.Black.copy(alpha = 0.3f),
    cornersRadius: Dp = 0.dp,
    offset: DpOffset = DpOffset(x = 0.dp, y = 0.dp),
    blurRadius: Dp = 0.dp,
) = drawBehind {
    drawIntoCanvas { canvas ->
        val paint = Paint()
        val frameworkPaint = paint.asFrameworkPaint()
        if (blurRadius != 0.dp) {
            frameworkPaint.maskFilter = (BlurMaskFilter(blurRadius.toPx(), BlurMaskFilter.Blur.NORMAL))
        }
        frameworkPaint.color = color.toArgb()

        val shadowRect = shadowRect(size, Offset(offset.x.toPx(), offset.y.toPx()))
        val cornerRadius = cornersRadius.toPx()

        canvas.drawRoundRect(
            left = shadowRect.left,
            top = shadowRect.top,
            right = shadowRect.right,
            bottom = shadowRect.bottom,
            radiusX = cornerRadius,
            radiusY = cornerRadius,
            paint = paint,
        )
    }
}

/**
 * Returns the bounds of a shadow for content of [size], translated by [offset] (in pixels):
 * the x offset moves the left and right edges, the y offset moves the top and bottom edges.
 */
internal fun shadowRect(size: Size, offset: Offset): Rect =
    Rect(offset = offset, size = size)

@Preview
@Composable
private fun DeviceMockupPreview() {
    DeviceMockup(
        modifier = Modifier
            .background(Color.DarkGray)
            .padding(40.dp),
        frameConfig = FrameConfig(
            frameColor = Color.Black,
            frameThickness = 20.dp,
            frameCornerRadius = 48.dp,
            shadowSize = 16.dp,
            shadowOffset = DpOffset(4.dp, 4.dp),
            shadowColor = Color.White
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .align(Alignment.Center)
        ) {
            BasicText(
                modifier = Modifier.align(Alignment.Center),
                text = "Device mockup",
                color = { Color.Black }
            )
        }
    }
}
