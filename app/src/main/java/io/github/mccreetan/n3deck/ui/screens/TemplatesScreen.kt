package io.github.mccreetan.n3deck.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mccreetan.n3deck.DeckViewModel
import io.github.mccreetan.n3deck.model.ControlId
import io.github.mccreetan.n3deck.model.DefaultProfiles
import io.github.mccreetan.n3deck.ui.components.HairlineDivider
import io.github.mccreetan.n3deck.ui.components.InfoRow
import io.github.mccreetan.n3deck.ui.components.N3Card
import io.github.mccreetan.n3deck.ui.components.PrimaryActionButton
import io.github.mccreetan.n3deck.ui.components.SectionHeader
import io.github.mccreetan.n3deck.ui.components.StatusPill
import io.github.mccreetan.n3deck.ui.theme.N3Colors

/** Ready-made scenes that can be adopted with one tap and then customised. */
@Composable
fun TemplatesScreen(viewModel: DeckViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val previewControls = remember {
        listOf(ControlId.K1, ControlId.K2, ControlId.K3, ControlId.K4, ControlId.K5, ControlId.K6, ControlId.B7, ControlId.B8, ControlId.B9)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 150.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item {
            Column {
                Text("灵感模板", style = MaterialTheme.typography.headlineLarge, color = N3Colors.TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "不必从空白开始。挑一套喜欢的布局，再按自己的习惯微调。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = N3Colors.TextSecondary
                )
            }
        }

        item {
            N3Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                borderColor = N3Colors.Teal.copy(alpha = 0.3f),
                colors = listOf(Color(0xFF143537), N3Colors.CardBottom),
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                            .background(Brush.linearGradient(listOf(N3Colors.Teal, Color(0xFF8FE7F3)))),
                        contentAlignment = Alignment.Center
                    ) { Text("✦", fontSize = 22.sp, color = Color(0xFF06211F)) }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text("三套精选 · 一键拥有", style = MaterialTheme.typography.titleLarge, color = N3Colors.TextPrimary)
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "套用后会作为独立场景加入你的列表，不会覆盖现有配置。",
                            style = MaterialTheme.typography.bodySmall,
                            color = N3Colors.TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill("18 个可绑定控件", N3Colors.Teal, leadingDot = false, background = N3Colors.Teal.copy(alpha = 0.12f))
                    Spacer(Modifier.width(8.dp))
                    StatusPill("可继续编辑", N3Colors.Amber, leadingDot = false, background = N3Colors.Amber.copy(alpha = 0.12f))
                }
            }
        }

        item { SectionHeader(title = "选择你的起点", subtitle = "每个模板都包含屏幕键、实体键与旋钮动作的完整建议") }

        items(DefaultProfiles.templates, key = { it.key }) { template ->
            val accent = Color(template.accent)
            val sample = remember(template.key) { template.make() }
            val glyph = when (template.key) {
                "entertainment" -> "🎬"
                "office" -> "🗂️"
                "dashboard" -> "✨"
                else -> "🎛️"
            }
            N3Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                borderColor = accent.copy(alpha = 0.32f),
                colors = listOf(accent.copy(alpha = 0.12f), N3Colors.CardBottom),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(15.dp)),
                        contentAlignment = Alignment.Center
                    ) { Text(glyph, fontSize = 21.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(template.title, style = MaterialTheme.typography.headlineSmall, color = N3Colors.TextPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(template.tagline, style = MaterialTheme.typography.labelMedium, color = accent)
                    }
                    StatusPill("模板", accent, leadingDot = false, background = accent.copy(alpha = 0.13f))
                }
                Spacer(Modifier.height(13.dp))
                Text(
                    template.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = N3Colors.TextSecondary,
                    lineHeight = 21.sp
                )
                Spacer(Modifier.height(15.dp))
                HairlineDivider()
                Spacer(Modifier.height(12.dp))
                Text("LCD 键配色预览", style = MaterialTheme.typography.labelMedium, color = N3Colors.TextMuted)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    previewControls.take(6).forEach { control ->
                        val action = sample.action(control)
                        val color = Color(action.color)
                        Box(
                            modifier = Modifier.size(41.dp).clip(RoundedCornerShape(11.dp))
                                .background(color.copy(alpha = 0.17f))
                                .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) { Text(action.glyph.ifBlank { action.type.glyph }, fontSize = 17.sp) }
                    }
                }
                Spacer(Modifier.height(11.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    previewControls.drop(6).forEach { control ->
                        val action = sample.action(control)
                        val color = Color(action.color)
                        Box(
                            modifier = Modifier.size(30.dp).clip(RoundedCornerShape(9.dp))
                                .background(color.copy(alpha = 0.14f))
                                .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center
                        ) { Text(action.glyph.ifBlank { action.type.glyph }, fontSize = 13.sp) }
                    }
                    Spacer(Modifier.width(2.dp))
                    Text(
                        "另含 9 个旋钮绑定",
                        style = MaterialTheme.typography.labelSmall,
                        color = N3Colors.TextMuted
                    )
                }
                Spacer(Modifier.height(15.dp))
                PrimaryActionButton(
                    text = "套用「${template.title}」",
                    onClick = {
                        viewModel.applyTemplate(template.key)
                        Toast.makeText(context, "已添加到「场景」，去启用它吧", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    leadingGlyph = "＋",
                    height = 46.dp
                )
            }
        }

        item { SectionHeader(title = "顺手小贴士") }

        item {
            N3Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                InfoRow(
                    glyph = "1",
                    title = "先套用，再微调",
                    subtitle = "套用模板后回到「场景」启用，再到控制台点按任意按键更换动作。",
                    glyphTint = N3Colors.Teal
                )
                HairlineDivider()
                InfoRow(
                    glyph = "2",
                    title = "旋钮适合连续操作",
                    subtitle = "把音量 ±、亮度 ± 或上一曲/下一曲绑定到旋转，按压则留给播放与静音。",
                    glyphTint = N3Colors.Amber
                )
                HairlineDivider()
                InfoRow(
                    glyph = "3",
                    title = "系统级动作需要无障碍",
                    subtitle = "截屏、填入文本与导航键首次使用前，请到「设置」开启 N3Deck 无障碍服务。",
                    glyphTint = N3Colors.Violet
                )
            }
        }
    }
}
