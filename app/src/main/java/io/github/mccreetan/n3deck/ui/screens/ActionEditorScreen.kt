package io.github.mccreetan.n3deck.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mccreetan.n3deck.DeckViewModel
import io.github.mccreetan.n3deck.model.ActionCatalog
import io.github.mccreetan.n3deck.model.ActionCategory
import io.github.mccreetan.n3deck.model.ActionConfig
import io.github.mccreetan.n3deck.model.ActionType
import io.github.mccreetan.n3deck.model.ControlId
import io.github.mccreetan.n3deck.model.ControlKind
import io.github.mccreetan.n3deck.model.DeckProfile
import io.github.mccreetan.n3deck.model.MacroStep
import io.github.mccreetan.n3deck.model.MacroStepType
import io.github.mccreetan.n3deck.render.RenderInputs
import io.github.mccreetan.n3deck.render.TileRenderer
import io.github.mccreetan.n3deck.render.WeatherInfo
import io.github.mccreetan.n3deck.ui.components.AppPickerSheet
import io.github.mccreetan.n3deck.ui.components.EmptyHint
import io.github.mccreetan.n3deck.ui.components.GhostButton
import io.github.mccreetan.n3deck.ui.components.InstalledApp
import io.github.mccreetan.n3deck.ui.components.N3Card
import io.github.mccreetan.n3deck.ui.components.PrimaryActionButton
import io.github.mccreetan.n3deck.ui.components.SoftIconButton
import io.github.mccreetan.n3deck.ui.components.StatusPill
import io.github.mccreetan.n3deck.ui.components.n3TextFieldColors
import io.github.mccreetan.n3deck.ui.components.rememberInstalledApps
import io.github.mccreetan.n3deck.ui.theme.N3Colors
import java.util.Locale
import kotlin.math.roundToInt

private val TealBrush = Brush.horizontalGradient(
    listOf(Color(0xFF73EBDD), Color(0xFF34C9B6), Color(0xFFB5F5B4))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActionEditorScreen(
    viewModel: DeckViewModel,
    control: ControlId,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val store by viewModel.store.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val weatherErrors by viewModel.weatherErrors.collectAsStateWithLifecycle()
    val profile = store.active()
    val installedApps = rememberInstalledApps()

    var action by remember(control) { mutableStateOf(profile.action(control)) }
    var showTypeSheet by remember { mutableStateOf(false) }
    var showStepTypeSheet by remember { mutableStateOf(false) }
    var editingStepIndex by remember { mutableStateOf<Int?>(null) }
    var showAppPicker by remember { mutableStateOf(false) }
    var appPickerForStep by remember { mutableStateOf<Int?>(null) }

    fun updateStep(index: Int, step: MacroStep) {
        if (index !in action.macro.indices) return
        action = action.copy(macro = action.macro.mapIndexed { i, old -> if (i == index) step else old })
    }

    fun moveStep(from: Int, to: Int) {
        if (from !in action.macro.indices || to !in action.macro.indices || from == to) return
        val list = action.macro.toMutableList()
        val moved = list.removeAt(from)
        list.add(to, moved)
        action = action.copy(macro = list)
        editingStepIndex?.let { editing ->
            editingStepIndex = when {
                editing == from -> to
                from < editing && to >= editing -> editing - 1
                from > editing && to <= editing -> editing + 1
                else -> editing
            }
        }
    }

    fun deleteStep(index: Int) {
        if (index !in action.macro.indices) return
        action = action.copy(macro = action.macro.filterIndexed { i, _ -> i != index })
        editingStepIndex?.let { editing ->
            editingStepIndex = when {
                editing == index -> null
                editing > index -> editing - 1
                else -> editing
            }
        }
    }

    fun save() {
        val error = validateAction(action, store.profiles)
        if (error != null) {
            Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
            return
        }
        if (action.type == ActionType.EMPTY) {
            viewModel.clearAction(control)
        } else {
            viewModel.setAction(control, action)
        }
        Toast.makeText(context, "已保存到「${profile.name}」", Toast.LENGTH_SHORT).show()
        onBack()
    }

    Column(modifier.fillMaxSize().background(N3Colors.Bg).statusBarsPadding().imePadding()) {
        EditorTopBar(control, onBack, onSave = { save() })
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            item {
                ActionPreviewCard(control = control, action = action, profileName = profile.name, weather = weather)
            }
            item {
                ActionTypeCard(action = action, onClick = { showTypeSheet = true })
            }
            item {
                ActionStyleCard(action = action, onChange = { action = it })
            }
            if (action.type == ActionType.MULTI_ACTION) {
                item {
                    MacroEditorCard(
                        steps = action.macro,
                        onAdd = { showStepTypeSheet = true },
                        onEdit = { editingStepIndex = it },
                        onMove = { from, to -> moveStep(from, to) },
                        onDelete = { deleteStep(it) }
                    )
                }
            } else if (action.type in PARAMETER_TYPES ||
                (action.type in SCENE_CYCLE_TYPES && store.profiles.size < 2)
            ) {
                item {
                    ActionParametersCard(
                        action = action,
                        profiles = store.profiles,
                        installedApps = installedApps,
                        weather = weather,
                        weatherErrors = weatherErrors,
                        onActionChange = { action = it },
                        onChooseApp = {
                            appPickerForStep = null
                            showAppPicker = true
                        },
                        onRefreshWeather = { viewModel.runtime.refreshWeatherNow(action.text) }
                    )
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GhostButton(
                        text = "试运行当前动作",
                        leadingGlyph = "▶",
                        tint = N3Colors.Teal,
                        onClick = {
                            val error = validateAction(action, store.profiles)
                            when {
                                action.type == ActionType.EMPTY -> Toast.makeText(
                                    context, "请先选择一个动作类型", Toast.LENGTH_SHORT
                                ).show()
                                error != null -> Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                                else -> {
                                    viewModel.testAction(action)
                                    Toast.makeText(
                                        context, "已试运行（不会保存当前修改）", Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "试运行会立即在手机上执行一次当前动作，不会保存或改动现有配置；执行结果记录在「设置 → 最近动作」。",
                        style = MaterialTheme.typography.bodySmall,
                        color = N3Colors.TextMuted,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ⓘ", color = N3Colors.TextMuted, fontSize = 13.sp)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "修改只在点击「保存」后生效，并会立即同步到已连接的 N3。",
                        style = MaterialTheme.typography.bodySmall,
                        color = N3Colors.TextMuted
                    )
                }
            }
        }
    }

    if (showTypeSheet) {
        ActionTypeSheet(
            current = action.type,
            onDismiss = { showTypeSheet = false },
            onSelect = { newType ->
                if (newType != action.type) {
                    action = ActionCatalog.create(newType)
                }
                showTypeSheet = false
                editingStepIndex = null
            }
        )
    }

    if (showStepTypeSheet) {
        StepTypeSheet(
            onDismiss = { showStepTypeSheet = false },
            onSelect = { type ->
                val base = ActionCatalog.createStep(type)
                val step = if (type.name.startsWith("SWIPE") && base.value <= 0) base.copy(value = 260) else base
                action = action.copy(macro = action.macro + step)
                showStepTypeSheet = false
                editingStepIndex = action.macro.lastIndex
            }
        )
    }

    editingStepIndex?.let { index ->
        val step = action.macro.getOrNull(index)
        if (step != null) {
            MacroStepEditorSheet(
                index = index,
                step = step,
                installedApps = installedApps,
                onChange = { updateStep(index, it) },
                onPickApp = {
                    editingStepIndex = null
                    appPickerForStep = index
                    showAppPicker = true
                },
                onDismiss = { editingStepIndex = null }
            )
        }
    }

    if (showAppPicker) {
        val stepIndex = appPickerForStep
        val selectedPackage = if (stepIndex != null) {
            action.macro.getOrNull(stepIndex)?.text.orEmpty()
        } else {
            action.text
        }
        AppPickerSheet(
            selectedPackage = selectedPackage,
            onDismiss = {
                showAppPicker = false
                appPickerForStep = null
            },
            onSelected = { app ->
                if (stepIndex != null) {
                    val existing = action.macro.getOrNull(stepIndex)
                    if (existing != null) updateStep(stepIndex, existing.copy(text = app.packageName))
                    appPickerForStep = null
                    showAppPicker = false
                } else {
                    val oldLabel = installedApps.firstOrNull { it.packageName == action.text }?.label?.let { truncateCodePoints(it, 12) }
                    val newLabel = if (
                        action.label.isBlank() ||
                        action.label == action.type.defaultLabel ||
                        action.label == oldLabel
                    ) truncateCodePoints(app.label, 12) else action.label
                    action = action.copy(text = app.packageName, label = newLabel)
                    appPickerForStep = null
                    showAppPicker = false
                }
            }
        )
    }
}

private val PARAMETER_TYPES = setOf(
    ActionType.OPEN_APP,
    ActionType.OPEN_URL,
    ActionType.SET_TEXT,
    ActionType.WEATHER,
    ActionType.SCENE_OPEN,
    ActionType.BRIGHTNESS_UP,
    ActionType.BRIGHTNESS_DOWN
)
private val SCENE_CYCLE_TYPES = setOf(ActionType.SCENE_NEXT, ActionType.SCENE_PREV)

private fun truncateCodePoints(value: String, max: Int): String {
    if (max <= 0 || value.isEmpty()) return ""
    if (value.codePointCount(0, value.length) <= max) return value
    return value.substring(0, value.offsetByCodePoints(0, max))
}

private fun validateAction(action: ActionConfig, profiles: List<DeckProfile>): String? = when (action.type) {
    ActionType.EMPTY -> null
    ActionType.MULTI_ACTION -> when {
        action.macro.isEmpty() -> "请先为组合动作添加至少一个步骤"
        action.macro.any { it.type == MacroStepType.OPEN_APP && it.text.isBlank() } -> "有「打开应用」步骤还没有选择应用"
        action.macro.any { it.type == MacroStepType.OPEN_URL && it.text.isBlank() } -> "有「打开链接」步骤还没有填写网址"
        action.macro.any { it.type == MacroStepType.SET_TEXT && it.text.isBlank() } -> "有「填入文本」步骤还没有填写文字"
        else -> null
    }
    ActionType.OPEN_APP -> if (action.text.isBlank()) "请选择要打开的应用" else null
    ActionType.OPEN_URL -> when {
        action.text.isBlank() -> "请填写要打开的链接"
        !action.text.startsWith("http://", true) && !action.text.startsWith("https://", true) -> "链接请以 http:// 或 https:// 开头"
        else -> null
    }
    ActionType.SET_TEXT -> if (action.text.isBlank()) "请填写要自动填入的文字" else null
    ActionType.WEATHER -> if (action.text.isBlank()) "请填写城市名称，例如「北京」" else null
    ActionType.SCENE_OPEN -> when {
        action.text.isBlank() -> "请选择要切换到的目标场景"
        profiles.none { it.id == action.text } -> "目标场景已不存在，请重新选择"
        else -> null
    }
    else -> null
}

@Composable
private fun EditorTopBar(control: ControlId, onBack: () -> Unit, onSave: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SoftIconButton(
            icon = Icons.Rounded.ArrowBack,
            contentDescription = "返回",
            onClick = onBack,
            size = 40.dp,
            iconSize = 20.dp,
            tint = N3Colors.TextPrimary,
            background = N3Colors.SurfaceHigh
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("编辑控制", style = MaterialTheme.typography.labelSmall, color = N3Colors.Teal, letterSpacing = 0.6.sp)
            Text(control.title, style = MaterialTheme.typography.titleLarge, color = N3Colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        PrimaryActionButton(
            text = "保存",
            onClick = onSave,
            height = 40.dp,
            modifier = Modifier.width(86.dp),
            brush = TealBrush
        )
    }
}

@Composable
private fun SectionLabel(title: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        if (trailing != null) trailing()
    }
}

@Composable
private fun InfoNote(text: String, modifier: Modifier = Modifier, tint: Color = N3Colors.TextSecondary) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text("ⓘ", color = tint.copy(alpha = 0.85f), fontSize = 13.sp)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = tint, lineHeight = 18.sp)
    }
}

@Composable
private fun ActionPreviewCard(
    control: ControlId,
    action: ActionConfig,
    profileName: String,
    weather: Map<String, WeatherInfo>
) {
    val bitmap = remember(action, weather) {
        val info = if (action.type == ActionType.WEATHER) weather[weatherCityKey(action.text)] else null
        TileRenderer.renderKey(action, RenderInputs(now = System.currentTimeMillis(), weather = info))
    }
    val badgeColor = when (control.kind) {
        ControlKind.LCD_KEY -> N3Colors.Teal
        ControlKind.BUTTON -> N3Colors.Amber
        else -> N3Colors.Violet
    }
    val badgeLabel = when (control.kind) {
        ControlKind.LCD_KEY -> "64×64 屏幕键"
        ControlKind.BUTTON -> "无屏实体键"
        else -> "旋钮手势"
    }
    N3Card(contentPadding = PaddingValues(15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF04070C))
                    .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(18.dp))
                    .padding(5.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = remember(bitmap) { bitmap.asImageBitmap() },
                    contentDescription = "按键画面预览",
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp))
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        action.label.ifBlank { action.type.defaultLabel },
                        style = MaterialTheme.typography.titleLarge,
                        color = N3Colors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(badgeColor))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "$badgeLabel · ${action.type.displayName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = N3Colors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (control.kind == ControlKind.LCD_KEY) "${control.subtitle} · ${profileName}"
                    else "${control.subtitle} · 画面为图标预览",
                    style = MaterialTheme.typography.labelSmall,
                    color = N3Colors.TextMuted,
                    lineHeight = 15.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(N3Colors.OutlineSoft))
        Spacer(Modifier.height(11.dp))
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(Color(action.color).copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) { Text(action.type.glyph, fontSize = 15.sp) }
            Spacer(Modifier.width(10.dp))
            Text(
                action.type.description,
                style = MaterialTheme.typography.bodySmall,
                color = N3Colors.TextSecondary,
                lineHeight = 18.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ActionTypeCard(action: ActionConfig, onClick: () -> Unit) {
    val typeColor = Color(action.type.defaultColor)
    N3Card(onClick = onClick, contentPadding = PaddingValues(15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("动作类型", style = MaterialTheme.typography.labelMedium, color = N3Colors.TextSecondary, modifier = Modifier.weight(1f))
            Text("点按更换 ›", style = MaterialTheme.typography.labelMedium, color = N3Colors.Teal)
        }
        Spacer(Modifier.height(11.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(typeColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) { Text(action.glyph.ifBlank { action.type.glyph }, fontSize = 24.sp) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(action.type.displayName, style = MaterialTheme.typography.titleLarge, color = N3Colors.TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${action.type.category.glyph} ${action.type.category.label} · ${action.type.defaultLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = N3Colors.TextSecondary
                )
            }
            Text("›", color = N3Colors.TextMuted, fontSize = 25.sp)
        }
    }
}

@Composable
private fun ActionStyleCard(action: ActionConfig, onChange: (ActionConfig) -> Unit) {
    N3Card(contentPadding = PaddingValues(15.dp)) {
        SectionLabel(
            title = "显示与样式",
            trailing = {
                Text(
                    "恢复默认",
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onChange(
                                action.copy(
                                    label = action.type.defaultLabel,
                                    glyph = action.type.glyph,
                                    color = action.type.defaultColor
                                )
                            )
                        }
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = N3Colors.Teal
                )
            }
        )
        Spacer(Modifier.height(11.dp))
        OutlinedTextField(
            value = action.label,
            onValueChange = { onChange(action.copy(label = truncateCodePoints(it, 12))) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("显示名称") },
            placeholder = { Text(action.type.defaultLabel, color = N3Colors.TextMuted) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = n3TextFieldColors(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Top) {
            OutlinedTextField(
                value = action.glyph,
                onValueChange = { onChange(action.copy(glyph = truncateCodePoints(it, 3))) },
                modifier = Modifier.width(104.dp),
                label = { Text("图标") },
                placeholder = { Text(action.type.glyph, color = N3Colors.TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = n3TextFieldColors()
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "主题色",
                    style = MaterialTheme.typography.labelMedium,
                    color = N3Colors.TextSecondary,
                    modifier = Modifier.padding(top = 6.dp, bottom = 8.dp)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionCatalog.tileColors.forEach { colorInt ->
                        val selected = action.color == colorInt
                        val color = Color(colorInt)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.18f), CircleShape)
                                .clickable { onChange(action.copy(color = colorInt)) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Text("✓", color = Color(0xFF071318), fontSize = 15.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "显示名称最多 12 个字符，图标可填 emoji 或简短符号。",
            style = MaterialTheme.typography.bodySmall,
            color = N3Colors.TextMuted,
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun ActionParametersCard(
    action: ActionConfig,
    profiles: List<DeckProfile>,
    installedApps: List<InstalledApp>,
    weather: Map<String, WeatherInfo>,
    weatherErrors: Map<String, String>,
    onActionChange: (ActionConfig) -> Unit,
    onChooseApp: () -> Unit,
    onRefreshWeather: () -> Unit
) {
    when (action.type) {
        ActionType.OPEN_APP -> {
            val selectedApp = installedApps.firstOrNull { it.packageName == action.text }
            N3Card(contentPadding = PaddingValues(15.dp)) {
                SectionLabel("启动目标")
                Spacer(Modifier.height(11.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(N3Colors.Teal.copy(alpha = 0.13f)),
                        contentAlignment = Alignment.Center
                    ) { Text("📱", fontSize = 20.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                action.text.isBlank() -> "尚未选择应用"
                                selectedApp != null -> selectedApp.label
                                else -> "未安装或不可启动：${action.text}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (action.text.isNotBlank() && selectedApp == null) N3Colors.Amber else N3Colors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            action.text.ifBlank { "从已安装应用中挑选一个入口，一键启动它" },
                            style = MaterialTheme.typography.labelSmall,
                            color = N3Colors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                GhostButton(
                    text = if (action.text.isBlank()) "选择已安装应用" else "更换应用",
                    onClick = onChooseApp,
                    leadingGlyph = "＋",
                    tint = N3Colors.Teal,
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp
                )
                Spacer(Modifier.height(8.dp))
                InfoNote("启动的是应用桌面的主入口 Activity，不会携带额外参数。")
            }
        }
        ActionType.OPEN_URL -> {
            N3Card(contentPadding = PaddingValues(15.dp)) {
                SectionLabel("网页地址")
                Spacer(Modifier.height(11.dp))
                OutlinedTextField(
                    value = action.text,
                    onValueChange = { onActionChange(action.copy(text = it.take(2048))) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("链接地址") },
                    placeholder = { Text("https://example.com", color = N3Colors.TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = n3TextFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go)
                )
                Spacer(Modifier.height(9.dp))
                InfoNote("保存并触发后，将用系统默认浏览器打开这个网址。也可以填写搜索引擎链接，把常用搜索放到 N3 上。")
            }
        }
        ActionType.SET_TEXT -> {
            N3Card(contentPadding = PaddingValues(15.dp)) {
                SectionLabel("预设文本")
                Spacer(Modifier.height(11.dp))
                OutlinedTextField(
                    value = action.text,
                    onValueChange = { onActionChange(action.copy(text = it.take(2000))) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("要填入的文字") },
                    placeholder = { Text("例如：收到，稍后回复你。", color = N3Colors.TextMuted) },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    colors = n3TextFieldColors()
                )
                Spacer(Modifier.height(9.dp))
                InfoNote("触发时，文字会填入当前获得焦点的输入框。请先让目标输入框处于编辑状态；如果没有可编辑的输入框，文字会被复制到剪贴板，长按粘贴即可。")
            }
        }
        ActionType.WEATHER -> {
            val key = weatherCityKey(action.text)
            val info = weather[key]
            val error = weatherErrors[key]
            val keyboard = LocalSoftwareKeyboardController.current
            N3Card(contentPadding = PaddingValues(15.dp)) {
                SectionLabel("天气城市")
                Spacer(Modifier.height(11.dp))
                OutlinedTextField(
                    value = action.text,
                    onValueChange = { onActionChange(action.copy(text = it.take(40))) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("城市名称") },
                    placeholder = { Text("北京 / Shanghai / Tokyo", color = N3Colors.TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = n3TextFieldColors(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            onRefreshWeather()
                        }
                    )
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(N3Colors.SurfaceHigh.copy(alpha = 0.45f)).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(7.dp).clip(CircleShape).background(
                            when {
                                info != null -> N3Colors.Teal
                                error != null -> N3Colors.Rose
                                else -> N3Colors.Amber
                            }
                        )
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        when {
                            info != null -> "${info.city} 当前 ${info.temperatureC}°C · ${info.description}"
                            error != null -> error
                            else -> "保存后自动获取实时天气"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (error != null && info == null) N3Colors.Rose else N3Colors.TextSecondary,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    GhostButton(text = "刷新", onClick = onRefreshWeather, height = 32.dp, tint = N3Colors.Teal)
                }
                Spacer(Modifier.height(9.dp))
                InfoNote("数据来自 Open-Meteo，无需 API 密钥，每 15 分钟自动刷新一次。可使用中文或英文城市名。")
            }
        }
        ActionType.SCENE_OPEN -> {
            val missing = action.text.isNotBlank() && profiles.none { it.id == action.text }
            N3Card(contentPadding = PaddingValues(15.dp)) {
                SectionLabel("目标场景")
                Spacer(Modifier.height(5.dp))
                Text("按下后直接切换到所选场景，整块按键的布局与画面会一起改变。", style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary, lineHeight = 18.sp)
                Spacer(Modifier.height(11.dp))
                if (missing) {
                    InfoNote("目标场景已不存在或已被删除，请重新选择。", tint = N3Colors.Rose)
                    Spacer(Modifier.height(8.dp))
                }
                profiles.forEachIndexed { index, profile ->
                    val selected = action.text == profile.id
                    val accent = Color(profile.accent)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(15.dp))
                            .background(if (selected) accent.copy(alpha = 0.12f) else N3Colors.SurfaceHigh.copy(alpha = 0.42f))
                            .border(1.dp, if (selected) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.05f), RoundedCornerShape(15.dp))
                            .clickable { onActionChange(action.copy(text = profile.id)) }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(20.dp).clip(CircleShape).border(1.5.dp, if (selected) accent else N3Colors.Outline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) Box(Modifier.size(10.dp).clip(CircleShape).background(accent))
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary)
                            Text(
                                "${profile.assignedCount()} / 18 个控件已配置" + if (profile.builtIn) " · 内置场景" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = N3Colors.TextMuted
                            )
                        }
                        if (selected) Text("✓", color = accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    if (index < profiles.lastIndex) Spacer(Modifier.height(7.dp))
                }
            }
        }
        ActionType.BRIGHTNESS_UP, ActionType.BRIGHTNESS_DOWN -> {
            val step = action.value.takeIf { it in 5..50 } ?: 10
            N3Card(contentPadding = PaddingValues(15.dp)) {
                SectionLabel("亮度步长")
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("每次触发调整", style = MaterialTheme.typography.bodyMedium, color = N3Colors.TextSecondary)
                        Text("5% – 50%，默认 10%", style = MaterialTheme.typography.labelSmall, color = N3Colors.TextMuted)
                    }
                    Text("$step%", style = MaterialTheme.typography.headlineMedium, color = N3Colors.Teal, fontWeight = FontWeight.ExtraBold)
                }
                Slider(
                    value = step.toFloat(),
                    onValueChange = { raw ->
                        val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(5, 50)
                        if (snapped != action.value) onActionChange(action.copy(value = snapped))
                    },
                    valueRange = 5f..50f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = N3Colors.Teal,
                        activeTrackColor = N3Colors.Teal,
                        inactiveTrackColor = N3Colors.SurfaceRaised,
                        activeTickColor = Color.Transparent,
                        inactiveTickColor = Color.Transparent
                    )
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("5% 细微", style = MaterialTheme.typography.labelSmall, color = N3Colors.TextMuted)
                    Text("50% 明显", style = MaterialTheme.typography.labelSmall, color = N3Colors.TextMuted)
                }
                Spacer(Modifier.height(8.dp))
                InfoNote("作用于 N3 硬件灯光亮度，与「设置」页里的亮度滑块保持同步。")
            }
        }
        ActionType.SCENE_NEXT, ActionType.SCENE_PREV -> {
            N3Card(contentPadding = PaddingValues(15.dp)) {
                InfoNote("当前只有 ${profiles.size} 个场景。${if (action.type == ActionType.SCENE_NEXT) "下一个" else "上一个"}场景仍然需要至少两个场景才能看到切换效果，请先到「场景」页新建，或从「模板」页添加一个场景。", tint = N3Colors.Amber)
            }
        }
        else -> Unit
    }
}

@Composable
private fun MacroEditorCard(
    steps: List<MacroStep>,
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onDelete: (Int) -> Unit
) {
    N3Card(contentPadding = PaddingValues(15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("组合动作步骤", style = MaterialTheme.typography.titleMedium, color = N3Colors.TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text("从上到下依次执行，任一步失败会停止", style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary)
            }
            StatusPill("${steps.size} 步", N3Colors.Violet, leadingDot = false)
        }
        Spacer(Modifier.height(12.dp))
        if (steps.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(N3Colors.SurfaceHigh.copy(alpha = 0.42f)).padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("🧩", fontSize = 25.sp)
                Spacer(Modifier.height(8.dp))
                Text("还没有步骤", style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary)
                Spacer(Modifier.height(3.dp))
                Text(
                    "添加等待、点击、滑动、输入或打开应用，把多个动作串成一条指令。",
                    style = MaterialTheme.typography.bodySmall,
                    color = N3Colors.TextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
            }
        } else {
            steps.forEachIndexed { index, step ->
                MacroStepRow(
                    index = index,
                    total = steps.size,
                    step = step,
                    onEdit = { onEdit(index) },
                    onMoveUp = { onMove(index, index - 1) },
                    onMoveDown = { onMove(index, index + 1) },
                    onDelete = { onDelete(index) }
                )
                if (index < steps.lastIndex) Spacer(Modifier.height(6.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        GhostButton(
            text = "＋ 添加步骤",
            onClick = onAdd,
            tint = N3Colors.Teal,
            modifier = Modifier.fillMaxWidth(),
            height = 44.dp
        )
        Spacer(Modifier.height(9.dp))
        InfoNote("涉及点击、滑动、输入文字、系统导航与截屏的步骤需要先在「设置」中开启 N3Deck 无障碍服务。")
    }
}

@Composable
private fun MacroStepRow(
    index: Int,
    total: Int,
    step: MacroStep,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(16.dp),
        color = N3Colors.SurfaceHigh.copy(alpha = 0.68f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.055f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 9.dp, end = 3.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(N3Colors.Violet.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Text(step.type.glyph, fontSize = 15.sp)
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        String.format(Locale.ROOT, "%02d", index + 1),
                        style = MaterialTheme.typography.labelSmall,
                        color = N3Colors.Violet,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(step.type.displayName, style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary, maxLines = 1)
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    ActionCatalog.describeStep(step),
                    style = MaterialTheme.typography.bodySmall,
                    color = N3Colors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SoftIconButton(Icons.Rounded.KeyboardArrowUp, "上移步骤", onMoveUp, enabled = index > 0, background = Color.Transparent, tint = N3Colors.TextSecondary, size = 31.dp, iconSize = 18.dp)
            SoftIconButton(Icons.Rounded.KeyboardArrowDown, "下移步骤", onMoveDown, enabled = index < total - 1, background = Color.Transparent, tint = N3Colors.TextSecondary, size = 31.dp, iconSize = 18.dp)
            SoftIconButton(Icons.Rounded.Close, "删除步骤", onDelete, background = Color.Transparent, tint = N3Colors.Rose, size = 31.dp, iconSize = 17.dp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionTypeSheet(
    current: ActionType,
    onDismiss: () -> Unit,
    onSelect: (ActionType) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.86f).navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("选择动作类型", style = MaterialTheme.typography.titleLarge, color = N3Colors.TextPrimary)
                    Text("${ActionType.entries.size} 种动作 · ${ActionCategory.entries.size} 个分类，随选随配", style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary)
                }
                SoftIconButton(Icons.Rounded.Close, "关闭", onDismiss, background = N3Colors.SurfaceHigh)
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 18.dp)
            ) {
                ActionCategory.entries.forEach { category ->
                    item(key = "header-${category.name}") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, top = 12.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(category.glyph, fontSize = 12.sp)
                            Spacer(Modifier.width(6.dp))
                            Text(category.label, style = MaterialTheme.typography.labelMedium, color = N3Colors.TextSecondary, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.weight(1f).height(1.dp).background(N3Colors.OutlineSoft))
                        }
                    }
                    val types = ActionType.entries.filter { it.category == category }
                    items(types, key = { it.name }) { type ->
                        val selected = type == current
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(15.dp))
                                .background(if (selected) N3Colors.Teal.copy(alpha = 0.10f) else Color.Transparent)
                                .clickable { onSelect(type) }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color(type.defaultColor).copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) { Text(type.glyph, fontSize = 18.sp) }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(type.displayName, style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    type.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = N3Colors.TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 16.sp
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            if (selected) {
                                Text("✓", color = N3Colors.Teal, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            } else if (type.needsAccessibility) {
                                Text("无障碍", style = MaterialTheme.typography.labelSmall, color = N3Colors.TextMuted)
                            } else {
                                Text("›", color = N3Colors.TextMuted, fontSize = 21.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StepTypeSheet(
    onDismiss: () -> Unit,
    onSelect: (MacroStepType) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
        Column(Modifier.fillMaxWidth().navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("添加步骤", style = MaterialTheme.typography.titleLarge, color = N3Colors.TextPrimary)
                    Text("选择一个动作加入组合，随后可调整参数与顺序", style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary)
                }
                SoftIconButton(Icons.Rounded.Close, "关闭", onDismiss, background = N3Colors.SurfaceHigh)
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(490.dp),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 18.dp)
            ) {
                items(MacroStepType.entries, key = { it.name }) { type ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(15.dp))
                            .clickable { onSelect(type) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(N3Colors.Violet.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center
                        ) { Text(type.glyph, fontSize = 17.sp) }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(type.displayName, style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text(stepHint(type), style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary)
                        }
                        Text("＋", color = N3Colors.Teal, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun stepHint(type: MacroStepType): String = when (type) {
    MacroStepType.WAIT -> "暂停指定毫秒，等待界面或动画响应"
    MacroStepType.TAP -> "按屏幕宽高百分比点击一个位置"
    MacroStepType.SWIPE_UP -> "从屏幕下方朝上方滑动"
    MacroStepType.SWIPE_DOWN -> "从屏幕上方朝下方滑动"
    MacroStepType.SWIPE_LEFT -> "从屏幕右侧朝左侧滑动"
    MacroStepType.SWIPE_RIGHT -> "从屏幕左侧朝右侧滑动"
    MacroStepType.SET_TEXT -> "向当前焦点的输入框写入一段文字"
    MacroStepType.OPEN_APP -> "启动一个已安装的安卓应用"
    MacroStepType.OPEN_URL -> "用默认浏览器打开一个网址"
    MacroStepType.NAV_BACK -> "发送系统返回键"
    MacroStepType.NAV_HOME -> "回到安卓主屏幕"
    MacroStepType.NAV_RECENTS -> "打开最近任务"
    MacroStepType.NAV_NOTIFICATIONS -> "展开通知栏"
    MacroStepType.MEDIA_PLAY -> "切换媒体播放 / 暂停"
    MacroStepType.MEDIA_NEXT -> "切换到下一曲"
    MacroStepType.MEDIA_PREV -> "回到上一曲"
    MacroStepType.VOLUME_UP -> "调高媒体音量"
    MacroStepType.VOLUME_DOWN -> "调低媒体音量"
    MacroStepType.TORCH -> "切换后置闪光灯"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MacroStepEditorSheet(
    index: Int,
    step: MacroStep,
    installedApps: List<InstalledApp>,
    onChange: (MacroStep) -> Unit,
    onPickApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(N3Colors.Violet.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) { Text(step.type.glyph, fontSize = 20.sp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("编辑步骤 ${index + 1}", style = MaterialTheme.typography.titleLarge, color = N3Colors.TextPrimary)
                    Text(step.type.displayName, style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary)
                }
                SoftIconButton(Icons.Rounded.Close, "关闭步骤编辑", onDismiss, background = N3Colors.SurfaceHigh)
            }
            Spacer(Modifier.height(16.dp))
            when (step.type) {
                MacroStepType.WAIT -> {
                    StepNumberField(
                        value = step.value,
                        label = "等待时长（毫秒）",
                        maxDigits = 5,
                        maxValue = 60_000,
                        onChange = { onChange(step.copy(value = it)) }
                    )
                    Spacer(Modifier.height(11.dp))
                    StepQuickChips(options = listOf(200, 500, 1000, 2000, 5000), selected = step.value, suffix = "ms") { ms ->
                        onChange(step.copy(value = ms))
                    }
                    Spacer(Modifier.height(11.dp))
                    InfoNote("范围 0–60000 毫秒。等待期间不影响其他触发，请按界面响应速度预留足够时间。")
                }
                MacroStepType.TAP -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        StepNumberField(
                            value = step.x,
                            label = "横向 X（%）",
                            maxDigits = 3,
                            maxValue = 100,
                            modifier = Modifier.weight(1f),
                            onChange = { onChange(step.copy(x = it)) }
                        )
                        StepNumberField(
                            value = step.y,
                            label = "纵向 Y（%）",
                            maxDigits = 3,
                            maxValue = 100,
                            modifier = Modifier.weight(1f),
                            onChange = { onChange(step.copy(y = it)) }
                        )
                    }
                    Spacer(Modifier.height(11.dp))
                    StepQuickChips(options = listOf(50, 75, 90), selected = step.x, suffix = "% X") { onChange(step.copy(x = it)) }
                    Spacer(Modifier.height(11.dp))
                    InfoNote("坐标以屏幕宽高百分比表示：X=50、Y=50 即屏幕正中央；X=0 为最左侧，Y=100 为最底部。")
                }
                MacroStepType.SWIPE_UP, MacroStepType.SWIPE_DOWN, MacroStepType.SWIPE_LEFT, MacroStepType.SWIPE_RIGHT -> {
                    val duration = step.value.takeIf { it > 0 } ?: 260
                    StepNumberField(
                        value = duration,
                        label = "滑动时长（毫秒）",
                        maxDigits = 4,
                        maxValue = 5000,
                        onChange = { raw -> onChange(step.copy(value = raw.coerceIn(50, 5000))) }
                    )
                    Spacer(Modifier.height(11.dp))
                    StepQuickChips(options = listOf(150, 260, 500, 800), selected = duration, suffix = "ms") { ms ->
                        onChange(step.copy(value = ms))
                    }
                    Spacer(Modifier.height(11.dp))
                    InfoNote("滑动从屏幕一侧指向另一侧，范围约 50%–5000 毫秒；时长越短滑动越快。")
                }
                MacroStepType.SET_TEXT -> {
                    OutlinedTextField(
                        value = step.text,
                        onValueChange = { onChange(step.copy(text = it.take(500))) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("要填入的文字") },
                        placeholder = { Text("输入这一步要写入输入框的内容", color = N3Colors.TextMuted) },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(16.dp),
                        colors = n3TextFieldColors()
                    )
                    Spacer(Modifier.height(9.dp))
                    InfoNote("执行到这一步时，目标输入框需要处于编辑状态。若没有可编辑焦点，这一步会失败并停止后续步骤。")
                }
                MacroStepType.OPEN_URL -> {
                    OutlinedTextField(
                        value = step.text,
                        onValueChange = { onChange(step.copy(text = it.take(2048))) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("网址") },
                        placeholder = { Text("https://example.com", color = N3Colors.TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = n3TextFieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done)
                    )
                    Spacer(Modifier.height(9.dp))
                    InfoNote("请填写以 http:// 或 https:// 开头的完整网址。")
                }
                MacroStepType.OPEN_APP -> {
                    val app = installedApps.firstOrNull { it.packageName == step.text }
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(N3Colors.SurfaceHigh.copy(alpha = 0.5f)).padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(N3Colors.Teal.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center
                        ) { Text("📱", fontSize = 19.sp) }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                when {
                                    step.text.isBlank() -> "尚未选择应用"
                                    app != null -> app.label
                                    else -> "未找到：${step.text}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (step.text.isNotBlank() && app == null) N3Colors.Amber else N3Colors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(step.text.ifBlank { "点击下方按钮选择" }, style = MaterialTheme.typography.labelSmall, color = N3Colors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(11.dp))
                    GhostButton(
                        text = if (step.text.isBlank()) "选择已安装应用" else "更换应用",
                        onClick = onPickApp,
                        tint = N3Colors.Teal,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(N3Colors.SurfaceHigh.copy(alpha = 0.5f)).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(38.dp).clip(CircleShape).background(N3Colors.Violet.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) { Text(step.type.glyph, fontSize = 17.sp) }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "这个步骤不需要额外参数，触发时会直接${step.type.displayName}。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = N3Colors.TextSecondary,
                            modifier = Modifier.weight(1f),
                            lineHeight = 20.sp
                        )
                    }
                    Spacer(Modifier.height(9.dp))
                    if (step.type in STEP_NEEDS_ACCESSIBILITY) {
                        InfoNote("此步骤依赖无障碍服务，请先在「设置」中开启 N3Deck。")
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            PrimaryActionButton(
                text = "完成",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp,
                brush = TealBrush
            )
        }
    }
}

private val STEP_NEEDS_ACCESSIBILITY = setOf(
    MacroStepType.TAP, MacroStepType.SWIPE_UP, MacroStepType.SWIPE_DOWN, MacroStepType.SWIPE_LEFT, MacroStepType.SWIPE_RIGHT,
    MacroStepType.NAV_BACK, MacroStepType.NAV_HOME, MacroStepType.NAV_RECENTS, MacroStepType.NAV_NOTIFICATIONS, MacroStepType.SET_TEXT
)

@Composable
private fun StepNumberField(
    value: Int,
    label: String,
    maxDigits: Int,
    maxValue: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value.toString(),
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }.take(maxDigits)
            val parsed = digits.toIntOrNull()?.coerceIn(0, maxValue) ?: 0
            if (parsed != value) onChange(parsed)
        },
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = n3TextFieldColors(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
    )
}

@Composable
private fun StepQuickChips(
    options: List<Int>,
    selected: Int,
    suffix: String,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val active = option == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (active) N3Colors.Teal.copy(alpha = 0.16f) else N3Colors.SurfaceHigh)
                    .border(1.dp, if (active) N3Colors.Teal.copy(alpha = 0.55f) else N3Colors.Outline, RoundedCornerShape(50))
                    .clickable { onSelect(option) }
                    .padding(horizontal = 13.dp, vertical = 7.dp)
            ) {
                Text(
                    "$option $suffix",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) N3Colors.Teal else N3Colors.TextSecondary
                )
            }
        }
    }
}

private fun weatherCityKey(raw: String): String =
    raw.trim().ifBlank { "北京" }.lowercase(Locale.ROOT)
