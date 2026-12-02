package com.example.aiassistant

import android.app.Application
import android.graphics.Bitmap
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.aiassistant.control.CommandRouter
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = Room.databaseBuilder(app, AppDb::class.java, "memory.db").build().dao()
    private val prefs = EncryptedSharedPreferences.create(
        app, "secure",
        MasterKey.Builder(app).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    var mode by mutableStateOf(Mode.NORMAL); private set
    var dark by mutableStateOf(true); private set
    var speak by mutableStateOf(true); private set
    var voiceMode by mutableStateOf(false); private set
    var speaking by mutableStateOf(false); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var apiKey by mutableStateOf(prefs.getString("gkey", "") ?: ""); private set

    val messages = dao.all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun startVoiceMode() { voiceMode = true; speak = true }
    fun stopVoiceMode() { voiceMode = false; Voice.stop() }
    fun toggleSpeak() { speak = !speak; if (!speak) Voice.stop() }
    private fun b64(b: Bitmap): String {
        val s = minOf(1f, 1024f / maxOf(b.width, b.height))
        val bm = if (s < 1f) Bitmap.createScaledBitmap(b, (b.width * s).toInt(), (b.height * s).toInt(), true) else b
        val o = ByteArrayOutputStream()
        bm.compress(Bitmap.CompressFormat.JPEG, 80, o)
        return Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP)
    }
    fun toggleTheme() { dark = !dark }
    fun changeMode(m: Mode) { mode = m }
    fun saveKey(k: String) { prefs.edit().putString("gkey", k.trim()).apply(); apiKey = k.trim() }
    fun resetKey() { prefs.edit().remove("gkey").apply(); apiKey = "" }
    fun clearMemory() = viewModelScope.launch { dao.clear() }

    fun send(text: String, image: Bitmap? = null) {
        val t = text.trim().ifEmpty { if (image != null) "Is photo me kya hai?" else "" }
        if (t.isEmpty() || loading) return
        Voice.stop()
        error = null
        viewModelScope.launch {
            dao.insert(Msg(role = "user", text = if (image != null) "📷 $t" else t, mode = mode.name))

            // Ek command par mode change
            val target = Mode.values().firstOrNull { t.lowercase().contains(it.trigger) }
            if (target != null && t.length <= 30) {
                mode = target
                dao.insert(Msg(role = "assistant", text = "${target.emoji} ${target.label} mode on ho gaya.", mode = target.name))
                return@launch
            }

            // Phone command (open <app>, call <number>)
            val handled = CommandRouter.handle(getApplication(), t)
            if (handled != null) {
                dao.insert(Msg(role = "assistant", text = handled, mode = mode.name))
                return@launch
            }

            loading = true
            try {
                // Memory read: pichhli 20 baatein context me
                val history = messages.value.takeLast(20)
                    .map { it.role to it.text }
                    .dropWhile { it.first != "user" }
                val now = SimpleDateFormat("EEEE, dd MMM yyyy, hh:mm a", Locale("en", "IN")).format(Date())
                val reply = GeminiApi.chat(apiKey, mode.prompt + " User ko pyaar se 'bbu jaan' bulao. Abhi ka samay: " + now + "." + (if (voiceMode) " Ye bolchaal (voice) hai: jawab sirf 1-2 chhote vaakya me do, bina emoji, markdown ya list ke. Agar user 'wake up' bole to samay ke hisaab se Good morning, Good afternoon ya Good evening bolkar pyaar se jagao." else ""), history, image?.let { b64(it) })
                dao.insert(Msg(role = "assistant", text = reply, mode = mode.name))
                if (speak) launch { speaking = true; try { Voice.speak(apiKey, reply) } finally { speaking = false } }
            } catch (e: Exception) {
                error = e.message ?: "Kuch gadbad hui"
            } finally { loading = false }
        }
    }
}
