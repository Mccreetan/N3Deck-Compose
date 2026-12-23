package io.github.mccreetan.n3deck.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mccreetan.n3deck.model.ActionConfig
import io.github.mccreetan.n3deck.model.ActionType
import io.github.mccreetan.n3deck.model.ControlId
import io.github.mccreetan.n3deck.model.ControlKind
import io.github.mccreetan.n3deck.ui.theme.N3Colors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive front elevation of the MiraBox N3. The layout mirrors the
 * physical unit: 3×2 LCD keys at upper-left, three plain buttons beneath them,
 * the large dial at upper-right and two small dials at lower-right.
 */
@Composable
fun N3DeviceMock(
    previews: Map<Int, Bitmap>,
    bindings: Map<ControlId, ActionConfig>,
    onLcdKeyClick: (ControlId) -> Unit,
    onButtonClick: (ControlId) -> Unit,
    onKnobClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = N3Colors.Teal
) {
    val bodyShape = RoundedCornerShape(26.dp)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.58f)
            .shadow(20.dp, bodyShape, clip = false, ambientColor = Color.Black.copy(alpha = 0.55f), spotColor = Color.Black.copy(alpha = 0.6f))
            .clip(bodyShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF223145), Color(0xFF141F2E), Color(0xFF0B121C))
                )
            )
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.04f))),
                bodyShape
            )
    ) {
        val w = maxWidth
        val h = maxHeight
        // Soft studio light across the bezel.
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x553B5D79), Color(0x00203545)),
                    center = Offset(size.width * 0.12f, 0f),
                    radius = size.width * 0.92f
                )
            )
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.045f), Color.Transparent, Color.Black.copy(alpha = 0.14f)),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                )
            )
            // Fine machined highlight along the top edge.
            drawLine(
                color = Color.White.copy(alpha = 0.20f),
                start = Offset(size.width * 0.08f, 1.2.dp.toPx()),
                end = Offset(size.width * 0.60f, 1.2.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        val keySize = w * 0.137f
        val keyGapX = w * 0.026f
        val keyGapY = w * 0.025f
        val gridStartX = w * 0.064f
        val gridStartY = h * 0.125f

        // Six addressable 64×64 LCD keys.
        for (index in 0 until 6) {
            val control = ControlId.forLcdKey(index + 1) ?: continue
            val action = bindings[control] ?: ActionConfig()
            val column = index % 3
            val row = index / 3
            N3LcdKey(
                preview = previews[index + 1],
                action = action,
                control = control,
                onClick = { onLcdKeyClick(control) },
                modifier = Modifier
                    .offset(
                        x = gridStartX + (keySize + keyGapX) * column,
                        y = gridStartY + (keySize + keyGapY) * row
                    )
                    .size(keySize)
            )
        }

        // Three plain, non-display buttons below the LCD grid.
        val buttonDiameter = w * 0.086f
        val buttonTop = h * 0.755f
        for (col in 0 until 3) {
            val control = ControlId.forButton(7 + col) ?: continue
            val action = bindings[control] ?: ActionConfig()
            val centerX = gridStartX + (keySize + keyGapX) * col + keySize / 2
            val touch = buttonDiameter + 12.dp
            Box(
                modifier = Modifier
                    .offset(x = centerX - touch / 2, y = buttonTop - 6.dp)
                    .size(touch)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button
                    ) { onButtonClick(control) }
                    .semantics {
                        contentDescription = "${control.title}，${action.label.ifBlank { "未分配" }}"
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(buttonDiameter)
                        .shadow(4.dp, CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF445269), Color(0xFF1D2838), Color(0xFF070B11)),
                                center = Offset(buttonDiameter.value * 0.22f, buttonDiameter.value * 0.18f)
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(buttonDiameter * 0.78f)
                            .clip(CircleShape)
                            .border(1.dp, Color.Black.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            control.button?.toString() ?: "",
                            color = Color.White.copy(alpha = 0.36f),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Large top dial = knob 3.
        N3Knob(
            knob = 3,
            diameter = w * 0.255f,
            action = bindings,
            onClick = { onKnobClick(3) },
            modifier = Modifier.offset(x = w * 0.7025f, y = h * 0.305f - w * 0.1275f),
            accent = accent,
            big = true
        )
        // Two small dials at lower right: knob 1 on the left, knob 2 on the right.
        N3Knob(
            knob = 1,
            diameter = w * 0.132f,
            action = bindings,
            onClick = { onKnobClick(1) },
            modifier = Modifier.offset(x = w * 0.700f - w * 0.066f, y = h * 0.775f - w * 0.066f),
            accent = accent,
            big = false
        )
        N3Knob(
            knob = 2,
            diameter = w * 0.132f,
            action = bindings,
            onClick = { onKnobClick(2) },
            modifier = Modifier.offset(x = w * 0.875f - w * 0.066f, y = h * 0.785f - w * 0.066f),
            accent = accent,
            big = false
        )

        // Status LED and understated model mark.
        Box(
            modifier = Modifier
                .offset(x = w * 0.925f, y = h * 0.068f)
                .size(5.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Text(
            "N3",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = w * 0.047f, bottom = h * 0.04f),
            color = Color.White.copy(alpha = 0.28f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )
    }
}

@Composable
private fun N3LcdKey(
    preview: Bitmap?,
    action: ActionConfig,
    control: ControlId,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actionColor = if (action.type == ActionType.EMPTY) Color(0xFF334155) else Color(action.color)
    val shape = RoundedCornerShape(8.dp)
    val label = action.label.ifBlank { action.type.displayName }
    Box(
        modifier = modifier
            .shadow(
                elevation = if (action.type == ActionType.EMPTY) 3.dp else 8.dp,
                shape = shape,
                clip = false,
                ambientColor = actionColor.copy(alpha = 0.35f),
                spotColor = actionColor.copy(alpha = 0.62f)
            )
            .clip(shape)
            .background(Color(0xFF04070C))
            .border(1.dp, Color(0xFF334155), shape)
            .padding(2.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = "${control.title}，当前动作：${if (action.type == ActionType.EMPTY) "未分配，点按编辑" else label}"
            },
        contentAlignment = Alignment.Center
    ) {
        if (preview != null) {
            val image = remember(preview) { preview.asImageBitmap() }
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                if (action.type == ActionType.EMPTY) Color(0xFF1B2638) else actionColor,
                                if (action.type == ActionType.EMPTY) Color(0xFF0C121C) else Color(android.graphics.Color.rgb(
                                    (android.graphics.Color.red(action.color) * 0.45f).toInt(),
                                    (android.graphics.Color.green(action.color) * 0.45f).toInt(),
                                    (android.graphics.Color.blue(action.color) * 0.45f).toInt()
                                ))
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (action.type == ActionType.EMPTY) "＋" else action.glyph.ifBlank { action.type.glyph },
                    color = Color.White.copy(alpha = if (action.type == ActionType.EMPTY) 0.45f else 0.95f),
                    fontSize = 18.sp
                )
            }
        }
        // Glass lens reflection.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Black.copy(alpha = 0.07f))
                    )
                )
        )
    }
}

@Composable
private fun N3Knob(
    knob: Int,
    diameter: Dp,
    action: Map<ControlId, ActionConfig>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = N3Colors.Teal,
    big: Boolean = false
) {
    val (left, right, press) = ControlId.forKnob(knob)
    val summary = listOf(left, right, press).joinToString("，") { control ->
        val a = action[control]
        val gesture = when (control.kind) {
            ControlKind.KNOB_LEFT -> "左旋"
            ControlKind.KNOB_RIGHT -> "右旋"
            else -> "按下"
        }
        "$gesture ${if (a == null || a.type == ActionType.EMPTY) "未分配" else a.label.ifBlank { a.type.displayName }}"
    }
    Box(
        modifier = modifier
            .size(diameter)
            .shadow(if (big) 14.dp else 8.dp, CircleShape, clip = false, ambientColor = Color.Black.copy(alpha = 0.8f), spotColor = Color.Black.copy(alpha = 0.85f))
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = "旋钮 $knob，$summary"
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawKnob(
                big = big,
                accent = accent,
                notchAngle = when (knob) {
                    3 -> -38f
                    1 -> -120f
                    else -> 32f
                }
            )
        }
    }
}

private fun DrawScope.drawKnob(big: Boolean, accent: Color, notchAngle: Float) {
    val r = size.minDimension / 2f
    val center = Offset(r, r)

    // Outer machined skirt.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF6B7A8F), Color(0xFF303B4C), Color(0xFF141C28), Color(0xFF080C12)),
            center = Offset(r * 0.68f, r * 0.52f),
            radius = r * 1.32f
        ),
        radius = r * 0.99f,
        center = center
    )
    // Side wall / shadow ring.
    drawCircle(
        color = Color(0xFF05080D),
        radius = r * 0.90f,
        center = center
    )
    // Knurled top face with a soft metallic sheen.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF68778C), Color(0xFF3B485B), Color(0xFF1C2635), Color(0xFF0D141F)),
            center = Offset(r * 0.64f, r * 0.49f),
            radius = r * 1.42f
        ),
        radius = r * 0.84f,
        center = center
    )
    // Concentric brushed rings.
    val ringCount = if (big) 7 else 4
    for (i in 1..ringCount) {
        val fraction = 0.16f + (0.64f * i / (ringCount + 1))
        drawCircle(
            color = Color.White.copy(alpha = 0.035f),
            radius = r * fraction,
            center = center,
            style = Stroke(width = (r * 0.012f).coerceAtLeast(0.7f))
        )
    }
    // Bevel highlight around the top face.
    drawCircle(
        color = Color.White.copy(alpha = 0.16f),
        radius = r * 0.835f,
        center = center,
        style = Stroke(width = (r * 0.025f).coerceAtLeast(0.8f))
    )
    // Specular arc on the upper-left of the outer rim.
    drawArc(
        brush = Brush.sweepGradient(
            colors = listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0f)),
            center = center
        ),
        startAngle = 190f,
        sweepAngle = 100f,
        useCenter = false,
        topLeft = Offset(r * 0.045f, r * 0.045f),
        size = Size(r * 1.91f, r * 1.91f),
        style = Stroke(width = (r * 0.05f).coerceAtLeast(1.dp.toPx()), cap = StrokeCap.Round)
    )
    // Position indicator: a warm glowing dash, like the N3's amber status lights.
    rotate(degrees = notchAngle, pivot = center) {
        drawLine(
            color = accent.copy(alpha = 0.30f),
            start = Offset(r, r * 0.23f),
            end = Offset(r, r * 0.42f),
            strokeWidth = r * 0.15f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent,
            start = Offset(r, r * 0.245f),
            end = Offset(r, r * 0.40f),
            strokeWidth = r * 0.065f,
            cap = StrokeCap.Round
        )
    }
    // Tiny center dish for realism.
    drawCircle(
        color = Color.Black.copy(alpha = 0.22f),
        radius = r * 0.10f,
        center = center
    )
}
