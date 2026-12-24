package com.themuhammad.dinlipi.ui.editor

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.themuhammad.dinlipi.app.*
import com.themuhammad.dinlipi.core.Clock
import com.themuhammad.dinlipi.data.Sanitize
import com.themuhammad.dinlipi.data.Text
import com.themuhammad.dinlipi.ui.*
import com.themuhammad.dinlipi.ui.kit.*
import com.themuhammad.dinlipi.ui.theme.LocalFonts
import com.themuhammad.dinlipi.ui.theme.LocalTokens
import com.themuhammad.dinlipi.ui.theme.color
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** `cu`: one page for reading, writing or writing without distractions. */
@Composable
fun EditorScreen(app: Diary, s: Session) {
    val read = s.mode == "read"
    val focus = s.mode == "focus"
    val t = LocalTokens.current
    val stock = when (app.prefs.paper) { "cream" -> t.color("ink-edge"); "vintage" -> t.color("old-edge"); else -> Color.Transparent }
    val turn = remember(s) { Animatable(if (app.prefs.reduce) 1f else 0f) }
    LaunchedEffect(s) { turn.animateTo(1f, tween(270, easing = CubicBezierEasing(.2f, .68f, .2f, 1f))) }
    Column(Modifier.fillMaxSize().background(stock)) {
        if (read) ReaderBar(app, s) else if (!focus) EditorBar(app, s)
        val find = remember(s) { FindState() }
        if (read && s.findOpen) FindBar(app, s, find)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            key(s, read) {
                Paper(app, s, find, Modifier.fillMaxSize().graphicsLayer {
                    alpha = .62f + .38f * turn.value
                    rotationY = -12f * s.direction * (1 - turn.value)
                    translationX = 18.dp.toPx() * s.direction * (1 - turn.value)
                    cameraDistance = 16f * density
                    transformOrigin = TransformOrigin(if (s.direction > 0) .02f else .98f, .5f)
                })
            }
            if (focus) Tool("mode:edit", "exit", app.u("মনোযোগ মোড বন্ধ করুন", "Exit focus mode"), color = tone("sub"), modifier = Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 12.dp).background(tone("sheet"), RoundedCornerShape(8.dp))) { s.switchTo("edit") }
        }
        if (read) Column(Modifier.background(t.color("paper"))) { Hairline(); PageTurns(app, s, Modifier.padding(horizontal = 18.dp)); Spacer(Modifier.navigationBarsPadding()) }
        else if (!focus) StatusLine(app, s)
    }
}

@Composable
private fun Bar(content: @Composable RowScope.() -> Unit) = Column {
    Row(Modifier.fillMaxWidth().heightIn(min = 59.dp).padding(horizontal = 6.dp), Arrangement.spacedBy(1.dp), Alignment.CenterVertically, content)
    Hairline()
}

@Composable
private fun ReaderBar(app: Diary, s: Session) = Bar {
    Tool("back", "back", app.u("ফিরে যান", "Back")) { app.back() }
    val book = app.lib().book(s.note.book)
    Row(Modifier.weight(1f).padding(horizontal = 6.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { Icon(if (book?.isPrivate == true) "lock" else "book", 18f, tone("accent")); T(book?.name ?: "", 16f, weight = 500, color = tone("sub"), lines = 1) }
    Tool("findPage", "search", app.u("পাতায় খুঁজুন", "Find on page"), on = s.findOpen) { if (s.findOpen) s.closeFind() else s.openFind() }
    Tool("mode:edit", "pen", app.u("লেখা সম্পাদনা", "Edit entry"), color = tone("accent")) { s.switchTo("edit") }
    Tool("editMenu", "more", app.u("আরও", "More")) { app.editMenu() }
}

@Composable
private fun EditorBar(app: Diary, s: Session) = Bar {
    Tool("back", "back", app.u("ফিরে যান", "Back")) { app.back() }
    val scroll = rememberScrollState()
    Row(
        Modifier.weight(1f).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
            drawContent()
            val edge = 28.dp.toPx()
            if (scroll.value > 4) drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, edge), size = Size(edge, size.height), blendMode = BlendMode.DstIn)
            if (scroll.value < scroll.maxValue - 4) drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), size.width - edge, size.width), Offset(size.width - edge, 0f), Size(edge, size.height), blendMode = BlendMode.DstIn)
        }.horizontalScroll(scroll).padding(3.dp).testTag("toolstrip"),
        Arrangement.spacedBy(2.dp), Alignment.CenterVertically,
    ) {
        Tool("deco", "palette", app.u("পাতার নকশা", "Page art"), color = tone("accent")) { app.decoSheet() }
        Tool("formats", "format", app.u("সব সরঞ্জাম", "All tools"), color = tone("accent")) { app.formatsSheet() }
        for ((from, to) in toolGroups) {
            Splitter()
            for (tool in formatTools.subList(from, to)) Tool("format:${tool.id}", tool.icon, app.u(tool.bn, tool.en), on = tool.id in s.active, enabled = when (tool.id) { "undo" -> s.canUndo; "redo" -> s.canRedo; else -> true }) { app.format(tool.id) }
        }
        Splitter()
        Tool("mode:focus", "focus", app.u("মনোযোগ", "Focus")) { s.switchTo("focus") }
    }
    Tool("mode:read", "read", app.u("পড়ে দেখুন", "Read preview"), color = tone("accent")) { s.switchTo("read") }
    Tool("editMenu", "more", app.u("আরও", "More")) { app.editMenu() }
}

@Composable
private fun Splitter() = Box(Modifier.padding(horizontal = 5.dp).size(1.dp, 21.dp).background(tone("line")))

@Composable
private fun StatusLine(app: Diary, s: Session) = Column(Modifier.background(tone("paper"))) {
    Hairline()
    Row(Modifier.fillMaxWidth().navigationBarsPadding().heightIn(min = 42.dp).padding(horizontal = 18.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        T(s.counts.take(2).joinToString(" · "), 13.5f, Modifier.weight(1f).testTag("counts"), color = tone("sub"), lines = 1)
        val state = s.state
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (state == "saved") Icon("check", 13f, tone("green"), stroke = 3f)
            T(when (state) { "error" -> app.u("সেভ হয়নি", "Not saved"); "saving" -> app.u("সেভ হচ্ছে", "Saving"); "saved" -> app.u("সেভ হয়েছে · ", "Saved · ") + app.time(s.note.updated); else -> app.u("খসড়া", "Draft") }, 13.5f, Modifier.testTag("saved"), color = if (state == "error") tone("red") else if (state == "saving") tone("dim") else tone("sub"), lines = 1)
        }
    }
}

/** Matches on the page: how many in the title, the text and the extra fields. */
class FindState { var title by mutableIntStateOf(0); var body by mutableStateOf(emptyList<Int>()); var extra by mutableIntStateOf(0); val total: Int get() = title + body.size + extra }

@Composable
private fun FindBar(app: Diary, s: Session, find: FindState) = Column(Modifier.background(tone("paper"))) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        val label = app.u("পাতায় খুঁজুন", "Find on page")
        Row(Modifier.weight(1f).heightIn(min = 44.dp).background(tone("wash"), RoundedCornerShape(9.dp)).padding(horizontal = 11.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Icon("search", 17f, tone("sub"))
            Selectable { BasicTextField(s.find, { s.find = it.take(500); s.hit = 0 }, Modifier.weight(1f).testTag("findText").semantics { contentDescription = label }, textStyle = styleOf(16f), singleLine = true, cursorBrush = SolidColor(tone("accent")), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { if (find.total > 0) s.hit = (s.hit + 1) % find.total })) { inner -> Box(contentAlignment = Alignment.CenterStart) { if (s.find.isEmpty()) T(label, 16f, color = tone("dim"), lines = 1); inner() } } }
            if (s.find.isNotBlank()) T(if (find.total == 0) app.u("মেলেনি", "No match") else "${app.q(s.hit + 1)} / ${app.q(find.total)}", 14f, Modifier.testTag("findCount"), color = tone("accent"))
        }
        Tool("findPage:-1", "up", app.u("আগের মিল", "Previous match"), color = tone("sub"), enabled = find.total > 1) { s.hit = (s.hit - 1 + find.total) % find.total }
        Tool("findPage:1", "down", app.u("পরের মিল", "Next match"), color = tone("sub"), enabled = find.total > 1) { s.hit = (s.hit + 1) % find.total }
        Tool("findPage:close", "x", app.u("খোঁজা বন্ধ করুন", "Close find"), color = tone("sub")) { s.closeFind() }
    }
    Hairline()
}

private val hitStyle = SpanStyle(background = Color(0xFFF3DF99), color = Color(0xFF311D08))
fun highlighted(text: String, matcher: Regex?, style: SpanStyle = hitStyle): AnnotatedString {
    if (matcher == null) return AnnotatedString(text)
    val source = Text.nfc(text)
    return buildAnnotatedString { append(source); matcher.findAll(source).forEach { addStyle(style, it.range.first, it.range.last + 1) } }
}

@Composable
private fun Paper(app: Diary, s: Session, find: FindState, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val read = s.mode == "read"
    val focus = s.mode == "focus"
    val matcher = remember(s.find) { Text.matcher(s.find) }
    var frame by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var place by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val scroll = s.scroll
    /** `en`, `Mi`: keeps the caret above the keyboard, or near the middle in focus mode. */
    fun follow() {
        val area = s.area ?: return
        val outer = frame?.takeIf { it.isAttached } ?: return
        val inner = place?.takeIf { it.isAttached } ?: return
        if (!area.isFocused) return
        val (top, bottom) = area.caret() ?: return
        val y = outer.localPositionOf(inner, Offset(0f, top)).y
        val end = y + bottom - top
        val height = outer.size.height
        val pad = with(density) { 14.dp.toPx() }
        val by = if (s.mode == "focus") y - height * .44f else if (end > height - pad) end - height + pad * 2 else if (y < pad / 2) y - pad else 0f
        if (abs(by) > 1) scope.launch { scroll.scrollBy(by) }
    }
    BoxWithConstraints(modifier.onGloballyPositioned { frame = it }) {
        val height = maxHeight
        LaunchedEffect(height) { follow() }
        LaunchedEffect(matcher, s.hit, find.total, read) {
            if (!read) return@LaunchedEffect
            find.title = matcher?.findAll(Text.nfc(app.title(s.note)))?.count() ?: 0
            find.extra = matcher?.let { m -> listOf(s.note.thanks, s.note.highlight, s.note.weather).sumOf { m.findAll(Text.nfc(it)).count() } } ?: 0
            val area = s.area ?: return@LaunchedEffect
            val at = s.hit - find.title
            find.body = area.find(matcher, at)
            if (matcher == null || find.total == 0) return@LaunchedEffect
            val outer = frame ?: return@LaunchedEffect
            val inner = place ?: return@LaunchedEffect
            if (at < 0) scroll.animateScrollTo(0) else if (at >= find.body.size) scroll.animateScrollTo(scroll.maxValue) else if (inner.isAttached && outer.isAttached) {
                val y = outer.localPositionOf(inner, Offset(0f, area.spanOf(find.body[at]))).y
                if (y < 20 || y > outer.size.height * .85f) scroll.animateScrollBy(y - outer.size.height * .35f)
            }
        }
        val swipe = if (!read) Modifier else Modifier.pointerInput(s) {
            var dx = 0f
            detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = { if (abs(dx) > 60.dp.toPx()) s.turn(if (dx < 0) 1 else -1) }) { _, by -> dx += by }
        }
        val art = s.art()
        val (head, foot) = tapes(art)
        Box(Modifier.fillMaxSize()) {
            // Page art overlays the bounded editor viewport. It must stay outside the
            // vertical scroller: matchParentSize() inside it is measured with the whole
            // content height, and a very long page (~268k px) cannot be represented in
            // Compose Constraints (max ~262k) — the aLongPageStaysQuick crash.
            PageDeco(art, Modifier.matchParentSize().graphicsLayer { alpha = if (focus) .26f else 1f })
            val shade = Color(0x19342512)
            Column(
                Modifier.fillMaxWidth().verticalScroll(scroll).then(swipe).heightIn(min = height).drawBehind { drawRect(Brush.horizontalGradient(0f to shade, .026f to shade.copy(alpha = 0f), .98f to shade.copy(alpha = 0f), 1f to Color(0x12342512))) }
                    .padding(horizontal = if (this@BoxWithConstraints.maxWidth > 760.dp) (this@BoxWithConstraints.maxWidth - 692.dp) / 2 else 21.dp).padding(top = if (focus) maxOf(54f, head).dp else maxOf(if (read) 24f else 20f, head).dp, bottom = maxOf(28f, foot).dp),
            ) {
                if (!focus) { PageHead(app, s, read); Labels(app, s) }
                if (read) T(highlighted(app.title(s.note), matcher), 25f, Modifier.padding(top = 4.dp, bottom = 9.dp).testTag("readtitle"), weight = 600, face = Face.HEAD, line = 1.4f) else TitleField(app, s)
                val blank = s.note.html.isEmpty() && read
                if (blank) T(app.u("এই পাতায় এখনও কিছু লেখা হয়নি।", "This page is still blank."), app.prefs.size.toFloat(), color = tone("sub"), face = Face.BODY)
                else Writing(app, s, read, Modifier.onGloballyPositioned { place = it }) { follow() }
                if (!focus) Extras(app, s, read, matcher)
                if (read) Column(Modifier.fillMaxWidth().padding(top = 28.dp)) { Hairline(); T(s.counts.joinToString(" · "), 12.5f, Modifier.fillMaxWidth().padding(top = 12.dp), color = tone("dim"), align = TextAlign.Center) }
                if (focus) Spacer(Modifier.height(height * .42f))
            }
        }
    }
}

/** `$i`: date, time of the last save, Hijri date, notebook, mood and the writing prompt. */
@Composable
private fun PageHead(app: Diary, s: Session, read: Boolean) {
    val note = s.note
    val day = app.noteDay(note)
    val face = app.face(note)
    val mood = listOf(if (note.mood != 0) app.moodName(note) else "", if (note.energy != 0) app.q(note.energy) + "/" + app.q(5) else "", note.feeling).filter { it.isNotEmpty() }.joinToString(" · ")
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            T((if (app.en) Text.weekdaysEn else Text.weekdaysBn)[Text.weekday(day)] + ", " + app.short(day), 14f, weight = 500, face = Face.SERIF, line = 1.6f)
            if (s.state == "saved") Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { Icon("clock", 14f, tone("accent")); T(if (day == app.day(note.updated)) app.time(note.updated) else app.savedLabel(note), 14f, weight = 500, color = tone("accent"), line = 1.55f) }
            if (app.prefs.hijriDate) T(Clock.hijriDate(Clock.Wall(java.time.LocalDate.parse(day).toEpochDay() * Clock.DAY), app.en, app.prefs.hijriAdjust), 13.6f, color = tone("sub"), line = 1.6f)
            if (!read) app.lib().book(note.book)?.let { Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { Icon(if (it.isPrivate) "lock" else "book", 15f, tone("sub")); T(it.name, 14f, weight = 500, color = tone("sub"), lines = 1) } }
        }
        if (read) { if (mood.isNotEmpty()) Row(Modifier.widthIn(max = 170.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { if (face != null) MoodFace(face, 17f, tone("sub")) else Icon("smile", 18f, tone("sub")); T(mood, 13.5f, weight = 500, color = tone("sub")) } }
        else Row(Modifier.widthIn(max = 150.dp).heightIn(min = 44.dp).press("mood", app.u("মন কেমন?", "How are you?")) { app.moodSheet() }, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { if (face != null) MoodFace(face, 17f, tone("accent")) else Icon("smile", 18f, tone("accent")); T(mood.ifEmpty { app.u("মন কেমন?", "How are you?") }, 13.5f, weight = 500, color = tone("accent"), lines = 2) }
    }
    if (!read) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val prompt = if (note.prompt >= 0) note.prompt else app.promptOf(day)
        Tool("shuffle", "shuffle", app.u("অন্য প্রশ্ন", "Another prompt"), color = tone("accent")) { s.quietly { it.copy(prompt = (prompt + 1) % com.themuhammad.dinlipi.generated.Generated.PROMPTS) } }
        Box(Modifier.weight(1f).heightIn(min = 44.dp).press("usePrompt", app.prompt(prompt), shrink = false) { s.area?.insertHtml("<blockquote>${Sanitize.escape(app.prompt(prompt))}</blockquote><p><br></p>") }, contentAlignment = Alignment.CenterStart) { T(app.prompt(prompt), 14.5f, color = tone("sub"), face = Face.SERIF, italic = true, line = 1.55f) }
    }
    Hairline(Modifier.padding(top = 11.dp, bottom = 15.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Labels(app: Diary, s: Session) {
    val tags = s.note.tags.mapNotNull { app.lib().tag(it) }
    if (tags.isEmpty() && s.note.label.isEmpty()) return
    FlowRow(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(10.dp)) {
        tags.forEach { Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { TagDot(it.color); T(it.name, 13.5f, color = tone("sub")) } }
        if (s.note.label.isNotEmpty()) TagDot(s.note.label, Modifier.align(Alignment.CenterVertically))
    }
}

@Composable
private fun TitleField(app: Diary, s: Session) {
    val label = app.u("শিরোনাম", "Title")
    val focus = remember { FocusRequester() }
    LaunchedEffect(s) { if (s.wantsTitle) { s.wantsTitle = false; try { focus.requestFocus() } catch (_: IllegalStateException) { /* Already left. */ } } }
    Selectable {
        BasicTextField(
            s.title, { next -> val clean = if ('\n' in next.text) next.copy(text = next.text.replace("\n", " ")) else next; if (clean.text.length <= 300) { val changed = clean.text != s.title.text; s.title = clean; if (changed) s.touch() } },
            Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 9.dp).focusRequester(focus).testTag("noteTitle").semantics { contentDescription = label },
            textStyle = styleOf(25f, 600, face = Face.HEAD, line = 1.4f), cursorBrush = SolidColor(tone("accent")),
            keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { s.area?.requestFocus() }),
        ) { inner -> Box { if (s.title.text.isEmpty()) T(label, 25f, weight = 600, color = tone("dim"), face = Face.HEAD, line = 1.4f); inner() } }
    }
}

/** The native writing area inside the page. */
@Composable
private fun Writing(app: Diary, s: Session, read: Boolean, modifier: Modifier, follow: () -> Unit) {
    val t = LocalTokens.current
    val fonts = LocalFonts.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    val size = app.prefs.size.toFloat()
    val leading = Math.round(size * app.prefs.spacing.toFloat()).toFloat()
    val latest by rememberUpdatedState(follow)
    AndroidView(
        factory = { context ->
            RichArea(context).apply {
                s.area = this
                setMode(read)
                val wanted = HashSet<String>()
                pictures = { id ->
                    com.themuhammad.dinlipi.ui.Pictures.cached("photo:$id@1440") ?: run {
                        val photo = app.library?.photos?.get(id)
                        if (photo != null && wanted.add(id)) scope.launch { if (withContext(Dispatchers.IO) { com.themuhammad.dinlipi.ui.Pictures.photo(id, photo, 1440) } != null) picturesChanged() }
                        null
                    }
                }
                onEdit = { s.touch() }
                // A new Set instance is reported on every caret move; only touch Compose state
                // when the active tool set actually changes, so plain typing does not recompose
                // the whole formatting strip on each keystroke of a long page.
                onTools = { if (s.active != it) s.active = it }
                onCaret = { latest() }
                onPicture = { image, at -> app.viewer(image, at) }
                onLink = { app.platform?.browse(it) }
                onTick = { app.buzz(13) }
                onUndo = { s.travel(it) }
                contentDescription = app.u("এখানে লিখুন...", "Write here...")
            }
        },
        modifier = modifier.fillMaxWidth().heightIn(min = if (read) 60.dp else (leading * 8).dp).testTag("writing"),
        update = { area ->
            val (face, box) = fonts.writing(app.prefs.font, app.en)
            area.captionFace = fonts.serifFace(app.en)
            area.setType(face, size, leading, box.ascent, box.descent)
            area.paint {
                ink = t.argb("ink"); sub = t.argb("sub"); dim = t.argb("dim"); accent = t.argb("accent"); onAccent = t.argb("on-accent"); line = t.argb("line"); rule = t.argb("rule"); gold = t.argb("gold"); paper = t.argb("paper"); wash = t.argb("wash")
                pens = mapOf(0x783219 to t.argb("umber"), 0x7a5514 to t.argb("ochre"), 0x2d523c to t.argb("forest"), 0x1d4d5e to t.argb("azure"), 0x483a6b to t.argb("violet"), 0x7d2c42 to t.argb("rose"))
            }
            area.ruled = app.prefs.paper
            area.hintText = app.u("এখানে লিখুন...", "Write here...")
            val margin = if (app.prefs.paper == "margin" && !read) (16 * density).toInt() else 0
            if (area.paddingLeft != margin) area.setPadding(margin, area.paddingTop, area.paddingRight, area.paddingBottom)
            if (area.tag != s) { area.tag = s; area.load(s.note.html, if (read) 0 else -1) }
        },
    )
}

/** `ou`: gratitude, highlight and weather. */
@Composable
private fun Extras(app: Diary, s: Session, read: Boolean, matcher: Regex?) {
    val labels = listOf(app.u("আজ যা নিয়ে কৃতজ্ঞ", "Grateful for"), app.u("দিনের সেরা মুহূর্ত", "Highlight of the day"), app.u("আবহাওয়া ও স্থান", "Weather and place"))
    if (read) {
        for ((label, value) in labels.zip(listOf(s.note.thanks, s.note.highlight, s.note.weather))) if (value.isNotEmpty()) Column(Modifier.padding(top = 20.dp)) { Hairline(); T(label, 17f, Modifier.padding(top = 16.dp), weight = 600); T(highlighted(value, matcher), app.prefs.size.toFloat(), face = Face.BODY, line = app.prefs.spacing.toFloat()) }
        return
    }
    Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
        Hairline()
        val title = app.u("কৃতজ্ঞতা, সেরা মুহূর্ত ও আবহাওয়া", "Gratitude, highlight and weather")
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).press("extras", title, shrink = false) { s.extrasOpen = !s.extrasOpen }, Arrangement.SpaceBetween, Alignment.CenterVertically) { T(title, 14.5f, weight = 500, color = tone("accent")); Chevron(s.extrasOpen, 16f, tone("accent")) }
        if (s.extrasOpen) {
            TextInput("thanks", labels[0], s.thanks, { s.thanks = it; s.touch() }, rows = 2, face = Face.BODY)
            TextInput("highlight", labels[1], s.highlight, { s.highlight = it; s.touch() }, rows = 2, face = Face.BODY)
            TextInput("weather", labels[2], s.weather, { s.weather = it; s.touch() }, limit = 160)
        }
    }
}
