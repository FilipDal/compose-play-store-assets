package io.github.filipdal.composeplaystoreassets.sample.playstoreassets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.filipdal.composeplaystoreassets.PlayStoreAsset
import io.github.filipdal.composeplaystoreassets.sample.R
import io.github.filipdal.composeplaystoreassets.sample.SampleApp
import io.github.filipdal.composeplaystoreassets.sample.Screen
import io.github.filipdal.composeplaystoreassets.templates.FeatureGraphicTemplate
import io.github.filipdal.composeplaystoreassets.templates.ShowcaseTemplate
import io.github.filipdal.composeplaystoreassets.ui.components.DeviceMockup
import io.github.filipdal.composeplaystoreassets.ui.components.SystemNavigationBar
import io.github.filipdal.composeplaystoreassets.ui.components.SystemNavigationBarStyle
import io.github.filipdal.composeplaystoreassets.ui.components.SystemStatusBar
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig

private val phoneFrame: FrameConfig = FrameConfig(
    frameColor = Color.Black,
    frameThickness = 12.dp,
    frameCornerRadius = 36.dp,
    shadowSize = 24.dp,
    shadowOffset = DpOffset(4.dp, 4.dp),
    shadowColor = Color.Black.copy(alpha = 0.25f)
)

private val tabletFrame: FrameConfig = FrameConfig(
    frameColor = Color.Black,
    frameThickness = 36.dp,
    frameCornerRadius = 48.dp,
    shadowSize = 24.dp,
    shadowOffset = DpOffset(12.dp, 12.dp),
    shadowColor = Color.Black.copy(alpha = 0.25f)
)

@PlayStoreAsset(name = "dashboard_phone")
@Preview(widthDp = 1080, heightDp = 1920)
@Composable
fun PlayStoreDashboardScreenPhone() {
    Box(
        modifier = Modifier
            .background(Color(0xFFF0ECE1))
            .fillMaxSize()
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 64.dp)
    ) {
        Text(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(
                    horizontal = 64.dp,
                    vertical = 48.dp
                ),
            text = stringResource(R.string.store_headline_dashboard),
            color = Color.Black,
            textAlign = TextAlign.Start,
            fontSize = 92.sp,
            lineHeight = 120.sp
        )
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 240.dp, x = 80.dp)
                .fillMaxWidth()
        ) {
            DeviceMockup(
                modifier = Modifier
                    .fillMaxWidth(fraction = 0.6f)
                    .align(Alignment.Center)
                    .rotate(25f),
                displayConfig = DisplayConfig.Phone,
                frameConfig = phoneFrame,
                statusBar = { SystemStatusBar() },
                navigationBar = { SystemNavigationBar() },
            ) {
                SampleApp(Screen.Transactions)
            }
            DeviceMockup(
                modifier = Modifier
                    .fillMaxWidth(fraction = 0.6f)
                    .align(Alignment.Center)
                    .offset(y = 180.dp, x = 120.dp)
                    .rotate(45f),
                displayConfig = DisplayConfig.Phone,
                frameConfig = phoneFrame,
                statusBar = { SystemStatusBar() },
                navigationBar = { SystemNavigationBar() },
            ) {
                SampleApp(Screen.Dashboard)
            }
        }
    }
}

@PlayStoreAsset(name = "transactions_detail_phone")
@Preview(widthDp = 1080, heightDp = 1920)
@Composable
fun PlayStoreTransactionsDetailScreenPhone() {
    ShowcaseTemplate(
        headline = stringResource(R.string.store_headline_transactions),
        subtitle = stringResource(R.string.store_subtitle_transactions),
        background = SolidColor(Color(0xFFB4D9EF)),
        displayConfig = DisplayConfig.Phone,
        frameConfig = phoneFrame,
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
    Column(
        modifier = Modifier
            .background(Color(0xFF1F2933))
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 64.dp)
    ) {
        Text(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(
                    horizontal = 64.dp,
                    vertical = 48.dp
                ),
            text = stringResource(R.string.store_headline_dark),
            color = Color.White,
            textAlign = TextAlign.Center,
            fontSize = 92.sp,
            lineHeight = 120.sp
        )
        // isDarkMode switches the app theme and its values-night resources (the greeting).
        DeviceMockup(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth(fraction = 0.8f),
            displayConfig = DisplayConfig.Phone.copy(isDarkMode = true),
            frameConfig = phoneFrame,
            statusBar = { SystemStatusBar() },
            navigationBar = { SystemNavigationBar() },
        ) {
            SampleApp(Screen.Dashboard)
        }
    }
}

@PlayStoreAsset(name = "dashboard_tablet10")
@Preview(widthDp = 1080, heightDp = 1920)
@Composable
fun PlayStoreHomeScreenTablet10() {
    Column(
        modifier = Modifier
            .background(Color(0xFFC1E1C1))
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 64.dp)
    ) {
        Text(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(
                    horizontal = 64.dp,
                    vertical = 48.dp
                ),
            text = stringResource(R.string.store_headline_transactions),
            color = Color.Black,
            textAlign = TextAlign.Center,
            fontSize = 92.sp,
            lineHeight = 120.sp
        )
        DeviceMockup(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth(fraction = 0.8f),
            displayConfig = DisplayConfig.Tablet10.copy(navigationBarHeight = 48.dp),
            frameConfig = tabletFrame,
            statusBar = { SystemStatusBar() },
            navigationBar = { SystemNavigationBar(style = SystemNavigationBarStyle.ThreeButton) },
        ) {
            SampleApp(Screen.Dashboard)
        }
    }
}

@PlayStoreAsset(name = "feature_graphic")
@Preview(widthDp = 1024, heightDp = 500)
@Composable
fun PlayStoreFeatureGraphic() {
    FeatureGraphicTemplate(
        headline = stringResource(R.string.store_headline_feature),
        subtitle = stringResource(R.string.store_subtitle_feature),
        background = SolidColor(Color(0xFFB4D9EF)),
        deviceRotation = 8f,
        deviceCropped = true,
        displayConfig = DisplayConfig.Phone,
        frameConfig = phoneFrame,
        statusBar = { SystemStatusBar() },
    ) {
        SampleApp(Screen.Dashboard)
    }
}
