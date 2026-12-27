package io.github.filipdal.composeplaystoreassets.sample.playstoreassets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.filipdal.composeplaystoreassets.PlayStoreAsset
import io.github.filipdal.composeplaystoreassets.sample.R
import io.github.filipdal.composeplaystoreassets.sample.SampleApp
import io.github.filipdal.composeplaystoreassets.sample.Screen
import io.github.filipdal.composeplaystoreassets.templates.CroppedShowcaseTemplate
import io.github.filipdal.composeplaystoreassets.templates.FeatureGraphicTemplate
import io.github.filipdal.composeplaystoreassets.templates.ShowcaseTemplate
import io.github.filipdal.composeplaystoreassets.templates.ShowcaseTemplateDefaults
import io.github.filipdal.composeplaystoreassets.ui.components.DeviceMockup
import io.github.filipdal.composeplaystoreassets.ui.components.SystemNavigationBar
import io.github.filipdal.composeplaystoreassets.ui.components.SystemNavigationBarStyle
import io.github.filipdal.composeplaystoreassets.ui.components.SystemStatusBar
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig

private val ink = Color(0xFF211444)
private val mint = Color(0xFF78F2D1)
private val dawn = Brush.linearGradient(listOf(Color(0xFFE6DCFF), Color(0xFFA18AFF)))
private val dusk = Brush.linearGradient(listOf(ink, Color(0xFF6440BB)))
private val headline = ShowcaseTemplateDefaults.HeadlineStyle.copy(
    color = ink,
    fontSize = 84.sp,
    letterSpacing = (-3).sp,
)

@PlayStoreAsset(name = "dashboard_phone")
@Preview(widthDp = 1080, heightDp = 1920)
@Composable
fun PlayStoreDashboardScreenPhone() {
    CroppedShowcaseTemplate(
        headline = stringResource(R.string.store_headline_dashboard),
        headlineStyle = headline,
        background = dawn,
        statusBar = { SystemStatusBar() },
    ) {
        SampleApp(Screen.Dashboard)
    }
}

@PlayStoreAsset(name = "transactions_detail_phone")
@Preview(widthDp = 1080, heightDp = 1920)
@Composable
fun PlayStoreTransactionsDetailScreenPhone() {
    ShowcaseTemplate(
        headline = stringResource(R.string.store_headline_transactions),
        headlineStyle = headline,
        background = Brush.linearGradient(listOf(Color(0xFFCDFFF3), mint)),
        statusBar = { SystemStatusBar() },
        navigationBar = { SystemNavigationBar() },
    ) {
        SampleApp(Screen.TransactionDetail(1))
    }
}

@PlayStoreAsset(name = "dashboard_dark_phone")
@Preview(widthDp = 1080, heightDp = 1920)
@Composable
fun PlayStoreDashboardScreenDarkPhone() {
    CroppedShowcaseTemplate(
        headline = stringResource(R.string.store_headline_dark),
        headlineStyle = headline.copy(color = mint),
        background = dusk,
        displayConfig = DisplayConfig.Phone.copy(isDarkMode = true),
        statusBar = { SystemStatusBar() },
    ) {
        SampleApp(Screen.Dashboard)
    }
}

@PlayStoreAsset(name = "dashboard_tablet10")
@Preview(widthDp = 1600, heightDp = 2560)
@Composable
fun PlayStoreDashboardTablet() {
    ShowcaseTemplate(
        headline = stringResource(R.string.store_headline_dashboard),
        headlineStyle = headline.copy(fontSize = 112.sp),
        background = dawn,
        displayConfig = DisplayConfig.Tablet10.copy(navigationBarHeight = 48.dp),
        frameConfig = FrameConfig(
            frameColor = ink,
            frameThickness = 32.dp,
            frameCornerRadius = 48.dp,
            shadowSize = 24.dp,
        ),
        statusBar = { SystemStatusBar() },
        navigationBar = { SystemNavigationBar(style = SystemNavigationBarStyle.ThreeButton) },
    ) {
        SampleApp(Screen.Dashboard)
    }
}

@PlayStoreAsset(name = "feature_graphic")
@Preview(widthDp = 1024, heightDp = 500)
@Composable
fun PlayStoreFeatureGraphic() {
    FeatureGraphicTemplate(
        headline = stringResource(R.string.store_headline_feature),
        subtitle = stringResource(R.string.store_subtitle_feature),
        headlineStyle = headline.copy(fontSize = 68.sp, color = mint),
        subtitleStyle = ShowcaseTemplateDefaults.SubtitleStyle.copy(color = Color.White),
        background = dusk,
        deviceRotation = 8f,
        deviceCropped = true,
        statusBar = { SystemStatusBar() },
    ) {
        SampleApp(Screen.Dashboard)
    }
}

@PlayStoreAsset(name = "app_icon")
@Preview(widthDp = 512, heightDp = 512)
@Composable
fun PlayStoreIcon() {
    Canvas(Modifier.fillMaxSize().background(dusk)) {
        listOf(128f, 256f, 192f).forEachIndexed { index, height ->
            drawRoundRect(
                color = if (index == 1) mint else Color.White,
                topLeft = Offset(112f + index * 108f, 384f - height),
                size = Size(72f, height),
                cornerRadius = CornerRadius(36f),
            )
        }
    }
}

// Repository artwork. Keep this PNG separate from the Play listing.
@PlayStoreAsset(name = "social_preview")
@Preview(widthDp = 1280, heightDp = 640)
@Composable
fun SocialPreview() {
    Box(Modifier.fillMaxSize().background(dusk)) {
        Column(Modifier.align(Alignment.CenterStart).offset(x = 72.dp)) {
            Text(
                text = "Compose Play\nStore Assets",
                fontSize = 84.sp,
                lineHeight = 88.sp,
                letterSpacing = (-3).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = "Localized screenshots from\nJetpack Compose previews",
                modifier = Modifier.offset(y = 24.dp),
                fontSize = 36.sp,
                lineHeight = 44.sp,
                color = mint,
            )
        }
        DeviceMockup(
            modifier = Modifier.offset(x = 915.dp, y = 110.dp).width(300.dp).rotate(9f),
            frameConfig = ShowcaseTemplateDefaults.PhoneFrame,
            displayConfig = DisplayConfig.Phone.copy(isDarkMode = true),
            statusBar = { SystemStatusBar() },
        ) {
            SampleApp(Screen.Transactions)
        }
        DeviceMockup(
            modifier = Modifier.offset(x = 630.dp, y = 48.dp).width(308.dp).rotate(-6f),
            frameConfig = ShowcaseTemplateDefaults.PhoneFrame,
            statusBar = { SystemStatusBar() },
        ) {
            SampleApp(Screen.Dashboard)
        }
    }
}
