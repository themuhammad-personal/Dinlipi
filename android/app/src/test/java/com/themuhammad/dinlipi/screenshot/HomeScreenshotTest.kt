package com.themuhammad.dinlipi.screenshot

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.themuhammad.dinlipi.DinlipiApp
import com.themuhammad.dinlipi.core.ClockPrefs
import java.time.Instant
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Compose screenshots at the size of the web references (412x915 CSS px, 2x), with the
 * same frozen instants and preferences as tools/android/reference.mjs. File names match
 * reference/<name>.png so that tools/android/compare.sh can pair them.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class HomeScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun shot(name: String, instant: String, theme: String, lang: String) {
        val now = Instant.parse(instant).toEpochMilli()
        compose.setContent {
            DinlipiApp(prefs = ClockPrefs(zone = "dhaka", theme = theme, lang = lang, motion = false), now = { now }, ticking = false)
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test fun homeBengaliDay() = shot("home-bn-time-day", "2025-03-14T04:30:00Z", "time", "bn")
    @Test fun homeBengaliNight() = shot("home-bn-time-night", "2025-03-14T15:15:00Z", "time", "bn")
    @Test fun homeBengaliLight() = shot("home-bn-light", "2025-03-14T04:30:00Z", "light", "bn")
    @Test fun homeBengaliDark() = shot("home-bn-dark", "2025-03-14T04:30:00Z", "dark", "bn")
    @Test fun homeEnglishDay() = shot("home-en-time-day", "2025-03-14T04:30:00Z", "time", "en")
}
