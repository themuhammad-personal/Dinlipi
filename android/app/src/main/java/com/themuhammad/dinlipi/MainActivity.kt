package com.themuhammad.dinlipi

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.themuhammad.dinlipi.app.Diary
import com.themuhammad.dinlipi.app.Platform
import com.themuhammad.dinlipi.app.PrintedPages
import com.themuhammad.dinlipi.data.Note
import com.themuhammad.dinlipi.ui.DinlipiRoot
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Keeps the diary alive across rotations; saving never depends on an activity. */
class DinlipiApplication : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    var diary = Diary(this, scope); private set
    override fun attachBaseContext(base: android.content.Context) { super.attachBaseContext(base) }
    override fun onCreate() { super.onCreate(); diary.boot() }
    fun reload() { diary = Diary(this, scope); diary.boot() }
}

class MainActivity : ComponentActivity(), Platform {
    private val app get() = application as DinlipiApplication
    private var onPhoto: ((Uri) -> Unit)? = null
    private var onFile: ((String?) -> Unit)? = null
    private var pending: Pair<ByteArray, (Boolean) -> Unit>? = null
    private val snapshot by lazy { File(cacheDir, "camera").apply { mkdirs() }.let { File(it, "photo.jpg") } }

    private val gallery = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) onPhoto?.invoke(uri); onPhoto = null }
    private val camera = registerForActivityResult(ActivityResultContracts.TakePicture()) { taken -> if (taken) onPhoto?.invoke(Uri.fromFile(snapshot)); onPhoto = null }
    private val opener = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val done = onFile
        onFile = null
        if (uri != null && done != null) lifecycleScope.launch {
            done(withContext(Dispatchers.IO) { try { contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: "" } catch (_: Exception) { "" } })
        }
    }
    // CreateDocument needs its type up front, so the intent is built here.
    private val creator = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val (bytes, done) = pending ?: return@registerForActivityResult
        pending = null
        val uri = result.data?.data ?: return@registerForActivityResult
        lifecycleScope.launch { done(withContext(Dispatchers.IO) { try { contentResolver.openOutputStream(uri, "wt")!!.use { it.write(bytes) }; true } catch (_: Exception) { false } }) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        app.diary.platform = this
        setContent {
            val diary = app.diary
            // Entries behind a PIN must not appear in the list of recent apps.
            val secret = diary.lock != null || diary.opened.isNotEmpty()
            LaunchedEffect(secret) {
                if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!secret)
                else if (secret) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            DinlipiRoot(diary) { app.reload(); recreate() }
        }
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.RESUMED) { while (true) { app.diary.tick(); delay(12_000) } } }
    }

    override fun onPause() { super.onPause(); app.diary.editor?.commit() }
    override fun onStop() { super.onStop(); if (app.diary.library != null) runBlocking { withTimeoutOrNull(1500) { app.diary.settle() } } }
    override fun onDestroy() {
        super.onDestroy()
        if (app.diary.platform === this) app.diary.platform = null
        if (isFinishing && app.diary.lock != null) app.diary.panic()
    }

    // ---- Platform ----
    override fun pickPhoto(camera: Boolean, result: (Uri) -> Unit) {
        onPhoto = result
        try {
            if (camera) this.camera.launch(FileProvider.getUriForFile(this, "$packageName.files", snapshot)) else gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (_: ActivityNotFoundException) { onPhoto = null; app.diary.say(app.diary.u("এই ফোনে ক্যামেরা বা গ্যালারি খোলা গেল না।", "Could not open the camera or gallery on this phone.")) }
    }
    override fun createFile(name: String, mime: String, bytes: ByteArray, done: (Boolean) -> Unit) {
        pending = bytes to done
        try { creator.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE, name)) } catch (_: ActivityNotFoundException) { pending = null; done(false) }
    }
    override fun openBackup(result: (String?) -> Unit) { onFile = result; try { opener.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) } catch (_: ActivityNotFoundException) { onFile = null } }
    override fun share(title: String, text: String): Boolean = try {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, title).putExtra(Intent.EXTRA_TEXT, text), title)); true
    } catch (_: ActivityNotFoundException) { false }
    override fun copy(text: String) { getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("দিনলিপি", text)) }
    override fun print(title: String, notes: List<Note>) = PrintedPages.print(this, app.diary, title, notes)
    override fun browse(url: String) { try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: ActivityNotFoundException) { app.diary.say(url) } }
}
