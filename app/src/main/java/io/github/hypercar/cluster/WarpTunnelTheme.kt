package io.github.hypercar.cluster

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 曲速穿梭：3D 透视八角隧道 + 随车速拉长的星光束，居中大车速，
 * 双侧速度瞄准弧，底部宽幅等离子功率带。
 * 用确定性的伪随机（固定种子 + 时间）驱动流光，避免每帧分配对象。
 */
object WarpTunnelTheme : ClusterTheme {
    override val id = "warp"
    override val name = "曲速穿梭"
    override val summary = "透视隧道 + 星光束 + 双侧瞄准弧 + 等离子里功率带"

    private const val MAX_SPEED = 120f

    /** 固定的星点分布（角度、半径系数、相位） */
    private val stars = FloatArray(56 * 3).also { arr ->
        var seed = 20261211L
        fun next(): Float {
            seed = seed * 6364136223846793005L + 1442695040888963407L
            return ((seed ushr 33).toInt() and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat()
        }
        for (i in 0 until 56) {
            arr[i * 3] = next() * 360f
            arr[i * 3 + 1] = 0.25f + next() * 0.75f
            arr[i * 3 + 2] = next()
        }
    }

    override fun DrawScope.render(frame: DashFrame, m: ClusterMetrics) {
        val w = size.width
        val h = size.height
        val speedFrac = (frame.speedKmh / MAX_SPEED).coerceIn(0f, 1.4f)

        drawRect(Brush.radialGradient(
            listOf(Color(0xFF0B1220), Color(0xFF04060A)),
            center = Offset(w * 0.5f, h * 0.52f), radius = h * 1.05f,
        ))

        val cx = w * 0.5f
        val cy = h * 0.52f
        val t = frame.uptimeMs / 1000f

        // 透视八角隧道：三层同心多边形，随速度向内收缩
        val layers = 3
        for (layer in 0 until layers) {
            val shrink = 1f - layer * 0.26f - (speedFrac * 0.06f)
            val rw = w * 0.46f * shrink
            val rh = h * 0.50f * shrink
            val alpha = 0.30f - layer * 0.08f
            val path = androidx.compose.ui.graphics.Path()
            val sides = 8
            for (i in 0..sides) {
                val a = Math.toRadians((i * 360.0 / sides) - 90 + (t * (6f + speedFrac * 14f)) * (if (layer % 2 == 0) 1 else -1))
                val x = cx + (rw * cos(a)).toFloat()
                val y = cy + (rh * sin(a)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, ClusterPalette.cyan.copy(alpha = alpha), style = Stroke(m.px(1.6f)))
        }

        // 星光束：从中心向外拉长，速度越快越长越亮
        for (i in 0 until 56) {
            val ang = stars[i * 3]
            val rad = stars[i * 3 + 1]
            val phase = stars[i * 3 + 2]
            val progress = ((t * (0.18f + phase * 0.35f) * (0.6f + speedFrac)) % 1f)
            val a = Math.toRadians((ang - 90).toDouble())
            val inner = 0.08f + progress * 0.9f
            val len = 0.05f + progress * 0.22f * (0.5f + speedFrac)
            val x0 = cx + (w * 0.5f * rad * inner * cos(a)).toFloat()
            val y0 = cy + (h * 0.5f * rad * inner * sin(a)).toFloat()
            val x1 = cx + (w * 0.5f * rad * (inner + len) * cos(a)).toFloat()
            val y1 = cy + (h * 0.5f * rad * (inner + len) * sin(a)).toFloat()
            val tone = if (phase > 0.72f) ClusterPalette.violet else ClusterPalette.cyan
            drawLine(tone.copy(alpha = 0.16f + progress * 0.5f), Offset(x0, y0), Offset(x1, y1),
                strokeWidth = m.px(1.2f + progress * 1.6f), cap = StrokeCap.Round)
        }

        // 双侧速度瞄准弧
        val halfArcR = h * 0.30f
        val sweep = 26f * speedFrac.coerceIn(0f, 1f)
        for (side in listOf(-1f, 1f)) {
            val arcCx = cx + side * (w * 0.235f)
            drawArc(
                color = ClusterPalette.inkDim.copy(alpha = 0.25f),
                startAngle = if (side < 0) 120f else 60f, sweepAngle = if (side < 0) 60f else -60f,
                useCenter = false,
                topLeft = Offset(arcCx - halfArcR, cy - halfArcR),
                size = Size(halfArcR * 2, halfArcR * 2),
                style = Stroke(m.px(3f), cap = StrokeCap.Round),
            )
            drawArc(
                color = ClusterPalette.cyan,
                startAngle = if (side < 0) 150f else 30f,
                sweepAngle = if (side < 0) sweep else -sweep,
                useCenter = false,
                topLeft = Offset(arcCx - halfArcR, cy - halfArcR),
                size = Size(halfArcR * 2, halfArcR * 2),
                style = Stroke(m.px(4f), cap = StrokeCap.Round),
            )
        }

        // 主车速
        ClusterText.text(
            frame.speedKmh.toInt().toString(),
            cx, cy + m.px(30f), m.px(150f), Color.White,
            align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Medium,
        )
        ClusterText.text("KM/H", cx, cy + m.px(58f), m.px(15f), ClusterPalette.cyan.copy(alpha = 0.8f),
            align = android.graphics.Paint.Align.CENTER)

        // 底部等离子功率 / G 带
        val power = frame.powerW
        val ratio: Float
        val tone: Color
        val text: String
        if (power != null) {
            ratio = (abs(power) / 6000f).coerceIn(0f, 1f)
            tone = if (power >= 0f) ClusterPalette.cyan else ClusterPalette.recover
            text = "${power.toInt()} W"
        } else {
            ratio = (abs(frame.gForce) / 1.2f).coerceIn(0f, 1f)
            tone = ClusterPalette.violet
            text = String.format("%+.1f G", frame.gForce)
        }
        val bandY = h - m.px(64f)
        val bandW = w * 0.62f
        val bandX = (w - bandW) / 2f
        drawRoundRect(ClusterPalette.track.copy(alpha = 0.7f),
            topLeft = Offset(bandX, bandY), size = Size(bandW, m.px(8f)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(m.px(4f)))
        drawRoundRect(Brush.horizontalGradient(listOf(tone.copy(alpha = 0.4f), tone)),
            topLeft = Offset(bandX, bandY), size = Size(bandW * ratio, m.px(8f)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(m.px(4f)))
        ClusterText.text(text, cx, bandY - m.px(12f), m.px(18f), tone,
            align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Medium)

        // 顶部：时钟 + 电量
        ClusterText.text(frame.clock, m.safeLeft + m.px(4f), m.px(38f), m.px(20f),
            ClusterPalette.ink.copy(alpha = 0.8f))
        frame.soc?.let {
            ClusterText.text("${(it * 100).toInt()}%", w - m.safeLeft, m.px(38f), m.px(20f),
                if (it < 0.15f) ClusterPalette.warn else ClusterPalette.ink.copy(alpha = 0.8f),
                align = android.graphics.Paint.Align.RIGHT, weight = ClusterText.Weight.Medium)
        }

        // 导航指令（导航中才出现，压到最底部，不抢主视觉）
        if (frame.navigating && frame.navText != null) {
            ClusterText.text(frame.navText, cx, h - m.px(12f), m.px(16f), ClusterPalette.ink.copy(alpha = 0.9f),
                align = android.graphics.Paint.Align.CENTER)
        }
    }
}
