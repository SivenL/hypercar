package io.github.hypercar.cluster

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * 主题规格：一套主题 = 一个原型（怎么画）+ 一组样式参数（画成什么颜色/量程/字体性格）。
 *
 * 这样加主题只写十几行配置，不用复制几百行绘制代码；
 * 和 NinebotDash「单文件主题」的扩展体验一致，但这里是原生 Compose 自绘。
 */
data class ThemeStyle(
    val bg: Color,
    val bgAlt: Color,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val dim: Color,
    val maxSpeed: Float = 120f,
    val italic: Boolean = false,
    /** 浅色底：顶部状态栏文字自动转深色 */
    val light: Boolean = false,
)

enum class Archetype {
    /** 巨型单表盘 */
    BIG_DIAL,
    /** 双表盘（主速度 + 副功率） */
    TWIN_DIAL,
    /** 弧形速度带 + 分段功率弧 */
    ARC_RACE,
    /** 环形功率/速度环 */
    RING,
    /** 横向条带 / 分段灯带 */
    BAR_HUD,
    /** 点阵 / 像素街机 */
    DOT_MATRIX,
    /** 透视隧道 / 光轨 */
    TUNNEL,
    /** 全屏地图底 + 极简读数 */
    FULL_MAP,
    /** 极简高反差 */
    MINIMAL,
    /** 角色立绘舞台（需要美术素材，先给几何占位） */
    CHARACTER_STAGE,
}

data class ClusterThemeSpec(
    val id: String,
    val name: String,
    val summary: String,
    val archetype: Archetype,
    val style: ThemeStyle,
    /** 角色类主题的立绘资源名，null 表示尚未提供素材、走几何占位 */
    val artwork: String? = null,
)

/** 把规格包成可渲染的 [ClusterTheme]。 */
class SpecTheme(private val spec: ClusterThemeSpec) : ClusterTheme {
    override val id: String get() = spec.id
    override val name: String get() = spec.name
    override val summary: String get() = spec.summary
    override val dark: Boolean get() = !spec.style.light

    override fun DrawScope.render(frame: DashFrame, m: ClusterMetrics) =
        Archetypes.draw(spec.archetype, frame, m, spec.style, spec.artwork)
}

object Archetypes {
    fun DrawScope.draw(
        archetype: Archetype,
        frame: DashFrame,
        m: ClusterMetrics,
        s: ThemeStyle,
        artwork: String?,
    ) {
        when (archetype) {
            Archetype.BIG_DIAL -> bigDial(frame, m, s)
            Archetype.TWIN_DIAL -> twinDial(frame, m, s)
            Archetype.ARC_RACE -> arcRace(frame, m, s)
            Archetype.RING -> ring(frame, m, s)
            Archetype.BAR_HUD -> barHud(frame, m, s)
            Archetype.DOT_MATRIX -> dotMatrix(frame, m, s)
            Archetype.TUNNEL -> tunnel(frame, m, s)
            Archetype.FULL_MAP -> fullMap(frame, m, s)
            Archetype.MINIMAL -> minimal(frame, m, s)
            Archetype.CHARACTER_STAGE -> characterStage(frame, m, s, artwork)
        }
    }
}

/** 极坐标取点。 */
internal fun polar(cx: Float, cy: Float, r: Float, deg: Float): androidx.compose.ui.geometry.Offset {
    val a = Math.toRadians((deg - 90).toDouble())
    return androidx.compose.ui.geometry.Offset(
        cx + (r * kotlin.math.cos(a)).toFloat(),
        cy + (r * kotlin.math.sin(a)).toFloat(),
    )
}

/** 通用底部读数条：时间 · 单程 · 总里程 · 极速。 */
internal fun DrawScope.readoutRow(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle) {
    val y = size.height - m.px(18f)
    ClusterText.text(frame.clock, m.safeLeft + m.px(4f), y, m.px(19f), s.dim)
    val items = listOf(
        String.format("%.1f", frame.tripKm) to "TRIP",
        String.format("%.0f", frame.odoKm) to "ODO",
        String.format("%.0f", frame.maxSpeedKmh) to "MAX",
    )
    items.forEachIndexed { i, (v, l) ->
        val x = m.safeLeft + m.px(108f) + i * m.px(112f)
        ClusterText.text(v, x, y, m.px(18f), s.primary.copy(alpha = 0.85f))
        ClusterText.text(l, x, y - m.px(20f), m.px(10f), s.dim)
    }
}

/** 通用导航提示条：仅导航中绘制。 */
internal fun DrawScope.navStrip(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle) {
    if (!frame.navigating || frame.navText == null) return
    val w = size.width
    val h = size.height
    val boxH = m.px(46f)
    drawRoundRect(
        s.bgAlt.copy(alpha = 0.92f),
        topLeft = androidx.compose.ui.geometry.Offset(w * 0.42f, h - boxH - m.px(44f)),
        size = androidx.compose.ui.geometry.Size(w * 0.55f, boxH),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(m.px(8f)),
    )
    ClusterText.text(frame.navText, w * 0.44f, h - boxH - m.px(16f), m.px(15f), s.primary)
    frame.navDistanceM?.let { d ->
        ClusterText.text(
            if (d >= 1000) String.format("%.1fkm", d / 1000f) else "${d}m",
            w - m.px(20f), h - boxH - m.px(16f), m.px(15f), s.accent,
            align = android.graphics.Paint.Align.RIGHT,
        )
    }
}

/** 通用顶部状态：时钟 + 电量。 */
internal fun DrawScope.topStatus(frame: DashFrame, m: ClusterMetrics, s: ThemeStyle) {
    ClusterText.text(frame.clock, m.safeLeft + m.px(4f), m.px(34f), m.px(18f), s.dim)
    frame.soc?.let {
        val pct = (it * 100).toInt()
        ClusterText.text(
            "$pct%", size.width - m.safeLeft, m.px(34f), m.px(18f),
            if (pct <= 15) ClusterPalette.warn else s.primary,
            align = android.graphics.Paint.Align.RIGHT,
        )
    }
}

/** 功率或 G 值的统一取值。 */
internal data class PowerRead(val ratio: Float, val text: String, val tone: Color)

internal fun powerRead(frame: DashFrame, s: ThemeStyle, maxW: Float = 6000f): PowerRead {
    val p = frame.powerW
    return if (p != null) {
        PowerRead(
            ratio = (kotlin.math.abs(p) / maxW).coerceIn(0f, 1f),
            text = "${p.toInt()} W",
            tone = if (p >= 0f) s.accent else ClusterPalette.recover,
        )
    } else {
        PowerRead(
            ratio = (kotlin.math.abs(frame.gForce) / 1.2f).coerceIn(0f, 1f),
            text = String.format("%+.1f G", frame.gForce),
            tone = s.secondary,
        )
    }
}
