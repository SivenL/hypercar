package io.github.hypercar.cluster

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.abs
import kotlin.math.min

/**
 * Moto Sport：机车 TFT 座舱。高挑斜体大车速、弧形三色渐升速度带、
 * 右上斜切档位徐章、20 段锥形功率量程弧、左侧 9 阶斜切电量阶梯。
 */
object MotoSportTheme : ClusterTheme {
    override val id = "motosport"
    override val name = "Moto Sport"
    override val summary = "斜体大车速 + 三色速度带 + 20 段功率量程弧 + 档位徐章"

    private const val MAX_SPEED = 140f
    private const val START = -200f
    private const val SWEEP = 220f

    override fun DrawScope.render(frame: DashFrame, m: ClusterMetrics) {
        val w = size.width
        val h = size.height

        drawRect(Brush.verticalGradient(listOf(Color(0xFF101418), Color(0xFF05070A))))

        val cx = w * 0.46f
        val cy = h * 0.60f
        val r = min(h * 0.52f, w * 0.36f)

        // 速度带：三色渐升，分 42 段，逐段点亮
        val segs = 42
        val frac = (frame.speedKmh / MAX_SPEED).coerceIn(0f, 1f)
        for (i in 0 until segs) {
            val t0 = i / segs.toFloat()
            val t1 = (i + 0.72f) / segs
            val lit = frac >= t0
            val tone = when {
                t0 < 0.55f -> lerpColor(Color(0xFF2EE6A8), Color(0xFFFFD54A), t0 / 0.55f)
                t0 < 0.8f -> lerpColor(Color(0xFFFFD54A), Color(0xFFFF7A1A), (t0 - 0.55f) / 0.25f)
                else -> ClusterPalette.redline
            }
            val p0 = polar(cx, cy, r, START + SWEEP * t0)
            val p1 = polar(cx, cy, r, START + SWEEP * t1)
            val thick = m.px(if (lit) 12f else 7f)
            drawLine(
                if (lit) tone else tone.copy(alpha = 0.14f),
                p0, p1, strokeWidth = thick, cap = StrokeCap.Round,
            )
        }

        // 主车速：斜体
        ClusterText.text(
            frame.speedKmh.toInt().toString(),
            cx, cy + m.px(26f), m.px(170f), ClusterPalette.ink,
            align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Italic,
        )
        ClusterText.text("km/h", cx + m.px(96f), cy + m.px(52f), m.px(16f), ClusterPalette.inkDim,
            weight = ClusterText.Weight.Italic)

        // 右上：斜切档位徐章
        if (frame.gear.isNotEmpty()) {
            val bw = m.px(64f); val bh = m.px(46f)
            val bx = w - bw - m.px(30f); val by = m.px(40f)
            val path = Path().apply {
                moveTo(bx + m.px(14f), by)
                lineTo(bx + bw, by)
                lineTo(bx + bw - m.px(14f), by + bh)
                lineTo(bx, by + bh)
                close()
            }
            drawPath(path, ClusterPalette.ink.copy(alpha = 0.10f))
            drawPath(path, ClusterPalette.cyan.copy(alpha = 0.85f), style = Stroke(m.px(1.6f)))
            ClusterText.text(frame.gear, bx + bw / 2, by + bh * 0.72f, m.px(26f), ClusterPalette.cyan,
                align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Italic)
        }

        // 右侧：20 段锥形功率 / G 弧
        val power = frame.powerW
        val ratio: Float
        val tone: Color
        if (power != null) {
            ratio = (abs(power) / 6000f).coerceIn(0f, 1f)
            tone = if (power >= 0f) ClusterPalette.cyan else ClusterPalette.recover
        } else {
            ratio = (abs(frame.gForce) / 1.2f).coerceIn(0f, 1f)
            tone = ClusterPalette.violet
        }
        val segs2 = 20
        val px0 = w * 0.84f
        val top = h * 0.30f
        val total = h * 0.40f
        for (i in 0 until segs2) {
            val t = i / segs2.toFloat()
            val on = ratio > t + 0.02f
            val segH = total / segs2 - m.px(4f)
            val inset = m.px(6f) * (1f - t) * 0.8f   // 锥形收窄
            drawRoundRect(
                if (on) tone else ClusterPalette.track,
                topLeft = Offset(px0 + inset, top + total - (i + 1) * (total / segs2)),
                size = Size(m.px(20f) - inset, segH),
                cornerRadius = CornerRadius(m.px(2f)),
            )
        }
        ClusterText.text(
            if (power != null) "${power.toInt()} W" else String.format("%+.1f G", frame.gForce),
            px0 + m.px(10f), top + total + m.px(24f), m.px(17f), tone,
            align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Medium,
        )

        // 左侧：9 阶斜切电量阶梯
        frame.soc?.let { soc ->
            val steps = 9
            val lit = (soc * steps).toInt().coerceIn(0, steps)
            val x0 = m.px(26f)
            val y0 = h * 0.30f
            val cellH = h * 0.055f
            for (i in 0 until steps) {
                val on = i < lit
                val path = Path().apply {
                    moveTo(x0, y0 + i * cellH)
                    lineTo(x0 + m.px(34f), y0 + i * cellH - m.px(6f))
                    lineTo(x0 + m.px(34f), y0 + i * cellH + cellH - m.px(10f))
                    lineTo(x0, y0 + i * cellH + cellH - m.px(4f))
                    close()
                }
                val c = when {
                    !on -> ClusterPalette.track
                    soc < 0.15f -> ClusterPalette.warn
                    else -> ClusterPalette.ok
                }
                drawPath(path, c.copy(alpha = if (on) 0.9f else 1f))
            }
            ClusterText.text("${(soc * 100).toInt()}%", x0, y0 - m.px(10f), m.px(16f), ClusterPalette.inkDim)
        }

        // 底部：时间 / 单次 / 极速
        val by = h - m.px(20f)
        ClusterText.text(frame.clock, m.safeLeft, by, m.px(20f), ClusterPalette.ink.copy(alpha = 0.8f),
            weight = ClusterText.Weight.Italic)
        ClusterText.text("TRIP ${String.format("%.1f", frame.tripKm)}", m.safeLeft + m.px(96f), by,
            m.px(17f), ClusterPalette.inkDim, weight = ClusterText.Weight.Italic)
        ClusterText.text("MAX ${frame.maxSpeedKmh.toInt()}", m.safeLeft + m.px(230f), by,
            m.px(17f), ClusterPalette.inkDim, weight = ClusterText.Weight.Italic)

        if (frame.navigating && frame.navText != null) {
            frame.navDistanceM?.let {
                ClusterText.text(
                    if (it >= 1000) String.format("%.1f km", it / 1000f) else "$it m",
                    w - m.px(30f), h - m.px(20f), m.px(17f), ClusterPalette.cyan,
                    align = android.graphics.Paint.Align.RIGHT, weight = ClusterText.Weight.Italic,
                )
            }
        }
    }

    private fun polar(cx: Float, cy: Float, r: Float, deg: Float): Offset {
        val a = Math.toRadians((deg - 90).toDouble())
        return Offset(cx + (r * kotlin.math.cos(a)).toFloat(), cy + (r * kotlin.math.sin(a)).toFloat())
    }
}
