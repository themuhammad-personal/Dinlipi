package com.themuhammad.dinlipi.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.themuhammad.dinlipi.app.Diary
import com.themuhammad.dinlipi.app.Sheet
import com.themuhammad.dinlipi.app.*
import com.themuhammad.dinlipi.core.Clock
import com.themuhammad.dinlipi.data.Text
import kotlinx.coroutines.launch

/** Reports horizontal positions while a finger is on a range, and keeps the page from scrolling sideways. */
fun Modifier.pointerInputRange(move: (Float, Int, Float) -> Unit, end: () -> Unit): Modifier = pointerInput(Unit) {
    val pad = 9.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown()
        var moved = false
        var x = down.position.x
        var y = down.position.y
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!moved) {
                val dx = change.position.x - x
                val dy = change.position.y - y
                if (kotlin.math.abs(dy) > viewConfiguration.touchSlop && kotlin.math.abs(dy) > kotlin.math.abs(dx)) return@awaitEachGesture
                if (kotlin.math.abs(dx) > viewConfiguration.touchSlop / 2 || !change.pressed) moved = true
            }
            if (moved) { move(change.position.x, size.width, pad); change.consume() }
            if (!change.pressed) break
            y = if (moved) change.position.y else y
        }
        end()
    }
}

/** `#modal`: only the top sheet is drawn; the ones below keep their state in [Sheet]. */
@Composable
fun SheetHost(app: Diary) {
    val sheet = app.sheets.lastOrNull() ?: return
    key(sheet) { SheetView(app, sheet) }
}

@Composable
private fun SheetView(app: Diary, sheet: Sheet) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val offset = remember { Animatable(with(density) { 18.dp.toPx() }) }
    val shown = remember { Animatable(0f) }
    var height by remember { mutableIntStateOf(1) }
    val calm = app.prefs.reduce
    LaunchedEffect(sheet) {
        focus.clearFocus()
        val spec = tween<Float>(if (calm) 0 else 240, easing = CubicBezierEasing(.22f, 1f, .36f, 1f))
        launch { offset.animateTo(0f, spec) }
        shown.animateTo(1f, spec)
    }
    fun leave() { if (!sheet.working && !app.busy) { focus.clearFocus(); app.dismiss() } }
    fun settle(speed: Float) = scope.launch {
        if (offset.value > minOf(height * .24f, with(density) { 90.dp.toPx() }) || speed > 1400) { offset.animateTo(height.toFloat(), tween(if (calm) 0 else 165)); leave(); offset.snapTo(0f) } else offset.animateTo(0f, tween(if (calm) 0 else 195))
    }
    val pull = remember(sheet) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (offset.value <= 0f || available.y >= 0f) return Offset.Zero
                val take = maxOf(available.y, -offset.value)
                scope.launch { offset.snapTo(offset.value + take) }
                return Offset(0f, take)
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                scope.launch { offset.snapTo(offset.value + available.y) }
                return Offset(0f, available.y)
            }
            override suspend fun onPreFling(available: Velocity): Velocity { if (offset.value <= 0f) return Velocity.Zero; settle(available.y); return available }
        }
    }
    fun submit() {
        val action = sheet.onSubmit ?: return
        if (sheet.working) return
        sheet.working = true
        sheet.error = ""
        scope.launch {
            val done = try { action(sheet) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) {
                sheet.error = app.u("কাজটি করা যায়নি। তথ্য যাচাই করুন।", "Unable to complete. Check your input."); false
            } finally { sheet.working = false }
            if (done && app.sheets.lastOrNull() === sheet) app.closeSheets()
        }
    }
    val scrim = if (sheet.peek) Color(0x24140C06) else if (com.themuhammad.dinlipi.ui.theme.LocalTokens.current.dark) Color(0x8C020D22) else Color(0x7A140C06)
    BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { alpha = shown.value }.background(scrim).pointerInput(sheet) { detectTapGestures { leave() } }.testTag("scrim"), contentAlignment = Alignment.BottomCenter) {
        val limit = if (sheet.peek) maxHeight * .58f else maxHeight
        val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        if (sheet.bare) { Box(Modifier.fillMaxSize().pointerInput(sheet) { detectTapGestures { } }) { sheet.content(sheet) }; return@BoxWithConstraints }
        Column(
            Modifier.statusBarsPadding().padding(top = 16.dp).widthIn(max = 580.dp).fillMaxWidth().heightIn(max = limit).graphicsLayer { translationY = offset.value }
                .onSizeChanged { height = it.height }.background(tone("sheet"), shape).border(1.dp, tone("line"), shape).pointerInput(sheet) { detectTapGestures { } }.nestedScroll(pull).testTag("sheet"),
        ) {
            val grip = tone("edge-gold")
            Column(Modifier.fillMaxWidth().draggable(rememberDraggableState { scope.launch { offset.snapTo(maxOf(0f, offset.value + it)) } }, Orientation.Vertical, onDragStopped = { settle(it) })) {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp).size(38.dp, 4.dp).background(grip, RoundedCornerShape(3.dp)))
                Row(Modifier.fillMaxWidth().padding(start = 19.dp, end = 11.dp, top = 3.dp, bottom = 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    T(sheet.title, 21f, Modifier.weight(1f).semantics { heading() }, weight = 600, face = Face.HEAD, line = 1.35f, lines = 3)
                    Tool("close", "x", app.u("বন্ধ করুন", "Close")) { leave() }
                }
            }
            Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(sheet.scroll).padding(horizontal = 19.dp)) {
                sheet.content(sheet)
                if (sheet.error.isNotEmpty()) T(sheet.error, 14f, Modifier.padding(top = 8.dp, bottom = 6.dp).testTag("error"), color = tone("red"))
                if (sheet.submit.isEmpty()) Spacer(Modifier.height(if (sheet.picker) 40.dp else 20.dp).navigationBarsPadding())
            }
            if (sheet.submit.isNotEmpty()) Box(Modifier.fillMaxWidth().padding(horizontal = 19.dp).padding(top = 12.dp, bottom = 14.dp).navigationBarsPadding()) {
                Primary("submit", if (sheet.working) app.u("একটু অপেক্ষা করুন…", "One moment…") else sheet.submit, modifier = Modifier.fillMaxWidth(), enabled = !sheet.working) { submit() }
            }
        }
    }
}

// ---- pickers (`openPicker`, `pickDate`, `pickTime`) ----

class Option(val value: String, val label: String, val icon: String = "")

fun Diary.pick(title: String, options: List<Option>, value: String, onPick: (String) -> Unit) = sheet(Sheet(title, picker = true) {
    Hairline()
    options.forEachIndexed { i, option ->
        val on = option.value == value
        Row(Modifier.fillMaxWidth().heightIn(min = 53.dp).then(if (on) Modifier.background(tone("soft").copy(alpha = .59f)) else Modifier).press("pick:${option.value}", option.label, shrink = false) { dismiss(); if (!on) onPick(option.value) }.padding(horizontal = 12.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            if (option.icon.isNotEmpty()) Icon(option.icon, 20f, tone("accent"))
            T(option.label, 17f, Modifier.weight(1f), weight = if (on) 600 else 400, color = if (on) tone("accent2") else tone("ink"), line = 1.4f)
            if (on) Icon("check", 20f, tone("accent"))
        }
        if (i < options.lastIndex) Hairline()
    }
    Hairline()
})

fun Diary.weekdays(): List<String> = if (en) listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat") else listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")

fun Diary.pickDate(title: String, value: String, min: String = "1000-01-01", max: String = "9999-12-31", required: Boolean = false, onPick: (String) -> Unit) {
    val day = mutableStateOf(value.ifEmpty { if (today < min) min else if (today > max) max else today })
    val year = mutableStateOf(q(day.value.take(4)))
    fun show(next: String) { day.value = if (next < min) min else if (next > max) max else next; year.value = q(day.value.take(4)) }
    fun shift(by: Int) { val start = Text.addMonths(day.value, by); val last = Text.between(start, Text.addMonths(start, 1)); show(start.take(8) + Clock.pad(minOf(day.value.takeLast(2).toInt(), last))) }
    fun choose(next: String) { dismiss(); if (next != value) onPick(next) }
    sheet(Sheet(title, picker = true) {
        val shown = day.value
        val start = Text.monthOf(shown)
        Hairline()
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Tool("shift:-1", "left", u("আগের মাস", "Previous month"), size = 19f, enabled = start > min) { shift(-1) }
            T(Text.months(en)[shown.substring(5, 7).toInt() - 1], 18f, weight = 600, face = Face.HEAD, color = tone("accent"))
            TextInput("year", "", year.value, { text ->
                year.value = text
                val n = Text.ascii(text)
                if (Regex("[1-9]\\d{3}").matches(n)) shift((n.toInt() - shown.take(4).toInt()) * 12)
            }, Modifier.width(92.dp), digits = true, limit = 4)
            Tool("shift:1", "right", u("পরের মাস", "Next month"), size = 19f, enabled = Text.addMonths(start, 1) <= max) { shift(1) }
        }
        Hairline()
        MonthGrid(start, prefs.week, weekdays()) { date ->
            val on = date == shown
            val enabled = date in min..max
            Box(Modifier.fillMaxWidth().height(44.dp).press("date:$date", long(date), enabled = enabled, soft = false) { choose(date) }, contentAlignment = Alignment.Center) {
                Box(Modifier.widthIn(max = 44.dp).fillMaxSize().then(if (on) Modifier.background(tone("accent"), RoundedCornerShape(8.dp)) else if (date == today) Modifier.border(1.5.dp, tone("accent"), RoundedCornerShape(8.dp)) else Modifier), contentAlignment = Alignment.Center) {
                    T(q(date.takeLast(2).toInt()), 16f, weight = 500, color = if (on) tone("button-ink") else tone("ink"))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween) {
            if (required) Spacer(Modifier) else Act("date:clear", u("মুছুন", "Clear")) { choose("") }
            if (today in min..max) Act("date:today", u("আজ", "Today")) { choose(today) }
        }
    })
}

/** Seven columns with the weekday names, for the diary and the date picker. */
@Composable
fun MonthGrid(start: String, week: Int, names: List<String>, cell: @Composable (String) -> Unit) {
    val lead = (Text.weekday(start) + 7 - week) % 7
    val days = Text.between(start, Text.addMonths(start, 1))
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(Modifier.fillMaxWidth()) { for (i in 0..6) T(names[(i + week) % 7], 13f, Modifier.weight(1f).padding(top = 4.dp, bottom = 6.dp), weight = 600, color = tone("ink").copy(alpha = .78f), align = androidx.compose.ui.text.style.TextAlign.Center, lines = 1) }
        for (row in 0 until (lead + days + 6) / 7) Row(Modifier.fillMaxWidth().padding(bottom = 3.dp)) {
            for (column in 0..6) {
                val n = row * 7 + column - lead + 1
                Box(Modifier.weight(1f)) { if (n in 1..days) cell(start.take(8) + Clock.pad(n)) }
            }
        }
    }
}

fun Diary.pickTime(title: String, value: String, onPick: (String) -> Unit) {
    val (h, m) = value.ifEmpty { "00:00" }.split(":").map { it.toInt() }
    val full = prefs.twentyFour
    fun digits(n: Int) = if (prefs.bengali) Clock.numbers(Clock.pad(n)) else Clock.pad(n)
    val hour = mutableStateOf(digits(if (full) h else if (h % 12 == 0) 12 else h % 12))
    val minute = mutableStateOf(digits(m))
    val late = mutableStateOf(h >= 12)
    sheet(Sheet(title, submit = u("ঠিক আছে", "Done"), picker = true, onSubmit = { s ->
        val a = Text.ascii(hour.value).toIntOrNull() ?: -1
        val b = Text.ascii(minute.value).toIntOrNull() ?: -1
        if (b !in 0..59 || (if (full) a !in 0..23 else a !in 1..12)) s.fail(u("সঠিক সময় লিখুন।", "Enter a valid time.")) else {
            dismiss()
            onPick(Clock.pad(if (full) a else a % 12 + (if (late.value) 12 else 0)) + ":" + Clock.pad(b))
            false
        }
    }) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            TextInput("hour", u("ঘণ্টা", "Hour"), hour.value, { hour.value = it }, Modifier.width(92.dp), digits = true, limit = 2)
            T(":", 24f, Modifier.padding(top = 26.dp), weight = 600, color = tone("accent"))
            TextInput("minute", u("মিনিট", "Minute"), minute.value, { minute.value = it }, Modifier.width(92.dp), digits = true, limit = 2)
            if (!full) Column { Choice("am", "AM", !late.value) { late.value = false }; Choice("pm", "PM", late.value) { late.value = true } }
        }
    })
}
