package com.themuhammad.dinlipi.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.themuhammad.dinlipi.data.Deco
import com.themuhammad.dinlipi.data.Obj
import com.themuhammad.dinlipi.data.Sanitize
import com.themuhammad.dinlipi.generated.Generated
import com.themuhammad.dinlipi.ui.*
import com.themuhammad.dinlipi.ui.kit.*
import com.themuhammad.dinlipi.ui.theme.CssLinearGradient
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** `iu()`: name, icon, Bengali and English label of every formatting tool, in toolbar order. */
class FormatTool(val id: String, val icon: String, val bn: String, val en: String)
val formatTools = listOf(
    FormatTool("undo", "undo", "পেছান", "Undo"), FormatTool("redo", "redo", "এগোন", "Redo"),
    FormatTool("image", "image", "ছবি", "Photo"), FormatTool("todo", "todo", "চেকলিস্ট", "Checklist"),
    FormatTool("bold", "bold", "মোটা", "Bold"), FormatTool("italic", "italic", "বাঁকা", "Italic"), FormatTool("underline", "underline", "নিচে দাগ", "Underline"), FormatTool("strikeThrough", "strikeThrough", "কেটে দিন", "Strike"),
    FormatTool("paragraph", "para", "সাধারণ অনুচ্ছেদ", "Paragraph"), FormatTool("removeFormat", "x", "বিন্যাস মুছুন", "Clear style"),
    FormatTool("highlight", "high", "হাইলাইট", "Highlight"), FormatTool("color", "ink", "কালির রং", "Ink color"),
    FormatTool("h1", "h1", "শিরোনাম ১", "Heading 1"), FormatTool("h2", "h2", "শিরোনাম ২", "Heading 2"), FormatTool("h3", "h3", "শিরোনাম ৩", "Heading 3"), FormatTool("quote", "quote", "উদ্ধৃতি", "Quote"),
    FormatTool("insertUnorderedList", "list", "তালিকা", "Bullets"), FormatTool("insertOrderedList", "numbers", "নম্বর", "Numbered"), FormatTool("divider", "divider", "বিভাজক", "Divider"), FormatTool("link", "link", "লিংক", "Link"),
    FormatTool("justifyLeft", "align", "বাঁ দিকে", "Left"), FormatTool("justifyCenter", "center", "মাঝে", "Center"), FormatTool("justifyRight", "end", "ডান দিকে", "Right"),
    FormatTool("sticky", "sticky", "স্টিকি নোট", "Sticky note"), FormatTool("clip", "clip", "পেপার-ক্লিপ", "Paper clip"), FormatTool("washi", "washi", "ওয়াশি-টেপ", "Washi tape"),
    FormatTool("outdent", "outdent", "ভেতর থেকে বের করুন", "Outdent"), FormatTool("indent", "indent", "ভেতরে সরান", "Indent"),
)
val toolGroups = listOf(0 to 2, 2 to 4, 4 to 8, 8 to 10, 10 to 12, 12 to 16, 16 to 20, 20 to 23, 23 to 26, 26 to 28)

/** `an`: runs a tool on the open page. */
fun Diary.format(id: String) {
    val s = editor ?: return
    if (s.mode == "read") return
    val area = s.area
    when (id) {
        "undo" -> s.travel(-1)
        "redo" -> s.travel(1)
        "image" -> photoSheet()
        "color", "highlight" -> penSheet(id == "highlight")
        "link" -> linkSheet()
        "divider" -> area?.insertHtml("<hr><p><br></p>")
        "washi" -> { s.washi = (s.washi + 1) % 5; area?.insertHtml("<hr data-deco=\"washi-${listOf("pink", "mint", "sky", "sun", "lilac")[s.washi]}\"><p><br></p>") }
        else -> area?.format(id)
    }
}

fun Diary.formatsSheet() = sheet(Sheet(u("লেখার সরঞ্জাম", "Formatting tools")) {
    val s = editor
    Column(Modifier.padding(vertical = 10.dp), Arrangement.spacedBy(7.dp)) {
        formatTools.chunked(4).forEach { row -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) {
            row.forEach { tool -> GridTool("format:${tool.id}", tool.icon, u(tool.bn, tool.en), Modifier.weight(1f), on = s != null && tool.id in s.active, enabled = when (tool.id) { "undo" -> s?.canUndo == true; "redo" -> s?.canRedo == true; else -> true }) { closeSheets(); format(tool.id) } }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        } }
    }
})

/** `.fmt`. */
@Composable
private fun GridTool(act: String, icon: String, label: String, modifier: Modifier, on: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(9.dp)
    Column(
        modifier.heightIn(min = 70.dp).press(act, label, enabled = enabled, onClick = onClick).background(if (on) tone("soft") else Color.Transparent, shape).border(1.dp, if (on) tone("accent") else tone("line"), shape).padding(horizontal = 3.dp, vertical = 9.dp).semantics { selected = on },
        Arrangement.spacedBy(5.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) { Icon(icon, 22f, tone("accent")); T(label, 13f, align = TextAlign.Center, line = 1.4f, lines = 2) }
}

fun Diary.penSheet(highlight: Boolean) {
    val area = editor?.area ?: return
    val colors = if (highlight) listOf("#e6cf95", "#dfb3a2", "#bfd1b0", "#b5ccd4", "#ccc0d6", "#dbb9c1") else listOf("#783219", "#7a5514", "#2d523c", "#1d4d5e", "#483a6b", "#7d2c42")
    val names = listOf("umber", "ochre", "forest", "azure", "violet", "rose")
    val chosen = mutableStateOf(colors[0])
    sheet(Sheet(if (highlight) u("হাইলাইট", "Highlight") else u("কালির রং", "Ink color"), submit = u("প্রয়োগ করুন", "Apply"), onSubmit = {
        closeSheets()
        area.pen(chosen.value.ifEmpty { null }?.let { if (highlight) rgb(it) else it }, highlight)
        false
    }) {
        Row(Modifier.padding(vertical = 8.dp), Arrangement.spacedBy(4.dp)) { colors.forEachIndexed { i, c -> Swatch("tone:$i", u("রং ", "Color ") + q(i + 1), if (highlight) hex(c) else tone(names[i]), chosen.value == c) { chosen.value = c } } }
        Choice("tone:clear", u("আগের মতো", "Default"), chosen.value.isEmpty()) { chosen.value = "" }
    })
}
/** Highlights are stored the way a browser writes them: rgb(230, 207, 149). */
private fun rgb(hex: String): String { val c = android.graphics.Color.parseColor(hex); return "rgb(${c shr 16 and 255}, ${c shr 8 and 255}, ${c and 255})" }

fun Diary.linkSheet() {
    val area = editor?.area ?: return
    val old = area.link()
    val url = mutableStateOf(old?.first ?: "")
    val label = mutableStateOf(old?.second ?: area.chosen())
    sheet(Sheet(if (old != null) u("লিংক সম্পাদনা", "Edit link") else u("লিংক যোগ করুন", "Add link"), submit = u("যোগ করুন", "Insert"), onSubmit = { s ->
        val href = Sanitize.link(url.value.trim())
        if (href.isEmpty()) s.fail(u("সঠিক ওয়েব ঠিকানা দিন।", "Enter a valid web address.")) else { closeSheets(); area.setLink(old?.third, href, label.value.ifBlank { href }); false }
    }) {
        TextInput("url", u("ওয়েব ঠিকানা", "Web address"), url.value, { url.value = it }, hint = "https://", web = true, autofocus = true)
        TextInput("label", u("লেখা", "Link text"), label.value, { label.value = it })
        if (old != null) Act("unlink", u("লিংক সরান", "Remove link"), "trash", color = tone("red")) { closeSheets(); area.setLink(old.third, null, old.second) }
    })
}

// ---- photos ----
fun Diary.photoSheet() = sheet(Sheet(u("ছবি যোগ করুন", "Add photo")) {
    SRow("photoChoose:gallery", "image", u("গ্যালারি", "Photo library")) { closeSheets(); platform?.pickPhoto(false) { takePhoto(it) } }
    SRow("photoChoose:camera", "camera", u("ক্যামেরা", "Camera"), last = true) { closeSheets(); platform?.pickPhoto(true) { takePhoto(it) } }
})

fun Diary.takePhoto(uri: Uri) {
    val session = editor ?: return
    if (session.mode == "read") return
    session.commit()
    say(u("ছবি ছোট করা হচ্ছে...", "Resizing photo..."), 1000)
    scope.launch {
        val data = withContext(Dispatchers.IO) { shrink(uri) }
        if (editor !== session || locked) return@launch
        if (data == null) { say(u("ছবিটি নেওয়া যায়নি। অন্য ছবি বাছুন।", "Could not load this photo. Try another image.")); return@launch }
        val caption = mutableStateOf("")
        sheet(Sheet(u("ছবি যোগ করুন", "Add a photo"), submit = u("যোগ করুন", "Insert"), onSubmit = { closeSheets(); session.insertPhoto(data.first, caption.value.trim()); false }) {
            Image(data.second.asImageBitmap(), null, Modifier.fillMaxWidth().heightIn(max = 280.dp), contentScale = ContentScale.Fit)
            TextInput("caption", u("ছবির কথা (ঐচ্ছিক)", "Caption (optional)"), caption.value, { caption.value = it }, limit = 300)
        })
    }
}

/** `fu`: at most 1440 px, JPEG 0.77 on paper colour, upright whatever the camera wrote in EXIF. */
private fun Diary.shrink(uri: Uri): Pair<String, Bitmap>? = try {
    val source = ImageDecoder.createSource(resolver, uri)
    val picture = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        val k = minOf(1f, 1440f / max(info.size.width, info.size.height))
        decoder.setTargetSize(max(1, (info.size.width * k).roundToInt()), max(1, (info.size.height * k).roundToInt()))
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
    val flat = Bitmap.createBitmap(picture.width, picture.height, Bitmap.Config.ARGB_8888)
    Canvas(flat).apply { drawColor(0xFFFFFCF4.toInt()); drawBitmap(picture, 0f, 0f, null) }
    val out = ByteArrayOutputStream()
    flat.compress(Bitmap.CompressFormat.JPEG, 77, out)
    "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) to flat
} catch (_: Exception) { null }

/** `Tr`: a photo on the whole screen. */
fun Diary.viewer(image: Obj.Image, at: Int) {
    val session = editor ?: return
    val photo = lib().photos[image.photo] ?: return
    sheet(Sheet(u("ছবি", "Photo"), bare = true) {
        var scale by remember { mutableFloatStateOf(1f) }
        var shift by remember { mutableStateOf(Offset.Zero) }
        val state = rememberTransformableState { zoom, pan, _ -> scale = (scale * zoom).coerceIn(1f, 5f); shift = if (scale == 1f) Offset.Zero else shift + pan * scale }
        val bitmap = rememberPhoto(image.photo, photo, 2000)
        Column(Modifier.fillMaxSize().background(Color(0xF50F0A07)).systemBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
            val pale = Color(0xFFF4E6CF)
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Tool("close", "x", u("বন্ধ করুন", "Close"), color = pale) { dismiss() }
                if (session.mode != "read") Row {
                    Tool("caption", "pen", u("ছবির কথা বদলান", "Edit caption"), color = pale) {
                        val text = mutableStateOf(image.caption ?: "")
                        sheet(Sheet(u("ছবির কথা", "Caption"), submit = u("সেভ করুন", "Save"), onSubmit = { session.area?.setCaption(at, text.value.trim()); session.commit(); true }) { TextInput("caption", u("বিবরণ", "Description"), text.value, { text.value = it }, limit = 300, autofocus = true) })
                    }
                    Tool("removeImg", "trash", u("ছবি সরান", "Remove photo"), color = pale) { closeSheets(); session.area?.removePicture(at); session.commit() }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth().transformable(state).press("zoom", soft = false, shrink = false) { if (scale > 1f) { scale = 1f; shift = Offset.Zero } else scale = 1.9f }, contentAlignment = Alignment.Center) {
                if (bitmap != null) Image(bitmap, image.alt, Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = shift.x; translationY = shift.y }, contentScale = ContentScale.Fit)
            }
            if (!image.caption.isNullOrBlank()) T(image.caption, 14.5f, Modifier.fillMaxWidth().padding(top = 10.dp), color = Color(0xFFE8D8BE), align = TextAlign.Center)
        }
    })
}

// ---- mood ----
fun Diary.moodSheet() {
    val s = editor ?: return
    val face = mutableStateOf(face(s.note)?.id ?: "")
    val energy = mutableStateOf("${s.note.energy}")
    val feeling = mutableStateOf(s.note.feeling)
    sheet(Sheet(u("আজ মন কেমন?", "How do you feel?"), submit = u("সেভ করুন", "Save"), onSubmit = {
        val chosen = Generated.MOODS.firstOrNull { it.id == face.value }
        s.update { it.copy(face = chosen?.id ?: "", mood = chosen?.level ?: 0, energy = energy.value.toInt(), feeling = feeling.value.trim()) }
        true
    }) {
        Generated.MOODS.chunked(4).forEach { row -> Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), Arrangement.spacedBy(6.dp)) {
            row.forEach { m ->
                val on = face.value == m.id
                val shape = RoundedCornerShape(6.dp)
                Column(Modifier.weight(1f).press("face:${m.id}", u(m.bn, m.en), soft = false) { face.value = if (on) "" else m.id }.then(if (on) Modifier.background(tone("soft"), shape).border(1.5.dp, tone("accent"), shape) else Modifier).padding(horizontal = 4.dp, vertical = 6.dp).semantics { selected = on }, Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
                    MoodFace(m, 32f); T(u(m.bn, m.en), 11.5f, color = tone("sub"), align = TextAlign.Center, lines = 1)
                }
            }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        } }
        Select("energy", u("প্রাণশক্তি (১ থেকে ৫)", "Energy (1 to 5)"), energy.value, listOf(Option("0", u("বাছিনি", "Not set"))) + (1..5).map { Option("$it", q(it) + if (it == 1) u(" · কম", " · Low") else if (it == 5) u(" · বেশি", " · High") else "") }) { energy.value = it }
        TextInput("feeling", u("অনুভূতি (ঐচ্ছিক)", "Mood tag (optional)"), feeling.value, { feeling.value = it }, hint = u("যেমন, কৃতজ্ঞ বা ক্লান্ত", "Grateful, tired, productive"), limit = 32)
        Act("clearMood", u("মনের অবস্থা মুছুন", "Clear mood")) { closeSheets(); s.update { it.copy(mood = 0, face = "", energy = 0, feeling = "") } }
    })
}

// ---- the page menu ----
fun Diary.editMenu() {
    val s = editor ?: return
    val read = s.mode == "read"
    sheet(Sheet(title(s.note)) {
        val n = s.note
        T(counts(n).joinToString(" · ") + "\n" + u("শেষ সম্পাদনা: ", "Last edited: ") + long(day(n.updated), "date") + " · " + time(n.updated), 14.5f, color = tone("sub"))
        val items = buildList {
            if (read) add(Triple("edit", "pen", u("এডিট", "Edit")))
            add(Triple("star", "star", if (n.star) u("প্রিয় থেকে সরান", "Unfavorite") else u("প্রিয় করুন", "Favorite")))
            if (read) add(Triple("deco", "palette", u("পাতার নকশা", "Page art")))
            add(Triple("meta", "tag", u("ট্যাগ ও রং", "Tags and color"))); add(Triple("move", "move", u("সরান", "Move")))
            add(Triple("pin", "pin", if (n.pin) u("পিন খুলুন", "Unpin") else u("পিন", "Pin"))); add(Triple("style", "settings", u("কাগজ ও হরফ", "Paper")))
            add(Triple("share", "share", u("শেয়ার", "Share"))); add(Triple("export", "download", u("রপ্তানি", "Export")))
            add(Triple("archive", "archive", if (n.archived) u("ফেরান", "Unarchive") else u("আর্কাইভ", "Archive"))); add(Triple("trash", "trash", u("মুছুন", "Delete")))
        }
        Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(7.dp)) {
            items.chunked(4).forEach { row -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) {
                row.forEach { (id, icon, label) -> GridTool("noteAction:$id", icon, label, Modifier.weight(1f)) { noteAction(id) } }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            } }
        }
        if (!read) PageTurns(this@editMenu, s)
    })
}

fun Diary.noteAction(id: String) {
    val s = editor ?: return
    s.commit()
    when (id) {
        "meta" -> metaSheet()
        "deco" -> decoSheet()
        "edit" -> { closeSheets(); s.switchTo("edit") }
        "share" -> share(s.note)
        "export" -> exportSheet(listOf(s.note), title(s.note))
        "style" -> sheet(Sheet(u("কাগজ ও হরফ", "Paper and type")) { PaperSettings(this@noteAction) })
        "pin", "star" -> { file(id, listOf(s.note.id)); closeSheets() }
        else -> file(id, listOf(s.note.id))
    }
}

/** `pageLinks`: previous and next page of the list this page was opened from. */
@Composable
fun PageTurns(app: Diary, s: Session, modifier: Modifier = Modifier) {
    val (previous, next, place) = remember(s, s.note, app.library) { s.neighbors() }
    if (place.isEmpty()) return
    Row(modifier.fillMaxWidth().heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { if (previous != null) Act("adjacent:-1", app.u("আগের পাতা", "Previous"), "left", color = tone("sub"), size = 14f) { s.turn(-1) } }
        T(place, 14f, color = tone("sub"))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { if (next != null) Act("adjacent:1", app.u("পরের পাতা", "Next"), after = "right", color = tone("sub"), size = 14f) { s.turn(1) } }
    }
}

/** `ln()`: paper, font, size and spacing; shown from the page menu. */
@Composable
fun PaperSettings(app: Diary) = with(app) {
    val papers = listOf("plain" to u("সাদা", "Plain"), "ruled" to u("টানা দাগ", "Ruled"), "dotted" to u("বিন্দু", "Dotted"), "grid" to u("ছক", "Grid"), "cream" to u("ক্রিম", "Cream"), "vintage" to u("পুরোনো কাগজ", "Aged vintage"), "margin" to u("মার্জিন লাইন", "Margin line")).map { Option(it.first, it.second) }
    val fonts = listOf(
        "shamim" to u("শামীম হস্তলিপি", "Shamim Hostolipi"), "fazlay" to u("ফজলে মুন্নিসা", "Fazlay Munnisha"), "fazlaym" to u("ফজলে মুন্নিসা (মাত্রা)", "Fazlay Munnisha Matra"), "kothakoli" to u("কথাকলি", "Kothakoli"),
        "hadi" to u("হাদি", "Hadi"), "hadimatra" to u("হাদি (মাত্রা)", "Hadi Matra"), "hadirounded" to u("হাদি (গোল)", "Hadi Rounded"), "tiro" to u("তিরো বাংলা", "Tiro Bangla"), "hind" to u("হিন্দ শিলিগুড়ি", "Hind Siliguri"),
        "script" to u("হাতের লেখা", "Handwriting"), "serif" to u("সেরিফ", "Serif"),
    ).map { Option(it.first, it.second) }
    val paper = u("পাতার ধরন", "Paper")
    val font = u("লেখার হরফ", "Writing font")
    PickRow("paper", paper, papers.first { it.value == prefs.paper }.label) { pick(paper, papers, prefs.paper) { v -> setPrefs { it.copy(paper = v) } } }
    PickRow("font", font, fonts.first { it.value == prefs.font }.label) { pick(font, fonts, prefs.font) { v -> setPrefs { it.copy(font = v) } } }
    fun shown(v: Double) = q(if (v % 1 == 0.0) v.toInt().toString() else v.toString())
    SliderRow("size", u("অক্ষরের আকার", "Font size"), prefs.size, 15.0, 32.0, 1.0, ::shown, onEnd = { save() }) { v -> change(save = false) { it.copy(prefs = it.prefs.copy(size = v)) } }
    SliderRow("spacing", u("লাইনের ফাঁক", "Line spacing"), prefs.spacing, 1.3, 2.4, .1, ::shown, onEnd = { save() }) { v -> change(save = false) { it.copy(prefs = it.prefs.copy(spacing = v)) } }
    ToggleRow("pageArt", u("পাতায় স্বয়ংক্রিয় নকশা", "Automatic page art"), prefs.pageArt, u("নিজে বাছা নকশা বদলাবে না।", "Your custom designs will not change.")) { v -> setPrefs { it.copy(pageArt = v) } }
    T(u("কাগজের পাতায় কালি দিয়ে লিখে রাখি আজকের যত গল্প।", "A little bit of ink and paper to keep the day close."), prefs.size.toFloat(), Modifier.padding(vertical = 12.dp), face = Face.BODY, line = prefs.spacing.toFloat())
}

// ---- page art ----
fun Diary.decoSheet() {
    val s = editor ?: return
    val tab = mutableStateOf(if (s.note.deco.isNullOrEmpty()) "pick" else "tune")
    val at = mutableIntStateOf(0)
    val group = mutableStateOf("nature")
    val live = mutableStateOf<List<Deco>?>(null)
    fun art() = live.value ?: s.art()
    fun set(list: List<Deco>) { live.value = null; s.setArt(list) }
    fun edit(save: Boolean = true, change: (Deco) -> Deco) {
        val list = art().toMutableList()
        val i = at.intValue.coerceIn(0, list.lastIndex)
        list[i] = change(list[i])
        if (save) set(list) else { live.value = list; s.note = s.note.copy(deco = list) }
    }
    sheet(Sheet(u("পাতার নকশা", "Page art"), peek = true, onClose = { live.value?.let { set(it) } }) {
        val art = art()
        Row(Modifier.fillMaxWidth().background(tone("soft"), RoundedCornerShape(9.dp)).padding(3.dp), Arrangement.spacedBy(4.dp)) {
            for ((id, icon, label) in listOf(Triple("pick", "palette", u("নকশা বাছুন", "Choose")), Triple("tune", "sliders", u("সাজান", "Adjust") + " (${q(art.size)})"))) {
                val on = tab.value == id
                Row(Modifier.weight(1f).heightIn(min = 44.dp).then(if (on) Modifier.background(tone("sheet"), RoundedCornerShape(7.dp)) else Modifier).press("decoTab:$id", label) { tab.value = id }.semantics { selected = on }, Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { Icon(icon, 17f, if (on) tone("accent") else tone("sub")); T(label, 15f, weight = 600, color = if (on) tone("accent") else tone("sub")) }
            }
        }
        if (tab.value == "pick") {
            val groups = listOf("nature" to u("প্রকৃতি", "Nature"), "season" to u("ঋতু", "Seasons"), "village" to u("গ্রাম", "Village"), "river" to u("নদী", "River"), "flower" to u("ফুল-পাতা", "Flowers"), "fauna" to u("আকাশ ও প্রাণী", "Sky & wildlife"), "object" to u("টুকিটাকি", "Keepsakes"), "corner" to u("পাতার কোণ", "Corners"), "ribbon" to u("ফিতা", "Ribbons"), "strip" to u("সীমানা", "Borders"))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 10.dp), Arrangement.spacedBy(6.dp)) {
                groups.forEach { (id, label) ->
                    val on = group.value == id
                    val shape = RoundedCornerShape(8.dp)
                    Box(Modifier.heightIn(min = 44.dp).press("decoCat:$id", label, soft = false) { group.value = id }.background(if (on) tone("accent") else tone("wash"), shape).border(1.dp, if (on) tone("accent") else tone("line"), shape).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) { T(label, 14f, color = if (on) tone("on-accent") else tone("sub"), lines = 1) }
                }
            }
            val items = Generated.DESIGNS.filter { it.group == group.value }
            val wide = items.firstOrNull()?.kind == "strip"
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items.chunked(if (wide) 2 else 3).forEach { row -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(9.dp)) {
                    row.forEach { d ->
                        val shape = RoundedCornerShape(8.dp)
                        Column(Modifier.weight(1f).press("decoAdd:${d.id}", u(d.bn, d.en), soft = false) {
                            if (art.size >= 16) say(u("এক পাতায় সর্বোচ্চ ১৬টি নকশা", "Up to 16 designs per page")) else { val (next, i) = PageArt.add(art, d.id); at.intValue = i; tab.value = "tune"; set(next) }
                        }.background(tone("paper"), shape).border(1.dp, tone("line"), shape).padding(6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                            Plate(d.id, modifier = Modifier.fillMaxWidth().aspectRatio(if (wide) 6f else 9f / 8f))
                            T(u(d.bn, d.en), 12f, color = tone("sub"), line = 1.25f, align = TextAlign.Center, lines = 1)
                        }
                    }
                    repeat((if (wide) 2 else 3) - row.size) { Spacer(Modifier.weight(1f)) }
                } }
            }
        } else if (art.isEmpty()) Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) { Icon("palette", 40f, tone("sub")); T(u("এই পাতায় এখন কোনো নকশা নেই।", "No art on this page yet."), 15f, color = tone("sub")) }
        else {
            val i = at.intValue.coerceIn(0, art.lastIndex)
            val d = art[i]
            val strip = PageArt.isStrip(d)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
                art.forEachIndexed { k, item ->
                    val shape = RoundedCornerShape(8.dp)
                    Box(Modifier.size(64.dp, 52.dp).press("decoSel:$k", PageArt.design(item.m)?.let { u(it.bn, it.en) }, soft = false) { at.intValue = k }.background(tone("paper"), shape).border(1.5.dp, if (k == i) tone("accent") else tone("line"), shape).padding(6.dp), contentAlignment = Alignment.Center) { Plate(item.m, item.t, if (PageArt.isStrip(item)) Modifier.fillMaxWidth().aspectRatio(4f) else Modifier.fillMaxSize()) }
                }
            }
            T(PageArt.design(d.m)?.let { u(it.bn, it.en) } ?: "", 15.5f, weight = 600, face = Face.SERIF)
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                Box(Modifier.size(128.dp, 164.dp).background(tone("paper"), RoundedCornerShape(3.dp)).border(1.dp, tone("line"), RoundedCornerShape(3.dp))) { PageDeco(art, Modifier.fillMaxSize(), miniature = true) }
                Column(Modifier.weight(1f), Arrangement.spacedBy(5.dp)) {
                    if (strip) for ((y, label) in listOf(0.0 to u("উপরে", "Top"), 50.0 to u("মাঝে", "Middle"), 100.0 to u("নিচে", "Bottom"))) {
                        val on = abs(d.y - y) < 8
                        Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).press("decoPos:50,${y.toInt()}", label, soft = false) { edit { it.copy(y = y) } }.background(if (on) tone("accent") else tone("wash"), RoundedCornerShape(7.dp)).border(1.dp, tone("line"), RoundedCornerShape(7.dp)), contentAlignment = Alignment.Center) { T(label, 13.5f, color = if (on) tone("on-accent") else tone("sub")) }
                    } else for (y in listOf(18.0, 50.0, 82.0)) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (x in listOf(18.0, 50.0, 82.0)) {
                            val on = abs(d.x - x) < 8 && abs(d.y - y) < 8
                            Box(Modifier.weight(1f).height(44.dp).press("decoPos:${x.toInt()},${y.toInt()}", u("অবস্থান", "Position") + " ${q(x.toInt())}, ${q(y.toInt())}", soft = false) { edit { it.copy(x = x, y = y) } }.background(if (on) tone("accent") else tone("wash"), RoundedCornerShape(6.dp)).border(1.dp, tone("line"), RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) { Box(Modifier.size(7.dp).background(if (on) tone("on-accent") else tone("dim"), CircleShape)) }
                        }
                    }
                }
            }
            val whole: (Double) -> String = { q(it.roundToInt()) }
            val end = { live.value?.let { set(it) }; Unit }
            SliderRow("deco:s", u("আকার", "Size"), d.s, if (strip) 10.0 else 8.0, if (strip) 90.0 else 130.0, 1.0, whole, true, end) { v -> edit(false) { it.copy(s = v) } }
            SliderRow("deco:o", u("গাঢ়ত্ব", "Strength"), d.o, .08, 1.0, .01, { q((it * 100).roundToInt()) + "%" }, true, end) { v -> edit(false) { it.copy(o = v) } }
            if (strip) SliderRow("deco:y", u("উচ্চতা", "Height"), d.y, 0.0, 100.0, 1.0, whole, true, end) { v -> edit(false) { it.copy(y = v) } } else {
                SliderRow("deco:x", u("বাঁ ↔ ডান", "Left ↔ Right"), d.x, -10.0, 110.0, 1.0, whole, true, end) { v -> edit(false) { it.copy(x = v) } }
                SliderRow("deco:y", u("উপর ↕ নিচ", "Top ↕ Bottom"), d.y, -10.0, 110.0, 1.0, whole, true, end) { v -> edit(false) { it.copy(y = v) } }
                SliderRow("deco:r", u("ঘোরান", "Rotate"), d.r, -180.0, 180.0, 1.0, { q(it.roundToInt()) + "°" }, true, end) { v -> edit(false) { it.copy(r = v) } }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.SpaceBetween) {
                Generated.TONES.forEach { t ->
                    val on = d.t == t.id
                    Box(Modifier.size(40.dp).press("decoTone:${t.id}", u(t.bn, t.en), soft = false) { edit { it.copy(t = t.id) } }.semantics { selected = on }, contentAlignment = Alignment.Center) {
                        if (on) Box(Modifier.size(38.dp).border(2.dp, tone("accent"), CircleShape))
                        Box(Modifier.size(30.dp).background(CssLinearGradient(135f, listOf(0f to hex(t.b), .52f to hex(t.b), .5201f to hex(t.c), 1f to hex(t.c))), CircleShape))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                Secondary("decoFlip", u("উল্টে দিন", "Flip"), "shuffle", Modifier.weight(1f), size = 14f) { edit { it.copy(f = 1 - it.f) } }
                if (art.size > 1 && i > 0 && !strip) Secondary("decoCover", u("কভার করুন", "Set cover"), "frame", Modifier.weight(1f), size = 14f) { set(listOf(d) + art.filterIndexed { k, _ -> k != i }); at.intValue = 0; say(u("কভার ছবি হিসেবে সেট করা হয়েছে", "Set as cover image")) }
                else Secondary("decoDup", u("আরেকটি", "Duplicate"), "copy", Modifier.weight(1f), size = 14f) { if (art.size < 16) { set(art + d.copy(x = minOf(110.0, d.x + 14), y = minOf(110.0, d.y + 12))); at.intValue = art.size } }
                Secondary("decoDel", u("সরান", "Remove"), "trash", Modifier.weight(1f), danger = true, size = 14f) { val rest = art.filterIndexed { k, _ -> k != i }; set(rest); at.intValue = max(0, i - 1); if (rest.isEmpty()) tab.value = "pick" }
            }
            T(u("যুক্ত করা প্রথম মূল নকশাটি সূচিপত্রে কভার ছবি হিসেবে দেখাবে।", "The primary design appears as the cover image in the index."), 12f, Modifier.padding(top = 8.dp), color = tone("dim"), line = 1.4f)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween) {
            if (s.note.deco != null && prefs.pageArt) Secondary("decoAuto", u("স্বয়ংক্রিয় নকশা", "Auto art"), "shuffle", bare = true, size = 13f) { live.value = null; at.intValue = 0; s.setArt(null) } else Spacer(Modifier)
            if (art.size > (if (tab.value == "tune") 1 else 0)) Secondary("decoClear", u("সব মুছুন", "Clear all"), "x", danger = true, bare = true, size = 13f) { at.intValue = 0; tab.value = "pick"; set(emptyList()) }
        }
    })
}
