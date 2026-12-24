package com.themuhammad.dinlipi.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.themuhammad.dinlipi.app.*
import com.themuhammad.dinlipi.core.Daylight
import com.themuhammad.dinlipi.core.Moment
import com.themuhammad.dinlipi.core.Tokens
import com.themuhammad.dinlipi.data.Schema
import com.themuhammad.dinlipi.ui.editor.EditorScreen
import com.themuhammad.dinlipi.ui.kit.*
import com.themuhammad.dinlipi.ui.theme.*
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The whole interface. Colours follow the time of day (lib/daylight.ts `tick`): measured every
 * second on the home screen, every ten seconds elsewhere. [ticking] is off in screenshot tests.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun DinlipiRoot(app: Diary, ticking: Boolean = true, retry: () -> Unit = {}) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val fonts = remember { Fonts(context.applicationContext) }
    val prefs = app.clockPrefs
    var moment by remember(prefs) { mutableStateOf(Moment.measure(app.now(), prefs)) }
    var tokens by remember(prefs.theme, prefs.zone, systemDark) { mutableStateOf(Daylight.illuminate(moment.light, prefs.theme, systemDark)) }
    val home = app.page.page == "home" && app.editor == null && !app.locked
    if (ticking) LaunchedEffect(prefs, systemDark, home) {
        while (true) {
            val time = app.now()
            val measured = Moment.measure(time, prefs)
            if (home) moment = measured
            val next = Daylight.illuminate(measured.light, prefs.theme, systemDark)
            if (!next.looksLike(tokens)) tokens = next
            delay(if (home) 1000 - time % 1000 + 2 else 10_000)
        }
    }
    val view = LocalView.current
    val dark = tokens.dark
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
    }
    // Text is measured in CSS px, like the web app, whatever the system font size is.
    val density = LocalDensity.current
    CompositionLocalProvider(LocalTokens provides tokens, LocalFonts provides fonts, LocalLanguage provides app.prefs.lang, LocalDiary provides app, LocalDensity provides Density(density.density, 1f)) {
        BackHandler(app.canGoBack) { app.back() }
        AmbienceEffect(app)
        Box(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }.pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitPointerEvent(PointerEventPass.Initial); app.touch() } } }) {
            Box(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.paper(tokens))
            Box(Modifier.fillMaxSize().imePadding()) {
                // `inert`: what lies under a sheet or the menu cannot be reached, by a screen reader either.
                val covered = app.sheets.isNotEmpty() || app.menu
                Column(Modifier.fillMaxSize().statusBarsPadding().then(if (covered) Modifier.clearAndSetSemantics { } else Modifier)) {
                    if (app.saveError.isNotEmpty() && !app.locked) SaveError(app)
                    Box(Modifier.weight(1f)) { Screens(app, moment, retry) }
                }
                if (!app.locked && app.library != null) {
                    Drawer(app)
                    if (app.sheets.isNotEmpty()) SheetHost(app)
                }
                ToastView(app, Modifier.align(Alignment.BottomCenter))
                if (app.celebrate > 0) Petals()
            }
        }
    }
}

/** Colours that differ by less than the eye can see do not redraw the whole app. */
private fun Tokens.looksLike(other: Tokens): Boolean = dark == other.dark && rgb.all { (k, v) ->
    val o = other.rgb.getValue(k)
    Math.abs((v shr 16) - (o shr 16)) < 2 && Math.abs((v shr 8 and 255) - (o shr 8 and 255)) < 2 && Math.abs((v and 255) - (o and 255)) < 2
}

@Composable
private fun Screens(app: Diary, moment: Moment, retry: () -> Unit) {
    if (app.broken) { BrokenScreen(app, retry); return }
    if (!app.ready) return
    if (app.locked) { LockScreen(app); return }
    if (app.library == null) return
    val session = app.editor
    if (session != null) { key(session) { EditorScreen(app, session) }; return }
    val page = app.page
    val shown = remember(page) { Animatable(if (app.prefs.reduce) 1f else 0f) }
    LaunchedEffect(page) { shown.animateTo(1f, tween(240)) }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = shown.value; translationY = (1 - shown.value) * 5.dp.toPx() }) {
        key(page) {
            when (page.page) { "home" -> HomeScreen(app, moment); "collection" -> CollectionScreen(app); "diary" -> DiaryScreen(app); "search" -> SearchScreen(app); "stats" -> StatsScreen(app); else -> SettingsScreen(app) }
        }
    }
}

/** `#nav`. */
@Composable
private fun Drawer(app: Diary) {
    val scope = rememberCoroutineScope()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = minOf(305.dp, maxWidth * .84f)
        val span = with(LocalDensity.current) { width.toPx() }
        val x = remember { Animatable(-span * 1.02f) }
        LaunchedEffect(app.menu, span) { x.animateTo(if (app.menu) 0f else -span * 1.02f, tween(if (app.prefs.reduce) 0 else 300, easing = CubicBezierEasing(.22f, 1f, .36f, 1f))) }
        if (!app.menu && x.value <= -span) return@BoxWithConstraints
        val dark = LocalTokens.current.dark
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = (1 + x.value / span).coerceIn(0f, 1f) }.background(if (dark) Color(0x8C020D22) else Color(0x75180D06)).pointerInput(Unit) { detectTapGestures { app.closeMenu() } }.testTag("navScrim"))
        val bar = tone("bar")
        val line = tone("line")
        Column(
            Modifier.width(width).fillMaxHeight().graphicsLayer { translationX = x.value; shadowElevation = 14.dp.toPx() }.background(bar).drawBehind { drawRect(line, Offset(size.width - 1.dp.toPx(), 0f), Size(1.dp.toPx(), size.height)) }.pointerInput(Unit) { detectTapGestures { } }
                .draggable(rememberDraggableState { by -> scope.launch { x.snapTo((x.value + by).coerceIn(-span, 0f)) } }, Orientation.Horizontal, onDragStopped = { speed -> if (x.value < -span * .24f || speed < -900) app.closeMenu() else x.animateTo(0f, tween(180)) })
                .statusBarsPadding().navigationBarsPadding().padding(top = 22.dp, bottom = 19.dp).testTag("nav"),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 14.dp, bottom = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Quill(28f, modifier = Modifier.offset(y = (-3).dp)); T(app.u("দিনলিপি", "Dinlipi"), if (app.en) 28f else 32f, weight = if (app.en) 600 else 400, color = tone("accent2"), face = if (app.en) Face.HEAD else Face.MARK, line = 1.4f, lines = 1) }
                    T(app.long(app.today), 14f, color = tone("sub"), face = Face.SERIF)
                }
                Tool("menuClose", "x", app.u("মেনু বন্ধ করুন", "Close menu"), color = tone("sub"), size = 20f) { app.closeMenu() }
            }
            Hairline(Modifier.padding(bottom = 15.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp), Arrangement.spacedBy(2.dp)) {
                for ((id, icon, label) in listOf(Triple("home", "home", app.u("হোম", "Home")), Triple("diary", "calendar", app.u("ডায়েরি", "Diary")), Triple("search", "search", app.u("খুঁজুন", "Search")), Triple("stats", "stats", app.u("পরিসংখ্যান", "Insights")))) NavItem("nav:$id", icon, label, app.page.page == id) { app.nav(id) }
                NavItem("panic", "lock", if (app.lock != null) app.u("এখনই তালা দিন", "Lock now") else app.u("এখনই লুকান", "Hide now"), false) { app.panic() }
            }
            Hairline()
            Box(Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp)) { NavItem("nav:settings", "settings", app.u("সেটিংস", "Settings"), app.page.page == "settings", arrow = false) { app.nav("settings") } }
        }
    }
}

@Composable
private fun NavItem(act: String, icon: String, label: String, on: Boolean, arrow: Boolean = true, onClick: () -> Unit) {
    val accent = tone("accent")
    val grain = LocalTokens.current.float("grain")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 51.dp).clip(RoundedCornerShape(8.dp)).then(if (on) Modifier.background(mixSrgb(tone("bar"), accent, .08f * grain)).drawBehind { drawRect(accent, size = Size(2.dp.toPx(), size.height)) } else Modifier).press(act, label, shrink = false, onClick = onClick).semantics { selected = on }.padding(horizontal = 14.dp, vertical = 8.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) { Icon(icon, 21f, accent, filled = on && icon == "home"); T(label, 16f, Modifier.weight(1f), weight = if (on) 600 else 500, color = if (on) accent else tone("ink"), lines = 1); if (arrow) Icon("right", 15f, tone("dim").copy(alpha = .7f)) }
}

/** `#toast`. */
@Composable
private fun ToastView(app: Diary, modifier: Modifier) {
    val toast = app.toast
    var last by remember { mutableStateOf<Toast?>(null) }
    if (toast != null) last = toast
    AnimatedVisibility(toast != null, modifier.navigationBarsPadding().padding(bottom = if (app.editor != null) 62.dp else 20.dp, start = 13.dp, end = 13.dp), enter = fadeIn(tween(180)), exit = fadeOut(tween(180))) {
        val shown = last ?: return@AnimatedVisibility
        val dark = LocalTokens.current.dark
        val shape = RoundedCornerShape(if (shown.undo != null) 13.dp else 8.dp)
        Row(Modifier.widthIn(min = 160.dp).background(if (dark) tone("bar") else Color(0xFF2B1D14), shape).then(if (dark) Modifier.border(1.dp, tone("edge-gold"), shape) else Modifier).padding(horizontal = 16.dp, vertical = if (shown.undo != null) 3.dp else 9.dp).semantics { liveRegion = LiveRegionMode.Polite }.testTag("toast"), Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            T(shown.text, 14f, Modifier.weight(1f, fill = false), color = if (dark) tone("ink") else Color(0xFFF4E8D2), align = TextAlign.Center, line = 1.4f)
            if (shown.undo != null) Act("undoAction", app.u("ফেরান", "Undo"), "undo", color = Color(0xFFFFDC9D)) { app.undo() }
        }
    }
}

/** `#saveError`. */
@Composable
private fun SaveError(app: Diary) = Column(Modifier.fillMaxWidth().background(Color(0xFF7F291A)).padding(horizontal = 10.dp, vertical = 4.dp).testTag("saveError"), horizontalAlignment = Alignment.CenterHorizontally) {
    val pale = Color(0xFFFFF4E8)
    T(if (app.saveError == "quota") app.u("ফোনে জায়গা কম। সেভ হয়নি।", "Storage full. Changes not saved.") else app.u("এই ফোনে সেভ করা যায়নি।", "Could not save on this phone."), 14f, color = pale)
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { Act("backup", app.u("ব্যাকআপ নিন", "Back up"), color = pale, size = 14f) { app.backup() }; Act("retry", app.u("আবার চেষ্টা", "Retry"), color = pale, size = 14f) { app.retry() } }
}

/** `.celebrate`: petals after 7, 30 and 100 days. */
@Composable
private fun Petals() {
    val time = remember { Animatable(0f) }
    val petals = remember { List(38) { Triple(Random.nextFloat(), Random.nextFloat() * .56f, hex(Schema.LABELS[it % 7])) } }
    LaunchedEffect(Unit) { time.animateTo(2.3f, tween(2300, easing = LinearEasing)) }
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        for ((x, wait, color) in petals) {
            val p = ((time.value - wait) / 1.6f).coerceIn(0f, 1f)
            if (p <= 0f || p >= 1f) continue
            val at = Offset(size.width * x + 42.dp.toPx() * p, (-20 + 560 * p * p).dp.toPx())
            withTransform({ rotate(360 * p, at) }) { drawRoundRect(color, at, Size(7.dp.toPx(), 10.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()), alpha = if (p < .18f) p * 5 else (1 - p)) }
        }
    }
}
