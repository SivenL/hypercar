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
import kotlin.math.cos
import kotlin.math.sin

/** 横向条带：track / cyber / outproud 一类，顶部全宽分段灯带 + 大字号车速。 */
internal fun DrawScope.barHud(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle) {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(s.bgAlt, s.bg)))

    // 顶部速度灯带：48 段
    val segs = 48
    val frac = (frame.speedKmh / s.maxSpeed).coerceIn(0f, 1f)
    val segW = (w - m.px(40f)) / segs
    for (i in 0 until segs) {
        val t = i / segs.toFloat()
        val tone = when {
            t < 0.6f -> s.accent
            t < 0.82f -> ClusterPalette.warn
            else -> ClusterPalette.redline
        }
        drawRoundRect(
            if (frac >= t) tone else tone.copy(alpha = 0.10f),
            Offset(m.px(20f) + i * segW + m.px(1f), m.px(52f)),
            Size(segW - m.px(2f), m.px(12f)),
            CornerRadius(m.px(2f)),
        )
    }

    ClusterText.text(frame.speedKmh.toInt().toString(), w * 0.30f, h * 0.62f, m.px(150f), s.primary,
        align = android.graphics.Paint.Align.CENTER,
        weight = if (s.italic) ClusterText.Weight.Italic else ClusterText.Weight.Medium)
    ClusterText.text("km/h", w * 0.30f, h * 0.72f, m.px(16f), s.dim,
        align = android.graphics.Paint.Align.CENTER)

    // 双侧功率计量条
    val pr = powerRead(frame, s)
    val bx = w * 0.60f; val bw = w * 0.34f
    ClusterText.text("POWER", bx, h * 0.42f, m.px(11f), s.dim)
    drawRoundRect(s.dim.copy(alpha = 0.14f), Offset(bx, h * 0.46f), Size(bw, m.px(10f)), CornerRadius(m.px(5f)))
    drawRoundRect(Brush.horizontalGradient(listOf(pr.tone.copy(alpha = 0.4f), pr.tone)),
        Offset(bx, h * 0.46f), Size(bw * pr.ratio, m.px(10f)), CornerRadius(m.px(5f)))
    ClusterText.text(pr.text, bx, h * 0.46f + m.px(28f), m.px(22f), pr.tone,
        weight = ClusterText.Weight.Medium)

    if (frame.gear.isNotEmpty()) {
        ClusterText.text(frame.gear, w - m.px(24f), h * 0.42f, m.px(28f), s.secondary,
            align = android.graphics.Paint.Align.RIGHT, weight = ClusterText.Weight.Italic)
    }

    topStatus(frame, m, s)
    readoutRow(frame, m, s)
    navStrip(frame, m, s)
}

/** 3×5 像素数字。 */
private val PIXEL_FONT: Map<Char, Array<String>> = mapOf(
    '0' to arrayOf("111", "101", "101", "101", "111"),
    '1' to arrayOf("010", "110", "010", "010", "111"),
    '2' to arrayOf("111", "001", "111", "100", "111"),
    '3' to arrayOf("111", "001", "111", "001", "111"),
    '4' to arrayOf("101", "101", "111", "001", "001"),
    '5' to arrayOf("111", "100", "111", "001", "111"),
    '6' to arrayOf("111", "100", "111", "101", "111"),
    '7' to arrayOf("111", "001", "010", "010", "010"),
    '8' to arrayOf("111", "101", "111", "101", "111"),
    '9' to arrayOf("111", "101", "111", "001", "111"),
)

/** 点阵 / 像素街机：lightdots / pocketarcade / coinop 一类。 */
internal fun DrawScope.dotMatrix(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle) {
    val w = size.width; val h = size.height
    drawRect(s.bg)

    // 背景点阵
    val step = m.px(16f)
    var x = step
    while (x < w) {
        var y = step
        while (y < h) {
            drawCircle(s.dim.copy(alpha = 0.06f), m.px(1.2f), Offset(x, y))
            y += step
        }
        x += step
    }

    // 光点环：0.32s 一拍向外扩散
    val beat = (frame.uptimeMs % 320L) / 320f
    val cx = w * 0.5f; val cy = h * 0.46f
    for (k in 0 until 4) {
        val t = ((beat + k * 0.25f) % 1f)
        drawCircle(
            s.accent.copy(alpha = (1f - t) * 0.35f),
            m.px(30f) + t * h * 0.34f,
            Offset(cx, cy), style = Stroke(m.px(2f)),
        )
    }

    if (frame.speedKmh < 1f) {
        ClusterText.text("READY", cx, cy + m.px(8f), m.px(44f), s.accent,
            align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Medium)
    } else {
        pixelNumber(frame.speedKmh.toInt().toString(), cx, cy, m.px(9f), s.primary)
    }

    ClusterText.text("km/h", cx, cy + m.px(58f), m.px(14f), s.dim,
        align = android.graphics.Paint.Align.CENTER)

    val pr = powerRead(frame, s)
    ClusterText.text(pr.text, cx, h * 0.80f, m.px(20f), pr.tone,
        align = android.graphics.Paint.Align.CENTER)

    topStatus(frame, m, s)
    readoutRow(frame, m, s)
    navStrip(frame, m, s)
}

/** 用 3×5 点阵画数字，居中。 */
private fun DrawScope.pixelNumber(text: String, cx: Float, cy: Float, cell: Float, color: Color) {
    val chars = text.toList()
    val cols = chars.size * 4 - 1
    val totalW = cols * cell
    val totalH = 5 * cell
    var ox = cx - totalW / 2f
    val oy = cy - totalH / 2f
    chars.forEach { ch ->
        val glyph = PIXEL_FONT[ch] ?: return@forEach
        glyph.forEachIndexed { row, line ->
            line.forEachIndexed { col, c ->
                if (c == '1') {
                    drawRect(
                        color,
                        Offset(ox + col * cell * 0.92f, oy + row * cell * 0.92f),
                        Size(cell * 0.8f, cell * 0.8f),
                    )
                }
            }
        }
        ox += 4 * cell
    }
}

/** 透视隧道：warp / chromaflux / aurorachord 一类。 */
internal fun DrawScope.tunnel(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle) {
    val w = size.width; val h = size.height
    val speedFrac = (frame.speedKmh / s.maxSpeed).coerceIn(0f, 1.4f)
    drawRect(Brush.radialGradient(listOf(s.bgAlt, s.bg), center = Offset(w * 0.5f, h * 0.52f), radius = h * 1.05f))

    val cx = w * 0.5f; val cy = h * 0.52f
    val t = frame.uptimeMs / 1000f

    for (layer in 0 until 3) {
        val shrink = 1f - layer * 0.26f - speedFrac * 0.06f
        val rw = w * 0.46f * shrink
        val rh = h * 0.50f * shrink
        val path = Path()
        for (i in 0..8) {
            val a = Math.toRadians((i * 45.0) - 90 + t * (6f + speedFrac * 14f) * (if (layer % 2 == 0) 1 else -1))
            val px = cx + (rw * cos(a)).toFloat()
            val py = cy + (rh * sin(a)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(path, s.accent.copy(alpha = 0.26f - layer * 0.07f), style = Stroke(m.px(1.6f)))
    }

    // 光轨：向心收束的多条渐变斜刻度
    for (i in 0 until 26) {
        val a = Math.toRadians((i * (360.0 / 26)) - 90)
        val phase = ((t * 0.4f + i * 0.037f) % 1f)
        val r0 = h * 0.16f + phase * h * 0.42f
        val r1 = r0 + m.px(10f) + phase * m.px(26f) * (0.4f + speedFrac)
        drawLine(
            (if (i % 5 == 0) s.secondary else s.accent).copy(alpha = 0.10f + phase * 0.45f),
            Offset(cx + (r0 * cos(a)).toFloat(), cy + (r0 * sin(a)).toFloat() * 0.86f),
            Offset(cx + (r1 * cos(a)).toFloat(), cy + (r1 * sin(a)).toFloat() * 0.86f),
            strokeWidth = m.px(1.2f + phase * 1.4f), cap = StrokeCap.Round,
        )
    }

    ClusterText.text(frame.speedKmh.toInt().toString(), cx, cy + m.px(26f), m.px(140f), Color.White,
        align = android.graphics.Paint.Align.CENTER, weight = ClusterText.Weight.Medium)
    ClusterText.text("KM/H", cx, cy + m.px(52f), m.px(14f), s.accent.copy(alpha = 0.85f),
        align = android.graphics.Paint.Align.CENTER)

    val pr = powerRead(frame, s)
    val bandW = w * 0.58f; val bandX = (w - bandW) / 2f; val bandY = h - m.px(58f)
    drawRoundRect(s.dim.copy(alpha = 0.20f), Offset(bandX, bandY), Size(bandW, m.px(7f)), CornerRadius(m.px(4f)))
    drawRoundRect(Brush.horizontalGradient(listOf(pr.tone.copy(alpha = 0.35f), pr.tone)),
        Offset(bandX, bandY), Size(bandW * pr.ratio, m.px(7f)), CornerRadius(m.px(4f)))
    ClusterText.text(pr.text, cx, bandY - m.px(10f), m.px(17f), pr.tone,
        align = android.graphics.Paint.Align.CENTER)

    topStatus(frame, m, s)
    if (frame.navigating && frame.navText != null) {
        ClusterText.text(frame.navText, cx, h - m.px(10f), m.px(15f), s.primary.copy(alpha = 0.9f),
            align = android.graphics.Paint.Align.CENTER)
    }
}

/** 全屏地图底：puremap / navhud 一类。地图底图由导航模块提供位图，这里画底衬 + 压暗 + 读数。 */
internal fun DrawScope.fullMap(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle) {
    val w = size.width; val h = size.height
    drawRect(s.bg)

    // 底图占位：经纬网格
    val step = m.px(64f)
    var x = 0f
    while (x < w) {
        drawLine(s.dim.copy(alpha = 0.10f), Offset(x, 0f), Offset(x, h), strokeWidth = m.px(1f))
        x += step
    }
    var y = 0f
    while (y < h) {
        drawLine(s.dim.copy(alpha = 0.10f), Offset(0f, y), Offset(w, y), strokeWidth = m.px(1f))
        y += step
    }
    // 左上压暗遮罩，保证读数可读
    drawRect(
        Brush.linearGradient(listOf(s.bg.copy(alpha = 0.92f), s.bg.copy(alpha = 0f))),
        size = Size(w * 0.46f, h),
    )

    ClusterText.text(frame.speedKmh.toInt().toString(), m.px(34f), h * 0.52f, m.px(96f), s.primary,
        weight = ClusterText.Weight.Medium)
    ClusterText.text("km/h", m.px(36f), h * 0.52f + m.px(24f), m.px(15f), s.dim)

    val pr = powerRead(frame, s)
    ClusterText.text(pr.text, m.px(36f), h * 0.70f, m.px(22f), pr.tone, weight = ClusterText.Weight.Medium)
    frame.rangeKm?.let {
        ClusterText.text("续航 ${it.toInt()} km", m.px(36f), h * 0.76f, m.px(15f), s.dim)
    }

    if (frame.navigating && frame.navText != null) {
        val boxH = m.px(50f)
        drawRoundRect(s.bgAlt.copy(alpha = 0.9f), Offset(m.px(24f), m.px(46f)),
            Size(w * 0.62f, boxH), CornerRadius(m.px(10f)))
        ClusterText.text(frame.navText, m.px(38f), m.px(46f) + boxH * 0.62f, m.px(16f), s.primary)
    }

    topStatus(frame, m, s)
    readoutRow(frame, m, s)
}

/** 极简高反差：daylight 一类，浅底黑字。 */
internal fun DrawScope.minimal(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle) {
    val w = size.width; val h = size.height
    drawRect(s.bg)

    ClusterText.text(frame.speedKmh.toInt().toString(), m.px(40f), h * 0.62f, m.px(190f), s.primary,
        weight = ClusterText.Weight.Medium)
    ClusterText.text("km/h", m.px(44f), h * 0.72f, m.px(18f), s.dim,
        weight = ClusterText.Weight.Medium)

    // 右侧高对比刻度条
    val frac = (frame.speedKmh / s.maxSpeed).coerceIn(0f, 1f)
    val bx = w * 0.56f; val bw = w * 0.36f
    for (i in 0 until 24) {
        val t = i / 24f
        drawRoundRect(
            if (frac >= t) s.primary else s.dim.copy(alpha = 0.16f),
            Offset(bx + i * (bw / 24f) + m.px(1f), h * 0.30f),
            Size(bw / 24f - m.px(2f), m.px(if (i % 4 == 0) 20f else 12f)),
            CornerRadius(m.px(1f)),
        )
    }

    val pr = powerRead(frame, s)
    ClusterText.text(pr.text, bx, h * 0.42f, m.px(26f), s.primary, weight = ClusterText.Weight.Medium)
    frame.soc?.let {
        ClusterText.text("电量 ${(it * 100).toInt()}%", bx, h * 0.52f, m.px(18f), s.dim)
    }
    frame.rangeKm?.let {
        ClusterText.text("续航 ${it.toInt()} km", bx, h * 0.58f, m.px(18f), s.dim)
    }

    topStatus(frame, m, s)
    readoutRow(frame, m, s)
    navStrip(frame, m, s)
}

/**
 * 角色立绘舞台：asuka / hajimiao / bigfish / claudenoble / sixstars / freedom 一类。
 *
 * 这类主题的辨识度几乎全部来自美术立绘。没有素材时这里只画舞台：
 * 背景光晕 + 角色占位剪影 + 左侧读数列，素材到位后把 artwork 指向 assets 里的图片名即可替换。
 */
internal fun DrawScope.characterStage(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle, artwork: String?) {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(s.bgAlt, s.bg)))

    // 舞台光晕
    drawCircle(
        Brush.radialGradient(
            listOf(s.accent.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(w * 0.62f, h * 0.46f), radius = h * 0.62f,
        ),
        h * 0.62f, Offset(w * 0.62f, h * 0.46f),
    )

    // 角色占位：头肩剪影
    if (artwork == null) {
        val cx = w * 0.62f; val cy = h * 0.58f
        drawCircle(s.primary.copy(alpha = 0.10f), h * 0.13f, Offset(cx, cy - h * 0.12f))
        drawRoundRect(
            s.primary.copy(alpha = 0.08f),
            Offset(cx - h * 0.17f, cy + h * 0.02f),
            Size(h * 0.34f, h * 0.30f),
            CornerRadius(h * 0.10f),
        )
        ClusterText.text("角色素材待接入", cx, h * 0.94f, m.px(12f), s.dim.copy(alpha = 0.6f),
            align = android.graphics.Paint.Align.CENTER)
    }

    ClusterText.text(frame.speedKmh.toInt().toString(), m.px(40f), h * 0.50f, m.px(104f), s.primary,
        weight = ClusterText.Weight.Medium)
    ClusterText.text("km/h", m.px(42f), h * 0.56f, m.px(15f), s.dim)

    val pr = powerRead(frame, s)
    ClusterText.text(pr.text, m.px(42f), h * 0.68f, m.px(22f), pr.tone, weight = ClusterText.Weight.Medium)

    // 三挡游标
    val tiers = floatArrayOf(25f, 50f, s.maxSpeed)
    val cur = frame.speedKmh
    var tierX = m.px(42f)
    tiers.forEachIndexed { i, t ->
        val on = cur >= (if (i == 0) 0f else tiers[i - 1])
        val wSeg = m.px(52f)
        drawRoundRect(
            if (on) s.accent else s.dim.copy(alpha = 0.15f),
            Offset(tierX, h * 0.78f), Size(wSeg, m.px(6f)), CornerRadius(m.px(3f)),
        )
        ClusterText.text("${t.toInt()}", tierX + wSeg / 2, h * 0.84f, m.px(11f), s.dim,
            align = android.graphics.Paint.Align.CENTER)
        tierX += wSeg + m.px(12f)
    }

    topStatus(frame, m, s)
    readoutRow(frame, m, s)
    navStrip(frame, m, s)
}
