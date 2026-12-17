package com.akira.island.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import com.akira.island.core.Lang
import com.akira.island.core.cleanSiriMarkdown
import java.util.ArrayDeque
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

private val INDONESIAN_HINTS = setOf(
    "yang", "dan", "di", "ke", "dari", "ini", "itu", "untuk", "dengan", "adalah",
    "tidak", "nggak", "gak", "bisa", "ada", "kamu", "saya", "aku", "akan", "sudah",
    "atau", "pada", "juga", "hari", "sekarang", "terima", "kasih", "halo", "baik",
    "cuaca", "jam", "menit", "detik", "selamat", "dalam", "karena", "jika", "kalau",
    "lagi", "masih", "sangat", "cukup", "lebih", "semua", "bantuan", "silakan",
)

private val ENGLISH_HINTS = setOf(
    "the", "is", "are", "was", "were", "and", "for", "you", "that", "with",
    "this", "have", "has", "from", "your", "can", "will", "today", "here", "there",
    "hello", "sure", "about", "would", "could", "should", "what", "when", "where",
    "weather", "time", "please", "thanks", "minutes", "hours", "it", "not", "but",
)

private val WORD_REGEX = Regex("[\\p{L}]+")

/**
 * Lightweight language detector for Siri TTS output: chooses Indonesian (`id-ID`)
 * when Indonesian words dominate (or as fallback when the app language is Indonesian),
 * otherwise US English (`en-US`).
 */
internal fun detectSiriSpeechLocale(text: String, defaultIndonesian: Boolean = Lang.code == "id"): Locale {
    var idScore = 0
    var enScore = 0
    for (match in WORD_REGEX.findAll(text.lowercase(Locale.ROOT))) {
        val word = match.value
        if (word in INDONESIAN_HINTS) idScore++
        if (word in ENGLISH_HINTS) enScore++
    }
    return when {
        idScore > enScore -> Locale("id", "ID")
        enScore > idScore -> Locale.US
        defaultIndonesian -> Locale("id", "ID")
        else -> Locale.US
    }
}

/**
 * Incremental sentence splitter for Gemini SSE streams.
 * Emits complete sentences on `.`, `!`, `?`, or `\n` while avoiding false splits on decimal numbers.
 */
internal class SiriSentenceBuffer {
    private val buffer = StringBuilder()

    fun append(rawDelta: String): List<String> {
        if (rawDelta.isEmpty()) return emptyList()
        buffer.append(rawDelta)
        val emitted = mutableListOf<String>()

        while (true) {
            val splitIndex = findSentenceBoundary(buffer)
            if (splitIndex < 0) break
            val slice = buffer.substring(0, splitIndex + 1)
            buffer.delete(0, splitIndex + 1)
            val cleaned = cleanForSpeech(slice)
            if (cleaned.isNotEmpty()) emitted += cleaned
        }
        return emitted
    }

    fun flush(): String? {
        if (buffer.isEmpty()) return null
        val remaining = cleanForSpeech(buffer.toString())
        buffer.clear()
        return remaining.takeIf { it.isNotEmpty() }
    }

    fun reset() {
        buffer.clear()
    }

    private fun findSentenceBoundary(sb: StringBuilder): Int {
        val len = sb.length
        for (i in 0 until len) {
            val ch = sb[i]
            when (ch) {
                '\n' -> return i
                '!', '?' -> {
                    // Wait until punctuation cluster ends or trailing space arrives
                    if (i == len - 1 || sb[i + 1].isWhitespace() || sb[i + 1] == '"' || sb[i + 1] == ')') {
                        return i
                    }
                }
                '.' -> {
                    // Skip decimals (e.g. 3.14) or ellipses ("...")
                    val prevIsDigit = i > 0 && sb[i - 1].isDigit()
                    val nextIsDigit = i + 1 < len && sb[i + 1].isDigit()
                    if (prevIsDigit && nextIsDigit) continue
                    if (i + 1 < len && sb[i + 1] == '.') continue
                    // Only split on '.' when followed by whitespace (so mid-token abbreviations/URLs don't split early)
                    if (i + 1 < len && sb[i + 1].isWhitespace()) {
                        return i
                    }
                }
            }
        }
        return -1
    }

    private fun cleanForSpeech(raw: String): String =
        cleanSiriMarkdown(raw)
            .replace("•", "")
            .replace(Regex("\\s+"), " ")
            .trim()
}

/**
 * Real-time Android [TextToSpeech] speaker for streaming Gemini answers in Dynamic Island.
 */
internal class SiriTtsSpeaker(context: Context) {
    private val appCtx = context.applicationContext
    private val audioManager = runCatching { appCtx.getSystemService(AudioManager::class.java) }.getOrNull()
    private val lock = Any()
    private val pendingQueue = ArrayDeque<String>()
    private val utteranceCounter = AtomicInteger(0)

    private var tts: TextToSpeech? = null
    private var ready = false
    private var initializing = false
    private var shutdown = false
    private var activeLocale: Locale? = null
    private var sessionTextSample = StringBuilder()

    private fun ensureInitializedLocked() {
        if (shutdown || ready || initializing) return
        initializing = true
        runCatching {
            var instance: TextToSpeech? = null
            instance = TextToSpeech(appCtx) { status ->
                synchronized(lock) {
                    initializing = false
                    if (shutdown) {
                        runCatching { instance?.shutdown() }
                        return@synchronized
                    }
                    if (status == TextToSpeech.SUCCESS) {
                        ready = true
                        instance?.setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build(),
                        )
                        instance?.setSpeechRate(1.05f)
                        instance?.setPitch(1.0f)
                        activeLocale = null
                        while (pendingQueue.isNotEmpty()) {
                            speakNowLocked(pendingQueue.removeFirst())
                        }
                    } else {
                        pendingQueue.clear()
                    }
                }
            }
            tts = instance
        }.onFailure {
            initializing = false
            pendingQueue.clear()
        }
    }

    /** Queues a streamed sentence immediately via [TextToSpeech.QUEUE_ADD]. */
    fun speakSentence(sentence: String) {
        val clean = sentence.trim()
        if (clean.isEmpty()) return
        // Do not speak aloud if device media volume is muted to 0
        val vol = runCatching { audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrNull()
        if (vol == 0) return

        synchronized(lock) {
            if (shutdown) return
            if (sessionTextSample.length < 240) {
                if (sessionTextSample.isNotEmpty()) sessionTextSample.append(' ')
                sessionTextSample.append(clean)
            }
            if (!ready) {
                pendingQueue.addLast(clean)
                ensureInitializedLocked()
                return
            }
            speakNowLocked(clean)
        }
    }

    /** Stops speech immediately and clears any queued utterances. */
    fun stop() {
        synchronized(lock) {
            pendingQueue.clear()
            sessionTextSample.clear()
            activeLocale = null
            runCatching { tts?.stop() }
        }
    }

    fun shutdown() {
        synchronized(lock) {
            shutdown = true
            ready = false
            pendingQueue.clear()
            sessionTextSample.clear()
            runCatching { tts?.stop() }
            runCatching { tts?.shutdown() }
            tts = null
        }
    }

    private fun speakNowLocked(sentence: String) {
        val engine = tts ?: return
        val desiredLocale = detectSiriSpeechLocale(sessionTextSample.toString().ifBlank { sentence })
        if (activeLocale != desiredLocale) {
            val result = runCatching { engine.setLanguage(desiredLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                runCatching { engine.setLanguage(Locale.US) }
            }
            activeLocale = desiredLocale
        }
        runCatching {
            engine.setSpeechRate(1.05f)
            engine.setPitch(1.0f)
            engine.speak(sentence, TextToSpeech.QUEUE_ADD, null, "siri-${utteranceCounter.incrementAndGet()}")
        }
    }
}
