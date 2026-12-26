package io.github.filipdal.composeplaystoreassets.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.filipdal.composeplaystoreassets.ui.components.SystemNavigationBar
import io.github.filipdal.composeplaystoreassets.ui.components.SystemStatusBar
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig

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

@Preview(widthDp = 1024, heightDp = 500)
@Composable
private fun FeatureGraphicTemplatePreview() {
    FeatureGraphicTemplate(
        headline = "Keep your finances under control",
        subtitle = "Every account and payment in one place",
        statusBar = { SystemStatusBar() },
        navigationBar = { SystemNavigationBar() },
    ) {
        PreviewScreen()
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
        PreviewScreen()
    }
}
