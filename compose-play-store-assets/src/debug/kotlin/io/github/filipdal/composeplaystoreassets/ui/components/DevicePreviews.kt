package io.github.filipdal.composeplaystoreassets.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpOffset
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig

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

@Preview(widthDp = 760, heightDp = 800)
@Composable
private fun SystemStatusBarPreview() {
    val frame = FrameConfig(
        frameColor = Color.Black,
        frameThickness = 12.dp,
        frameCornerRadius = 36.dp,
        shadowSize = 0.dp,
        shadowColor = Color.Transparent,
    )
    Row(
        modifier = Modifier
            .background(Color.LightGray)
            .padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        for (isDarkMode in listOf(false, true)) {
            DeviceMockup(
                modifier = Modifier.width(350.dp),
                displayConfig = DisplayConfig.Phone.copy(isDarkMode = isDarkMode, statusBarHeight = 32.dp),
                frameConfig = frame,
                statusBar = { SystemStatusBar(isCharging = isDarkMode) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isSystemInDarkTheme()) Color(0xFF121212) else Color.White),
                )
            }
        }
    }
}

@Preview(widthDp = 980, heightDp = 520)
@Composable
private fun SystemNavigationBarPreview() {
    val frame = FrameConfig(
        frameColor = Color.Black,
        frameThickness = 12.dp,
        frameCornerRadius = 36.dp,
        shadowSize = 0.dp,
        shadowColor = Color.Transparent,
    )
    Row(
        modifier = Modifier
            .background(Color.LightGray)
            .padding(20.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        for (style in SystemNavigationBarStyle.entries) {
            for (isDarkMode in listOf(false, true)) {
                val navigationBarHeight = if (style == SystemNavigationBarStyle.ThreeButton) 48.dp else 24.dp
                DeviceMockup(
                    modifier = Modifier.width(220.dp),
                    displayConfig = DisplayConfig.Phone.copy(
                        isDarkMode = isDarkMode,
                        navigationBarHeight = navigationBarHeight,
                    ),
                    frameConfig = frame,
                    statusBar = { SystemStatusBar() },
                    navigationBar = { SystemNavigationBar(style = style) },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(if (isSystemInDarkTheme()) Color(0xFF121212) else Color.White),
                    )
                }
            }
        }
    }
}
