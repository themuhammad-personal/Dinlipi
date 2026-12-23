package com.themuhammad.dinlipi.ui.kit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.themuhammad.dinlipi.app.Diary
import com.themuhammad.dinlipi.generated.Generated
import com.themuhammad.dinlipi.ui.theme.*

// The shared pieces of base.css and index.css: text, icons, buttons, rows and form fields.
// All sizes are CSS px; the root sets fontScale to 1 so that 1.sp is 1 CSS px too.

val LocalDiary = staticCompositionLocalOf<Diary> { error("Diary is not provided") }

@Composable fun tone(name: String): Color = LocalTokens.current.color(name)

enum class Face { UI, HEAD, SERIF, BODY, MARK }

@Composable
fun faceOf(face: Face, weight: Int = 400, italic: Boolean = false): FontFamily {
    val fonts = LocalFonts.current
    val app = LocalDiary.current
    val en = app.en
    val typeface = when (face) {
        Face.UI -> fonts.uiFace(en)
        Face.HEAD -> fonts.headlineFace(en)
        Face.SERIF -> fonts.serifFace(en)
        Face.BODY -> fonts.writing(app.prefs.font, en).first
        Face.MARK -> fonts.kothakoliFace
    }
    return fonts.at(typeface, weight, italic)
}

/** `nameplate()`: the name of the app inside a sentence, in the lettering of the masthead. */
@Composable
fun nameplate(text: String): AnnotatedString {
    val name = if (LocalDiary.current.en) "Dinlipi" else "দিনলিপি"
    val at = text.indexOf(name)
    val style = androidx.compose.ui.text.SpanStyle(fontFamily = faceOf(Face.MARK), fontSize = 1.18.em)
    return if (at < 0) AnnotatedString(text) else AnnotatedString(text, listOf(AnnotatedString.Range(style, at, at + name.length)))
}

@Composable
fun styleOf(size: Float, weight: Int = 400, color: Color = tone("ink"), face: Face = Face.UI, line: Float = 1.5f, align: TextAlign = TextAlign.Start, italic: Boolean = false) = TextStyle(
    color = color, fontSize = size.sp, fontFamily = faceOf(face, weight, italic), fontWeight = FontWeight(weight), fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
    lineHeight = (size * line).sp, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    platformStyle = PlatformTextStyle(includeFontPadding = false), textAlign = align, localeList = LocaleList(LocalLanguage.current),
)

@Composable
fun T(
    text: CharSequence, size: Float, modifier: Modifier = Modifier, weight: Int = 400, color: Color = tone("ink"), face: Face = Face.UI,
    line: Float = 1.5f, lines: Int = Int.MAX_VALUE, align: TextAlign = TextAlign.Start, italic: Boolean = false,
) = BasicText(text as? AnnotatedString ?: AnnotatedString(text.toString()), modifier, styleOf(size, weight, color, face, line, align, italic), overflow = TextOverflow.Ellipsis, maxLines = lines)

/** `wt()`: a 24x24 line icon. */
@Composable
fun Icon(name: String, size: Float = 22f, color: Color = tone("ink"), modifier: Modifier = Modifier, filled: Boolean = false, stroke: Float = if (name == "more") 3.4f else if (name == "bold") 2.5f else 1.65f) {
    Canvas(modifier.size(size.dp)) {
        val k = this.size.minDimension / 24f
        scale(k, k, Offset.Zero) {
            val path = Paths.get(Generated.ICONS[name] ?: Generated.ICONS.getValue("page"))
            if (filled) drawPath(path, color)
            drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** `Qi()`: a mood face. */
@Composable
fun MoodFace(face: Generated.Face, size: Float, color: Color = tone("ink"), modifier: Modifier = Modifier) {
    Canvas(modifier.size(size.dp)) {
        val k = this.size.minDimension / 24f
        scale(k, k, Offset.Zero) {
            val stroke = Stroke(1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(Paths.get(Paths.circle(12f, 12f, 9.5f)), color, style = stroke)
            face.lines.forEach { drawPath(Paths.get(it), color, style = stroke) }
            face.dots.forEach { drawPath(Paths.get(it), color, alpha = .4f) }
        }
    }
}

/** Every control goes through here: press feedback, vibration, the idle clock and a tag named after `data-act`. */
fun Modifier.press(
    act: String, label: String? = null, shape: Shape = RoundedCornerShape(8.dp), enabled: Boolean = true, soft: Boolean = true, shrink: Boolean = true,
    onLong: (() -> Unit)? = null, onClick: () -> Unit,
): Modifier = composed {
    val app = LocalDiary.current
    val source = remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (down && shrink) .97f else 1f, tween(120), label = "press")
    val wash = tone("soft")
    graphicsLayer { scaleX = scale; scaleY = scale }
        .then(if (soft) Modifier.drawBehind { if (down) drawRoundRect(wash, cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx())) } else Modifier)
        .combinedClickable(source, null, enabled, label, Role.Button, onLongClick = onLong?.let { { app.touch(); it() } }) { app.touch(); app.buzz(); onClick() }
        .semantics { if (label != null) contentDescription = label }
        .testTag(act)
        .alpha(if (enabled) 1f else .42f)
}

/** `Ht()`: a 44px icon button. */
@Composable
fun Tool(act: String, icon: String, label: String, on: Boolean = false, color: Color = if (on) tone("accent") else tone("ink"), size: Float = 22f, enabled: Boolean = true, filled: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.size(44.dp).then(if (on) Modifier.background(tone("soft"), RoundedCornerShape(8.dp)) else Modifier).press(act, label, enabled = enabled, onClick = onClick).semantics { if (on) selected = true }, contentAlignment = Alignment.Center) {
        Icon(icon, size, color, filled = filled)
    }
}

/** `.act`: a text button with an icon before or after it. */
@Composable
fun Act(act: String, label: String, icon: String = "", after: String = "", color: Color = tone("accent"), size: Float = 15f, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier.heightIn(min = 44.dp).widthIn(min = 44.dp).press(act, label, onClick = onClick).padding(horizontal = 2.dp), Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        if (icon.isNotEmpty()) Icon(icon, 19f, color, stroke = 1.8f)
        T(label, size, weight = 600, color = color, line = 1.35f, lines = 1)
        if (after.isNotEmpty()) Icon(after, 16f, color, stroke = 2f)
    }
}

/** `.primary`. */
@Composable
fun Primary(act: String, label: String, icon: String = "", modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    val ink = tone("button-ink")
    Row(
        modifier.heightIn(min = 46.dp).press(act, label, shape, enabled, soft = false, onClick = onClick).background(tone("btn"), shape)
            .drawBehind { drawRect(Color(0x33FFE8C2), Offset(4.dp.toPx(), 0f), Size(this.size.width - 8.dp.toPx(), 1.dp.toPx())) }.padding(horizontal = 18.dp, vertical = 10.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        if (icon.isNotEmpty()) Icon(icon, 19f, ink)
        T(label, 15.5f, weight = 600, color = ink, line = 1.35f, align = TextAlign.Center)
    }
}

/** `.secondary` and, without a border, `.plainbtn`. */
@Composable
fun Secondary(act: String, label: String, icon: String = "", modifier: Modifier = Modifier, danger: Boolean = false, bare: Boolean = false, size: Float = 15f, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    val color = if (danger) tone("red") else if (bare) tone("sub") else tone("accent2")
    Row(
        modifier.heightIn(min = 44.dp).then(if (bare) Modifier else Modifier.background(tone("soft"), shape).border(1.dp, tone("line"), shape)).press(act, label, shape, onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp),
        Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        if (icon.isNotEmpty()) Icon(icon, 18f, color)
        T(label, size, weight = 600, color = color, line = 1.35f, align = TextAlign.Center)
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    val line = tone("line")
    Box(modifier.fillMaxWidth().height(1.dp).background(line))
}

/** `.hairline`: the ornament beside a section title. */
@Composable
fun Flourish(modifier: Modifier = Modifier, flip: Boolean = false) {
    val gold = tone("gold")
    val edge = tone("edge-gold")
    val line = tone("line")
    Canvas(modifier.height(5.dp)) {
        val y = size.height / 2
        val colors = arrayOf(0f to edge, .8f to line, 1f to Color.Transparent)
        drawRect(Brush.horizontalGradient(*colors, startX = if (flip) size.width else 0f, endX = if (flip) 0f else size.width), Offset(0f, y - .5.dp.toPx()), Size(size.width, 1.dp.toPx()))
        val x = if (flip) size.width else 0f
        val r = 2.6.dp.toPx()
        drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(x, y - r); lineTo(x + r, y); lineTo(x, y + r); lineTo(x - r, y); close() }, gold, alpha = .62f)
    }
}

/** `te()`: a row of a sheet or a settings list. */
@Composable
fun SRow(act: String, icon: String, label: String, info: String = "", danger: Boolean = false, leading: (@Composable () -> Unit)? = null, last: Boolean = false, onClick: () -> Unit) {
    val line = tone("line")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 53.dp).press(act, label, shrink = false, onClick = onClick).drawBehind { if (!last) drawRect(line, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }.padding(horizontal = 2.dp, vertical = 6.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        if (leading != null) leading() else Icon(icon, 21f, if (danger) tone("red") else tone("accent"))
        T(label, 16f, Modifier.weight(1f), color = if (danger) tone("red") else tone("ink"), line = 1.45f)
        if (info.isNotEmpty()) T(info, 15f, color = tone("accent"), lines = 1)
        Icon("right", 17f, tone("dim"))
    }
}

@Composable
fun Notice(text: CharSequence, danger: Boolean = false, modifier: Modifier = Modifier) = T(text, 14f, modifier.padding(top = 8.dp, bottom = 10.dp), color = if (danger) tone("red") else tone("sub"), line = 1.65f)

@Composable
fun ChooseLabel(text: String, modifier: Modifier = Modifier) = T(text, 15.5f, modifier.padding(top = 14.dp, bottom = 6.dp), weight = 600, color = tone("sub"))

/** `.toggle` with its row. */
@Composable
fun ToggleRow(act: String, label: String, value: Boolean, note: String = "", onChange: (Boolean) -> Unit) {
    val line = tone("line")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 53.dp).press(act, label, shrink = false, soft = false) { onChange(!value) }.semantics { toggleableState = androidx.compose.ui.state.ToggleableState(value) }
            .drawBehind { drawRect(line, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }.padding(horizontal = 2.dp, vertical = 7.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) { T(label, 16f, line = 1.45f); if (note.isNotEmpty()) T(note, 13.5f, color = tone("sub"), line = 1.4f) }
        Switch(value)
    }
}

@Composable
private fun Switch(value: Boolean) {
    val at by animateFloatAsState(if (value) 1f else 0f, tween(180), label = "switch")
    val ink = tone("ink")
    val paper = tone("paper")
    val track = if (value) tone("accent") else tone("soft")
    val knob = if (value) tone("on-accent") else mixSrgb(paper, ink, .7f)
    val rim = if (value) tone("accent") else mixSrgb(paper, ink, .45f)
    Box(Modifier.size(44.dp, 26.dp).background(track, CircleShape).border(1.dp, rim, CircleShape)) {
        Box(Modifier.offset(x = (3 + 18 * at).dp, y = 3.dp).size(20.dp).background(knob, CircleShape))
    }
}

/** `el()`: a checkbox row. */
@Composable
fun CheckRow(act: String, label: String, value: Boolean, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    Row(modifier.fillMaxWidth().heightIn(min = 44.dp).press(act, label, soft = false, shrink = false) { onChange(!value) }.semantics { toggleableState = androidx.compose.ui.state.ToggleableState(value) }, Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        val accent = tone("accent")
        val on = tone("on-accent")
        val dim = tone("dim")
        val shape = RoundedCornerShape(3.dp)
        Box(Modifier.size(18.dp).background(if (value) accent else tone("paper"), shape).border(1.dp, if (value) accent else dim, shape), contentAlignment = Alignment.Center) { if (value) Icon("check", 14f, on, stroke = 3f) }
        T(label, 15f, Modifier.weight(1f), line = 1.4f)
    }
}

// ---- fields ----

@Composable
fun FieldLabel(text: String) = T(text, 15.5f, Modifier.padding(bottom = 5.dp), weight = 500, color = tone("sub"))

@Composable
private fun Modifier.fieldBox(focused: Boolean): Modifier {
    val shape = RoundedCornerShape(8.dp)
    val accent = tone("accent")
    return this.then(if (focused) Modifier.border(3.dp, accent.copy(alpha = .22f), RoundedCornerShape(10.dp)) else Modifier).padding(2.dp).clip(shape).background(tone("paper")).border(1.dp, if (focused) accent else tone("line"), shape)
}

/** `Zt()` and `pi()`: a labelled text field. */
@Composable
fun TextInput(
    tag: String, label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, hint: String = "", rows: Int = 1, limit: Int = Int.MAX_VALUE,
    password: Boolean = false, digits: Boolean = false, web: Boolean = false, autofocus: Boolean = false, face: Face = Face.UI, readOnly: Boolean = false, onDone: (() -> Unit)? = null,
) {
    val app = LocalDiary.current
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    Column(modifier.padding(vertical = 8.dp)) {
        if (label.isNotEmpty()) FieldLabel(label)
        Selectable {
            BasicTextField(
                value, { app.touch(); onChange(it.take(limit)) },
                Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { focused = it.isFocused }.testTag(tag).semantics { contentDescription = label },
                textStyle = styleOf(16f, face = face, line = 1.5f), singleLine = rows == 1, minLines = rows, maxLines = if (rows == 1) 1 else 12, readOnly = readOnly,
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    capitalization = if (password || web) KeyboardCapitalization.None else KeyboardCapitalization.Sentences,
                    keyboardType = if (digits && password) KeyboardType.NumberPassword else if (digits) KeyboardType.Number else if (password) KeyboardType.Password else if (web) KeyboardType.Uri else KeyboardType.Text,
                    imeAction = if (rows > 1) ImeAction.Default else if (onDone != null) ImeAction.Done else ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
                cursorBrush = SolidColor(tone("accent")),
            ) { inner ->
                Box(Modifier.fieldBox(focused).heightIn(min = if (rows == 1) 44.dp else 84.dp).padding(horizontal = 12.dp, vertical = 9.dp), contentAlignment = if (rows == 1) Alignment.CenterStart else Alignment.TopStart) {
                    if (value.isEmpty() && hint.isNotEmpty()) T(hint, 16f, color = tone("dim"), lines = 1)
                    inner()
                }
            }
        }
    }
    if (autofocus) LaunchedEffect(Unit) { try { focus.requestFocus() } catch (_: IllegalStateException) { /* Already gone. */ } }
}

/** Selection handles and highlight in the accent colour. */
@Composable
fun Selectable(content: @Composable () -> Unit) {
    val accent = tone("accent")
    CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(accent, accent.copy(alpha = .24f)), content = content)
}

/** A field that opens a sheet: `select`, date and time inputs. */
@Composable
fun PickField(act: String, label: String, value: String, icon: String = "down", modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.padding(vertical = 8.dp)) {
        FieldLabel(label)
        Row(Modifier.fillMaxWidth().fieldBox(false).press(act, "$label: $value", onClick = onClick).heightIn(min = 44.dp).padding(horizontal = 11.dp, vertical = 8.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
            T(value, 16f, Modifier.weight(1f), lines = 1)
            Icon(icon, 18f, tone("accent"))
        }
    }
}

/** `We()`: a settings row with the chosen value at its end. */
@Composable
fun PickRow(act: String, label: String, value: String, onClick: () -> Unit) {
    val line = tone("line")
    Row(Modifier.fillMaxWidth().heightIn(min = 53.dp).press(act, "$label: $value", shrink = false, onClick = onClick).drawBehind { drawRect(line, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }.padding(horizontal = 2.dp, vertical = 7.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        T(label, 15.5f, Modifier.weight(1f), line = 1.45f)
        T(value, 14.5f, Modifier.widthIn(max = 190.dp), weight = 500, color = tone("accent"), align = TextAlign.End, line = 1.35f)
        Icon("down", 15f, tone("accent"))
    }
}

/** `ki()`: a range with its value. */
@Composable
fun SliderRow(tag: String, label: String, value: Double, from: Double, to: Double, step: Double, shown: (Double) -> String, compact: Boolean = false, onEnd: () -> Unit = {}, onChange: (Double) -> Unit) {
    val line = tone("line")
    Row(Modifier.fillMaxWidth().heightIn(min = if (compact) 44.dp else 53.dp).drawBehind { if (!compact) drawRect(line, Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }.padding(horizontal = 2.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        T(label, if (compact) 14f else 15.5f, if (compact) Modifier.width(92.dp) else Modifier.weight(1f), color = if (compact) tone("sub") else tone("ink"), line = 1.4f)
        Range(tag, label, value, from, to, step, if (compact) Modifier.weight(1f) else Modifier.width(150.dp), onEnd, onChange)
        T(shown(value), 13.5f, Modifier.width(42.dp), color = tone("accent"), align = TextAlign.End)
    }
}

@Composable
fun Range(tag: String, label: String, value: Double, from: Double, to: Double, step: Double, modifier: Modifier, onEnd: () -> Unit, onChange: (Double) -> Unit) {
    val app = LocalDiary.current
    val accent = tone("accent")
    val rail = mixSrgb(tone("paper"), tone("ink"), .28f)
    val change by rememberUpdatedState(onChange)
    val end by rememberUpdatedState(onEnd)
    fun snap(x: Float, width: Int, pad: Float): Double {
        val raw = from + ((x - pad) / (width - 2 * pad)).coerceIn(0f, 1f) * (to - from)
        return (from + Math.round((raw - from) / step) * step).coerceIn(from, to).let { Math.round(it * 1000) / 1000.0 }
    }
    Canvas(
        modifier.height(44.dp).testTag(tag).semantics { contentDescription = label; progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), from.toFloat()..to.toFloat()); setProgress { change(it.toDouble().coerceIn(from, to)); end(); true } }
            .pointerInputRange({ x, w, pad -> app.touch(); change(snap(x, w, pad)) }) { end() },
    ) {
        val pad = 9.dp.toPx()
        val y = size.height / 2
        val x = pad + ((value - from) / (to - from)).toFloat().coerceIn(0f, 1f) * (size.width - 2 * pad)
        drawLine(rail, Offset(pad, y), Offset(size.width - pad, y), 4.dp.toPx(), StrokeCap.Round)
        drawLine(accent, Offset(pad, y), Offset(x, y), 4.dp.toPx(), StrokeCap.Round)
        drawCircle(accent, 8.dp.toPx(), Offset(x, y))
    }
}

/** `Wl()`: a radio choice drawn as a word. */
@Composable
fun Choice(act: String, label: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(6.dp)
    Box(modifier.heightIn(min = 44.dp).widthIn(min = 44.dp).press(act, label, soft = false, onClick = onClick).semantics { selected = on }.padding(4.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.then(if (on) Modifier.background(tone("soft"), shape).border(1.5.dp, tone("accent"), shape) else Modifier).heightIn(min = 34.dp).padding(horizontal = 8.dp, vertical = 5.dp), contentAlignment = Alignment.Center) { T(label, 15f) }
    }
}

/** `.swatch`. */
@Composable
fun Swatch(act: String, label: String, color: Color, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val accent = tone("accent")
    Box(modifier.size(44.dp).press(act, label, soft = false, onClick = onClick).semantics { selected = on }, contentAlignment = Alignment.Center) {
        if (on) Box(Modifier.size(39.dp).border(2.dp, accent, CircleShape))
        Box(Modifier.size(30.dp).background(color, CircleShape).border(1.dp, Color(0x40301E0C), CircleShape))
    }
}

/** The arrow of a chapter or of the extra fields, turned when open. */
@Composable
fun Chevron(open: Boolean, size: Float = 18f, color: Color = tone("dim")) {
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(220), label = "chevron")
    Icon("down", size, color, Modifier.rotate(turn))
}
