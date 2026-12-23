package io.github.mccreetan.n3deck.model

import kotlinx.serialization.Serializable

/** Categories shown in the action picker. */
enum class ActionCategory(val label: String, val glyph: String) {
    MEDIA("媒体", "🎵"),
    NAVIGATION("导航与系统", "🧭"),
    AUTOMATION("效率与自动化", "⚡"),
    WIDGETS("实时卡片", "✨"),
    DOCK("N3 设备", "🎛")
}

/**
 * Every operation that can be bound to one of the physical N3 controls.
 * [defaultColor] is ARGB and can be overridden per binding.
 */
enum class ActionType(
    val displayName: String,
    val defaultLabel: String,
    val glyph: String,
    val defaultColor: Int,
    val category: ActionCategory,
    val description: String,
    val needsAccessibility: Boolean = false
) {
    EMPTY("空位", "未分配", "＋", 0xFF64748B.toInt(), ActionCategory.DOCK, "不执行任何操作，屏幕显示一个低调的待分配图标。"),

    MEDIA_PLAY("播放 / 暂停", "播放", "▶", 0xFFFF7A59.toInt(), ActionCategory.MEDIA, "切换当前媒体应用的播放状态，音乐、播客和视频通用。"),
    MEDIA_NEXT("下一曲", "下一曲", "⏭", 0xFFA78BFA.toInt(), ActionCategory.MEDIA, "切换到下一首歌曲或下一个媒体条目。"),
    MEDIA_PREV("上一曲", "上一曲", "⏮", 0xFF60A5FA.toInt(), ActionCategory.MEDIA, "回到上一首歌曲或上一个媒体条目。"),
    VOLUME_UP("音量 +", "音量 +", "🔊", 0xFFFBBF24.toInt(), ActionCategory.MEDIA, "调高媒体音量。给旋钮右旋绑定它，转动更顺手。"),
    VOLUME_DOWN("音量 −", "音量 −", "🔉", 0xFF38BDF8.toInt(), ActionCategory.MEDIA, "调低媒体音量。给旋钮左旋绑定它。"),
    VOLUME_MUTE("静音切换", "静音", "🔇", 0xFFFB7185.toInt(), ActionCategory.MEDIA, "在静音与正常媒体音量之间切换。"),

    NAV_BACK("返回", "返回", "↩", 0xFF2DD4BF.toInt(), ActionCategory.NAVIGATION, "发送系统返回键，回到上一个页面。", true),
    NAV_HOME("主屏幕", "主页", "🏠", 0xFF38BDF8.toInt(), ActionCategory.NAVIGATION, "直接回到安卓主屏幕。", true),
    NAV_RECENTS("最近任务", "任务", "🗂", 0xFF818CF8.toInt(), ActionCategory.NAVIGATION, "打开最近使用的应用列表。", true),
    NAV_NOTIFICATIONS("通知栏", "通知", "🔔", 0xFFFBBF24.toInt(), ActionCategory.NAVIGATION, "展开系统通知栏，快速查看消息。", true),
    NAV_QUICK_SETTINGS("快捷设置", "控制中心", "🎚", 0xFF34D399.toInt(), ActionCategory.NAVIGATION, "展开快捷设置面板，调节 Wi-Fi、蓝牙等开关。", true),
    NAV_POWER("电源菜单", "电源", "⏻", 0xFFFB7185.toInt(), ActionCategory.NAVIGATION, "呼出系统的电源选项菜单。", true),
    NAV_SPLIT("切换分屏", "分屏", "◫", 0xFFA78BFA.toInt(), ActionCategory.NAVIGATION, "在安卓分屏模式与全屏模式之间切换。", true),
    SCREENSHOT("截屏", "截屏", "📸", 0xFFA78BFA.toInt(), ActionCategory.AUTOMATION, "静默截取当前屏幕，并把 PNG 图片保存到相册的 Pictures/N3Deck。", true),

    SET_TEXT("填入文本", "输入", "⌨️", 0xFF60A5FA.toInt(), ActionCategory.AUTOMATION, "把预设的一段文字填入当前获得焦点的输入框，适合常用回复、地址与提词。", true),
    OPEN_APP("打开应用", "应用", "📱", 0xFF2DD4BF.toInt(), ActionCategory.AUTOMATION, "立即启动你选择的任意已安装安卓应用。"),
    OPEN_URL("打开链接", "网页", "🌐", 0xFF38BDF8.toInt(), ActionCategory.AUTOMATION, "用默认浏览器打开一个网页，也可以调用搜索或自定义链接。"),
    MULTI_ACTION("组合动作", "组合动作", "🧩", 0xFFE879F9.toInt(), ActionCategory.AUTOMATION, "把等待、点击、滑动、输入文字、打开应用等步骤串成一条自动化流程。", true),

    CLOCK("时钟卡片", "时钟", "🕒", 0xFF2DD4BF.toInt(), ActionCategory.WIDGETS, "在液晶键上实时显示 24 小时时间，每分钟自动刷新。"),
    DATE("日期卡片", "日期", "📅", 0xFF60A5FA.toInt(), ActionCategory.WIDGETS, "显示今天是星期几和几月几日，跨天自动更新。"),
    SYSTEM("电量卡片", "电量", "🔋", 0xFF34D399.toInt(), ActionCategory.WIDGETS, "显示宿主手机的实时电量与充电状态，按一下打开省电设置。"),
    WEATHER("天气卡片", "天气", "⛅", 0xFFFBBF24.toInt(), ActionCategory.WIDGETS, "通过 Open-Meteo 获取指定城市的实时气温与天气图标，联网刷新。"),

    BRIGHTNESS_UP("调亮 N3", "调亮", "☀", 0xFFFBBF24.toInt(), ActionCategory.DOCK, "把 N3 的灯光亮度提高一个档位，默认每档 10%。"),
    BRIGHTNESS_DOWN("调暗 N3", "调暗", "🌤", 0xFFFBBF24.toInt(), ActionCategory.DOCK, "把 N3 的灯光亮度降低一个档位，默认每档 10%。"),
    SLEEP_TOGGLE("息屏 / 唤醒", "息屏", "🌙", 0xFF818CF8.toInt(), ActionCategory.DOCK, "让 N3 进入低功耗息屏，再次触发即可唤回画面。"),
    SCENE_NEXT("下一个场景", "下一场景", "⏩", 0xFFE879F9.toInt(), ActionCategory.DOCK, "按顺序切换到下一个场景，整块按键的布局与画面会一起改变。"),
    SCENE_PREV("上一个场景", "上一场景", "⏪", 0xFFE879F9.toInt(), ActionCategory.DOCK, "按顺序切换到上一个场景。"),
    SCENE_OPEN("切换到指定场景", "切换场景", "🔄", 0xFFE879F9.toInt(), ActionCategory.DOCK, "按下后直接打开你指定的那个场景。"),

    TORCH("手电筒", "手电筒", "🔦", 0xFFFBBF24.toInt(), ActionCategory.AUTOMATION, "打开或关闭手机后置闪光灯，也可以把旋钮左旋、右旋分别绑定为关闭和打开。"),
    ASSISTANT("语音助手", "助手", "🎙", 0xFF34D399.toInt(), ActionCategory.AUTOMATION, "唤醒手机当前设置的默认语音助手。")
}

@Serializable
enum class MacroStepType(val displayName: String, val glyph: String) {
    WAIT("等待", "⏳"),
    TAP("点击屏幕", "👆"),
    SWIPE_UP("向上滑动", "⬆"),
    SWIPE_DOWN("向下滑动", "⬇"),
    SWIPE_LEFT("向左滑动", "⬅"),
    SWIPE_RIGHT("向右滑动", "➡"),
    SET_TEXT("填入文本", "⌨️"),
    OPEN_APP("打开应用", "📱"),
    OPEN_URL("打开链接", "🌐"),
    NAV_BACK("返回", "↩"),
    NAV_HOME("主屏幕", "🏠"),
    NAV_RECENTS("最近任务", "🗂"),
    NAV_NOTIFICATIONS("通知栏", "🔔"),
    MEDIA_PLAY("播放 / 暂停", "▶"),
    MEDIA_NEXT("下一曲", "⏭"),
    MEDIA_PREV("上一曲", "⏮"),
    VOLUME_UP("音量 +", "🔊"),
    VOLUME_DOWN("音量 −", "🔉"),
    TORCH("切换手电筒", "🔦")
}

@Serializable
data class MacroStep(
    val type: MacroStepType = MacroStepType.WAIT,
    val text: String = "",
    val value: Int = 500,
    val x: Int = 50,
    val y: Int = 50
)

@Serializable
data class ActionConfig(
    val type: ActionType = ActionType.EMPTY,
    val label: String = "",
    val glyph: String = "",
    val color: Int = 0xFF64748B.toInt(),
    /** Target text: package name, URL, literal text, city, or profile id depending on [type]. */
    val text: String = "",
    /** Numeric option: brightness step (default 10) or macro delay. */
    val value: Int = 0,
    /** Coordinates in percent for TAP macros, kept on the action for convenience. */
    val x: Int = 50,
    val y: Int = 50,
    val macro: List<MacroStep> = emptyList()
) {
    val isConfigured: Boolean get() = type != ActionType.EMPTY
}

object ActionCatalog {
    fun create(type: ActionType): ActionConfig = ActionConfig(
        type = type,
        label = type.defaultLabel,
        glyph = type.glyph,
        color = type.defaultColor,
        text = defaultText(type),
        value = defaultValue(type)
    )

    private fun defaultText(type: ActionType): String = when (type) {
        ActionType.SET_TEXT -> "你好，N3Deck！"
        ActionType.OPEN_URL -> "https://"
        ActionType.WEATHER -> "北京"
        else -> ""
    }

    private fun defaultValue(type: ActionType): Int = when (type) {
        ActionType.BRIGHTNESS_UP, ActionType.BRIGHTNESS_DOWN -> 10
        else -> 0
    }

    fun createStep(type: MacroStepType): MacroStep = when (type) {
        MacroStepType.WAIT -> MacroStep(type = type, value = 500)
        MacroStepType.TAP -> MacroStep(type = type, x = 50, y = 50)
        MacroStepType.SET_TEXT -> MacroStep(type = type, text = "你好，N3Deck！")
        MacroStepType.OPEN_URL -> MacroStep(type = type, text = "https://")
        else -> MacroStep(type = type, value = 0, text = "")
    }

    fun describeStep(step: MacroStep): String = when (step.type) {
        MacroStepType.WAIT -> "等待 ${step.value.coerceAtLeast(0)} 毫秒"
        MacroStepType.TAP -> "点击屏幕 (${step.x}%, ${step.y}%)"
        MacroStepType.SET_TEXT -> "填入「${step.text.take(24)}」"
        MacroStepType.OPEN_APP -> if (step.text.isBlank()) "打开应用（尚未选择）" else "打开 ${step.text}"
        MacroStepType.OPEN_URL -> "打开 ${step.text.ifBlank { "（未填写链接）" }}"
        else -> step.type.displayName
    }

    val tileColors: List<Int> = listOf(
        0xFFFF7A59.toInt(), 0xFFFBBF24.toInt(), 0xFF34D399.toInt(),
        0xFF2DD4BF.toInt(), 0xFF38BDF8.toInt(), 0xFF60A5FA.toInt(),
        0xFF818CF8.toInt(), 0xFFA78BFA.toInt(), 0xFFE879F9.toInt(),
        0xFFFB7185.toInt()
    )
}

@Serializable
data class DeckProfile(
    val id: String,
    val name: String,
    val accent: Int = 0xFF2DD4BF.toInt(),
    val bindings: Map<String, ActionConfig> = emptyMap(),
    val builtIn: Boolean = false
) {
    fun action(control: ControlId): ActionConfig = bindings[control.name] ?: ActionConfig()

    fun assignedCount(): Int = ControlId.entries.count { action(it).type != ActionType.EMPTY }
}

@Serializable
data class DeckStore(
    val profiles: List<DeckProfile> = emptyList(),
    val activeProfileId: String = "",
    val brightness: Int = 82,
    val autoConnect: Boolean = true
) {
    fun active(): DeckProfile = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()
}

enum class ControlKind { LCD_KEY, BUTTON, KNOB_LEFT, KNOB_RIGHT, KNOB_PRESS }

/** The 18 bindable logical controls: 6 LCD keys, 3 plain keys and 3 knobs × 3 gestures. */
enum class ControlId(
    val title: String,
    val subtitle: String,
    val kind: ControlKind,
    val lcdKey: Int? = null,
    val button: Int? = null,
    val knob: Int? = null
) {
    K1("屏幕键 1", "左上 · 64×64 液晶键", ControlKind.LCD_KEY, lcdKey = 1),
    K2("屏幕键 2", "中上 · 64×64 液晶键", ControlKind.LCD_KEY, lcdKey = 2),
    K3("屏幕键 3", "右上 · 64×64 液晶键", ControlKind.LCD_KEY, lcdKey = 3),
    K4("屏幕键 4", "左下 · 64×64 液晶键", ControlKind.LCD_KEY, lcdKey = 4),
    K5("屏幕键 5", "中下 · 64×64 液晶键", ControlKind.LCD_KEY, lcdKey = 5),
    K6("屏幕键 6", "右下 · 64×64 液晶键", ControlKind.LCD_KEY, lcdKey = 6),
    B7("实体键 7", "屏幕键下方 · 左侧无屏按键", ControlKind.BUTTON, button = 7),
    B8("实体键 8", "屏幕键下方 · 中间无屏按键", ControlKind.BUTTON, button = 8),
    B9("实体键 9", "屏幕键下方 · 右侧无屏按键", ControlKind.BUTTON, button = 9),
    KNOB1_LEFT("旋钮 1 · 左旋", "右下小旋钮 · 逆时针转动", ControlKind.KNOB_LEFT, knob = 1),
    KNOB1_RIGHT("旋钮 1 · 右旋", "右下小旋钮 · 顺时针转动", ControlKind.KNOB_RIGHT, knob = 1),
    KNOB1_PRESS("旋钮 1 · 按下", "右下小旋钮 · 按压", ControlKind.KNOB_PRESS, knob = 1),
    KNOB2_LEFT("旋钮 2 · 左旋", "右下小旋钮 · 逆时针转动", ControlKind.KNOB_LEFT, knob = 2),
    KNOB2_RIGHT("旋钮 2 · 右旋", "右下小旋钮 · 顺时针转动", ControlKind.KNOB_RIGHT, knob = 2),
    KNOB2_PRESS("旋钮 2 · 按下", "右下小旋钮 · 按压", ControlKind.KNOB_PRESS, knob = 2),
    KNOB3_LEFT("大旋钮 · 左旋", "右上大旋钮 · 逆时针转动", ControlKind.KNOB_LEFT, knob = 3),
    KNOB3_RIGHT("大旋钮 · 右旋", "右上大旋钮 · 顺时针转动", ControlKind.KNOB_RIGHT, knob = 3),
    KNOB3_PRESS("大旋钮 · 按下", "右上大旋钮 · 按压", ControlKind.KNOB_PRESS, knob = 3);

    companion object {
        fun forKnob(knob: Int): Triple<ControlId, ControlId, ControlId> = when (knob) {
            1 -> Triple(KNOB1_LEFT, KNOB1_RIGHT, KNOB1_PRESS)
            2 -> Triple(KNOB2_LEFT, KNOB2_RIGHT, KNOB2_PRESS)
            else -> Triple(KNOB3_LEFT, KNOB3_RIGHT, KNOB3_PRESS)
        }

        fun forLcdKey(key: Int): ControlId? = entries.firstOrNull { it.lcdKey == key }
        fun forButton(button: Int): ControlId? = entries.firstOrNull { it.button == button }
    }
}
