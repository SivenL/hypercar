package io.github.hypercar.cluster

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.min

/** 巨型单表盘：apex / hyper / papaya720 / studio4580012345 一类。 */
internal fun DrawScope.bigDial(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle) {
    val w = size.width; val h = size.height
    drawRect(Brush.radialGradient(
        listOf(s.bgAlt, s.bg),
        center = Offset(w * 0.42f, h * 0.52f), radius = h * 1.15f,
    ))

    val cx = w * 0.38f; val cy = h * 0.56f
    val r = min(h * 0.40f, w * 0.29f)
    val start = -215f; val sweep = 250f

    // 刻度
    var v = 0
    while (v <= s.maxSpeed.toInt()) {
        val t = v / s.maxSpeed
        val a = start + sweep * t
        val major = v % 20 == 0
        val len = if (major) m.px(11f) else m.px(5f)
        val redzone = t > 0.75f
        drawLine(
            (if (redzone) ClusterPalette.redline else s.dim).copy(alpha = if (major) 0.8f else 0.3f),
            polar(cx, cy, r - m.px(2f), a), polar(cx, cy, r - m.px(2f) - len, a),
            strokeWidth = m.px(if (major) 2.2f else 1.2f),
        )
        if (major) {
            val lp = polar(cx, cy, r - len - m.px(20f), a)
            ClusterText.text("$v", lp.x, lp.y + m.px(4f), m.px(13f),
                if (redzone) ClusterPalette.redline else s.dim,
                align = android.graphics.Paint.Align.CENTER)
        }
        v += 5
    }

    drawArc(s.dim.copy(alpha = 0.12f), start, sweep, false,
        Offset(cx - r, cy - r), Size(r * 2, r * 2), style = Stroke(m.px(9f), cap = StrokeCap.Round))

    val frac = (frame.speedKmh / s.maxSpeed).coerceIn(0f, 1f)
    if (frac > 0.002f) {
        drawArc(
            Brush.sweepGradient(listOf(s.primary, s.accent, ClusterPalette.redline), center = Offset(cx, cy)),
            start, sweep * frac, false,
            Offset(cx - r, cy - r), Size(r * 2, r * 2),
            style = Stroke(m.px(9f), cap = StrokeCap.Round),
        )
        val head = polar(cx, cy, r, start + sweep * frac)
        drawCircle(s.primary, m.px(4.5f), head)
        drawCircle(s.accent.copy(alpha = 0.22f), m.px(11f), head)
    }

    ClusterText.text(frame.speedKmh.toInt().toString(),
        cx, cy + m.px(30f), m.px(126f), s.primary,
        align = android.graphics.Paint.Align.CENTER,
        weight = if (s.italic) ClusterText.Weight.Italic else ClusterText.Weight.Medium)
    ClusterText.text("km/h", cx, cy + m.px(60f), m.px(16f), s.dim,
        align = android.graphics.Paint.Align.CENTER)

    // 右侧功率条
    val pr = powerRead(frame, s)
    val bx = w * 0.78f; val bt = h * 0.16f; val bh = h * 0.50f; val bw = m.px(14f)
    drawRoundRect(s.dim.copy(alpha = 0.16f), Offset(bx, bt), Size(bw, bh), CornerRadius(bw / 2))
    val fill = (bh - m.px(6f)) * pr.ratio
    drawRoundRect(
        Brush.verticalGradient(listOf(pr.tone, pr.tone.copy(alpha = 0.3f))),
        Offset(bx + m.px(3f), bt + bh - fill - m.px(3f)),
        Size(bw - m.px(6f), fill), CornerRadius((bw - m.px(6f)) / 2),
    )
    ClusterText.text(pr.text, bx + bw / 2, bt - m.px(10f), m.px(26f), pr.tone,
        align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Medium)

    if (frame.gear.isNotEmpty()) {
        ClusterText.text(frame.gear, w - m.px(24f), h * 0.86f, m.px(30f), s.secondary,
            align = android.graphics.Paint.Align.RIGHT, weight = ClusterText.Weight.Italic)
    }
    frame.rangeKm?.let {
        ClusterText.text("${it.toInt()} km", bx + bw / 2, bt + bh + m.px(24f), m.px(14f),
            s.dim, align = android.graphics.Paint.Align.CENTER)
    }

    topStatus(frame, m, s)
    readoutRow(frame, m, s)
    navStrip(frame, m, s)
}

/** 双表盘：cockpit / track 一类，主指针盘 + 副功率盘。 */
internal fun DrawScope.twinDial(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle) {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(s.bgAlt, s.bg)))

    val cx = w * 0.42f; val cy = h * 0.56f
    val r = min(h * 0.36f, w * 0.26f)

    // 主盘金属底
    drawCircle(Brush.radialGradient(listOf(s.bg.copy(alpha = 0.95f), s.bg), center = Offset(cx, cy), radius = r), r, Offset(cx, cy))
    drawCircle(s.dim.copy(alpha = 0.25f), r, Offset(cx, cy), style = Stroke(m.px(2f)))

    val start = -130f; val sweep = 260f
    var v = 0
    while (v <= s.maxSpeed.toInt()) {
        val t = v / s.maxSpeed
        val a = start + sweep * t
        val major = v % 20 == 0
        drawLine(
            if (t > 0.78f) ClusterPalette.redline else s.dim,
            polar(cx, cy, r - m.px(3f), a),
            polar(cx, cy, r - m.px(if (major) 15f else 9f), a),
            strokeWidth = m.px(if (major) 2.4f else 1.3f),
        )
        if (major) {
            val lp = polar(cx, cy, r - m.px(28f), a)
            ClusterText.text("$v", lp.x, lp.y + m.px(4f), m.px(12f), s.dim,
                align = android.graphics.Paint.Align.CENTER)
        }
        v += 10
    }

    // 指针
    val ang = start + sweep * (frame.speedKmh / s.maxSpeed).coerceIn(0f, 1f)
    rotate(ang, Offset(cx, cy)) {
        drawLine(s.accent, Offset(cx, cy), Offset(cx, cy - r * 0.92f), strokeWidth = m.px(3f), cap = StrokeCap.Round)
    }
    drawCircle(s.accent, m.px(7f), Offset(cx, cy))
    drawCircle(s.bg, m.px(3f), Offset(cx, cy))

    ClusterText.text(frame.speedKmh.toInt().toString(), cx, cy + r * 0.55f, m.px(44f), s.primary,
        align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Medium)
    ClusterText.text("km/h", cx, cy + r * 0.55f + m.px(18f), m.px(13f), s.dim,
        align = android.graphics.Paint.Align.CENTER)

    // 副盘：功率
    val pr = powerRead(frame, s)
    val pcx = w * 0.72f; val pcy = h * 0.30f; val pr2 = h * 0.17f
    drawCircle(s.dim.copy(alpha = 0.10f), pr2, Offset(pcx, pcy))
    drawArc(s.dim.copy(alpha = 0.3f), 135f, 270f, false,
        Offset(pcx - pr2, pcy - pr2), Size(pr2 * 2, pr2 * 2), style = Stroke(m.px(5f), cap = StrokeCap.Round))
    drawArc(pr.tone, 135f, 270f * pr.ratio, false,
        Offset(pcx - pr2, pcy - pr2), Size(pr2 * 2, pr2 * 2), style = Stroke(m.px(5f), cap = StrokeCap.Round))
    ClusterText.text(pr.text, pcx, pcy + m.px(6f), m.px(20f), pr.tone,
        align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Medium)

    topStatus(frame, m, s)
    readoutRow(frame, m, s)
    navStrip(frame, m, s)
}

/** 弧形速度带：motosport / blade / kinetik 一类。 */
internal fun DrawScope.arcRace(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle) {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(s.bgAlt, s.bg)))

    val cx = w * 0.45f; val cy = h * 0.62f
    val r = min(h * 0.50f, w * 0.34f)
    val start = -200f; val sweep = 220f
    val segs = 40
    val frac = (frame.speedKmh / s.maxSpeed).coerceIn(0f, 1f)

    for (i in 0 until segs) {
        val t0 = i / segs.toFloat()
        val lit = frac >= t0
        val tone = when {
            t0 < 0.55f -> lerpColor(s.accent, s.secondary, t0 / 0.55f)
            t0 < 0.8f -> lerpColor(s.secondary, Color(0xFFFF7A1A), (t0 - 0.55f) / 0.25f)
            else -> ClusterPalette.redline
        }
        drawLine(
            if (lit) tone else s.dim.copy(alpha = 0.13f),
            polar(cx, cy, r, start + sweep * t0),
            polar(cx, cy, r, start + sweep * ((i + 0.72f) / segs)),
            strokeWidth = m.px(if (lit) 11f else 6f), cap = StrokeCap.Round,
        )
    }

    ClusterText.text(frame.speedKmh.toInt().toString(),
        cx, cy + m.px(22f), m.px(150f), s.primary,
        align = android.graphics.Paint.Align.CENTER,
        weight = if (s.italic) ClusterText.Weight.Italic else ClusterText.Weight.Medium)
    ClusterText.text("km/h", cx + m.px(86f), cy + m.px(46f), m.px(14f), s.dim,
        weight = ClusterText.Weight.Italic)

    if (frame.gear.isNotEmpty()) {
        ClusterText.text(frame.gear, w - m.px(26f), m.px(70f), m.px(24f), s.secondary,
            align = android.graphics.Paint.Align.RIGHT,
            weight = if (s.italic) ClusterText.Weight.Italic else ClusterText.Weight.Medium)
    }

    val pr = powerRead(frame, s)
    val px0 = w * 0.86f; val top = h * 0.34f; val total = h * 0.38f
    for (i in 0 until 18) {
        val t = i / 18f
        val on = pr.ratio > t + 0.02f
        val segH = total / 18f - m.px(4f)
        val inset = m.px(5f) * (1f - t)
        drawRoundRect(
            if (on) pr.tone else s.dim.copy(alpha = 0.14f),
            Offset(px0 + inset, top + total - (i + 1) * (total / 18f)),
            Size(m.px(18f) - inset, segH), CornerRadius(m.px(2f)),
        )
    }
    ClusterText.text(pr.text, px0 + m.px(8f), top + total + m.px(20f), m.px(14f), pr.tone,
        align = android.graphics.Paint.Align.CENTER)

    // 左侧电量阶梯
    frame.soc?.let { soc ->
        val steps = 8
        val lit = (soc * steps).toInt().coerceIn(0, steps)
        val x0 = m.px(24f); val y0 = h * 0.34f; val cellH = h * 0.05f
        for (i in 0 until steps) {
            drawRoundRect(
                if (i < lit) (if (soc < 0.15f) ClusterPalette.warn else ClusterPalette.ok) else s.dim.copy(alpha = 0.14f),
                Offset(x0, y0 + i * cellH), Size(m.px(20f), cellH - m.px(4f)), CornerRadius(m.px(2f)),
            )
        }
    }

    topStatus(frame, m, s)
    readoutRow(frame, m, s)
    navStrip(frame, m, s)
}

/** 环形：kinetik / moon / hyper 一类，中间是功率或速度环。 */
internal fun DrawScope.ring(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle) {
    val w = size.width; val h = size.height
    drawRect(Brush.radialGradient(listOf(s.bgAlt, s.bg), center = Offset(w * 0.5f, h * 0.5f), radius = h * 1.2f))

    val cx = w * 0.5f; val cy = h * 0.52f
    val r = min(h * 0.34f, w * 0.24f)
    val pr = powerRead(frame, s)

    // 外装饰环：随里程缓慢旋转
    val rot = (frame.odoKm % 100f) * 3.6f
    rotate(rot, Offset(cx, cy)) {
        for (i in 0 until 36) {
            val a = i * 10f
            drawLine(s.dim.copy(alpha = 0.18f),
                polar(cx, cy, r + m.px(14f), a), polar(cx, cy, r + m.px(20f), a),
                strokeWidth = m.px(1.5f))
        }
    }

    drawCircle(s.dim.copy(alpha = 0.12f), r, Offset(cx, cy), style = Stroke(m.px(12f)))
    drawArc(pr.tone, -90f, 360f * pr.ratio, false,
        Offset(cx - r, cy - r), Size(r * 2, r * 2), style = Stroke(m.px(12f), cap = StrokeCap.Round))
    drawCircle(pr.tone.copy(alpha = 0.10f), r - m.px(18f), Offset(cx, cy))

    ClusterText.text(frame.speedKmh.toInt().toString(), cx, cy + m.px(8f), m.px(78f), s.primary,
        align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Medium)
    ClusterText.text("km/h", cx, cy + m.px(32f), m.px(13f), s.dim,
        align = android.graphics.Paint.Align.CENTER)
    ClusterText.text(pr.text, cx, cy + r * 0.72f, m.px(15f), pr.tone,
        align = android.graphics.Paint.Align.CENTER)

    frame.rangeKm?.let {
        ClusterText.text("${it.toInt()} km", w - m.px(30f), h * 0.30f, m.px(20f), s.secondary,
            align = android.graphics.Paint.Align.RIGHT, weight = ClusterText.Weight.Medium)
    }
    if (frame.gear.isNotEmpty()) {
        ClusterText.text(frame.gear, m.px(30f), h * 0.30f, m.px(22f), s.accent,
            weight = ClusterText.Weight.Italic)
    }

    topStatus(frame, m, s)
    readoutRow(frame, m, s)
    navStrip(frame, m, s)
}
