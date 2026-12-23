package io.github.mccreetan.n3deck.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import io.github.mccreetan.n3deck.DeckViewModel
import io.github.mccreetan.n3deck.model.DeckProfile
import io.github.mccreetan.n3deck.model.ProfilePalette
import io.github.mccreetan.n3deck.ui.components.GhostButton
import io.github.mccreetan.n3deck.ui.components.HairlineDivider
import io.github.mccreetan.n3deck.ui.components.N3Card
import io.github.mccreetan.n3deck.ui.components.N3Switch
import io.github.mccreetan.n3deck.ui.components.PrimaryActionButton
import io.github.mccreetan.n3deck.ui.components.SectionHeader
import io.github.mccreetan.n3deck.ui.components.SoftIconButton
import io.github.mccreetan.n3deck.ui.components.StatusPill
import io.github.mccreetan.n3deck.ui.components.n3TextFieldColors
import io.github.mccreetan.n3deck.ui.theme.N3Colors

/**
 * Scene ("场景") management: every scene is a complete mapping of the 18
 * bindable controls. Switching is persisted and pushed straight to the N3.
 */
@Composable
fun ScenesScreen(viewModel: DeckViewModel, modifier: Modifier = Modifier) {
    val store by viewModel.store.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val active = store.active()
    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<DeckProfile?>(null) }
    var deleting by remember { mutableStateOf<DeckProfile?>(null) }
    var showReset by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("场景", style = MaterialTheme.typography.headlineLarge, color = N3Colors.TextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "一套按键配置就是一个场景，随工作、娱乐与心情自由切换。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = N3Colors.TextSecondary
                    )
                }
                Spacer(Modifier.width(12.dp))
                StatusPill("${store.profiles.size} 个场景", N3Colors.Teal)
            }
        }

        item {
            val accent = Color(active.accent)
            N3Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                borderColor = accent.copy(alpha = 0.42f),
                colors = listOf(accent.copy(alpha = 0.2f), N3Colors.CardBottom),
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
                            .background(accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            active.name.trim().take(1).ifEmpty { "N" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = accent,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text("当前生效场景", style = MaterialTheme.typography.labelMedium, color = accent)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            active.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = N3Colors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill("已启用", accent)
                }
                Spacer(Modifier.height(16.dp))
                SceneProgress(profile = active, color = accent)
                Spacer(Modifier.height(12.dp))
                Text(
                    "在当前场景中修改任意按键，保存后会立即重新渲染到 N3。",
                    style = MaterialTheme.typography.bodySmall,
                    color = N3Colors.TextSecondary
                )
            }
        }

        item {
            SectionHeader(title = "全部场景") {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(N3Colors.Teal.copy(alpha = 0.14f))
                        .clickable { showCreate = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = N3Colors.Teal, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("新建场景", style = MaterialTheme.typography.labelLarge, color = N3Colors.Teal)
                }
            }
        }

        items(store.profiles, key = { it.id }) { profile ->
            val isActive = profile.id == store.activeProfileId
            val accent = Color(profile.accent)
            N3Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                borderColor = if (isActive) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.075f),
                colors = if (isActive) listOf(accent.copy(alpha = 0.13f), N3Colors.CardBottom)
                else listOf(N3Colors.CardTop, N3Colors.CardBottom),
                contentPadding = PaddingValues(17.dp),
                onClick = {
                    if (!isActive) {
                        viewModel.setActiveProfile(profile.id)
                        Toast.makeText(context, "已切换到「${profile.name}」", Toast.LENGTH_SHORT).show()
                    }
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.width(5.dp).height(38.dp).clip(RoundedCornerShape(50)).background(accent)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                profile.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = N3Colors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(8.dp))
                            if (isActive) StatusPill("使用中", accent)
                            else if (profile.builtIn) StatusPill("内置模板", N3Colors.TextSecondary, leadingDot = false, background = N3Colors.SurfaceHigh)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "6 个屏幕键 · 3 个实体键 · 3 个旋钮 × 3 种手势",
                            style = MaterialTheme.typography.bodySmall,
                            color = N3Colors.TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                SceneProgress(profile = profile, color = accent)
                Spacer(Modifier.height(14.dp))
                HairlineDivider()
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isActive) {
                        Text(
                            "✓ 当前显示在 N3 上",
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        GhostButton(
                            text = "切换到此场景",
                            onClick = {
                                viewModel.setActiveProfile(profile.id)
                                Toast.makeText(context, "已切换到「${profile.name}」", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f),
                            tint = accent,
                            height = 38.dp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    SoftIconButton(
                        icon = Icons.Rounded.Edit,
                        contentDescription = "重命名或更换主题色",
                        onClick = { editing = profile },
                        size = 36.dp
                    )
                    Spacer(Modifier.width(6.dp))
                    SoftIconButton(
                        icon = Icons.Rounded.ContentCopy,
                        contentDescription = "复制场景",
                        onClick = {
                            viewModel.duplicateProfile(profile.id)
                            Toast.makeText(context, "已复制「${profile.name}」", Toast.LENGTH_SHORT).show()
                        },
                        size = 36.dp
                    )
                    Spacer(Modifier.width(6.dp))
                    SoftIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = "删除场景",
                        onClick = { deleting = profile },
                        enabled = store.profiles.size > 1,
                        tint = N3Colors.Rose,
                        background = N3Colors.Rose.copy(alpha = 0.1f),
                        size = 36.dp
                    )
                }
            }
        }

        item {
            N3Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("把场景还给起点", style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "恢复后会清除你的自定义场景，只保留「影音娱乐」默认配置。",
                            style = MaterialTheme.typography.bodySmall,
                            color = N3Colors.TextSecondary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    GhostButton("恢复初始", onClick = { showReset = true }, tint = N3Colors.Rose, height = 38.dp)
                }
            }
        }
    }

    if (showCreate) {
        SceneDialog(
            title = "新建场景",
            confirmText = "创建并启用",
            initialName = "我的新场景",
            initialAccent = ProfilePalette.accents[store.profiles.size % ProfilePalette.accents.size],
            copyId = active.id,
            copyLabel = "复制当前场景「${active.name}」的按键",
            initialCopy = true,
            onDismiss = { showCreate = false },
            onConfirm = { name, accent, copyFrom ->
                viewModel.createBlank(name, accent, copyFrom)
                showCreate = false
                Toast.makeText(context, "已创建并启用「$name」", Toast.LENGTH_SHORT).show()
            }
        )
    }

    editing?.let { profile ->
        SceneDialog(
            title = "编辑场景",
            confirmText = "保存修改",
            initialName = profile.name,
            initialAccent = profile.accent,
            copyId = null,
            copyLabel = null,
            initialCopy = false,
            onDismiss = { editing = null },
            onConfirm = { name, accent, _ ->
                viewModel.updateProfileMeta(profile.id, name, accent)
                editing = null
            }
        )
    }

    deleting?.let { profile ->
        ConfirmDialog(
            title = "删除「${profile.name}」？",
            message = "该场景里的按键与旋钮配置会被移除；其他场景不受影响，此操作无法撤销。",
            confirmText = "删除场景",
            onDismiss = { deleting = null },
            onConfirm = {
                viewModel.deleteProfile(profile.id)
                deleting = null
            }
        )
    }

    if (showReset) {
        ConfirmDialog(
            title = "恢复初始配置？",
            message = "所有自定义场景、按键绑定以及亮度、自动连接设置都会恢复为应用初始状态。",
            confirmText = "确认恢复",
            onDismiss = { showReset = false },
            onConfirm = {
                viewModel.resetToDefaults()
                showReset = false
                Toast.makeText(context, "已恢复初始配置", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun SceneProgress(profile: DeckProfile, color: Color) {
    val assigned = profile.assignedCount()
    val total = 18
    val fraction = (assigned.toFloat() / total).coerceIn(0f, 1f)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("已配置按键", style = MaterialTheme.typography.labelMedium, color = N3Colors.TextSecondary)
            Spacer(Modifier.weight(1f))
            Text(
                "$assigned / $total",
                style = MaterialTheme.typography.labelLarge,
                color = color
            )
        }
        Spacer(Modifier.height(7.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                .background(N3Colors.SurfaceRaised)
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier.fillMaxWidth(fraction).height(6.dp)
                        .clip(RoundedCornerShape(50)).background(color)
                )
            }
        }
    }
}

@Composable
private fun SceneDialog(
    title: String,
    confirmText: String,
    initialName: String,
    initialAccent: Int,
    copyId: String?,
    copyLabel: String?,
    initialCopy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, Int, String?) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var accent by remember(initialAccent) { mutableStateOf(initialAccent) }
    var copyBindings by remember(initialCopy) { mutableStateOf(initialCopy) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = N3Colors.Surface,
            border = BorderStroke(1.dp, N3Colors.Outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(22.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = N3Colors.TextPrimary)
                Spacer(Modifier.height(5.dp))
                Text("给这套按键一个容易记住的名字和颜色。", style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("场景名称") },
                    shape = RoundedCornerShape(14.dp),
                    colors = n3TextFieldColors()
                )
                Spacer(Modifier.height(16.dp))
                Text("主题色", style = MaterialTheme.typography.labelLarge, color = N3Colors.TextSecondary)
                Spacer(Modifier.height(9.dp))
                ProfilePalette.accents.chunked(4).forEach { rowColors ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        rowColors.forEach { swatch ->
                            val selected = swatch == accent
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(swatch).copy(alpha = if (selected) 1f else 0.72f))
                                    .then(
                                        if (selected) Modifier.border(3.dp, N3Colors.TextPrimary, CircleShape)
                                        else Modifier.border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                    )
                                    .clickable { accent = swatch },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Text("✓", color = Color(0xFF07121C), fontSize = 17.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
                if (copyLabel != null && copyId != null) {
                    Spacer(Modifier.height(10.dp))
                    HairlineDivider()
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("带走现有的顺手配置", style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary)
                            Spacer(Modifier.height(2.dp))
                            Text(copyLabel, style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary)
                        }
                        Spacer(Modifier.width(10.dp))
                        N3Switch(checked = copyBindings, onCheckedChange = { copyBindings = it })
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton("取消", onClick = onDismiss, modifier = Modifier.weight(1f), height = 46.dp)
                    PrimaryActionButton(
                        text = confirmText,
                        onClick = { onConfirm(name.trim(), accent, if (copyBindings) copyId else null) },
                        modifier = Modifier.weight(1.25f),
                        enabled = name.isNotBlank(),
                        height = 46.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String = "取消",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = N3Colors.Surface,
            border = BorderStroke(1.dp, N3Colors.Outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(22.dp)) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(13.dp))
                        .background(N3Colors.Rose.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) { Text("!", style = MaterialTheme.typography.titleLarge, color = N3Colors.Rose, fontWeight = FontWeight.Black) }
                Spacer(Modifier.height(12.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, color = N3Colors.TextPrimary)
                Spacer(Modifier.height(7.dp))
                Text(message, style = MaterialTheme.typography.bodyMedium, color = N3Colors.TextSecondary)
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton(cancelText, onClick = onDismiss, modifier = Modifier.weight(1f), height = 44.dp)
                    GhostButton(
                        text = confirmText,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        tint = N3Colors.Rose,
                        height = 44.dp
                    )
                }
            }
        }
    }
}
