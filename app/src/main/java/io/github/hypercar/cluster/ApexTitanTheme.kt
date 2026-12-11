package io.github.hypercar.cluster

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.min

/**
 * 钛曜巨盘：单只超大主速度盘占主视野，右侧线性刀锋功率/纵向 G 推进槽，
 * 底部单轴无框呈现电量、单次里程与续航。全部为自绘实现，不复制第三方主题代码。
 */
object ApexTitanTheme : ClusterTheme {
    override val id = "apex"
    override val name = "钛曜巨盘"
    override val summary = "单只超大主速度盘 + 朱红高区 + 右侧线性推进槽"

    private const val MAX_SPEED = 120f
    private const val START = -210f
    private const val SWEEP = 240f

    override fun DrawScope.render(frame: DashFrame, m: ClusterMetrics) {
        val w = size.width
        val h = size.height

        // 底盘：极浅的钛灰径向，避免纯黑在大屏上发灰
        drawRect(
            Brush.radialGradient(
                listOf(Color(0xFF1A1D22), Color(0xFF08090B)),
                center = Offset(w * 0.42f, h * 0.5f),
                radius = h * 1.1f,
            ),
        )

        val cx = w * 0.40f
        val cy = h * 0.54f
        val r = min(h * 0.40f, w * 0.30f)

        // 外圈刻度：主刻度每 10km/h 一根，红线区 90 以上
        val ticks = (0..MAX_SPEED.toInt() step 5)
        ticks.forEach { v ->
            val t = v / MAX_SPEED
            val angle = START + SWEEP * t
            val major = v % 20 == 0
            val len = if (major) m.px(12f) else m.px(6f)
            val p0 = point(cx, cy, r - m.px(2f), angle)
            val p1 = point(cx, cy, r - m.px(2f) - len, angle)
            val col = if (v >= 90) ClusterPalette.redline else ClusterPalette.inkDim
            drawLine(col.copy(alpha = if (major) 0.85f else 0.35f), p0, p1, strokeWidth = m.px(if (major) 2.4f else 1.4f))
            if (major) {
                val lp = point(cx, cy, r - len - m.px(22f), angle)
                ClusterText.text(
                    "$v", lp.x, lp.y + m.px(4f), m.px(14f),
                    if (v >= 90) ClusterPalette.redline.copy(alpha = 0.85f) else ClusterPalette.inkDim,
                    align = android.graphics.Paint.Align.CENTER,
                )
            }
        }

        // 底环
        drawArc(
            color = ClusterPalette.track,
            startAngle = START, sweepAngle = SWEEP, useCenter = false,
            topLeft = Offset(cx - r, cy - r), size = Size(r * 2, r * 2),
            style = Stroke(width = m.px(10f), cap = StrokeCap.Round),
        )

        // 速度弧：白 → 朱红渐变
        val frac = (frame.speedKmh / MAX_SPEED).coerceIn(0f, 1f)
        if (frac > 0.001f) {
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Color(0xFFF4F6F8), Color(0xFFB9C2CC), ClusterPalette.redline),
                    center = Offset(cx, cy),
                ),
                startAngle = START, sweepAngle = SWEEP * frac, useCenter = false,
                topLeft = Offset(cx - r, cy - r), size = Size(r * 2, r * 2),
                style = Stroke(width = m.px(10f), cap = StrokeCap.Round),
            )
            // 弧头亮点
            val head = point(cx, cy, r, START + SWEEP * frac)
            drawCircle(Color.White.copy(alpha = 0.9f), m.px(5f), head)
            drawCircle(ClusterPalette.redline.copy(alpha = 0.25f), m.px(12f), head)
        }

        // 主车速
        ClusterText.text(
            frame.speedKmh.toInt().toString(),
            cx, cy + m.px(34f), m.px(132f), ClusterPalette.ink,
            align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Medium,
        )
        ClusterText.text(
            "km/h", cx, cy + m.px(66f), m.px(18f), ClusterPalette.inkDim,
            align = android.graphics.Paint.Align.CENTER,
        )

        // 右侧：功率 / 纵向 G 推进槽
        val barX = w * 0.80f
        val barTop = h * 0.14f
        val barH = h * 0.52f
        val barW = m.px(16f)
        drawRoundRect(
            ClusterPalette.track,
            topLeft = Offset(barX, barTop), size = Size(barW, barH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2),
        )
        val power = frame.powerW
        val label: String
        val ratio: Float
        val tone: Color
        if (power != null) {
            val maxW = 6000f
            ratio = (kotlin.math.abs(power) / maxW).coerceIn(0f, 1f)
            tone = if (power >= 0) ClusterPalette.cyan else ClusterPalette.recover
            label = "${power.toInt()}"
        } else {
            ratio = (kotlin.math.abs(frame.gForce) / 1.2f).coerceIn(0f, 1f)
            tone = ClusterPalette.violet
            label = String.format("%+.1f", frame.gForce)
        }
        val fillH = (barH - m.px(6f)) * ratio
        drawRoundRect(
            Brush.verticalGradient(listOf(tone, tone.copy(alpha = 0.35f))),
            topLeft = Offset(barX + m.px(3f), barTop + barH - fillH - m.px(3f)),
            size = Size(barW - m.px(6f), fillH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius((barW - m.px(6f)) / 2),
        )
        ClusterText.text(label, barX + barW / 2, barTop - m.px(12f), m.px(30f), tone,
            align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Medium)
        ClusterText.text(if (power != null) "W" else "G", barX + barW / 2, barTop + barH + m.px(22f),
            m.px(14f), ClusterPalette.inkDim, align = android.graphics.Paint.Align.CENTER)

        // 右上：电量 + 续航
        frame.soc?.let { soc ->
            val pct = (soc * 100).toInt().coerceIn(0, 100)
            ClusterText.text("$pct%", w - m.px(26f), m.px(46f), m.px(34f),
                if (pct <= 15) ClusterPalette.warn else ClusterPalette.ink,
                align = android.graphics.Paint.Align.RIGHT, weight = ClusterText.Weight.Medium)
            frame.rangeKm?.let {
                ClusterText.text("${it.toInt()} km", w - m.px(26f), m.px(70f), m.px(16f),
                    ClusterPalette.inkDim, align = android.graphics.Paint.Align.RIGHT)
            }
        }

        // 底部单轴读数：时间 · 单次里程 · 总里程 · 极速
        val baseY = h - m.px(22f)
        ClusterText.text(frame.clock, m.safeLeft + m.px(6f), baseY, m.px(22f), ClusterPalette.ink.copy(alpha = 0.85f))
        val cells = listOf(
            String.format("%.1f", frame.tripKm) to "TRIP",
            String.format("%.0f", frame.odoKm) to "ODO",
            String.format("%.0f", frame.maxSpeedKmh) to "MAX",
        )
        cells.forEachIndexed { i, (v, l) ->
            val x = m.safeLeft + m.px(120f) + i * m.px(120f)
            ClusterText.text(v, x, baseY, m.px(20f), ClusterPalette.ink.copy(alpha = 0.85f),
                weight = ClusterText.Weight.Medium)
            ClusterText.text(l, x, baseY - m.px(22f), m.px(11f), ClusterPalette.inkDim)
        }

        // 导航条（导航中才出现）：底部右侧让出一块，不压主盘
        if (frame.navigating && frame.navText != null) {
            val boxH = m.px(54f)
            drawRoundRect(
                Color(0xCC0E1116),
                topLeft = Offset(w * 0.55f, h - boxH - m.px(46f)),
                size = Size(w * 0.42f, boxH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(m.px(10f)),
            )
            ClusterText.text(frame.navText, w * 0.57f, h - boxH - m.px(22f), m.px(17f), ClusterPalette.ink)
            frame.navDistanceM?.let {
                ClusterText.text(
                    if (it >= 1000) String.format("%.1f km", it / 1000f) else "$it m",
                    w - m.px(26f), h - boxH - m.px(22f), m.px(15f), ClusterPalette.cyan,
                    align = android.graphics.Paint.Align.RIGHT,
                )
            }
        }
    }

    private fun point(cx: Float, cy: Float, r: Float, deg: Float): Offset {
        val a = Math.toRadians((deg - 90).toDouble())
        return Offset(cx + (r * kotlin.math.cos(a)).toFloat(), cy + (r * kotlin.math.sin(a)).toFloat())
    }
}
