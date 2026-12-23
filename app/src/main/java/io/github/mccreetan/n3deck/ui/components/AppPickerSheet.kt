package io.github.mccreetan.n3deck.ui.components

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import io.github.mccreetan.n3deck.ui.theme.N3Colors
import java.util.Locale

data class InstalledApp(val label: String, val packageName: String, val resolveInfo: ResolveInfo)

@Composable
fun rememberInstalledApps(): List<InstalledApp> {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                .mapNotNull { info ->
                    val activity = info.activityInfo ?: return@mapNotNull null
                    runCatching {
                        InstalledApp(
                            label = info.loadLabel(pm).toString().ifBlank { activity.packageName },
                            packageName = activity.packageName,
                            resolveInfo = info
                        )
                    }.getOrNull()
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.getDefault()) }
        }.getOrDefault(emptyList())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPickerSheet(
    selectedPackage: String,
    onDismiss: () -> Unit,
    onSelected: (InstalledApp) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val apps = rememberInstalledApps()
    val context = LocalContext.current
    val pm = context.packageManager
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, apps) {
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) apps else apps.filter { it.label.lowercase(Locale.getDefault()).contains(q) || it.packageName.lowercase(Locale.ROOT).contains(q) }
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
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.86f).navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("选择应用", style = MaterialTheme.typography.titleLarge, color = N3Colors.TextPrimary)
                    Text(
                        "共 ${apps.size} 个可启动的应用 · 点按即绑定",
                        style = MaterialTheme.typography.bodySmall,
                        color = N3Colors.TextSecondary
                    )
                }
                SoftIconButton(Icons.Rounded.Close, "关闭", onDismiss, background = N3Colors.SurfaceHigh)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(40) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                singleLine = true,
                placeholder = { Text("搜索应用名称或包名", color = N3Colors.TextMuted, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = N3Colors.TextMuted, modifier = Modifier.size(19.dp)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
                shape = RoundedCornerShape(16.dp),
                colors = n3TextFieldColors()
            )
            Spacer(Modifier.height(8.dp))
            if (filtered.isEmpty()) {
                EmptyHint(
                    glyph = "📦",
                    title = if (apps.isEmpty()) "没有找到可启动的应用" else "没有匹配的应用",
                    subtitle = if (apps.isEmpty()) "请确认设备已安装可在桌面启动的应用。" else "换一个应用名称或包名关键词试试。",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(filtered, key = { it.packageName + "|" + it.resolveInfo.activityInfo.name }) { app ->
                        val selected = app.packageName == selectedPackage
                        val icon = remember(app.packageName) {
                            runCatching { app.resolveInfo.loadIcon(pm).toBitmap(96, 96) }.getOrNull()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) N3Colors.Teal.copy(alpha = 0.10f) else Color.Transparent)
                                .clickable { onSelected(app) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (icon != null) {
                                Image(
                                    bitmap = remember(icon) { icon.asImageBitmap() },
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(11.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    Color(0xFF3B82F6).copy(alpha = 0.9f),
                                                    Color(0xFF8B5CF6).copy(alpha = 0.9f)
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) { Text(app.label.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = N3Colors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (selected) {
                                StatusPill("当前选择", N3Colors.Teal, leadingDot = false)
                            } else {
                                Text("›", color = N3Colors.TextMuted, fontSize = 22.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Shared outlined-field styling for the dark N3 palette. */
@Composable
fun n3TextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = N3Colors.TextPrimary,
    unfocusedTextColor = N3Colors.TextPrimary,
    disabledTextColor = N3Colors.TextMuted,
    focusedContainerColor = N3Colors.SurfaceHigh.copy(alpha = 0.65f),
    unfocusedContainerColor = N3Colors.SurfaceHigh.copy(alpha = 0.45f),
    disabledContainerColor = N3Colors.SurfaceHigh.copy(alpha = 0.3f),
    focusedBorderColor = N3Colors.Teal,
    unfocusedBorderColor = N3Colors.Outline,
    disabledBorderColor = N3Colors.OutlineSoft,
    cursorColor = N3Colors.Teal,
    focusedLabelColor = N3Colors.Teal,
    unfocusedLabelColor = N3Colors.TextSecondary,
    focusedPlaceholderColor = N3Colors.TextMuted,
    unfocusedPlaceholderColor = N3Colors.TextMuted,
    focusedSupportingTextColor = N3Colors.TextSecondary,
    unfocusedSupportingTextColor = N3Colors.TextMuted
)
