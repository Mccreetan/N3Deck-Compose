package io.github.mccreetan.n3deck.action

import android.accessibilityservice.AccessibilityService
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import io.github.mccreetan.n3deck.accessibility.N3AccessibilityService
import io.github.mccreetan.n3deck.model.ActionConfig
import io.github.mccreetan.n3deck.model.ActionType
import io.github.mccreetan.n3deck.model.ControlId
import io.github.mccreetan.n3deck.model.MacroStep
import io.github.mccreetan.n3deck.model.MacroStepType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class ActionResult(val success: Boolean, val message: String, val toast: Boolean = true)

/** Implemented by the ViewModel: actions that change deck state rather than Android state. */
interface DockActionCallbacks {
    fun adjustDockBrightness(delta: Int): String
    fun toggleDockSleep(): String
    fun cycleScene(offset: Int): String
    fun openScene(profileId: String): String
    fun weatherSummary(city: String): String?
}

/**
 * Executes actions on the Android handset. Runs on the main dispatcher so
 * AccessibilityService, Toast and system Intents are always invoked safely.
 */
class ActionExecutor(private val appContext: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audio by lazy { appContext.getSystemService(AudioManager::class.java) }
    private val camera by lazy { appContext.getSystemService(CameraManager::class.java) }
    private var torchOn = false
    private data class PendingTorch(val control: ControlId?, val action: ActionConfig)
    private var pendingTorch: PendingTorch? = null

    var callbacks: DockActionCallbacks? = null
    var onLog: ((ControlId?, ActionConfig, ActionResult) -> Unit)? = null
    /** Provided by the foreground Activity, or null while N3Deck is not visible. */
    var cameraPermissionRequester: (() -> Unit)? = null

    fun perform(action: ActionConfig, control: ControlId?) {
        if (action.type == ActionType.EMPTY) return
        if (action.type == ActionType.MULTI_ACTION) {
            scope.launch {
                val result = runMacro(action.macro)
                report(control, action, result)
            }
        } else {
            if (action.type == ActionType.TORCH && !hasCameraPermission()) {
                requestTorchPermission(control, action)
            } else {
                val result = executeSimple(action.type, action.text, action.value, toast = true)
                report(control, action, result)
            }
        }
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    private fun requestTorchPermission(control: ControlId?, action: ActionConfig) {
        if (pendingTorch != null) return
        val requester = cameraPermissionRequester
        if (requester == null) {
            report(control, action, failure("请先将 N3Deck 回到前台并试运行一次手电筒，以允许相机权限"))
            return
        }
        pendingTorch = PendingTorch(control, action)
        runCatching {
            Toast.makeText(appContext, "需要相机权限才能控制手电筒，请在弹窗中允许", Toast.LENGTH_SHORT).show()
        }
        try {
            requester()
        } catch (t: Throwable) {
            pendingTorch = null
            report(control, action, failure("无法请求相机权限：${t.message ?: "请稍后重试"}"))
        }
    }

    /** Called by the Activity's permission-result contract. Retries the pending torch action. */
    fun onCameraPermissionResult(granted: Boolean) {
        val pending = pendingTorch ?: return
        pendingTorch = null
        if (!granted) {
            report(pending.control, pending.action, failure("相机权限被拒绝，无法控制手电筒；可在系统设置中重新授权"))
            return
        }
        val result = executeSimple(ActionType.TORCH, "", 0, toast = true)
        report(pending.control, pending.action, result)
    }

    private fun report(control: ControlId?, action: ActionConfig, result: ActionResult) {
        if (result.message.isNotBlank() && result.toast) {
            runCatching { Toast.makeText(appContext, result.message, Toast.LENGTH_SHORT).show() }
        }
        onLog?.invoke(control, action, result)
    }

    private fun executeSimple(
        type: ActionType,
        text: String,
        value: Int,
        toast: Boolean
    ): ActionResult = when (type) {
        ActionType.EMPTY -> ok("", toast = false)
        ActionType.MEDIA_PLAY -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "已发送播放 / 暂停指令", toast)
        ActionType.MEDIA_NEXT -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, "已切换到下一曲", toast)
        ActionType.MEDIA_PREV -> dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "已切换到上一曲", toast)
        ActionType.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE, "音量已调高", toast)
        ActionType.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER, "音量已调低", toast)
        ActionType.VOLUME_MUTE -> toggleMute(toast)
        ActionType.NAV_BACK -> globalAction(AccessibilityService.GLOBAL_ACTION_BACK, "返回上一级")
        ActionType.NAV_HOME -> globalAction(AccessibilityService.GLOBAL_ACTION_HOME, "已回到主屏幕")
        ActionType.NAV_RECENTS -> globalAction(AccessibilityService.GLOBAL_ACTION_RECENTS, "已打开最近任务")
        ActionType.NAV_NOTIFICATIONS -> globalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, "已展开通知栏")
        ActionType.NAV_QUICK_SETTINGS -> globalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, "已展开快捷设置")
        ActionType.NAV_POWER -> globalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG, "已呼出电源菜单")
        ActionType.NAV_SPLIT -> globalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN, "已切换分屏模式")
        ActionType.SCREENSHOT -> captureScreen()
        ActionType.SET_TEXT -> fillText(text)
        ActionType.OPEN_APP -> openApp(text)
        ActionType.OPEN_URL -> openUrl(text)
        ActionType.CLOCK -> launchSystem(
            Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            "已打开时钟", "无法打开系统时钟"
        )
        ActionType.DATE -> launchSystem(
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            "已打开日历", "此设备没有可用的日历应用"
        )
        ActionType.SYSTEM -> launchSystem(
            Intent(Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            "已打开电量信息", "无法打开电量信息"
        )
        ActionType.WEATHER -> {
            val summary = callbacks?.weatherSummary(text)
            if (summary != null) ok("天气刷新成功 · $summary") else ok("天气数据刷新中，请稍候")
        }
        ActionType.BRIGHTNESS_UP -> ok(callbacks?.adjustDockBrightness(value.takeIf { it > 0 } ?: 10) ?: "N3 未连接")
        ActionType.BRIGHTNESS_DOWN -> ok(callbacks?.adjustDockBrightness(-(value.takeIf { it > 0 } ?: 10)) ?: "N3 未连接")
        ActionType.SLEEP_TOGGLE -> ok(callbacks?.toggleDockSleep() ?: "N3 未连接")
        ActionType.SCENE_NEXT -> ok(callbacks?.cycleScene(1) ?: "没有可切换的场景")
        ActionType.SCENE_PREV -> ok(callbacks?.cycleScene(-1) ?: "没有可切换的场景")
        ActionType.SCENE_OPEN -> ok(callbacks?.openScene(text) ?: "目标场景不存在")
        ActionType.TORCH -> toggleTorch()
        ActionType.ASSISTANT -> launchSystem(
            Intent(Intent.ACTION_ASSIST).addCategory(Intent.CATEGORY_DEFAULT)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            "已唤醒语音助手", "未找到可用的语音助手"
        )
        ActionType.MULTI_ACTION -> failure("组合动作需要异步执行")
    }

    private suspend fun runMacro(steps: List<MacroStep>): ActionResult {
        if (steps.isEmpty()) return failure("组合动作还没有步骤，请在编辑页添加")
        for ((index, step) in steps.withIndex()) {
            val result = runStep(step)
            if (!result.success) {
                return ActionResult(false, "第 ${index + 1} 步失败：${result.message}", toast = true)
            }
        }
        return ok("组合动作已完成 · ${steps.size} 个步骤", toast = false)
    }

    private suspend fun runStep(step: MacroStep): ActionResult {
        return when (step.type) {
            MacroStepType.WAIT -> {
                delay(step.value.coerceIn(0, 60_000).toLong())
                ok("")
            }
            MacroStepType.TAP -> withAccessibility { it.tap(step.x, step.y) }
            MacroStepType.SWIPE_UP -> withAccessibility { it.swipe(50, 78, 50, 24) }
            MacroStepType.SWIPE_DOWN -> withAccessibility { it.swipe(50, 24, 50, 78) }
            MacroStepType.SWIPE_LEFT -> withAccessibility { it.swipe(82, 52, 18, 52) }
            MacroStepType.SWIPE_RIGHT -> withAccessibility { it.swipe(18, 52, 82, 52) }
            MacroStepType.SET_TEXT -> {
                val service = N3AccessibilityService.instance
                    ?: return failure("无障碍服务未开启，无法填入文本")
                if (service.fillFocusedText(step.text)) ok("已填入文本") else failure("当前没有可编辑的输入框")
            }
            MacroStepType.NAV_BACK -> macroGlobal(AccessibilityService.GLOBAL_ACTION_BACK)
            MacroStepType.NAV_HOME -> macroGlobal(AccessibilityService.GLOBAL_ACTION_HOME)
            MacroStepType.NAV_RECENTS -> macroGlobal(AccessibilityService.GLOBAL_ACTION_RECENTS)
            MacroStepType.NAV_NOTIFICATIONS -> macroGlobal(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            MacroStepType.OPEN_APP -> executeSimple(ActionType.OPEN_APP, step.text, 0, toast = false)
            MacroStepType.OPEN_URL -> executeSimple(ActionType.OPEN_URL, step.text, 0, toast = false)
            MacroStepType.MEDIA_PLAY -> executeSimple(ActionType.MEDIA_PLAY, "", 0, toast = false)
            MacroStepType.MEDIA_NEXT -> executeSimple(ActionType.MEDIA_NEXT, "", 0, toast = false)
            MacroStepType.MEDIA_PREV -> executeSimple(ActionType.MEDIA_PREV, "", 0, toast = false)
            MacroStepType.VOLUME_UP -> executeSimple(ActionType.VOLUME_UP, "", 0, toast = false)
            MacroStepType.VOLUME_DOWN -> executeSimple(ActionType.VOLUME_DOWN, "", 0, toast = false)
            MacroStepType.TORCH -> toggleTorch()
        }
    }

    private fun macroGlobal(action: Int): ActionResult {
        val service = N3AccessibilityService.instance ?: return accessibilityMissing()
        return if (service.performNav(action)) ok("") else failure("系统未能执行该导航操作")
    }

    private inline fun withAccessibility(block: (N3AccessibilityService) -> Boolean): ActionResult {
        val service = N3AccessibilityService.instance ?: return accessibilityMissing()
        return if (runCatching { block(service) }.getOrDefault(false)) ok("") else failure("系统未能派发手势")
    }

    private fun dispatchMediaKey(keyCode: Int, message: String, toast: Boolean): ActionResult {
        return try {
            val down = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
            val up = KeyEvent(KeyEvent.ACTION_UP, keyCode)
            audio.dispatchMediaKeyEvent(down)
            audio.dispatchMediaKeyEvent(up)
            ok(message, toast = toast)
        } catch (t: Throwable) {
            failure("媒体控制失败：${t.message ?: "系统限制"}")
        }
    }

    private fun adjustVolume(direction: Int, message: String, toast: Boolean): ActionResult {
        return try {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
            val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val percent = current * 100 / max
            ok("$message · 当前 $percent%", toast = toast)
        } catch (t: Throwable) {
            failure("音量调整失败：${t.message ?: "系统限制"}")
        }
    }

    private fun toggleMute(toast: Boolean): ActionResult {
        return try {
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, 0)
            val muted = audio.isStreamMute(AudioManager.STREAM_MUSIC)
            ok(if (muted) "媒体已静音" else "已恢复媒体声音", toast = toast)
        } catch (t: Throwable) {
            failure("静音切换失败：${t.message ?: "系统限制"}")
        }
    }

    private fun globalAction(action: Int, message: String): ActionResult {
        val service = N3AccessibilityService.instance ?: return accessibilityMissing()
        return if (service.performNav(action)) ok(message) else failure("系统未能执行该导航操作")
    }

    private fun accessibilityMissing(): ActionResult =
        failure("请先在 N3Deck「设置」中开启无障碍服务，再触发此动作")

    private fun captureScreen(): ActionResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return failure("保存截屏需要 Android 11 或更高版本")
        val service = N3AccessibilityService.instance ?: return accessibilityMissing()
        service.captureScreen { success, message ->
            runCatching { Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show() }
        }
        return ok("正在截取屏幕…", toast = false)
    }

    private fun fillText(text: String): ActionResult {
        if (text.isEmpty()) return failure("预设文本为空，请到编辑页填写内容")
        val service = N3AccessibilityService.instance
        if (service != null && service.fillFocusedText(text)) {
            return ok("已把文本填入当前输入框")
        }
        copyToClipboard("N3Deck 文本", text)
        return ActionResult(
            success = false,
            message = if (service == null) "无障碍未开启，文本已复制到剪贴板，可手动粘贴"
            else "当前没有可编辑的输入框，文本已复制到剪贴板",
            toast = true
        )
    }

    private fun copyToClipboard(label: String, text: String) {
        runCatching {
            val clipboard = appContext.getSystemService(ClipboardManager::class.java)
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        }
    }

    private fun openApp(packageName: String): ActionResult {
        if (packageName.isBlank()) return failure("尚未选择应用，请到编辑页设置")
        return try {
            val intent = appContext.packageManager.getLaunchIntentForPackage(packageName)
                ?: return failure("未找到已安装的应用，请重新选择")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            ok("已打开应用")
        } catch (t: Throwable) {
            failure("无法打开应用：${t.message ?: "未知错误"}")
        }
    }

    private fun openUrl(raw: String): ActionResult {
        if (raw.isBlank()) return failure("链接为空，请到编辑页填写网址")
        val normalized = raw.trim().let {
            if (it.startsWith("http://", true) || it.startsWith("https://", true) ||
                it.startsWith("mailto:", true) || it.startsWith("tel:", true)
            ) it else "https://$it"
        }
        return launchSystem(
            Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            "已打开链接", "没有可打开此链接的浏览器"
        )
    }

    private fun launchSystem(intent: Intent, success: String, failureMessage: String): ActionResult =
        try {
            appContext.startActivity(intent)
            ok(success)
        } catch (e: ActivityNotFoundException) {
            failure(failureMessage)
        } catch (t: Throwable) {
            failure("无法启动：${t.message ?: "未知错误"}")
        }

    private fun toggleTorch(): ActionResult {
        if (!hasCameraPermission()) {
            return failure("尚未允许相机权限，请回到 N3Deck 前台试运行一次手电筒以完成授权")
        }
        return try {
            val back = camera.cameraIdList.firstOrNull { id ->
                val c = camera.getCameraCharacteristics(id)
                c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: camera.cameraIdList.firstOrNull { id ->
                camera.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return failure("此设备没有可用的闪光灯")
            camera.setTorchMode(back, !torchOn)
            torchOn = !torchOn
            ok(if (torchOn) "手电筒已开启" else "手电筒已关闭")
        } catch (t: Throwable) {
            failure("无法控制闪光灯：${t.message ?: "可能正被相机占用"}")
        }
    }

    private fun ok(message: String, toast: Boolean = true) = ActionResult(true, message, toast)
    private fun failure(message: String) = ActionResult(false, message, true)
}
