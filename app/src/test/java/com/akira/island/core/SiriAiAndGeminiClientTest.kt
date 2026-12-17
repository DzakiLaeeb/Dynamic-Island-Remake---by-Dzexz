package com.akira.island.core

import androidx.compose.ui.unit.dp
import com.akira.island.data.IslandSettings
import com.akira.island.island.IosCompactHeight
import com.akira.island.island.activeHeight
import com.akira.island.island.generateSiriChimePcm
import com.akira.island.island.siriExpandedCardWidth
import com.akira.island.island.siriIdleWidth
import com.akira.island.island.siriThinkingHeight
import com.akira.island.island.siriThinkingWidth
import com.akira.island.service.SiriSentenceBuffer
import com.akira.island.service.computeScaledDimensions
import com.akira.island.service.detectSiriSpeechLocale
import com.akira.island.service.formatVisibleScreenLines
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import kotlin.math.abs

class SiriAiAndGeminiClientTest {
    @Test
    fun sanitizeModelEnforcesAllowlist() {
        assertEquals("gemini-2.5-flash", SiriConfig.sanitizeModel("gemini-2.5-flash"))
        assertEquals("gemini-2.5-pro", SiriConfig.sanitizeModel(" gemini-2.5-pro "))
        assertEquals("gemini-2.5-flash", SiriConfig.sanitizeModel("../evil/path"))
        assertEquals("gemini-2.5-flash", SiriConfig.sanitizeModel(""))
        assertEquals("gemini-2.5-flash", SiriConfig.sanitizeModel(null))
    }

    @Test
    fun cleanSiriMarkdownStripsHeavyFormattingCleanly() {
        val raw = "### Weather\n**Sunny** and `28°C` today.\n- Bring water\n* Wear sunglasses\n\n\n**Half streamed"
        val cleaned = cleanSiriMarkdown(raw)
        assertEquals("Weather\nSunny and 28°C today.\n• Bring water\n• Wear sunglasses\n\nHalf streamed", cleaned)
    }

    @Test
    fun buildRequestPayloadIncludesSystemInstructionAndCapsHistory() {
        val history = (1..14).map { i ->
            SiriTurn(role = if (i % 2 == 1) "user" else "model", text = "Turn $i")
        }
        val json = JSONObject(GeminiClient.buildRequestPayload(history, "Latest question"))
        assertTrue(json.has("system_instruction"))
        val contents = json.getJSONArray("contents")
        // MAX_HISTORY_TURNS (10) + 1 current user turn = 11
        assertEquals(SiriConfig.MAX_HISTORY_TURNS + 1, contents.length())
        assertEquals("Turn 5", contents.getJSONObject(0).getJSONArray("parts").getJSONObject(0).getString("text"))
        assertEquals("Latest question", contents.getJSONObject(10).getJSONArray("parts").getJSONObject(0).getString("text"))
    }

    @Test
    fun buildRequestPayloadAttachesMultimodalScreenContextOnlyToCurrentTurn() {
        val history = listOf(
            SiriTurn("user", "Previous turn"),
            SiriTurn("model", "Previous answer"),
        )
        val screen = SiriScreenContext(
            appName = "Chrome",
            packageName = "com.android.chrome",
            visibleText = "Promo Laptop 12 Juta",
            screenshotBase64 = "ZmFrZS1qcGVn",
        )
        val json = JSONObject(GeminiClient.buildRequestPayload(history, "Harga di layar berapa?", screen))
        val sysText = json.getJSONObject("system_instruction")
            .getJSONArray("parts").getJSONObject(0).getString("text")
        assertTrue(sysText.contains("current Android screen context"))

        val contents = json.getJSONArray("contents")
        assertEquals(3, contents.length())
        assertEquals(1, contents.getJSONObject(0).getJSONArray("parts").length())

        val currentParts = contents.getJSONObject(2).getJSONArray("parts")
        assertEquals(2, currentParts.length())
        val textPrompt = currentParts.getJSONObject(0).getString("text")
        assertTrue(textPrompt.contains("Chrome (com.android.chrome)"))
        assertTrue(textPrompt.contains("Promo Laptop 12 Juta"))
        assertTrue(textPrompt.contains("Harga di layar berapa?"))

        val inlineData = currentParts.getJSONObject(1).getJSONObject("inline_data")
        assertEquals("image/jpeg", inlineData.getString("mime_type"))
        assertEquals("ZmFrZS1qcGVn", inlineData.getString("data"))
    }

    @Test
    fun buildRequestPayloadRespectsSecureFlagWithoutLeakingImageOrText() {
        val screen = SiriScreenContext(
            appName = "BankApp",
            packageName = "com.example.bank",
            visibleText = "Secret balance",
            screenshotBase64 = "should-not-send",
            blockedBySecureFlag = true,
        )
        val json = JSONObject(GeminiClient.buildRequestPayload(emptyList(), "Apa isinya?", screen))
        val currentParts = json.getJSONArray("contents").getJSONObject(0).getJSONArray("parts")
        assertEquals(1, currentParts.length())
        val prompt = currentParts.getJSONObject(0).getString("text")
        assertTrue(prompt.contains("FLAG_SECURE"))
        assertFalse(prompt.contains("Secret balance"))
        assertFalse(json.toString().contains("should-not-send"))
    }

    @Test
    fun formatVisibleScreenLinesDeduplicatesAndCapsLength() {
        val formatted = formatVisibleScreenLines(
            listOf("   Hello   world ", "Hello world", "Button", "Button", "Another line here"),
            maxChars = 28,
        )
        assertEquals("Hello world\nButton", formatted)
    }

    @Test
    fun computeScaledDimensionsDownscalesPreservingAspectWithoutUpscaling() {
        assertEquals(461 to 1024, computeScaledDimensions(1080, 2400, maxDim = 1024))
        assertEquals(720 to 1000, computeScaledDimensions(720, 1000, maxDim = 1024))
    }

    @Test
    fun extractTextFromSseJsonHandlesStreamingChunksAndThoughtParts() {
        val chunk = """{"candidates":[{"content":{"parts":[{"thought":true,"text":"hidden"},{"text":"Hello "},{"text":"world!"}]}}]}"""
        assertEquals("Hello world!", GeminiClient.extractTextFromSseJson(chunk))
        assertNull(GeminiClient.extractTextFromSseJson("""{"candidates":[{"content":"""))
        assertEquals("", GeminiClient.extractTextFromSseJson("""{"candidates":[]}"""))
    }

    @Test
    fun mapHttpFailureCategorizesAuthAndQuotaErrors() {
        val invalid401 = GeminiClient.mapHttpFailure(401, "Unauthorized")
        assertEquals(SiriErrorKind.INVALID_API_KEY, invalid401.kind)

        val invalid400 = GeminiClient.mapHttpFailure(400, """{"error":{"message":"API_KEY_INVALID"}}""")
        assertEquals(SiriErrorKind.INVALID_API_KEY, invalid400.kind)

        val quota = GeminiClient.mapHttpFailure(429, "RESOURCE_EXHAUSTED")
        assertEquals(SiriErrorKind.QUOTA_EXCEEDED, quota.kind)
    }

    @Test
    fun detectSiriSpeechLocaleDistinguishesIndonesianAndEnglish() {
        assertEquals(
            "id",
            detectSiriSpeechLocale("Cuaca hari ini cukup cerah dan suhu sekitar 30 derajat.", defaultIndonesian = false).language,
        )
        assertEquals(
            Locale.US,
            detectSiriSpeechLocale("The weather today is sunny and warm with light breeze.", defaultIndonesian = true),
        )
        assertEquals("id", detectSiriSpeechLocale("42°C", defaultIndonesian = true).language)
        assertEquals(Locale.US, detectSiriSpeechLocale("42°C", defaultIndonesian = false))
    }

    @Test
    fun siriSentenceBufferSplitsStreamedSentencesWithoutBreakingDecimals() {
        val splitter = SiriSentenceBuffer()
        assertEquals(emptyList<String>(), splitter.append("Nilai pi adalah 3.14"))
        assertEquals(listOf("Nilai pi adalah 3.14."), splitter.append(". Bagus"))
        assertEquals(listOf("Bagus banget!"), splitter.append(" banget! Lanjut"))
        assertEquals("Lanjut", splitter.flush())
        assertNull(splitter.flush())
    }

    @Test
    fun generateSiriChimePcmProducesNonSilentBoundedWaveform() {
        val pcm = generateSiriChimePcm(minSamples = 8000)
        assertTrue(pcm.size >= 8000)
        val peak = pcm.maxOf { abs(it.toInt()) }
        assertTrue("Expected audible chime waveform, got peak=$peak", peak in 1000..Short.MAX_VALUE.toInt())
        assertEquals(0, pcm.last().toInt())
    }

    @Test
    fun siriThinkingDimensionsFollowUserActivitySettings() {
        val screenW = 412.dp
        val defaults = IslandSettings()
        assertEquals(104.dp, siriIdleWidth(defaults, screenW))
        assertEquals(144.dp, siriThinkingWidth(defaults, screenW))
        assertEquals(IosCompactHeight, siriThinkingHeight(defaults))

        val wideActivity = defaults.copy(width = 120, activeWidth = 110, height = 34, activeExtra = 8)
        assertEquals(120.dp, siriIdleWidth(wideActivity, screenW))
        assertEquals(230.dp, siriThinkingWidth(wideActivity, screenW))
        assertEquals(activeHeight(wideActivity), siriThinkingHeight(wideActivity))

        val customExpanded = defaults.copy(expandedWidthPercent = 70)
        val narrower = siriExpandedCardWidth(customExpanded, screenW, siriIdleWidth(customExpanded, screenW))
        val full = siriExpandedCardWidth(defaults, screenW, siriIdleWidth(defaults, screenW))
        assertTrue(narrower < full)
    }
}
