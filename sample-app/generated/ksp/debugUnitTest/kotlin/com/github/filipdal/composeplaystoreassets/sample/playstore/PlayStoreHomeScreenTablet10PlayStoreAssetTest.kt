@file:OptIn(ExperimentalRoborazziApi::class)

package com.github.filipdal.composeplaystoreassets.sample.playstore

import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.size
import kotlin.OptIn
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.`annotation`.GraphicsMode
import org.robolectric.shadows.ShadowUiAutomation

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PlayStoreHomeScreenTablet10PlayStoreAssetTest {
  @Before
  public fun setup() {
    ShadowUiAutomation.setAnimationScaleCompat(0f)
  }

  @Test
  public fun capture_home_tablet10() {
    captureRoboImage(
        filePath = "build/playStoreAssets/home_tablet10.png",
        roborazziOptions = RoborazziOptions(
            captureType = RoborazziOptions.CaptureType.Screenshot(),
        ),
        roborazziComposeOptions = RoborazziComposeOptions.Builder()
            .size(1_080, 1_700) // size from @Preview or defaults
            .build(),
        content = {
            PlayStoreHomeScreenTablet10() // Call the original Composable function
        }
    )
  }
}
