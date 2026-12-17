package com.akira.island.core

import java.util.concurrent.atomic.AtomicLong

enum class SiriPhase {
    HIDDEN,
    LISTENING,
    THINKING,
    ANSWERING,
    TYPING,
    ERROR,
}

enum class SiriErrorKind {
    MISSING_API_KEY,
    INVALID_API_KEY,
    QUOTA_EXCEEDED,
    NO_INTERNET,
    MIC_PERMISSION,
    SPEECH_UNAVAILABLE,
    UNKNOWN,
}

data class SiriTurn(
    val role: String,
    val text: String,
)

data class SiriScreenContext(
    val appName: String = "",
    val packageName: String = "",
    val visibleText: String = "",
    val screenshotBase64: String? = null,
    val screenshotMimeType: String = "image/jpeg",
    val blockedBySecureFlag: Boolean = false,
) {
    val hasAnyContext: Boolean
        get() = !screenshotBase64.isNullOrEmpty() ||
            visibleText.isNotBlank() ||
            appName.isNotBlank() ||
            packageName.isNotBlank() ||
            blockedBySecureFlag
}

data class SiriAiState(
    val phase: SiriPhase,
    val userQuery: String = "",
    val partialSpeech: String = "",
    val responseText: String = "",
    val rmsLevel: Float = 0f,
    val isStreaming: Boolean = false,
    val errorMessage: String? = null,
    val errorKind: SiriErrorKind? = null,
    val sessionId: Long = 0L,
    val listenGeneration: Int = 0,
) {
    val isStreamingOrThinking: Boolean
        get() = phase == SiriPhase.THINKING || (phase == SiriPhase.ANSWERING && isStreaming)

    val showsExpandedCard: Boolean
        get() = phase == SiriPhase.ANSWERING || phase == SiriPhase.TYPING || phase == SiriPhase.ERROR
}

object SiriConfig {
    const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
    const val MAX_HISTORY_TURNS = 10
    const val MAX_SCREEN_TEXT_CHARS = 2_400

    val ALLOWED_MODELS: List<String> = listOf(
        "gemini-2.5-flash",
        "gemini-2.5-pro",
    )

    private val sessionCounter = AtomicLong(0L)

    fun nextSessionId(): Long = sessionCounter.incrementAndGet()

    /** Allowlist model IDs before interpolating into the Gemini REST URL path. */
    fun sanitizeModel(model: String?): String {
        val candidate = model?.trim().orEmpty()
        return if (candidate in ALLOWED_MODELS) candidate else DEFAULT_GEMINI_MODEL
    }
}

/**
 * Strips heavy Markdown formatting from Gemini output so streamed text reads cleanly
 * inside the compact Liquid Glass Dynamic Island card.
 */
fun cleanSiriMarkdown(raw: String): String {
    if (raw.isEmpty()) return ""
    val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
    val lines = normalized.split('\n').map { line ->
        var s = line
        // Strip markdown headings (#, ##, ### ...)
        s = s.replace(Regex("^\\s{0,3}#{1,6}\\s+"), "")
        // Strip markdown blockquotes
        s = s.replace(Regex("^\\s*>\\s?"), "")
        // Replace markdown bullet prefixes (* item / - item) with clean bullet dot
        s = s.replace(Regex("^\\s*[-*+]\\s+"), "• ")
        // Strip fenced code block markers
        if (s.trimStart().startsWith("```")) {
            ""
        } else {
            s
        }
    }
    var joined = lines.joinToString("\n")
    // Strip bold/italic/inline-code wrappers while keeping content intact
    joined = joined.replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
    joined = joined.replace(Regex("__(.+?)__"), "$1")
    joined = joined.replace(Regex("`([^`]+)`"), "$1")
    // Strip leftover stray double-asterisks that appear mid-stream before closing token arrives
    joined = joined.replace("**", "")
    // Collapse 3+ consecutive newlines to at most 2
    joined = joined.replace(Regex("\n{3,}"), "\n\n")
    return joined.trimStart()
}

/** Localized text helper with first-class Indonesian copy alongside Russian/English. */
internal fun siriTr(ru: String, en: String, id: String): String =
    if (Lang.code == "id") id else tr(ru, en)
