package com.akira.island.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.util.Base64
import android.view.Display
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.akira.island.core.SiriConfig
import com.akira.island.core.SiriScreenContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.util.ArrayDeque
import kotlin.coroutines.resume
import kotlin.math.roundToInt

private const val MAX_SCREENSHOT_DIM_PX = 1024
private const val JPEG_QUALITY = 78
private const val MAX_A11Y_NODES = 240
private const val MAX_A11Y_DEPTH = 24
private const val SCREENSHOT_TIMEOUT_MS = 1_800L
private const val RECENT_SCREENSHOT_TTL_MS = 2_500L
private const val MIN_BACKDROP_CROP_HEIGHT_PX = 1300

internal data class SiriScreenCaptureResult(
    val context: SiriScreenContext?,
    val backdropBitmap: ImageBitmap?,
)

/**
 * Pure text formatter for accessibility screen lines: trims whitespace, collapses runs of spaces,
 * removes adjacent duplicates, and caps length cleanly at [maxChars].
 */
internal fun formatVisibleScreenLines(
    lines: Iterable<String>,
    maxChars: Int = SiriConfig.MAX_SCREEN_TEXT_CHARS,
): String {
    if (maxChars <= 0) return ""
    val out = StringBuilder()
    var lastLine: String? = null
    val seenShort = HashSet<String>(64)

    for (raw in lines) {
        val clean = raw.replace(Regex("\\s+"), " ").trim()
        if (clean.isEmpty()) continue
        if (clean == lastLine) continue
        if (clean.length <= 48 && !seenShort.add(clean)) continue
        lastLine = clean

        val separatorLen = if (out.isEmpty()) 0 else 1
        if (out.length + separatorLen + clean.length > maxChars) {
            val remaining = maxChars - out.length - separatorLen
            if (remaining > 24) {
                if (separatorLen > 0) out.append('\n')
                out.append(clean, 0, remaining - 1).append('…')
            }
            break
        }
        if (separatorLen > 0) out.append('\n')
        out.append(clean)
    }
    return out.toString()
}

internal fun computeScaledDimensions(width: Int, height: Int, maxDim: Int = MAX_SCREENSHOT_DIM_PX): Pair<Int, Int> {
    if (width <= 0 || height <= 0) return 1 to 1
    val largest = maxOf(width, height)
    if (largest <= maxDim) return width to height
    val scale = maxDim.toFloat() / largest.toFloat()
    val w = (width * scale).roundToInt().coerceAtLeast(1)
    val h = (height * scale).roundToInt().coerceAtLeast(1)
    return w to h
}

/**
 * Captures the currently visible Android screen for Siri AI:
 * - On Android 11+ (API 30+), captures a cropped top-screen [ImageBitmap] for Liquid Glass lens
 *   refraction and (when enabled) a downscaled JPEG screenshot for Gemini multimodal context via
 *   a single [AccessibilityService.takeScreenshot] call.
 * - Simultaneously extracts the active app name and visible non-password text from
 *   [AccessibilityService.getWindows] as fast structured context (and fallback for API < 30).
 */
internal class SiriScreenReader(private val service: AccessibilityService) {

    private data class WindowTextSnapshot(
        val packageName: String,
        val appName: String,
        val visibleText: String,
    )

    private sealed class CaptureOutcome {
        data class Ready(
            val base64Jpeg: String?,
            val backdropBitmap: ImageBitmap?,
        ) : CaptureOutcome()

        data object SecureBlocked : CaptureOutcome()
        data object RateLimited : CaptureOutcome()
        data object Unavailable : CaptureOutcome()
    }

    @Volatile
    private var cachedAtMs: Long = 0L

    @Volatile
    private var cachedPackage: String = ""

    @Volatile
    private var cachedBase64: String? = null

    @Volatile
    private var cachedBackdropBitmap: ImageBitmap? = null

    fun clearCache() {
        cachedAtMs = 0L
        cachedPackage = ""
        cachedBase64 = null
        cachedBackdropBitmap = null
    }

    suspend fun captureScreenContext(): SiriScreenContext? =
        captureScreenContextAndBackdrop(includeGeminiContext = true).context

    suspend fun captureScreenContextAndBackdrop(includeGeminiContext: Boolean): SiriScreenCaptureResult {
        val snapshot = if (includeGeminiContext) {
            withContext(Dispatchers.Main.immediate) {
                extractActiveWindowSnapshot()
            }
        } else {
            null
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            val ctx = snapshot?.let {
                SiriScreenContext(
                    appName = it.appName,
                    packageName = it.packageName,
                    visibleText = it.visibleText,
                )
            }?.takeIf { it.hasAnyContext }
            return SiriScreenCaptureResult(context = ctx, backdropBitmap = null)
        }

        val outcome = when (val first = captureScreenshotOnce(includeJpeg = includeGeminiContext)) {
            is CaptureOutcome.RateLimited -> {
                val now = SystemClock.elapsedRealtime()
                val recentBase64 = cachedBase64
                val recentBackdrop = cachedBackdropBitmap
                val packageOk = !includeGeminiContext ||
                    snapshot == null ||
                    snapshot.packageName == cachedPackage
                if (now - cachedAtMs <= RECENT_SCREENSHOT_TTL_MS &&
                    packageOk &&
                    recentBackdrop != null &&
                    (!includeGeminiContext || recentBase64 != null)
                ) {
                    CaptureOutcome.Ready(
                        base64Jpeg = if (includeGeminiContext) recentBase64 else null,
                        backdropBitmap = recentBackdrop,
                    )
                } else {
                    delay(420L)
                    captureScreenshotOnce(includeJpeg = includeGeminiContext)
                }
            }
            else -> first
        }

        return when (outcome) {
            is CaptureOutcome.SecureBlocked -> {
                clearCache()
                val ctx = if (includeGeminiContext) {
                    SiriScreenContext(
                        appName = snapshot?.appName.orEmpty(),
                        packageName = snapshot?.packageName.orEmpty(),
                        visibleText = "",
                        screenshotBase64 = null,
                        blockedBySecureFlag = true,
                    )
                } else {
                    null
                }
                SiriScreenCaptureResult(context = ctx, backdropBitmap = null)
            }
            is CaptureOutcome.Ready -> {
                cachedAtMs = SystemClock.elapsedRealtime()
                if (includeGeminiContext) {
                    cachedPackage = snapshot?.packageName.orEmpty()
                    if (outcome.base64Jpeg != null) {
                        cachedBase64 = outcome.base64Jpeg
                    }
                }
                if (outcome.backdropBitmap != null) {
                    cachedBackdropBitmap = outcome.backdropBitmap
                }
                val ctx = if (includeGeminiContext) {
                    SiriScreenContext(
                        appName = snapshot?.appName.orEmpty(),
                        packageName = snapshot?.packageName.orEmpty(),
                        visibleText = snapshot?.visibleText.orEmpty(),
                        screenshotBase64 = outcome.base64Jpeg,
                    )
                } else {
                    null
                }
                SiriScreenCaptureResult(
                    context = ctx,
                    backdropBitmap = outcome.backdropBitmap,
                )
            }
            is CaptureOutcome.RateLimited, CaptureOutcome.Unavailable -> {
                val ctx = snapshot?.let {
                    SiriScreenContext(
                        appName = it.appName,
                        packageName = it.packageName,
                        visibleText = it.visibleText,
                    )
                }?.takeIf { it.hasAnyContext }
                SiriScreenCaptureResult(context = ctx, backdropBitmap = null)
            }
        }
    }

    private suspend fun captureScreenshotOnce(includeJpeg: Boolean): CaptureOutcome {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return CaptureOutcome.Unavailable
        val rawResult = withTimeoutOrNull(SCREENSHOT_TIMEOUT_MS) {
            suspendCancellableCoroutine<Result<AccessibilityService.ScreenshotResult>> { cont ->
                runCatching {
                    service.takeScreenshot(
                        Display.DEFAULT_DISPLAY,
                        service.mainExecutor,
                        object : AccessibilityService.TakeScreenshotCallback {
                            override fun onSuccess(screenshot: AccessibilityService.ScreenshotResult) {
                                if (cont.isActive) {
                                    cont.resume(Result.success(screenshot))
                                } else {
                                    runCatching { screenshot.hardwareBuffer.close() }
                                }
                            }

                            override fun onFailure(errorCode: Int) {
                                if (cont.isActive) {
                                    cont.resume(Result.failure(ScreenshotError(errorCode)))
                                }
                            }
                        },
                    )
                }.onFailure { err ->
                    if (cont.isActive) cont.resume(Result.failure(err))
                }
            }
        } ?: return CaptureOutcome.Unavailable

        if (rawResult.isFailure) {
            val code = (rawResult.exceptionOrNull() as? ScreenshotError)?.code ?: -1
            return when (code) {
                AccessibilityService.ERROR_TAKE_SCREENSHOT_SECURE_WINDOW -> CaptureOutcome.SecureBlocked
                AccessibilityService.ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT -> CaptureOutcome.RateLimited
                else -> CaptureOutcome.Unavailable
            }
        }

        val screenshot = rawResult.getOrNull() ?: return CaptureOutcome.Unavailable
        val processed = withContext(Dispatchers.Default) {
            processScreenshot(screenshot, includeJpeg = includeJpeg)
        }
        return if (processed != null) {
            CaptureOutcome.Ready(base64Jpeg = processed.first, backdropBitmap = processed.second)
        } else {
            CaptureOutcome.Unavailable
        }
    }

    private fun processScreenshot(
        result: AccessibilityService.ScreenshotResult,
        includeJpeg: Boolean,
    ): Pair<String?, ImageBitmap?>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val buffer = result.hardwareBuffer
        var hwBitmap: Bitmap? = null
        var softBitmap: Bitmap? = null
        var scaledBitmap: Bitmap? = null
        var backdropRawBitmap: Bitmap? = null
        var backdropConverted = false
        return try {
            hwBitmap = Bitmap.wrapHardwareBuffer(buffer, result.colorSpace) ?: return null
            softBitmap = hwBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return null
            hwBitmap.recycle()
            hwBitmap = null

            val cropHeight = minOf(
                softBitmap.height,
                maxOf(MIN_BACKDROP_CROP_HEIGHT_PX, (softBitmap.height * 0.62f).roundToInt()),
            ).coerceAtLeast(1)
            val cropped = if (cropHeight < softBitmap.height) {
                Bitmap.createBitmap(softBitmap, 0, 0, softBitmap.width, cropHeight)
            } else {
                softBitmap
            }
            backdropRawBitmap = cropped
            val backdropImageBitmap = cropped.asImageBitmap()
            backdropConverted = true

            val base64 = if (includeJpeg) {
                val (targetW, targetH) = computeScaledDimensions(softBitmap.width, softBitmap.height)
                val encodeBitmap = if (targetW != softBitmap.width || targetH != softBitmap.height) {
                    scaledBitmap = Bitmap.createScaledBitmap(softBitmap, targetW, targetH, true)
                    scaledBitmap
                } else {
                    softBitmap
                }
                val stream = ByteArrayOutputStream(96 * 1024)
                val ok = encodeBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)
                if (!ok) null else Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
            } else {
                null
            }
            base64 to backdropImageBitmap
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { scaledBitmap?.recycle() }
            if (softBitmap != null && (!backdropConverted || softBitmap !== backdropRawBitmap)) {
                runCatching { softBitmap.recycle() }
            }
            if (!backdropConverted && backdropRawBitmap != null && backdropRawBitmap !== softBitmap) {
                runCatching { backdropRawBitmap.recycle() }
            }
            runCatching { hwBitmap?.recycle() }
            runCatching { buffer.close() }
        }
    }

    @Suppress("DEPRECATION")
    private fun extractActiveWindowSnapshot(): WindowTextSnapshot? {
        val windowsList = runCatching { service.windows.orEmpty() }.getOrDefault(emptyList())
        if (windowsList.isEmpty()) return null
        val imePackages = runCatching {
            service.getSystemService(InputMethodManager::class.java)
                ?.enabledInputMethodList
                .orEmpty()
                .map { it.packageName }
                .toSet()
        }.getOrDefault(emptySet())

        try {
            val candidates = windowsList
                .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
                .sortedWith(
                    compareByDescending<AccessibilityWindowInfo> { it.isActive }
                        .thenByDescending { it.isFocused },
                )

            for (window in candidates) {
                val root = window.root ?: continue
                val pkg = root.packageName?.toString().orEmpty()
                val cls = root.className?.toString().orEmpty()
                if (pkg.isBlank() || pkg == "com.android.systemui" || pkg in imePackages ||
                    cls.contains("inputmethod", ignoreCase = true)
                ) {
                    root.recycle()
                    continue
                }

                val collected = collectVisibleTexts(root) // recycles root inside
                // If SiriTriggerActivity (our translucent trampoline) is momentarily at top with no UI, skip it.
                if (pkg == service.packageName && collected.isEmpty()) {
                    continue
                }

                val visibleText = formatVisibleScreenLines(collected)
                val appName = resolveAppName(pkg)
                return WindowTextSnapshot(
                    packageName = pkg,
                    appName = appName,
                    visibleText = visibleText,
                )
            }
            return null
        } finally {
            for (window in windowsList) {
                runCatching { window.recycle() }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun collectVisibleTexts(root: AccessibilityNodeInfo): List<String> {
        val out = ArrayList<String>(48)
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(root to 0)
        var visited = 0

        try {
            while (queue.isNotEmpty() && visited < MAX_A11Y_NODES) {
                val (node, depth) = queue.removeFirst()
                visited++
                try {
                    if (!node.isVisibleToUser || node.isPassword) continue

                    val text = node.text?.toString()?.trim().orEmpty()
                    if (text.isNotEmpty()) out.add(text)

                    val desc = node.contentDescription?.toString()?.trim().orEmpty()
                    if (desc.isNotEmpty() && desc != text) out.add(desc)

                    if (depth < MAX_A11Y_DEPTH) {
                        val remainingBudget = MAX_A11Y_NODES - visited - queue.size
                        val childLimit = minOf(node.childCount, remainingBudget.coerceAtLeast(0))
                        for (i in 0 until childLimit) {
                            node.getChild(i)?.let { queue.add(it to (depth + 1)) }
                        }
                    }
                } finally {
                    runCatching { node.recycle() }
                }
            }
        } finally {
            while (queue.isNotEmpty()) {
                runCatching { queue.removeFirst().first.recycle() }
            }
        }
        return out
    }

    private fun resolveAppName(pkg: String): String {
        if (pkg.isBlank()) return ""
        return runCatching {
            val pm = service.packageManager
            val info = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(info).toString().trim()
        }.getOrDefault("")
    }

    private class ScreenshotError(val code: Int) : Exception("takeScreenshot failed with code=$code")
}
