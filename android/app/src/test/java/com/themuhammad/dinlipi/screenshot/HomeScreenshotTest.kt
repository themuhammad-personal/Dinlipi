package com.themuhammad.dinlipi.screenshot

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.themuhammad.dinlipi.app.Diary
import com.themuhammad.dinlipi.app.Page
import com.themuhammad.dinlipi.data.Library
import com.themuhammad.dinlipi.data.Schema
import com.themuhammad.dinlipi.ui.DinlipiRoot
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshots at the size of the web references (412x915 CSS px, 2x), with the same library,
 * instants and preferences as tools/android/reference.mjs. File names match reference/<name>.png.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi", application = android.app.Application::class)
class HomeScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val day = "2025-03-14T04:30:00Z"
    private val night = "2025-03-14T15:15:00Z"

    private fun shot(name: String, instant: String, theme: String, lang: String, act: (Diary) -> Unit = {}) {
        val now = Instant.parse(instant).toEpochMilli()
        val app = Diary(ApplicationProvider.getApplicationContext(), CoroutineScope(Dispatchers.Main.immediate)) { now }
        val seed = Library.from(Schema.normalize(Json.parseToJsonElement(javaClass.getResource("/fixtures/reference-library.json")!!.readText())))
        app.preview(seed.copy(prefs = seed.prefs.copy(theme = theme, lang = lang, motion = false, reduce = true)))
        act(app)
        compose.setContent { DinlipiRoot(app, ticking = false) }
        compose.waitForIdle()
        Thread.sleep(400) // Drawings are decoded on a background thread.
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test fun homeDay() = shot("home-bn-time-day", day, "time", "bn")
    @Test fun homeNight() = shot("home-bn-time-night", night, "time", "bn")
    @Test fun homeLight() = shot("home-bn-light", day, "light", "bn")
    @Test fun homeDark() = shot("home-bn-dark", day, "dark", "bn")
    @Test fun homeEnglish() = shot("home-en-time-day", day, "time", "en")
    @Test fun diary() = shot("diary-bn-time-day", day, "time", "bn") { it.nav("diary") }
    @Test fun stats() = shot("stats-bn-time-day", day, "time", "bn") { it.nav("stats") }
    @Test fun settings() = shot("settings-bn-time-day", day, "time", "bn") { it.nav("settings") }
    @Test fun book() = shot("book-bn-time-day", day, "time", "bn") { it.go(Page("collection", kind = "book", id = "journal")) }
    @Test fun bookDark() = shot("book-bn-dark", day, "dark", "bn") { it.go(Page("collection", kind = "book", id = "journal")) }
    @Test fun note() = shot("note-bn-time-day", day, "time", "bn") { it.openNote("ref1") }
}
