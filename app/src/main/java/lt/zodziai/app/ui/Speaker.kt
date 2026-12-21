package lt.zodziai.app.ui

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

enum class TtsStatus { LOADING, READY, MISSING, UNAVAILABLE }

/** Thin wrapper around Android TextToSpeech for Lithuanian. Owned by the ViewModel (survives rotation). */
class Speaker(context: Context) : TextToSpeech.OnInitListener {

    var status by mutableStateOf(TtsStatus.LOADING)
        private set

    val ready: Boolean get() = status == TtsStatus.READY

    private var initResult: Int? = null
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)

    init {
        // onInit may (rarely) arrive before `tts` was assigned; apply it now if so.
        initResult?.let { applyInit(it) }
    }

    override fun onInit(status: Int) {
        if (tts == null) {
            initResult = status
            return
        }
        applyInit(status)
    }

    private fun applyInit(code: Int) {
        val engine = tts
        if (code != TextToSpeech.SUCCESS || engine == null) {
            status = TtsStatus.UNAVAILABLE
            return
        }
        val result = try {
            engine.setLanguage(LITHUANIAN)
        } catch (_: Exception) {
            TextToSpeech.LANG_NOT_SUPPORTED
        }
        status = if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            TtsStatus.MISSING
        } else {
            TtsStatus.READY
        }
    }

    fun speak(text: String, slow: Boolean = false) {
        val engine = tts ?: return
        if (status != TtsStatus.READY || text.isBlank()) return
        engine.setSpeechRate(if (slow) 0.6f else 0.95f)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "zodziai-utterance")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    companion object {
        val LITHUANIAN: Locale = Locale.forLanguageTag("lt-LT")
    }
}
