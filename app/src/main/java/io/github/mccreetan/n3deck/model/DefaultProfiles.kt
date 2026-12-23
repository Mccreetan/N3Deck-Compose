package io.github.mccreetan.n3deck.model

import java.util.UUID

object ProfilePalette {
    val accents: List<Int> = listOf(
        0xFF2DD4BF.toInt(), 0xFF38BDF8.toInt(), 0xFF60A5FA.toInt(), 0xFFA78BFA.toInt(),
        0xFFE879F9.toInt(), 0xFFFF7A59.toInt(), 0xFFFBBF24.toInt(), 0xFF34D399.toInt()
    )
}

object DefaultProfiles {
    const val ENTERTAINMENT = "builtin-entertainment"
    const val OFFICE = "builtin-office"
    const val DASHBOARD = "builtin-dashboard"

    private fun controls(vararg pairs: Pair<ControlId, ActionConfig>): Map<String, ActionConfig> =
        pairs.associate { (control, action) -> control.name to action }

    private fun a(
        type: ActionType,
        label: String? = null,
        glyph: String? = null,
        color: Int? = null,
        text: String? = null,
        value: Int? = null,
        macro: List<MacroStep>? = null
    ): ActionConfig {
        val base = ActionCatalog.create(type)
        return base.copy(
            label = label ?: base.label,
            glyph = glyph ?: base.glyph,
            color = color ?: base.color,
            text = text ?: base.text,
            value = value ?: base.value,
            macro = macro ?: base.macro
        )
    }

    fun entertainment(id: String = ENTERTAINMENT, name: String = "影音娱乐"): DeckProfile {
        val bindings = controls(
            ControlId.K1 to a(ActionType.MEDIA_PREV, "上一曲", "⏮", 0xFF60A5FA.toInt()),
            ControlId.K2 to a(ActionType.MEDIA_PLAY, "播放", "▶", 0xFFFF7A59.toInt()),
            ControlId.K3 to a(ActionType.MEDIA_NEXT, "下一曲", "⏭", 0xFFA78BFA.toInt()),
            ControlId.K4 to a(ActionType.VOLUME_DOWN, "音量 −", "🔉", 0xFF38BDF8.toInt()),
            ControlId.K5 to a(ActionType.VOLUME_MUTE, "静音", "🔇", 0xFFFB7185.toInt()),
            ControlId.K6 to a(ActionType.VOLUME_UP, "音量 +", "🔊", 0xFFFBBF24.toInt()),
            ControlId.B7 to a(ActionType.TORCH, "手电筒", "🔦", 0xFFFBBF24.toInt()),
            ControlId.B8 to a(ActionType.SCREENSHOT, "截屏", "📸", 0xFFA78BFA.toInt()),
            ControlId.B9 to a(ActionType.CLOCK, "时钟", "🕒", 0xFF2DD4BF.toInt()),
            ControlId.KNOB1_LEFT to a(ActionType.VOLUME_DOWN),
            ControlId.KNOB1_RIGHT to a(ActionType.VOLUME_UP),
            ControlId.KNOB1_PRESS to a(ActionType.VOLUME_MUTE),
            ControlId.KNOB2_LEFT to a(ActionType.MEDIA_PREV),
            ControlId.KNOB2_RIGHT to a(ActionType.MEDIA_NEXT),
            ControlId.KNOB2_PRESS to a(ActionType.MEDIA_PLAY),
            ControlId.KNOB3_LEFT to a(ActionType.BRIGHTNESS_DOWN, value = 10),
            ControlId.KNOB3_RIGHT to a(ActionType.BRIGHTNESS_UP, value = 10),
            ControlId.KNOB3_PRESS to a(ActionType.SLEEP_TOGGLE)
        )
        return DeckProfile(id = id, name = name, accent = 0xFFFF7A59.toInt(), bindings = bindings, builtIn = true)
    }

    fun office(id: String = OFFICE, name: String = "高效办公"): DeckProfile {
        val bindings = controls(
            ControlId.K1 to a(ActionType.NAV_BACK, "返回", "↩", 0xFF2DD4BF.toInt()),
            ControlId.K2 to a(ActionType.NAV_HOME, "主页", "🏠", 0xFF38BDF8.toInt()),
            ControlId.K3 to a(ActionType.NAV_RECENTS, "任务", "🗂", 0xFF818CF8.toInt()),
            ControlId.K4 to a(ActionType.SET_TEXT, "常用语", "⌨️", 0xFF60A5FA.toInt(), text = "收到，稍后回复你。"),
            ControlId.K5 to a(ActionType.SCREENSHOT, "截屏", "📸", 0xFFA78BFA.toInt()),
            ControlId.K6 to a(ActionType.NAV_NOTIFICATIONS, "通知", "🔔", 0xFFFBBF24.toInt()),
            ControlId.B7 to a(ActionType.TORCH, "补光", "🔦", 0xFFFBBF24.toInt()),
            ControlId.B8 to a(ActionType.NAV_QUICK_SETTINGS, "控制中心", "🎚", 0xFF34D399.toInt()),
            ControlId.B9 to a(ActionType.SYSTEM, "电量", "🔋", 0xFF34D399.toInt()),
            ControlId.KNOB1_LEFT to a(ActionType.VOLUME_DOWN),
            ControlId.KNOB1_RIGHT to a(ActionType.VOLUME_UP),
            ControlId.KNOB1_PRESS to a(ActionType.VOLUME_MUTE),
            ControlId.KNOB2_LEFT to a(ActionType.BRIGHTNESS_DOWN, value = 8),
            ControlId.KNOB2_RIGHT to a(ActionType.BRIGHTNESS_UP, value = 8),
            ControlId.KNOB2_PRESS to a(ActionType.SLEEP_TOGGLE),
            ControlId.KNOB3_LEFT to a(ActionType.SCENE_PREV),
            ControlId.KNOB3_RIGHT to a(ActionType.SCENE_NEXT),
            ControlId.KNOB3_PRESS to a(ActionType.ASSISTANT)
        )
        return DeckProfile(id = id, name = name, accent = 0xFF2DD4BF.toInt(), bindings = bindings, builtIn = true)
    }

    /** A live-widget layout: four dynamic tiles plus two quick tools. */
    fun dashboard(id: String = DASHBOARD, name: String = "状态看板"): DeckProfile {
        val bindings = controls(
            ControlId.K1 to a(ActionType.CLOCK, "时钟", "🕒", 0xFF2DD4BF.toInt()),
            ControlId.K2 to a(ActionType.DATE, "日期", "📅", 0xFF38BDF8.toInt()),
            ControlId.K3 to a(ActionType.WEATHER, "天气", "⛅", 0xFFFBBF24.toInt(), text = "北京"),
            ControlId.K4 to a(ActionType.SYSTEM, "电量", "🔋", 0xFF34D399.toInt()),
            ControlId.K5 to a(ActionType.TORCH, "手电筒", "🔦", 0xFFFBBF24.toInt()),
            ControlId.K6 to a(ActionType.SCREENSHOT, "截屏", "📸", 0xFFA78BFA.toInt()),
            ControlId.B7 to a(ActionType.MEDIA_PLAY, "配乐", "▶", 0xFFFF7A59.toInt()),
            ControlId.B8 to a(ActionType.ASSISTANT, "助手", "🎙", 0xFF34D399.toInt()),
            ControlId.B9 to a(ActionType.NAV_NOTIFICATIONS, "通知", "🔔", 0xFFFBBF24.toInt()),
            ControlId.KNOB1_LEFT to a(ActionType.VOLUME_DOWN),
            ControlId.KNOB1_RIGHT to a(ActionType.VOLUME_UP),
            ControlId.KNOB1_PRESS to a(ActionType.VOLUME_MUTE),
            ControlId.KNOB2_LEFT to a(ActionType.BRIGHTNESS_DOWN, value = 10),
            ControlId.KNOB2_RIGHT to a(ActionType.BRIGHTNESS_UP, value = 10),
            ControlId.KNOB2_PRESS to a(ActionType.SLEEP_TOGGLE),
            ControlId.KNOB3_LEFT to a(ActionType.SCENE_PREV),
            ControlId.KNOB3_RIGHT to a(ActionType.SCENE_NEXT),
            ControlId.KNOB3_PRESS to a(ActionType.SCENE_OPEN, text = ENTERTAINMENT)
        )
        return DeckProfile(id = id, name = name, accent = 0xFFA78BFA.toInt(), bindings = bindings, builtIn = true)
    }

    data class Template(
        val key: String,
        val title: String,
        val tagline: String,
        val description: String,
        val accent: Int,
        val make: () -> DeckProfile
    )

    val templates: List<Template> = listOf(
        Template(
            key = "entertainment", title = "影音娱乐", tagline = "让每一拍，都得心应手",
            description = "播放、切歌与音量控制放在指尖，两只小旋钮分别掌管音量与曲目，大旋钮调节 N3 亮度并一键息屏。",
            accent = 0xFFFF7A59.toInt(),
            make = { entertainment(UUID.randomUUID().toString()) }
        ),
        Template(
            key = "office", title = "高效办公", tagline = "高频操作，一步到位",
            description = "返回、主页、最近任务与通知触手可及；常用回复一键填入输入框，截图与手电筒随时待命。",
            accent = 0xFF2DD4BF.toInt(),
            make = { office(UUID.randomUUID().toString()) }
        ),
        Template(
            key = "dashboard", title = "状态看板", tagline = "六块液晶，都是实时信息",
            description = "时钟、日期、天气与电量在指尖流光溢彩；叠加快捷工具与旋钮，做成桌面上最灵动的信息中枢。",
            accent = 0xFFA78BFA.toInt(),
            make = { dashboard(UUID.randomUUID().toString()) }
        )
    )

    fun initialStore(): DeckStore {
        val first = entertainment()
        return DeckStore(profiles = listOf(first), activeProfileId = first.id, brightness = 82, autoConnect = true)
    }
}
