package io.github.mccreetan.n3deck.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import io.github.mccreetan.n3deck.model.ActionConfig
import io.github.mccreetan.n3deck.model.ActionType
import io.github.mccreetan.n3deck.protocol.N3Protocol
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class WeatherInfo(
    val city: String,
    val temperatureC: Int,
    val weatherCode: Int,
    val isDay: Boolean = true
) {
    val glyph: String
        get() = when (weatherCode) {
            0 -> if (isDay) "☀️" else "🌙"
            1 -> if (isDay) "🌤️" else "🌙"
            2 -> "⛅"
            3 -> "☁️"
            45, 48 -> "🌫️"
            51, 53, 55, 56, 57 -> "🌦️"
            61, 63, 65, 66, 67, 80, 81, 82 -> "🌧️"
            71, 73, 75, 77, 85, 86 -> "❄️"
            95, 96, 99 -> "⛈️"
            else -> "⛅"
        }

    val description: String
        get() = when (weatherCode) {
            0 -> "晴"
            1 -> "大致晴朗"
            2 -> "局部多云"
            3 -> "阴"
            45, 48 -> "雾"
            51, 53, 55, 56, 57 -> "毛毛雨"
            61, 63, 65, 66, 67 -> "雨"
            71, 73, 75, 77, 85, 86 -> "雪"
            80, 81, 82 -> "阵雨"
            95, 96, 99 -> "雷雨"
            else -> "多云"
        }
}

data class RenderInputs(
    val now: Long = System.currentTimeMillis(),
    val batteryPercent: Int = 100,
    val charging: Boolean = false,
    val weather: WeatherInfo? = null
)

/**
 * Draws the 64×64 LCD faces on an upright 64 px bitmap. For the hardware the
 * bitmap is rotated 90° clockwise and JPEG encoded at quality 100, exactly as
 * the N3 firmware expects for its six small displays.
 */
object TileRenderer {
    private const val SIZE = N3Protocol.KEY_SIZE
    private val bold = Typeface.create("sans-serif", Typeface.BOLD)
    private val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val regular = Typeface.create("sans-serif", Typeface.NORMAL)
    private val emojiTypeface = Typeface.create("sans-serif", Typeface.NORMAL)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shapePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val rect = RectF()
    private val clipPath = Path()

    fun renderKey(action: ActionConfig, inputs: RenderInputs = RenderInputs()): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (action.type == ActionType.EMPTY) {
            drawEmpty(canvas, action)
            return bitmap
        }
        val base = action.color
        val palette = when (action.type) {
            ActionType.CLOCK -> intArrayOf(0xFF14B8A6.toInt(), 0xFF0B6B69.toInt())
            ActionType.DATE -> intArrayOf(0xFF3B82F6.toInt(), 0xFF1D4E9C.toInt())
            ActionType.SYSTEM -> intArrayOf(0xFF22C55E.toInt(), 0xFF11623A.toInt())
            ActionType.WEATHER -> intArrayOf(0xFFF6A93B.toInt(), 0xFFB4531C.toInt())
            else -> intArrayOf(lighten(base, 0.22f), darken(base, 0.48f))
        }
        drawBackground(canvas, palette[0], palette[1], base)
        when (action.type) {
            ActionType.CLOCK -> drawClock(canvas, action, inputs)
            ActionType.DATE -> drawDate(canvas, inputs)
            ActionType.SYSTEM -> drawBattery(canvas, inputs)
            ActionType.WEATHER -> drawWeather(canvas, action, inputs)
            else -> drawStandard(canvas, action)
        }
        return bitmap
    }

    private fun drawBackground(canvas: Canvas, top: Int, bottom: Int, accent: Int) {
        clipPath.reset()
        clipPath.addRoundRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), 8f, 8f, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clipPath)
        bgPaint.shader = LinearGradient(
            0f, 0f, SIZE * 0.85f, SIZE.toFloat(), intArrayOf(top, bottom), null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), bgPaint)
        bgPaint.shader = RadialGradient(
            SIZE * 0.88f, SIZE * 0.02f, SIZE * 0.75f,
            intArrayOf(withAlpha(Color.WHITE, 46), withAlpha(Color.WHITE, 0)),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), bgPaint)
        bgPaint.shader = RadialGradient(
            SIZE * 0.08f, SIZE * 0.92f, SIZE * 0.8f,
            intArrayOf(withAlpha(darken(accent, 0.65f), 120), withAlpha(Color.BLACK, 0)),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), bgPaint)
        // Soft glass highlight across the top edge.
        shapePaint.shader = LinearGradient(
            0f, 0f, 0f, SIZE * 0.42f,
            intArrayOf(withAlpha(Color.WHITE, 32), withAlpha(Color.WHITE, 0)),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE * 0.42f, shapePaint)
        shapePaint.shader = null
        canvas.restore()
        linePaint.color = withAlpha(Color.WHITE, 40)
        linePaint.strokeWidth = 1.2f
        rect.set(0.8f, 0.8f, SIZE - 0.8f, SIZE - 0.8f)
        canvas.drawRoundRect(rect, 7.4f, 7.4f, linePaint)
    }

    private fun drawEmpty(canvas: Canvas, action: ActionConfig) {
        bgPaint.shader = LinearGradient(
            0f, 0f, SIZE.toFloat(), SIZE.toFloat(),
            intArrayOf(0xFF1B2638.toInt(), 0xFF0C121C.toInt()), null, Shader.TileMode.CLAMP
        )
        rect.set(0f, 0f, SIZE.toFloat(), SIZE.toFloat())
        canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
        bgPaint.shader = null
        linePaint.color = withAlpha(0xFF7DD3FC.toInt(), 75)
        linePaint.strokeWidth = 1.4f
        linePaint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(3.2f, 3f), 0f)
        rect.set(2.2f, 2.2f, SIZE - 2.2f, SIZE - 2.2f)
        canvas.drawRoundRect(rect, 6.2f, 6.2f, linePaint)
        linePaint.pathEffect = null
        linePaint.color = withAlpha(0xFFA5F3FC.toInt(), 150)
        canvas.drawLine(32f, 23f, 32f, 35f, linePaint)
        canvas.drawLine(26f, 29f, 38f, 29f, linePaint)
        drawLabel(canvas, action.label.ifBlank { "未分配" }, 49.5f, 8.6f, withAlpha(Color.WHITE, 140), regular)
    }

    private fun drawStandard(canvas: Canvas, action: ActionConfig) {
        val glyph = action.glyph.ifBlank { action.type.glyph }
        iconPaint.typeface = emojiTypeface
        iconPaint.textAlign = Paint.Align.CENTER
        iconPaint.textSize = if (glyph.codePointCount(0, glyph.length) > 2) 21f else 27f
        iconPaint.color = Color.WHITE
        iconPaint.setShadowLayer(3f, 0f, 1.4f, withAlpha(Color.BLACK, 95))
        val metrics = iconPaint.fontMetrics
        val iconCenterY = 25f
        val baseline = iconCenterY - (metrics.ascent + metrics.descent) / 2f
        canvas.drawText(glyph, 32f, baseline, iconPaint)
        iconPaint.clearShadowLayer()
        val label = action.label.ifBlank { action.type.defaultLabel }
        drawLabel(canvas, label, 55f, 11.3f, Color.WHITE, bold)
    }

    private fun drawClock(canvas: Canvas, action: ActionConfig, inputs: RenderInputs) {
        val formatted = SimpleDateFormat("HH:mm", Locale.US).format(Date(inputs.now))
        textPaint.typeface = bold
        textPaint.color = Color.WHITE
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = 23.5f
        textPaint.letterSpacing = 0.01f
        textPaint.setShadowLayer(2.5f, 0f, 1.2f, withAlpha(0xFF003B3D.toInt(), 130))
        canvas.drawText(formatted, 32f, 36.5f, textPaint)
        textPaint.clearShadowLayer()
        drawLabel(canvas, action.label.ifBlank { "时钟" }, 54.5f, 9.2f, withAlpha(Color.WHITE, 230), medium)
    }

    private fun drawDate(canvas: Canvas, inputs: RenderInputs) {
        val calendar = Calendar.getInstance().apply { timeInMillis = inputs.now }
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val weekday = when (calendar.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "星期一"
            Calendar.TUESDAY -> "星期二"
            Calendar.WEDNESDAY -> "星期三"
            Calendar.THURSDAY -> "星期四"
            Calendar.FRIDAY -> "星期五"
            Calendar.SATURDAY -> "星期六"
            else -> "星期日"
        }
        textPaint.typeface = bold
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.color = withAlpha(Color.WHITE, 215)
        textPaint.textSize = 11.5f
        textPaint.letterSpacing = 0.03f
        canvas.drawText("${month}月", 32f, 17.5f, textPaint)
        textPaint.textSize = 27f
        textPaint.color = Color.WHITE
        textPaint.setShadowLayer(2.5f, 0f, 1.2f, withAlpha(0xFF0B2B5E.toInt(), 120))
        canvas.drawText(day.toString(), 32f, 43f, textPaint)
        textPaint.clearShadowLayer()
        textPaint.textSize = 9.2f
        textPaint.letterSpacing = 0.04f
        canvas.drawText(weekday, 32f, 55.5f, textPaint)
    }

    private fun drawBattery(canvas: Canvas, inputs: RenderInputs) {
        val pct = inputs.batteryPercent.coerceIn(0, 100)
        val body = RectF(13f, 11f, 49f, 32f)
        linePaint.color = Color.WHITE
        linePaint.strokeWidth = 2.3f
        canvas.drawRoundRect(body, 4f, 4f, linePaint)
        linePaint.strokeWidth = 1.9f
        canvas.drawLine(51.8f, 17.2f, 51.8f, 25.8f, linePaint)
        val inset = 4f
        val usableWidth = (body.width() - inset * 2f)
        val fillWidth = (usableWidth * pct / 100f).coerceAtLeast(if (pct > 0) 2.2f else 0f)
        shapePaint.color = if (pct <= 20) 0xFFFFD166.toInt() else withAlpha(Color.WHITE, 232)
        shapePaint.shader = null
        rect.set(body.left + inset, body.top + inset, body.left + inset + fillWidth, body.bottom - inset)
        canvas.drawRoundRect(rect, 1.8f, 1.8f, shapePaint)
        if (inputs.charging) {
            // Tiny lightning bolt at the top-right corner.
            val bolt = Path().apply {
                moveTo(53f, 5.5f); lineTo(46.8f, 14.5f); lineTo(51.1f, 14.5f)
                lineTo(48.8f, 22f); lineTo(56.2f, 11.6f); lineTo(51.8f, 11.6f); close()
            }
            shapePaint.color = 0xFFFFE066.toInt()
            canvas.drawPath(bolt, shapePaint)
        }
        textPaint.typeface = bold
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.color = Color.WHITE
        textPaint.textSize = 17.5f
        textPaint.letterSpacing = 0f
        textPaint.setShadowLayer(2f, 0f, 1f, withAlpha(0xFF064E3B.toInt(), 120))
        canvas.drawText("$pct%", 32f, 53.5f, textPaint)
        textPaint.clearShadowLayer()
    }

    private fun drawWeather(canvas: Canvas, action: ActionConfig, inputs: RenderInputs) {
        val weather = inputs.weather
        val glyph = weather?.glyph ?: "⛅"
        iconPaint.typeface = emojiTypeface
        iconPaint.textAlign = Paint.Align.CENTER
        iconPaint.textSize = 26f
        iconPaint.color = Color.WHITE
        iconPaint.setShadowLayer(2.5f, 0f, 1.5f, withAlpha(0xFF6B2D0D.toInt(), 110))
        val fm = iconPaint.fontMetrics
        canvas.drawText(glyph, 32f, 28f - (fm.ascent + fm.descent) / 2f, iconPaint)
        iconPaint.clearShadowLayer()
        val city = weather?.city ?: action.text.ifBlank { "天气" }
        val temp = weather?.let { "${it.temperatureC}°" } ?: "--°"
        drawLabel(canvas, "$city $temp", 55f, 10.3f, Color.WHITE, bold)
    }

    private fun drawLabel(
        canvas: Canvas,
        label: String,
        baseline: Float,
        desiredSize: Float,
        color: Int,
        typeface: Typeface
    ) {
        textPaint.typeface = typeface
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.color = color
        textPaint.letterSpacing = 0f
        val maxWidth = SIZE - 9f
        var size = desiredSize
        textPaint.textSize = size
        while (size > 7.2f && textPaint.measureText(label) > maxWidth) {
            size -= 0.35f
            textPaint.textSize = size
        }
        var shown = label
        if (textPaint.measureText(shown) > maxWidth) {
            while (shown.length > 1 && textPaint.measureText("$shown…") > maxWidth) {
                shown = shown.dropLast(1)
            }
            shown = "$shown…"
        }
        textPaint.setShadowLayer(2f, 0f, 1f, withAlpha(Color.BLACK, 95))
        canvas.drawText(shown, 32f, baseline, textPaint)
        textPaint.clearShadowLayer()
    }

    /** Rotate the upright tile 90° clockwise for the N3's physically rotated LCDs. */
    fun rotateForDevice(source: Bitmap): Bitmap {
        val rotated = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(rotated)
        canvas.translate(source.width.toFloat(), 0f)
        canvas.rotate(90f)
        canvas.drawBitmap(source, 0f, 0f, null)
        return rotated
    }

    /** Encodes one upright tile into the JPEG byte stream the firmware expects. */
    fun encodeKeyJpeg(source: Bitmap, quality: Int = 100): ByteArray {
        val rotated = rotateForDevice(source)
        return try {
            ByteArrayOutputStream(8192).use { out ->
                rotated.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(1, 100), out)
                out.toByteArray()
            }
        } finally {
            if (rotated !== source) rotated.recycle()
        }
    }

    /** Full 6-key render pass for preview and USB upload. */
    fun renderAll(
        bindings: Map<io.github.mccreetan.n3deck.model.ControlId, ActionConfig>,
        inputs: RenderInputs
    ): Map<Int, Bitmap> {
        val out = LinkedHashMap<Int, Bitmap>()
        for (key in N3Protocol.IMAGE_KEYS) {
            val control = io.github.mccreetan.n3deck.model.ControlId.forLcdKey(key) ?: continue
            out[key] = renderKey(bindings[control] ?: ActionConfig(), inputs)
        }
        return out
    }

    private fun lighten(color: Int, amount: Float): Int = blend(color, Color.WHITE, amount)
    private fun darken(color: Int, amount: Float): Int = blend(color, Color.BLACK, amount)

    private fun blend(color: Int, towards: Int, amount: Float): Int {
        val a = amount.coerceIn(0f, 1f)
        val r = (Color.red(color) + (Color.red(towards) - Color.red(color)) * a).roundToInt()
        val g = (Color.green(color) + (Color.green(towards) - Color.green(color)) * a).roundToInt()
        val b = (Color.blue(color) + (Color.blue(towards) - Color.blue(color)) * a).roundToInt()
        return Color.argb(Color.alpha(color), r, g, b)
    }

    private fun withAlpha(color: Int, alpha: Int): Int = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
}
