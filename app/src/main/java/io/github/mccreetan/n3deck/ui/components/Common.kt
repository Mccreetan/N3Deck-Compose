package io.github.mccreetan.n3deck.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import io.github.mccreetan.n3deck.ui.theme.N3Colors

enum class AppTab(val label: String, val icon: ImageVector) {
    DECK("控制台", Icons.Rounded.Home),
    SCENES("场景", Icons.Rounded.Layers),
    TEMPLATES("模板", Icons.Rounded.Star),
    SETTINGS("设置", Icons.Rounded.Settings)
}

@Composable
fun N3Card(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    borderColor: Color = Color.White.copy(alpha = 0.075f),
    colors: List<Color> = listOf(N3Colors.CardTop, N3Colors.CardBottom),
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val shapeModifier = modifier
        .clip(shape)
        .background(Brush.verticalGradient(colors))
        .border(1.dp, Brush.verticalGradient(listOf(borderColor, borderColor.copy(alpha = borderColor.alpha * 0.35f))), shape)
        .then(
            if (onClick != null) Modifier.clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ) else Modifier
        )
    Column(modifier = shapeModifier.padding(contentPadding), content = content)
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = N3Colors.TextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary)
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    leadingDot: Boolean = true,
    background: Color = color.copy(alpha = 0.13f)
) {
    Row(
        modifier = modifier.clip(RoundedCornerShape(50)).background(background).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingDot) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingGlyph: String? = null,
    height: Dp = 48.dp,
    contentColor: Color = Color(0xFF042521),
    brush: Brush = Brush.horizontalGradient(
        if (enabled) listOf(Color(0xFF73EBDD), Color(0xFF34C9B6), Color(0xFFB5F5B4))
        else listOf(Color(0xFF2A3A46), Color(0xFF22313C))
    )
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(brush)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingGlyph != null) {
            Text(leadingGlyph, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) contentColor else N3Colors.TextMuted,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingGlyph: String? = null,
    tint: Color = N3Colors.TextPrimary,
    enabled: Boolean = true,
    height: Dp = 44.dp
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .height(height)
            .clip(shape)
            .background(N3Colors.SurfaceHigh.copy(alpha = 0.7f))
            .border(1.dp, N3Colors.Outline, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingGlyph != null) {
            Text(leadingGlyph, fontSize = 14.sp)
            Spacer(Modifier.width(7.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (enabled) tint else N3Colors.TextMuted)
    }
}

@Composable
fun SoftIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = N3Colors.TextSecondary,
    background: Color = N3Colors.SurfaceHigh,
    size: Dp = 38.dp,
    iconSize: Dp = 19.dp,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = if (enabled) tint else N3Colors.TextMuted, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun N3Switch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color(0xFF062C28),
            checkedTrackColor = N3Colors.Teal,
            uncheckedThumbColor = N3Colors.TextSecondary,
            uncheckedTrackColor = N3Colors.SurfaceRaised,
            uncheckedBorderColor = N3Colors.Outline,
            checkedBorderColor = N3Colors.Teal
        )
    )
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier, color: Color = N3Colors.OutlineSoft) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

@Composable
fun InfoRow(
    glyph: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    glyphTint: Color = N3Colors.Teal,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(modifier = modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(glyphTint.copy(alpha = 0.11f)),
            contentAlignment = Alignment.Center
        ) { Text(glyph, fontSize = 17.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = N3Colors.TextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
fun N3BottomBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(N3Colors.Bg.copy(alpha = 0f), N3Colors.Bg)))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(N3Colors.Surface)
                .border(1.dp, Color.White.copy(alpha = 0.075f), RoundedCornerShape(26.dp))
                .padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val active = tab == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab
                        ) { onSelect(tab) }
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (active) Brush.horizontalGradient(listOf(N3Colors.Teal.copy(alpha = 0.22f), N3Colors.Teal.copy(alpha = 0.08f)))
                                else SolidColor(Color.Transparent)
                            )
                            .padding(horizontal = 18.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.label,
                            tint = if (active) N3Colors.Teal else N3Colors.TextMuted,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) N3Colors.TextPrimary else N3Colors.TextMuted,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyHint(glyph: String, title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(54.dp).clip(CircleShape).background(N3Colors.SurfaceHigh),
            contentAlignment = Alignment.Center
        ) { Text(glyph, fontSize = 24.sp) }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = N3Colors.TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = N3Colors.TextSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}
