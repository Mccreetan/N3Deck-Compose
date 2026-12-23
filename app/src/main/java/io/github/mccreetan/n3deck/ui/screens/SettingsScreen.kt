package io.github.mccreetan.n3deck.ui.screens

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mccreetan.n3deck.BuildConfig
import io.github.mccreetan.n3deck.DeckViewModel
import io.github.mccreetan.n3deck.runtime.ActivityLogEntry
import io.github.mccreetan.n3deck.ui.components.EmptyHint
import io.github.mccreetan.n3deck.ui.components.GhostButton
import io.github.mccreetan.n3deck.ui.components.HairlineDivider
import io.github.mccreetan.n3deck.ui.components.InfoRow
import io.github.mccreetan.n3deck.ui.components.N3Card
import io.github.mccreetan.n3deck.ui.components.N3Switch
import io.github.mccreetan.n3deck.ui.components.PrimaryActionButton
import io.github.mccreetan.n3deck.ui.components.SectionHeader
import io.github.mccreetan.n3deck.ui.components.StatusPill
import io.github.mccreetan.n3deck.ui.theme.N3Colors
import io.github.mccreetan.n3deck.usb.N3ConnectionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Device link, N3 brightness/sleep, permissions, activity log and app info. */
@Composable
fun SettingsScreen(viewModel: DeckViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store by viewModel.store.collectAsStateWithLifecycle()
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    val sleeping by viewModel.sleeping.collectAsStateWithLifecycle()
    val accessibilityReady by viewModel.accessibilityReady.collectAsStateWithLifecycle()
    val logs by viewModel.activityLog.collectAsStateWithLifecycle()
    val weatherErrors by viewModel.weatherErrors.collectAsStateWithLifecycle()
    var showReset by remember { mutableStateOf(false) }

    val openAccessibility: () -> Unit = {
        runCatching {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "无法打开系统无障碍设置，请手动前往系统设置", Toast.LENGTH_LONG).show()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("设置", style = MaterialTheme.typography.headlineLarge, color = N3Colors.TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "连接、显示与系统权限，都集中在这里。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = N3Colors.TextSecondary
                    )
                }
                StatusPill("v${BuildConfig.VERSION_NAME}", N3Colors.Teal, leadingDot = false)
            }
        }

        item {
            ConnectionSection(
                state = connection,
                sleeping = sleeping,
                onConnect = viewModel::userConnect,
                onDisconnect = viewModel::userDisconnect,
                onRefresh = viewModel::refreshConnection
            )
        }

        item {
            N3Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("N3 屏幕亮度", style = MaterialTheme.typography.titleMedium, color = N3Colors.TextPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text("拖动即可实时调节六块按键屏幕的背光", style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary)
                    }
                    Text(
                        "${store.brightness}%",
                        style = MaterialTheme.typography.headlineSmall,
                        color = N3Colors.Teal,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                var sliderValue by remember(store.brightness) { mutableFloatStateOf(store.brightness.toFloat()) }
                Slider(
                    value = sliderValue,
                    onValueChange = {
                        sliderValue = it
                        viewModel.setBrightness(it.roundToInt())
                    },
                    valueRange = 0f..100f,
                    steps = 19,
                    colors = SliderDefaults.colors(
                        thumbColor = N3Colors.Teal,
                        activeTrackColor = N3Colors.Teal,
                        inactiveTrackColor = N3Colors.SurfaceRaised,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent
                    )
                )
                Spacer(Modifier.height(2.dp))
                HairlineDivider()
                Spacer(Modifier.height(4.dp))
                InfoRow(
                    glyph = if (sleeping) "🌙" else "☀",
                    title = if (sleeping) "N3 正在息屏" else "屏幕已点亮",
                    subtitle = if (sleeping) "无线传输暂停，唤醒后会恢复当前场景的画面"
                    else "显示当前场景的六块 LCD 液晶按键",
                    glyphTint = if (sleeping) N3Colors.Violet else N3Colors.Amber,
                    trailing = {
                        GhostButton(
                            text = if (sleeping) "唤醒" else "息屏",
                            onClick = {
                                val result = viewModel.runtime.toggleDockSleep()
                                Toast.makeText(context, result, Toast.LENGTH_SHORT).show()
                            },
                            tint = if (sleeping) N3Colors.Teal else N3Colors.Violet,
                            height = 38.dp
                        )
                    }
                )
            }
        }

        item {
            N3Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(26.dp)) {
                InfoRow(
                    glyph = "🔌",
                    title = "插入时自动连接",
                    subtitle = "已授权的情况下，通过 OTG 接入 N3 时自动建立连接",
                    glyphTint = N3Colors.Teal,
                    trailing = {
                        N3Switch(checked = store.autoConnect, onCheckedChange = viewModel::setAutoConnect)
                    }
                )
                HairlineDivider()
                InfoRow(
                    glyph = "🧩",
                    title = "无障碍服务",
                    subtitle = if (accessibilityReady) "已开启：截屏、填入文本与系统导航键均可使用"
                    else "未开启：截屏、填入文本、返回/主页/最近任务等动作暂时无法执行",
                    glyphTint = if (accessibilityReady) N3Colors.Green else N3Colors.Amber,
                    trailing = {
                        StatusPill(
                            text = if (accessibilityReady) "已开启" else "未开启",
                            color = if (accessibilityReady) N3Colors.Green else N3Colors.Amber
                        )
                    }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "N3Deck 仅在你主动触发按键动作时执行相应操作，不会读取、保存或上传屏幕上的内容。",
                    style = MaterialTheme.typography.bodySmall,
                    color = N3Colors.TextMuted,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(13.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    PrimaryActionButton(
                        text = if (accessibilityReady) "查看无障碍设置" else "去开启无障碍",
                        onClick = openAccessibility,
                        modifier = Modifier.weight(1.25f),
                        height = 44.dp
                    )
                    GhostButton(
                        text = "刷新状态",
                        onClick = viewModel::refreshAccessibilityStatus,
                        modifier = Modifier.weight(0.75f),
                        height = 44.dp
                    )
                }
            }
        }

        if (weatherErrors.isNotEmpty()) {
            item {
                N3Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    borderColor = N3Colors.Amber.copy(alpha = 0.3f)
                ) {
                    Text("天气卡片待处理", style = MaterialTheme.typography.titleSmall, color = N3Colors.Amber)
                    Spacer(Modifier.height(6.dp))
                    weatherErrors.forEach { (city, error) ->
                        Text(
                            "「$city」· $error",
                            style = MaterialTheme.typography.bodySmall,
                            color = N3Colors.TextSecondary,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "请确认手机已联网，并编辑对应天气按键，把城市名改为「北京」或「Shanghai」这样的标准名称。",
                        style = MaterialTheme.typography.bodySmall,
                        color = N3Colors.TextMuted
                    )
                }
            }
        }

        item { SectionHeader(title = "最近动作", subtitle = "每次触发物理按键后的执行回执") }

        item {
            ActivityLogCard(logs = logs, onClear = viewModel::clearLog)
        }

        item {
            N3Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                            .background(N3Colors.Teal.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) { Text("N3", color = N3Colors.Teal, fontWeight = FontWeight.Black, fontSize = 15.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("N3Deck · 妙联宝 N3 安卓控制中枢", style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "版本 ${BuildConfig.VERSION_NAME} · 本应用为社区第三方工具，与妙联宝官方无关联。",
                            style = MaterialTheme.typography.bodySmall,
                            color = N3Colors.TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                HairlineDivider()
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("恢复初始配置", style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text("清除自定义场景与绑定，恢复默认亮度及自动连接", style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary)
                    }
                    Spacer(Modifier.width(10.dp))
                    GhostButton("恢复初始", onClick = { showReset = true }, tint = N3Colors.Rose, height = 38.dp)
                }
            }
        }
    }

    if (showReset) {
        Dialog(onDismissRequest = { showReset = false }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = N3Colors.Surface,
                border = BorderStroke(1.dp, N3Colors.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(22.dp)) {
                    Text("恢复初始配置？", style = MaterialTheme.typography.titleLarge, color = N3Colors.TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "所有自定义场景、按键绑定以及亮度、自动连接设置都会恢复为应用初始状态，此操作无法撤销。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = N3Colors.TextSecondary
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton("取消", onClick = { showReset = false }, modifier = Modifier.weight(1f), height = 44.dp)
                        GhostButton(
                            text = "确认恢复",
                            onClick = {
                                viewModel.resetToDefaults()
                                showReset = false
                                Toast.makeText(context, "已恢复初始配置", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            tint = N3Colors.Rose,
                            height = 44.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectionSection(
    state: N3ConnectionState,
    sleeping: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onRefresh: () -> Unit
) {
    val (title, detail, color) = when (state) {
        is N3ConnectionState.Connected -> Triple("N3 已连接", "USB 6603:1002 · 正在由 N3Deck 接管显示", N3Colors.Teal)
        is N3ConnectionState.Connecting -> Triple("正在连接…", "正在申请设备接口，请保持数据线稳固", N3Colors.Amber)
        is N3ConnectionState.AwaitingPermission -> Triple("等待 USB 授权", "请在系统弹窗中允许 N3Deck 访问 N3", N3Colors.Amber)
        is N3ConnectionState.PermissionDenied -> Triple("USB 授权被拒绝", "请重新连接并允许系统 USB 权限请求", N3Colors.Rose)
        is N3ConnectionState.Error -> Triple("连接需要处理", state.message, N3Colors.Rose)
        N3ConnectionState.Disconnected -> Triple("尚未连接", "请用 OTG 线把 N3 接到这台手机或平板，然后点击连接", N3Colors.TextSecondary)
    }
    val connected = state is N3ConnectionState.Connected
    N3Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        borderColor = if (connected) N3Colors.Teal.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.075f),
        colors = if (connected) listOf(N3Colors.Teal.copy(alpha = 0.13f), N3Colors.CardBottom)
        else listOf(N3Colors.CardTop, N3Colors.CardBottom)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) { Text("🔌", fontSize = 21.sp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("妙联宝 N3 · USB 连接", style = MaterialTheme.typography.labelMedium, color = N3Colors.TextSecondary)
                Spacer(Modifier.height(2.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, color = N3Colors.TextPrimary)
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(
                    text = when {
                        connected -> "在线"
                        sleeping -> "息屏中"
                        else -> "未连接/待连接"
                    },
                    color = color
                )
                if (connected) {
                    Spacer(Modifier.height(5.dp))
                    StatusPill("睡眠", if (sleeping) N3Colors.Violet else N3Colors.Green)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = N3Colors.TextSecondary, lineHeight = 20.sp)
        if (state is N3ConnectionState.Connected) {
            Spacer(Modifier.height(7.dp))
            Text(
                "设备：${state.deviceName} · 序列号 ${state.serial.take(28)}",
                style = MaterialTheme.typography.bodySmall,
                color = N3Colors.TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(9.dp))
            Text(
                "连接期间 N3 由 N3Deck 独占使用。如果此前连过电脑，请先退出电脑端 StreamDock 软件，否则安卓可能无法占用 HID 接口。",
                style = MaterialTheme.typography.bodySmall,
                color = N3Colors.TextMuted,
                lineHeight = 18.sp
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            if (connected) {
                PrimaryActionButton(
                    text = "重新检测设备",
                    onClick = onRefresh,
                    modifier = Modifier.weight(1.15f),
                    height = 44.dp
                )
                GhostButton(
                    text = "断开连接",
                    onClick = onDisconnect,
                    modifier = Modifier.weight(1f),
                    tint = N3Colors.Rose,
                    height = 44.dp
                )
            } else {
                PrimaryActionButton(
                    text = when (state) {
                        is N3ConnectionState.AwaitingPermission -> "重新发起授权"
                        is N3ConnectionState.Error, is N3ConnectionState.PermissionDenied -> "重新连接"
                        else -> "连接 N3"
                    },
                    onClick = onConnect,
                    modifier = Modifier.weight(1.2f),
                    leadingGlyph = "🔌",
                    height = 44.dp
                )
                GhostButton(
                    text = "重新检测",
                    onClick = onRefresh,
                    modifier = Modifier.weight(0.85f),
                    height = 44.dp
                )
            }
        }
    }
}

@Composable
private fun ActivityLogCard(logs: List<ActivityLogEntry>, onClear: () -> Unit) {
    val formatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    N3Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (logs.isEmpty()) {
            EmptyHint(
                glyph = "🧾",
                title = "还没有动作记录",
                subtitle = "触发 N3 的按键或旋钮后，每个动作的执行结果都会显示在这里。",
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("执行记录", style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary, modifier = Modifier.weight(1f))
                Text(
                    "清空记录",
                    style = MaterialTheme.typography.labelMedium,
                    color = N3Colors.Teal,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClear).padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
            logs.take(14).forEachIndexed { index, entry ->
                if (index > 0) HairlineDivider()
                val color = if (entry.success) N3Colors.Green else N3Colors.Rose
                InfoRow(
                    glyph = entry.glyph.ifBlank { "•" },
                    title = entry.actionTitle,
                    subtitle = "${entry.controlTitle} · ${formatter.format(Date(entry.timestamp))} · ${entry.message}",
                    glyphTint = color,
                    trailing = { StatusPill(if (entry.success) "成功" else "失败", color) }
                )
            }
        }
    }
}
