package com.themuhammad.dinlipi.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.themuhammad.dinlipi.app.*
import com.themuhammad.dinlipi.data.Prefs
import com.themuhammad.dinlipi.data.bool
import com.themuhammad.dinlipi.ui.kit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** `xr`: six chapters, one open at a time. */
@Composable
fun SettingsScreen(app: Diary) = Column(Modifier.fillMaxSize()) {
    TopBar(app, app.u("সেটিংস", "Settings"), false)
    val chapters = listOf(
        Triple("appearance", "settings", app.u("চেহারা ও ভাষা", "Appearance and language")), Triple("clock", "clock", app.u("ঘড়ি ও নদীর দৃশ্য", "Clock and riverscape")), Triple("privacy", "shield", app.u("গোপনীয়তা", "Privacy")),
        Triple("backup", "folder", app.u("ব্যাকআপ ও স্টোরেজ", "Backup and storage")), Triple("experience", "read", app.u("ব্যবহার", "Experience")), Triple("guide", "book", app.u("দিনলিপি পরিচিতি", "About Dinlipi")),
    )
    Column(Modifier.weight(1f).verticalScroll(app.page.scroll).padding(start = 22.dp, end = 22.dp, top = 14.dp).testTag("settings")) {
        for ((id, icon, title) in chapters) {
            val open = app.page.group == id
            val color = if (open) tone("accent") else tone("ink")
            Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).press("settingsGroup:$id", title, shrink = false) { app.page.group = if (open) "" else id; if (id == "guide") app.guide = 0 }.padding(horizontal = 4.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { Icon(icon, 24f, tone("accent"), stroke = 1.7f); T(if (id == "guide") nameplate(title) else title, 18f, Modifier.weight(1f), weight = 500, color = color); Chevron(open, color = if (open) tone("accent") else tone("dim")) }
            AnimatedVisibility(open, enter = expandVertically(), exit = shrinkVertically()) {
                val gold = tone("edge-gold")
                Column(Modifier.fillMaxWidth().background(tone("paper").copy(alpha = .78f)).drawBehind { drawRect(gold, size = Size(2.dp.toPx(), size.height)) }.padding(horizontal = 13.dp)) {
                    when (id) { "appearance" -> Appearance(app); "clock" -> ClockSettings(app); "privacy" -> Privacy(app); "backup" -> Storage(app); "experience" -> Experience(app); else -> Guide(app) }
                }
            }
            Hairline()
        }
        T(nameplate(app.u("দিনলিপি", "Dinlipi") + " · " + app.u("সংস্করণ ৫.০", "Version 5.0")), 12.5f, Modifier.fillMaxWidth().padding(top = 26.dp), color = tone("sub"), align = TextAlign.Center)
        Spacer(Modifier.height(56.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()))
    }
}

@Composable
private fun Pick(app: Diary, act: String, label: String, value: String, options: List<Option>, set: Prefs.(String) -> Prefs) =
    PickRow(act, label, options.firstOrNull { it.value == value }?.label ?: "") { app.pick(label, options, value) { v -> app.setPrefs { it.set(v) } } }

@Composable
private fun Appearance(app: Diary) {
    Pick(app, "lang", app.u("ভাষা", "Language"), app.prefs.lang, listOf(Option("bn", "বাংলা"), Option("en", "English"))) { copy(lang = it) }
    Pick(app, "theme", app.u("থিম", "Theme"), app.prefs.theme, listOf(Option("time", app.u("সময় অনুযায়ী", "By time of day"), "clock"), Option("light", app.u("দিনের আলো", "Paper light"), "sun"), Option("dark", app.u("মোমের আলো", "Candlelight dark"), "moon"), Option("auto", app.u("ডিভাইস অনুযায়ী", "System"), "settings"))) { copy(theme = it) }
}

@Composable
private fun ClockSettings(app: Diary) {
    val p = app.prefs
    ToggleRow("sound", app.u("প্রকৃতির শব্দ", "Nature sounds"), p.sound, app.u("নদীর ঢেউ, পাখি, বৃষ্টি আর ঝিঁঝি", "Water, birds, rain and crickets")) { app.say(app.u("প্রকৃতির শব্দ এখনো বানানো হয়নি।", "Nature sounds are not ready yet.")) }
    Pick(app, "zone", app.u("সময় অঞ্চল", "Time zone"), p.zone, listOf(Option("local", app.u("স্থানীয়", "Local")), Option("dhaka", app.u("ঢাকা", "Dhaka")))) { copy(zone = it) }
    Pick(app, "twentyFour", app.u("সময়ের ধরন", "Clock format"), "${p.twentyFour}", listOf(Option("false", app.u("১২ ঘণ্টা", "12 hours")), Option("true", app.u("২৪ ঘণ্টা", "24 hours")))) { copy(twentyFour = it == "true") }
    ToggleRow("bengali", app.u("বাংলা সংখ্যা", "Bengali numerals"), p.bengali) { v -> app.setPrefs { it.copy(bengali = v) } }
    ToggleRow("seconds", app.u("সেকেন্ড দেখান", "Show seconds"), p.seconds) { v -> app.setPrefs { it.copy(seconds = v) } }
    ToggleRow("hijriDate", app.u("আরবি (হিজরি) তারিখ দেখান", "Show Hijri date"), p.hijriDate) { v -> app.setPrefs { it.copy(hijriDate = v) } }
    if (p.hijriDate) {
        Pick(app, "hijriAdjust", app.u("হিজরি তারিখ সমন্বয়", "Hijri date adjustment"), "${p.hijriAdjust}", (-2..2).map { Option("$it", if (it == 0) app.u("উম্মুল কুরা", "Umm al-Qura") else (if (it > 0) "+" else "−") + app.q(Math.abs(it)) + app.u(" দিন", if (Math.abs(it) == 1) " day" else " days")) }) { copy(hijriAdjust = it.toInt()) }
        T(app.u("স্থানীয় চাঁদ দেখার সঙ্গে তারিখ না মিললে দিন এগিয়ে বা পিছিয়ে নিন।", "Adjust the date if your local moon sighting differs."), 13.5f, Modifier.padding(top = 6.dp, bottom = 12.dp), color = tone("sub"))
        Hairline()
    }
    ToggleRow("motion", app.u("দৃশ্যের অ্যানিমেশন", "Animate the river"), p.motion) { v -> app.setPrefs { it.copy(motion = v) } }
    SRow("resetRiver", "undo", app.u("ঘড়ির ডিফল্ট সেটিংস", "Reset clock settings")) {
        val d = Prefs()
        app.setPrefs { it.copy(zone = d.zone, twentyFour = d.twentyFour, seconds = d.seconds, bengali = d.bengali, hijriDate = d.hijriDate, hijriAdjust = d.hijriAdjust, motion = d.motion, sound = d.sound) }
        app.say(app.u("ঘড়ির আগের সেটিংস ফিরেছে", "Clock defaults restored"))
    }
    Notice(app.u("আলো ও আবহাওয়া ঘড়ি আর তারিখ থেকে তৈরি হয়। আপনার অবস্থান জানা হয় না।", "Light and weather come from the clock and calendar. Your location is never requested."))
}

@Composable
private fun Privacy(app: Diary) {
    val count = app.lib().books.count { it.isPrivate }
    SRow("security", "shield", app.u("অ্যাপে তালা", "App lock"), if (app.lock != null) app.u("চালু", "On") else app.u("বন্ধ", "Off")) { app.security() }
    SRow("bookLocks", "lock", app.u("খাতায় তালা", "Notebook locks"), if (count > 0) app.q(count) + app.u("টি খাতা", if (count == 1) " notebook" else " notebooks") else app.u("বন্ধ", "Off")) { app.bookLocks() }
    Pick(app, "autoLock", app.u("নিষ্ক্রিয় থাকলে তালা", "Lock after inactivity"), "${app.prefs.autoLock}", listOf(1, 2, 5, 10, 15, 30, 60).map { Option("$it", app.q(it) + app.u(" মিনিট", " min")) }) { copy(autoLock = it.toInt()) }
    Notice(app.u("অ্যাপে তালা দিলে অ্যাপ খুলতেই পিন লাগবে। শুধু খাতায় তালা দিলে সেই খাতার লেখা ও ছবি এনক্রিপ্ট হবে। অন্য খাতা খুলতে ওই পিন লাগবে না।", "App lock requires a PIN to open the app. A notebook lock encrypts just that notebook’s entries and photos with its own PIN."))
}

@Composable
private fun Storage(app: Diary) {
    val usage by produceState(0L to 0L, app.savedRevision) { value = withContext(Dispatchers.IO) { app.usage() } }
    fun size(n: Long) = if (n > 1048575) app.q("%.1f".format(java.util.Locale.ROOT, n / 1048576.0)) + app.u(" এমবি", " MB") else app.q((n + 512) / 1024) + app.u(" কেবি", " KB")
    val (text, photos) = usage
    val total = text + photos
    Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { T(app.u("এই ফোনে", "On this phone"), 14f, weight = 600); T(size(total), 14f, weight = 600) }
        Box(Modifier.fillMaxWidth().padding(vertical = 9.dp).height(7.dp).clip(RoundedCornerShape(4.dp)).background(tone("green"))) { Box(Modifier.fillMaxHeight().fillMaxWidth(if (total == 0L) 1f else text.toFloat() / total).background(tone("accent"))) }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { for ((name, n, color) in listOf(Triple(app.u("লেখা ও খাতা", "Journal"), text, "accent"), Triple(app.u("ছবি", "Photos"), photos, "green"))) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(8.dp).background(tone(color), CircleShape)); T("$name · ${size(n)}", 14f) } }
        val at = remember(app.backups) { app.marks.getLong("backup-at", 0) }
        val revision = remember(app.backups) { app.marks.getString("backup-rev", "") ?: "" }
        T(app.u("শেষ ব্যাকআপ", "Last backup created") + ": " + if (at > 0) app.long(app.day(at), "date") + " · " + app.time(at) else app.u("এখনও তৈরি হয়নি", "Not yet created"), 14f, Modifier.padding(top = 9.dp), color = tone("sub"))
        if (at > 0) { val fresh = revision.isNotEmpty() && revision == app.savedRevision; Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) { Icon(if (fresh) "check" else "clock", 16f, if (fresh) tone("green") else tone("accent")); T(if (fresh) app.u("সর্বশেষ পরিবর্তন ব্যাকআপে আছে", "Backup includes the latest changes") else app.u("শেষ ব্যাকআপের পর পরিবর্তন হয়েছে", "Changes since the last backup"), 14f, color = if (fresh) tone("green") else tone("accent")) } }
    }
    SRow("backup", "download", app.u("ব্যাকআপ নিন", "Export backup")) { app.backup() }
    SRow("import", "upload", app.u("ব্যাকআপ ফেরান", "Restore backup")) { app.chooseBackup() }
    Notice(app.u("সব তথ্য এই ফোনেই সেভ থাকে, আবার খুললেও লেখা ফিরে আসবে। অ্যাপের ডেটা মুছলে বা অ্যাপ আনইনস্টল করলে লেখা হারাতে পারে, তাই নিয়মিত ব্যাকআপ রাখুন।", "Everything is saved on this phone and returns when you reopen the app. Clearing the app’s data or uninstalling it can erase it, so keep regular backups."))
}

@Composable
private fun Experience(app: Diary) {
    ToggleRow("haptic", app.u("স্পর্শে কম্পন", "Haptic feedback"), app.prefs.haptic) { v -> app.setPrefs { it.copy(haptic = v) }; if (v) app.buzz(18) }
    ToggleRow("reduce", app.u("অ্যানিমেশন কমান", "Reduce motion"), app.prefs.reduce) { v -> app.setPrefs { it.copy(reduce = v) } }
}

/** `kl`. */
@Composable
private fun Guide(app: Diary) {
    val pages = listOf(
        app.u("আপনার নিজের দিনলিপি", "Your daily journal") to app.u("খাতা খুলে ‘লিখতে বসুন’ চাপুন। ‘নতুন পাতা’ বেছে নিয়ে কথা, ছবি আর মনের অবস্থা একসঙ্গে রাখুন।", "Open a notebook and choose Start writing, then New page to keep your words, photos and moods together."),
        app.u("পাতায় পাতায় গল্প", "A place for every story") to app.u("উপরে বাঁ দিকের মেনু থেকে সাইডবার খুলুন। লেখার ওপর বাঁয়ে টানুন, একসঙ্গে কয়েকটি বাছতে চেপে ধরুন।", "Tap the menu at the top left to open the sidebar. Swipe an entry left for actions or hold it to select several."),
        app.u("গোপন থাকুক", "Keep it private") to app.u("লেখা এই ফোনেই সেভ থাকে। সেটিংসে পিন দিয়ে তালা দিন আর নিয়মিত ব্যাকআপ রাখুন।", "Your words are saved on this phone. Set a PIN in Settings and make regular backups."),
    )
    val at = app.guide.coerceIn(0, 2)
    Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(145.dp), contentAlignment = Alignment.Center) {
            when (at) { 0 -> Quill(96f); 1 -> Volume(app, app.lib().books[0], app.entries(app.lib().notes.count { it.book == app.lib().books[0].id && app.active(it) }), false, 104f, 124f); else -> Icon("shield", 84f, tone("accent")) }
        }
        T(nameplate(pages[at].first), 22f, Modifier.padding(top = 14.dp), weight = 600, face = Face.HEAD, line = 1.45f, align = TextAlign.Center)
        T(pages[at].second, 16f, Modifier.widthIn(max = 320.dp).padding(vertical = 8.dp), color = tone("sub"), align = TextAlign.Center)
        Row { for (i in 0..2) Box(Modifier.size(44.dp).press("guideSlide:$i", app.u("পাতা ", "Page ") + app.q(i + 1), soft = false) { app.guide = i }, contentAlignment = Alignment.Center) { Box(Modifier.size(if (i == at) 24.dp else 12.dp, 2.dp).background(if (i == at) tone("accent") else tone("sub").copy(alpha = .34f), RoundedCornerShape(2.dp))) } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Secondary("guideClose", app.u("বন্ধ করুন", "Close"), bare = true) { app.back() }
            Primary("guideNext", if (at == 2) app.u("শুরু করুন", "Get started") else app.u("পরের পাতা", "Next"), "arrow") { if (at < 2) app.guide = at + 1 else app.go(Page("home"), push = false) }
        }
    }
}

/** `Tl`: closed with a PIN, or only hidden. */
@Composable
fun LockScreen(app: Diary) {
    val scope = rememberCoroutineScope()
    val pin = remember { mutableStateOf("") }
    val phrase = remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    fun unlock() {
        if (working) return
        working = true
        scope.launch { error = app.unlock(app.secret(pin.value, phrase.value)); working = false; if (error.isNotEmpty()) { pin.value = ""; phrase.value = "" } }
    }
    Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 22.dp).padding(top = 72.dp, bottom = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Quill(32f); T(app.u("দিনলিপি", "Dinlipi"), 30f, color = tone("accent2"), face = Face.MARK, line = 1.4f) }
        Icon("lock", 49f, tone("gold"), Modifier.padding(vertical = 24.dp))
        T(if (app.lock != null) app.u("অ্যাপে তালা দেওয়া আছে", "Journal locked") else app.u("অ্যাপ আড়ালে আছে", "Journal hidden"), 22f, weight = 600, face = Face.HEAD, align = TextAlign.Center)
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
            if (app.lock != null) with(app) { PinFields(pin, phrase, lock?.get("extra").bool == true, onDone = { unlock() }) }
            else T(app.u("স্থায়ী তালার জন্য সেটিংসে পিন দিন।", "Set a PIN in Settings to protect your data."), 14f, Modifier.fillMaxWidth().padding(vertical = 10.dp), color = tone("sub"), align = TextAlign.Center)
            if (error.isNotEmpty()) T(error, 14f, Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("error"), color = tone("red"), align = TextAlign.Center)
            Primary("unlockSubmit", if (working) app.u("একটু অপেক্ষা করুন…", "One moment…") else app.u("খুলুন", "Open journal"), "unlock", Modifier.fillMaxWidth().padding(top = 16.dp), enabled = !working) { unlock() }
        }
    }
}

/** The stored copy could not be read. It is left as it is. */
@Composable
fun BrokenScreen(app: Diary, retry: () -> Unit) = Column(Modifier.fillMaxSize().padding(horizontal = 22.dp).padding(top = 72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Quill(32f); T(app.u("দিনলিপি", "Dinlipi"), 30f, color = tone("accent2"), face = Face.MARK, line = 1.4f) }
    Plate("notebook", modifier = Modifier.padding(top = 20.dp).size(148.dp, 132.dp))
    T(app.u("অ্যাপ খোলা যায়নি", "Cannot open the journal"), 22f, weight = 600, face = Face.HEAD, align = TextAlign.Center)
    T(app.u("এই ফোনে রাখা কপিটি পড়া যায়নি। আগের তথ্য মুছে ফেলা হয়নি।", "The local copy could not be read. Your original data has not been cleared."), 14f, Modifier.padding(vertical = 10.dp), color = tone("sub"), align = TextAlign.Center)
    Primary("reload", app.u("আবার চেষ্টা করুন", "Try again")) { retry() }
}
