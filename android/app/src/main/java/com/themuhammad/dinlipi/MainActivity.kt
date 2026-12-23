package com.themuhammad.dinlipi

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.themuhammad.dinlipi.core.ClockPrefs
import com.themuhammad.dinlipi.core.Daylight
import com.themuhammad.dinlipi.core.Moment
import com.themuhammad.dinlipi.ui.home.HomeScreen
import com.themuhammad.dinlipi.ui.theme.Fonts
import com.themuhammad.dinlipi.ui.theme.LocalFonts
import com.themuhammad.dinlipi.ui.theme.LocalLanguage
import com.themuhammad.dinlipi.ui.theme.LocalTokens
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { DinlipiApp() }
    }
}

/**
 * src/lib/daylight.ts `tick`: the clock is measured every second, the paper
 * (design tokens) every ten seconds. [now] and [ticking] exist for screenshot tests.
 */
@Composable
fun DinlipiApp(prefs: ClockPrefs = ClockPrefs(), now: () -> Long = System::currentTimeMillis, ticking: Boolean = true) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val fonts = remember { Fonts(context.applicationContext) }
    var moment by remember(prefs) { mutableStateOf(Moment.measure(now(), prefs)) }
    var tokens by remember(prefs, systemDark) { mutableStateOf(Daylight.illuminate(moment.light, prefs.theme, systemDark)) }
    if (ticking) {
        LaunchedEffect(prefs, systemDark) {
            var surface = -1L
            while (true) {
                val time = now()
                val measured = Moment.measure(time, prefs)
                moment = measured
                if (time / 10000 != surface) {
                    tokens = Daylight.illuminate(measured.light, prefs.theme, systemDark)
                    surface = time / 10000
                }
                delay(1000 - time % 1000 + 2)
            }
        }
    }
    val view = LocalView.current
    val dark = tokens.dark
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val bars = WindowCompat.getInsetsController(window, view)
        bars.isAppearanceLightStatusBars = !dark
        bars.isAppearanceLightNavigationBars = !dark
    }
    CompositionLocalProvider(LocalTokens provides tokens, LocalFonts provides fonts, LocalLanguage provides prefs.lang) {
        HomeScreen(moment, prefs)
    }
}
