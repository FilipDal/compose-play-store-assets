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
public class PlayStoreHomeScreenPhonePlayStoreAssetTest {
  @Before
  public fun setup() {
    ShadowUiAutomation.setAnimationScaleCompat(0f)
  }

  @Test
  public fun capture_home_phone() {
    captureRoboImage(
        filePath = "build/playStoreAssets/home_phone.png",
        roborazziOptions = RoborazziOptions(
            captureType = RoborazziOptions.CaptureType.Screenshot(),
        ),
        roborazziComposeOptions = RoborazziComposeOptions.Builder()
            .size(1_080, 1_920) // size from @Preview or defaults
            .build(),
        content = {
            PlayStoreHomeScreenPhone() // Call the original Composable function
        }
    )
  }
}
