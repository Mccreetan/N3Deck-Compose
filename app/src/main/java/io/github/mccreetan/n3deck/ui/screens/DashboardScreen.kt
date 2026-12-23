package io.github.mccreetan.n3deck.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mccreetan.n3deck.DeckViewModel
import io.github.mccreetan.n3deck.model.ActionConfig
import io.github.mccreetan.n3deck.model.ActionType
import io.github.mccreetan.n3deck.model.ControlId
import io.github.mccreetan.n3deck.model.ControlKind
import io.github.mccreetan.n3deck.runtime.ActivityLogEntry
import io.github.mccreetan.n3deck.ui.components.GhostButton
import io.github.mccreetan.n3deck.ui.components.N3Card
import io.github.mccreetan.n3deck.ui.components.N3DeviceMock
import io.github.mccreetan.n3deck.ui.components.PrimaryActionButton
import io.github.mccreetan.n3deck.ui.components.StatusPill
import io.github.mccreetan.n3deck.ui.theme.N3Colors
import io.github.mccreetan.n3deck.usb.N3ConnectionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DeckViewModel,
    onEditControl: (ControlId) -> Unit,
    modifier: Modifier = Modifier
) {
    val store by viewModel.store.collectAsStateWithLifecycle()
    val connection by viewModel.connection.collectAsStateWithLifecycle()
    val previews by viewModel.previews.collectAsStateWithLifecycle()
    val logs by viewModel.activityLog.collectAsStateWithLifecycle()
    val sleeping by viewModel.sleeping.collectAsStateWithLifecycle()
    val profile = store.active()
    val accent = Color(profile.accent)
    val bindings = remember(profile.bindings) {
        ControlId.entries.associateWith { profile.action(it) }
    }
    var selectedKnob by remember { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item { DashboardHeader(connection) }
        item { HeroCopy() }
        item {
            ConnectionCard(
                state = connection,
                sleeping = sleeping,
                onConnect = viewModel::userConnect,
                onDisconnect = viewModel::userDisconnect
            )
        }
        item {
            N3Card(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 13.dp, bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "N3 设备预览",
                        style = MaterialTheme.typography.titleSmall,
                        color = N3Colors.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                    StatusPill(
                        text = profile.name,
                        color = accent,
                        leadingDot = false,
                        background = accent.copy(alpha = 0.12f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                N3DeviceMock(
                    previews = previews,
                    bindings = bindings,
                    onLcdKeyClick = onEditControl,
                    onButtonClick = onEditControl,
                    onKnobClick = { selectedKnob = it },
                    accent = accent
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("●", color = accent.copy(alpha = 0.9f), fontSize = 7.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "点按任意屏幕键或旋钮即可编辑 · 实体操作实时同步",
                        style = MaterialTheme.typography.bodySmall,
                        color = N3Colors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        item { ActivityLogCard(logs = logs, onClear = viewModel::clearLog) }
        item { LocalBadge() }
    }

    selectedKnob?.let { knob ->
        KnobControlSheet(
            knob = knob,
            bindings = bindings,
            onDismiss = { selectedKnob = null },
            onEdit = { control ->
                selectedKnob = null
                onEditControl(control)
            }
        )
    }
}

@Composable
private fun DashboardHeader(connection: N3ConnectionState) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Brush.linearGradient(listOf(N3Colors.Teal, Color(0xFF7FE3F4), N3Colors.Amber))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "N3",
                color = Color(0xFF06211F),
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                letterSpacing = (-0.6).sp
            )
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("N3Deck", style = MaterialTheme.typography.titleLarge, color = N3Colors.TextPrimary)
            Text(
                "ANDROID HOST  ·  FOR MIRABOX N3",
                style = MaterialTheme.typography.labelSmall,
                color = N3Colors.TextMuted,
                fontSize = 8.5.sp,
                letterSpacing = 1.1.sp
            )
        }
        when (connection) {
            is N3ConnectionState.Connected -> StatusPill("已连接", N3Colors.Teal)
            is N3ConnectionState.Connecting, is N3ConnectionState.AwaitingPermission -> StatusPill("连接中", N3Colors.Amber)
            is N3ConnectionState.Error, is N3ConnectionState.PermissionDenied -> StatusPill("需处理", N3Colors.Rose)
            else -> StatusPill("未连接", N3Colors.TextMuted, background = N3Colors.SurfaceHigh)
        }
    }
}

@Composable
private fun HeroCopy() {
    Column(Modifier.padding(horizontal = 2.dp, vertical = 2.dp)) {
        Text(
            buildAnnotatedString {
                append("让 N3 成为你的\n")
                withStyle(SpanStyle(color = N3Colors.Teal)) { append("掌心控制台") }
                withStyle(SpanStyle(color = N3Colors.Amber)) { append("。") }
            },
            style = MaterialTheme.typography.headlineLarge,
            color = N3Colors.TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "无需电脑。连接 OTG，点亮六块液晶键，让按键、旋钮与安卓原生能力协同工作。",
            style = MaterialTheme.typography.bodyMedium,
            color = N3Colors.TextSecondary,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun ConnectionCard(
    state: N3ConnectionState,
    sleeping: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    val connected = state is N3ConnectionState.Connected
    val statusColor = when (state) {
        is N3ConnectionState.Connected -> N3Colors.Teal
        is N3ConnectionState.Connecting, is N3ConnectionState.AwaitingPermission -> N3Colors.Amber
        is N3ConnectionState.Error, is N3ConnectionState.PermissionDenied -> N3Colors.Rose
        else -> N3Colors.TextMuted
    }
    val title: String
    val subtitle: String
    when (state) {
        is N3ConnectionState.Connected -> {
            title = if (sleeping) "N3 正在息屏休息" else "N3 已连接"
            subtitle = if (sleeping) "再按一次息屏键即可唤醒画面" else "按键控制已就绪 · ${state.serial}"
        }
        is N3ConnectionState.Connecting -> { title = "正在接管 N3…"; subtitle = "握手中 · ${state.deviceName}" }
        is N3ConnectionState.AwaitingPermission -> { title = "等待 USB 授权"; subtitle = "请在系统弹窗中允许 N3Deck 访问 N3" }
        is N3ConnectionState.PermissionDenied -> { title = "USB 授权未通过"; subtitle = "需要设备访问权限才能发送画面并读取按键" }
        is N3ConnectionState.Error -> { title = "连接需要注意"; subtitle = state.message }
        N3ConnectionState.Disconnected -> { title = "连接你的妙联宝 N3"; subtitle = "通过 OTG 接入后点按连接，首次需允许 USB 访问" }
    }
    val cardColors = if (connected) {
        listOf(Color(0xFF12323A), Color(0xFF0D1D2A))
    } else listOf(N3Colors.CardTop, N3Colors.CardBottom)
    N3Card(
        shape = RoundedCornerShape(22.dp),
        colors = cardColors,
        borderColor = if (connected) N3Colors.Teal.copy(alpha = 0.33f) else Color.White.copy(alpha = 0.075f),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(statusColor.copy(alpha = 0.15f))
                    .border(1.dp, statusColor.copy(alpha = 0.28f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (state is N3ConnectionState.Connecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(19.dp),
                        color = statusColor,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.Usb, contentDescription = null, tint = statusColor, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = N3Colors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            when (state) {
                is N3ConnectionState.Connected -> GhostButton(
                    text = "断开",
                    onClick = onDisconnect,
                    height = 36.dp,
                    tint = N3Colors.TextSecondary
                )
                is N3ConnectionState.Connecting -> Unit
                is N3ConnectionState.AwaitingPermission -> GhostButton(
                    text = "重新授权",
                    onClick = onConnect,
                    height = 36.dp,
                    tint = N3Colors.Amber
                )
                N3ConnectionState.Disconnected -> PrimaryActionButton(
                    text = "连接",
                    onClick = onConnect,
                    height = 38.dp
                )
                else -> PrimaryActionButton(
                    text = "重试",
                    onClick = onConnect,
                    height = 38.dp
                )
            }
        }
    }
}

@Composable
private fun ActivityLogCard(
    logs: List<ActivityLogEntry>,
    onClear: () -> Unit
) {
    N3Card(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("最近活动", style = MaterialTheme.typography.titleMedium, color = N3Colors.TextPrimary)
            Spacer(Modifier.weight(1f))
            if (logs.isNotEmpty()) {
                Text(
                    "清空",
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClear).padding(horizontal = 6.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = N3Colors.TextSecondary
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        if (logs.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(N3Colors.SurfaceHigh),
                    contentAlignment = Alignment.Center
                ) { Text("✦", color = N3Colors.Teal, fontSize = 14.sp) }
                Spacer(Modifier.width(11.dp))
                Text(
                    "按下 N3 上的按键或转动旋钮，每一次触发都会实时记录在这里。",
                    style = MaterialTheme.typography.bodySmall,
                    color = N3Colors.TextSecondary,
                    lineHeight = 18.sp
                )
            }
        } else {
            logs.take(4).forEachIndexed { index, entry ->
                ActivityRow(entry)
                if (index < minOf(3, logs.lastIndex)) {
                    Box(Modifier.padding(start = 43.dp).fillMaxWidth().height(1.dp).background(N3Colors.OutlineSoft))
                }
            }
        }
    }
}

@Composable
private fun ActivityRow(entry: ActivityLogEntry) {
    val time = remember(entry.timestamp) { SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(entry.timestamp)) }
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(33.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (entry.success) N3Colors.Teal.copy(alpha = 0.12f) else N3Colors.Rose.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) { Text(entry.glyph, fontSize = 14.sp) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    entry.controlTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = N3Colors.TextPrimary,
                    maxLines = 1
                )
                if (entry.controlTitle != "动作测试") {
                    Text("  ·  ", style = MaterialTheme.typography.labelSmall, color = N3Colors.TextMuted)
                    Text(
                        entry.actionTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = N3Colors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(1.dp))
            Text(
                entry.message,
                style = MaterialTheme.typography.bodySmall,
                color = if (entry.success) N3Colors.TextSecondary else N3Colors.Rose,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(time, style = MaterialTheme.typography.labelSmall, color = N3Colors.TextMuted)
    }
}

@Composable
private fun LocalBadge() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("🔒", fontSize = 10.sp)
        Spacer(Modifier.width(5.dp))
        Text(
            "画面渲染与按键映射均在本地完成 · 无需登录",
            style = MaterialTheme.typography.labelSmall,
            color = N3Colors.TextMuted
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KnobControlSheet(
    knob: Int,
    bindings: Map<ControlId, ActionConfig>,
    onDismiss: () -> Unit,
    onEdit: (ControlId) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val (left, right, press) = ControlId.forKnob(knob)
    val description = when (knob) {
        3 -> "位于右上的大旋钮 · 可左旋、右旋与按压"
        1 -> "位于右下左侧的小旋钮 · 可左旋、右旋与按压"
        else -> "位于右下右侧的小旋钮 · 可左旋、右旋与按压"
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = N3Colors.Surface,
        contentColor = N3Colors.TextPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 4.dp).size(width = 38.dp, height = 4.dp).clip(CircleShape).background(N3Colors.Outline))
        }
    ) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 22.dp).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFF5A6A80), Color(0xFF1A2433), Color(0xFF080D14)))),
                    contentAlignment = Alignment.Center
                ) { Text("◉", color = N3Colors.Teal, fontSize = 19.sp) }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("旋钮 $knob", style = MaterialTheme.typography.titleLarge, color = N3Colors.TextPrimary)
                    Text(description, style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary)
                }
            }
            Spacer(Modifier.height(16.dp))
            KnobBindingRow("↻", "右旋", "顺时针转动一格", right, bindings[right]) { onEdit(right) }
            Spacer(Modifier.height(9.dp))
            KnobBindingRow("↺", "左旋", "逆时针转动一格", left, bindings[left]) { onEdit(left) }
            Spacer(Modifier.height(9.dp))
            KnobBindingRow("●", "按下", "把旋钮向内按一下", press, bindings[press]) { onEdit(press) }
            Spacer(Modifier.height(12.dp))
            Text(
                "三个手势可以分别绑定不同动作，例如右旋调高音量、左旋调低音量、按下切换静音。",
                style = MaterialTheme.typography.bodySmall,
                color = N3Colors.TextMuted,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun KnobBindingRow(
    glyph: String,
    gesture: String,
    hint: String,
    control: ControlId,
    action: ActionConfig?,
    onClick: () -> Unit
) {
    val configured = action != null && action.type != ActionType.EMPTY
    val color = if (configured) Color(action!!.color) else N3Colors.TextMuted
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = N3Colors.SurfaceHigh,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(color.copy(alpha = if (configured) 0.16f else 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Text(if (configured) action!!.glyph.ifBlank { action.type.glyph } else glyph, color = if (configured) Color.White else N3Colors.TextSecondary, fontSize = 17.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(gesture, style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Text(hint, style = MaterialTheme.typography.labelSmall, color = N3Colors.TextMuted)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    if (configured) "${action!!.label.ifBlank { action.type.defaultLabel }} · ${action.type.displayName}"
                    else "未分配 · 点按设置一个动作",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (configured) N3Colors.TextSecondary else N3Colors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text("›", color = N3Colors.TextMuted, fontSize = 24.sp)
        }
    }
}
