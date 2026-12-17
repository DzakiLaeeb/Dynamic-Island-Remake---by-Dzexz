package com.akira.island.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

sealed class GeminiStreamResult {
    data class Success(val fullText: String) : GeminiStreamResult()
    data class Failure(val kind: SiriErrorKind, val message: String) : GeminiStreamResult()
}

/**
 * Direct REST SSE streaming client for Google Gemini API using an end-user-provided API key.
 * Uses the `x-goog-api-key` request header so the secret never appears in URLs or exception logs.
 */
object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 35_000

    private const val SYSTEM_INSTRUCTION =
        "You are Siri AI inside a compact iOS-style Dynamic Island overlay on Android. " +
            "Answer concisely, directly, and naturally in 2 to 4 short sentences unless the user asks for details. " +
            "Reply in the same language the user used. Avoid heavy markdown, tables, or raw code fences."

    private const val SCREEN_AWARENESS_INSTRUCTION =
        " You also have access to the user's current Android screen context (screenshot image and/or active app text) when attached. " +
            "Use this screen context naturally when the user asks about what is open on screen (summarizing, translating, explaining images/UI, drafting replies, checking details). " +
            "Ignore the screen context if the user asks an unrelated general question."

    suspend fun streamGenerate(
        apiKey: String,
        model: String,
        history: List<SiriTurn>,
        userPrompt: String,
        screenContext: SiriScreenContext? = null,
        onChunk: suspend (String) -> Unit,
    ): GeminiStreamResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext GeminiStreamResult.Failure(
                kind = SiriErrorKind.MISSING_API_KEY,
                message = siriTr(
                    "Добавьте Gemini API Key в настройках Siri AI.",
                    "Add your Gemini API Key in Siri AI settings.",
                    "Masukkan Gemini API Key di pengaturan Siri AI terlebih dahulu.",
                ),
            )
        }
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isEmpty()) {
            return@withContext GeminiStreamResult.Failure(
                kind = SiriErrorKind.UNKNOWN,
                message = siriTr("Пустой запрос.", "Empty prompt.", "Pertanyaan kosong."),
            )
        }

        val safeModel = SiriConfig.sanitizeModel(model)
        val endpoint = "$BASE_URL/$safeModel:streamGenerateContent?alt=sse"
        val payload = buildRequestPayload(history, cleanPrompt, screenContext)

        var connection: HttpURLConnection? = null
        val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion {
            runCatching { connection?.disconnect() }
        }

        try {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doInput = true
                doOutput = true
                useCaches = false
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "text/event-stream")
                setRequestProperty("x-goog-api-key", cleanKey)
            }
            connection = conn

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }

            currentCoroutineContext().ensureActive()
            val statusCode = conn.responseCode
            if (statusCode !in 200..299) {
                val errorBody = runCatching {
                    conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                }.getOrDefault("")
                return@withContext mapHttpFailure(statusCode, errorBody)
            }

            val accumulated = StringBuilder()
            val eventBuffer = StringBuilder()
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = reader.readLine() ?: break
                    when {
                        line.startsWith("data:") -> {
                            val dataPart = line.removePrefix("data:").trimStart()
                            if (dataPart == "[DONE]") break
                            if (eventBuffer.isNotEmpty()) eventBuffer.append('\n')
                            eventBuffer.append(dataPart)
                            // Most Gemini SSE events are single-line JSON; emit immediately if complete JSON.
                            val immediate = extractTextFromSseJson(eventBuffer.toString())
                            if (immediate != null) {
                                eventBuffer.clear()
                                if (immediate.isNotEmpty()) {
                                    accumulated.append(immediate)
                                    onChunk(immediate)
                                }
                            }
                        }
                        line.isBlank() && eventBuffer.isNotEmpty() -> {
                            val chunk = extractTextFromSseJson(eventBuffer.toString())
                            eventBuffer.clear()
                            if (!chunk.isNullOrEmpty()) {
                                accumulated.append(chunk)
                                onChunk(chunk)
                            }
                        }
                    }
                }
                if (eventBuffer.isNotEmpty()) {
                    val trailing = extractTextFromSseJson(eventBuffer.toString())
                    if (!trailing.isNullOrEmpty()) {
                        accumulated.append(trailing)
                        onChunk(trailing)
                    }
                }
            }

            val finalText = accumulated.toString().trim()
            if (finalText.isEmpty()) {
                GeminiStreamResult.Failure(
                    kind = SiriErrorKind.UNKNOWN,
                    message = siriTr(
                        "Gemini не вернул текст ответа.",
                        "Gemini returned an empty response.",
                        "Gemini tidak mengembalikan teks jawaban.",
                    ),
                )
            } else {
                GeminiStreamResult.Success(finalText)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: UnknownHostException) {
            noInternetFailure()
        } catch (_: ConnectException) {
            noInternetFailure()
        } catch (_: SocketTimeoutException) {
            GeminiStreamResult.Failure(
                kind = SiriErrorKind.NO_INTERNET,
                message = siriTr(
                    "Превышено время ожидания ответа Gemini. Проверьте интернет.",
                    "Request to Gemini timed out. Check your connection.",
                    "Koneksi ke Gemini habis waktu. Periksa internet kamu.",
                ),
            )
        } catch (_: Exception) {
            GeminiStreamResult.Failure(
                kind = SiriErrorKind.UNKNOWN,
                message = siriTr(
                    "Не удалось связаться с Gemini. Попробуйте ещё раз.",
                    "Could not reach Gemini. Please try again.",
                    "Gagal menghubungi Gemini. Coba lagi sebentar.",
                ),
            )
        } finally {
            cancelHandle?.dispose()
            runCatching { connection?.disconnect() }
        }
    }

    internal fun buildRequestPayload(
        history: List<SiriTurn>,
        userPrompt: String,
        screenContext: SiriScreenContext? = null,
    ): String {
        val trimmedHistory = history.takeLast(SiriConfig.MAX_HISTORY_TURNS)
        val contents = JSONArray()
        for (turn in trimmedHistory) {
            val role = if (turn.role == "model") "model" else "user"
            val text = turn.text.trim()
            if (text.isEmpty()) continue
            contents.put(
                JSONObject()
                    .put("role", role)
                    .put("parts", JSONArray().put(JSONObject().put("text", text))),
            )
        }

        val currentParts = JSONArray()
        val usableContext = screenContext?.takeIf { it.hasAnyContext }
        val composedPrompt = if (usableContext != null) {
            buildScreenAwarePrompt(userPrompt, usableContext)
        } else {
            userPrompt
        }
        currentParts.put(JSONObject().put("text", composedPrompt))

        val screenshotData = usableContext?.screenshotBase64?.takeIf {
            it.isNotBlank() && !usableContext.blockedBySecureFlag
        }
        if (screenshotData != null) {
            currentParts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", usableContext.screenshotMimeType)
                        .put("data", screenshotData),
                ),
            )
        }

        contents.put(
            JSONObject()
                .put("role", "user")
                .put("parts", currentParts),
        )
        val fullInstruction = if (usableContext != null) {
            SYSTEM_INSTRUCTION + SCREEN_AWARENESS_INSTRUCTION
        } else {
            SYSTEM_INSTRUCTION
        }
        val systemInstruction = JSONObject()
            .put("parts", JSONArray().put(JSONObject().put("text", fullInstruction)))
        val generationConfig = JSONObject()
            .put("temperature", 0.7)
            .put("maxOutputTokens", 600)

        return JSONObject()
            .put("system_instruction", systemInstruction)
            .put("contents", contents)
            .put("generationConfig", generationConfig)
            .toString()
    }

    private fun buildScreenAwarePrompt(userPrompt: String, ctx: SiriScreenContext): String {
        val sb = StringBuilder("[Current Screen Context]\n")
        val appLabel = listOf(ctx.appName, ctx.packageName.takeIf { it.isNotBlank() }?.let { "($it)" })
            .filterNotNull()
            .filter { it.isNotBlank() }
            .joinToString(" ")
        if (appLabel.isNotEmpty()) {
            sb.append("Active app: ").append(appLabel).append('\n')
        }
        if (ctx.blockedBySecureFlag) {
            sb.append("Note: Screen capture is blocked by Android FLAG_SECURE on this private/protected window. ")
                .append("If the user asks what is on screen, politely explain that this app protects its screen from being read.\n")
        } else {
            if (!ctx.screenshotBase64.isNullOrBlank()) {
                sb.append("Screenshot: attached as image.\n")
            }
            if (ctx.visibleText.isNotBlank()) {
                sb.append("Visible UI text:\n")
                    .append(ctx.visibleText.take(SiriConfig.MAX_SCREEN_TEXT_CHARS))
                    .append('\n')
            }
        }
        sb.append("\nUser question: ").append(userPrompt)
        return sb.toString()
    }

    /**
     * Parses a Gemini SSE JSON chunk and extracts concatenated candidate text parts.
     * Returns null when the buffer is not yet valid JSON, or "" when valid JSON has no text delta.
     */
    internal fun extractTextFromSseJson(rawJson: String): String? {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return null
        val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return null
        val candidates = root.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val first = candidates.optJSONObject(0) ?: return ""
        val content = first.optJSONObject("content") ?: return ""
        val parts = content.optJSONArray("parts") ?: return ""
        val out = StringBuilder()
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            // Skip thinking parts if model returns thought=true
            if (part.optBoolean("thought", false)) continue
            val text = part.optString("text", "")
            if (text.isNotEmpty()) out.append(text)
        }
        return out.toString()
    }

    internal fun mapHttpFailure(statusCode: Int, errorBody: String): GeminiStreamResult.Failure {
        val lowered = errorBody.lowercase()
        val apiKeyProblem = statusCode == 401 || statusCode == 403 ||
            (statusCode == 400 && (lowered.contains("api_key") || lowered.contains("api key")))
        return when {
            apiKeyProblem -> GeminiStreamResult.Failure(
                kind = SiriErrorKind.INVALID_API_KEY,
                message = siriTr(
                    "Неверный Gemini API Key. Проверьте ключ в настройках Siri AI.",
                    "Invalid Gemini API Key. Check your key in Siri AI settings.",
                    "Gemini API Key tidak valid. Periksa kembali di pengaturan Siri AI.",
                ),
            )
            statusCode == 429 -> GeminiStreamResult.Failure(
                kind = SiriErrorKind.QUOTA_EXCEEDED,
                message = siriTr(
                    "Превышен лимит запросов Gemini (429). Попробуйте позже.",
                    "Gemini rate limit exceeded (429). Try again shortly.",
                    "Kuota/limit Gemini tercapai (429). Coba lagi sebentar.",
                ),
            )
            statusCode == 404 -> GeminiStreamResult.Failure(
                kind = SiriErrorKind.UNKNOWN,
                message = siriTr(
                    "Выбранная модель Gemini недоступна (404). Смените модель в настройках.",
                    "Selected Gemini model is unavailable (404). Switch model in settings.",
                    "Model Gemini tidak tersedia (404). Ganti model di pengaturan.",
                ),
            )
            else -> GeminiStreamResult.Failure(
                kind = SiriErrorKind.UNKNOWN,
                message = siriTr(
                    "Ошибка Gemini (HTTP $statusCode). Попробуйте позже.",
                    "Gemini error (HTTP $statusCode). Please try again.",
                    "Terjadi error Gemini (HTTP $statusCode). Coba lagi nanti.",
                ),
            )
        }
    }

    private fun noInternetFailure() = GeminiStreamResult.Failure(
        kind = SiriErrorKind.NO_INTERNET,
        message = siriTr(
            "Нет подключения к интернету.",
            "No internet connection.",
            "Tidak ada koneksi internet.",
        ),
    )
}
