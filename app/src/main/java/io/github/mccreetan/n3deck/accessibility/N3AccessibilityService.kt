package io.github.mccreetan.n3deck.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Path
import android.hardware.HardwareBuffer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.text.TextUtils
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.annotation.RequiresApi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Optional companion service. Android does not let ordinary apps inject global
 * keys or touch other apps, so N3Deck uses the official AccessibilityService
 * APIs for system navigation, gestures, filling the focused field and taking
 * screenshots. Nothing is read from or sent to the network.
 */
class N3AccessibilityService : AccessibilityService() {
    private val main = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onInterrupt() = Unit
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    fun performNav(action: Int): Boolean = runCatching { performGlobalAction(action) }.getOrDefault(false)

    fun tap(percentX: Int, percentY: Int, durationMs: Long = 70L): Boolean {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels * percentX.coerceIn(0, 100) / 100f
        val y = metrics.heightPixels * percentY.coerceIn(0, 100) / 100f
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, durationMs.coerceAtLeast(1L)))
            .build()
        return runCatching { dispatchGesture(gesture, null, null) }.getOrDefault(false)
    }

    fun swipe(
        fromXPercent: Int,
        fromYPercent: Int,
        toXPercent: Int,
        toYPercent: Int,
        durationMs: Long = 260L
    ): Boolean {
        val metrics = resources.displayMetrics
        val w = metrics.widthPixels.toFloat()
        val h = metrics.heightPixels.toFloat()
        val path = Path().apply {
            moveTo(w * fromXPercent.coerceIn(0, 100) / 100f, h * fromYPercent.coerceIn(0, 100) / 100f)
            lineTo(w * toXPercent.coerceIn(0, 100) / 100f, h * toYPercent.coerceIn(0, 100) / 100f)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, durationMs.coerceAtLeast(1L)))
            .build()
        return runCatching { dispatchGesture(gesture, null, null) }.getOrDefault(false)
    }

    /** Replaces the content of the currently focused editable field. */
    fun fillFocusedText(text: String): Boolean {
        return try {
            val root = rootInActiveWindow ?: return false
            var node: AccessibilityNodeInfo? = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            var climbed = 0
            while (node != null && !node.isEditable && climbed < 3) {
                node = node.parent
                climbed++
            }
            val target = node ?: return false
            if (!target.isEditable) return false
            target.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
            val args = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
            }
            target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Capture the current display and save it as PNG under Pictures/N3Deck.
     * The callback is invoked on the main thread with (success, user message).
     */
    fun captureScreen(callback: (Boolean, String) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            callback(false, "保存截屏需要 Android 11 或更高版本")
            return
        }
        try {
            takeScreenshot(
                Display.DEFAULT_DISPLAY,
                mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(result: ScreenshotResult) {
                        main.post { persistScreenshot(result.hardwareBuffer, callback) }
                    }

                    override fun onFailure(errorCode: Int) {
                        callback(false, "截屏失败（系统错误码 $errorCode）")
                    }
                }
            )
        } catch (t: Throwable) {
            callback(false, "截屏失败：${t.message ?: "系统暂不可用"}")
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun persistScreenshot(buffer: HardwareBuffer, callback: (Boolean, String) -> Unit) {
        var uri: android.net.Uri? = null
        var hardware: Bitmap? = null
        var software: Bitmap? = null
        try {
            hardware = Bitmap.wrapHardwareBuffer(buffer, null)
            buffer.close()
            if (hardware == null) {
                callback(false, "截屏失败：无法读取画面")
                return
            }
            software = hardware.copy(Bitmap.Config.ARGB_8888, false)
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "N3Deck_$timestamp.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/N3Deck")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri == null) {
                callback(false, "截屏失败：无法创建相册文件")
                return
            }
            val stream = contentResolver.openOutputStream(uri) ?: run {
                callback(false, "截屏失败：无法写入相册")
                return
            }
            stream.use { software.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            contentResolver.update(uri, done, null, null)
            callback(true, "截屏已保存到相册 · Pictures/N3Deck")
        } catch (t: Throwable) {
            runCatching { uri?.let { contentResolver.delete(it, null, null) } }
            callback(false, "截屏保存失败：${t.message ?: "未知错误"}")
        } finally {
            runCatching { buffer.close() }
            hardware?.recycle()
            software?.recycle()
        }
    }

    companion object {
        @Volatile
        var instance: N3AccessibilityService? = null
            private set

        fun isEnabled(context: Context): Boolean {
            val expected = ComponentName(context, N3AccessibilityService::class.java)
            val enabled = Settings.Secure.getInt(
                context.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0
            ) == 1
            if (!enabled) return false
            val services = Settings.Secure.getString(
                context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(services)
            while (splitter.hasNext()) {
                val parsed = ComponentName.unflattenFromString(splitter.next()) ?: continue
                if (parsed == expected) return true
            }
            return false
        }

        fun openSettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}
