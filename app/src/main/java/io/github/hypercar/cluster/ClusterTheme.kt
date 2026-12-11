package io.github.hypercar.cluster

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb

/**
 * 主题契约。新增一套主题 = 新增一个 object 并注册进 [ClusterThemes.all]，
 * 不碰任何业务接线。
 *
 * 注意：render 是成员扩展函数，调用必须走 [renderWith]（不能写 theme.render(...)）。
 */
interface ClusterTheme {
    /** 稳定 id，用于持久化选中项 */
    val id: String
    /** 中文名，显示在设置页 */
    val name: String
    /** 一句话描述 */
    val summary: String
    /** 是否为深色底 */
    val dark: Boolean get() = true

    /** 在给定画布上绘制整帧。 */
    fun DrawScope.render(frame: DashFrame, m: ClusterMetrics)
}

/** 绘制入口：成员扩展函数无法用 theme.render(...) 调用，统一从这里进。 */
internal fun DrawScope.renderWith(theme: ClusterTheme, frame: DashFrame, m: ClusterMetrics) {
    with(theme) { render(frame, m) }
}

object ClusterThemes {
    /** 3 套手写画笔 + 28 套「原型 + 配置」，共 31 套。 */
    val all: List<ClusterTheme> = buildList {
        add(ApexTitanTheme)
        add(MotoSportTheme)
        add(WarpTunnelTheme)
        BuiltInThemes.specs.forEach { add(SpecTheme(it)) }
    }

    val default: ClusterTheme = ApexTitanTheme

    fun byId(id: String?): ClusterTheme = all.firstOrNull { it.id == id } ?: default

    private val OFFICIAL_IDS = setOf(
        "freedom", "gearshift", "puremap", "aurorachord", "apex", "warp", "navhud", "cockpit",
        "kinetik", "blade", "hyper", "motosport", "cyber", "track", "daylight", "firefly",
    )

    /** 官方 16 套 */
    val official: List<ClusterTheme> get() = all.filter { it.id in OFFICIAL_IDS }

    /** 社区 15 套 */
    val community: List<ClusterTheme> get() = all.filter { it.id !in OFFICIAL_IDS }
}

/**
 * Canvas 文本工具：复用一只 android.graphics.Paint，避免 60fps 下每帧构造 TextMeasurer。
 * 入口是顶层的 [clusterText] 扩展函数。
 */
internal object ClusterText {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val bold = Typeface.create("sans-serif-medium", Typeface.BOLD)
    private val italic = Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC)

    fun renderText(
        scope: DrawScope,
        value: String,
        x: Float,
        y: Float,
        sizePx: Float,
        color: Color,
        align: Paint.Align,
        weight: Weight,
        letterSpacing: Float = 1f,
        alpha: Float = 1f,
    ) {
        paint.textSize = sizePx
        paint.color = color.copy(alpha = color.alpha * alpha).toArgb()
        paint.textAlign = align
        paint.typeface = when (weight) {
            Weight.Normal -> Typeface.DEFAULT
            Weight.Medium -> bold
            Weight.Italic -> italic
        }
        scope.drawContext.canvas.nativeCanvas.drawText(value, x, y, paint)
    }

    enum class Weight { Normal, Medium, Italic }
}

/** 表盘文本入口：DrawScope 里直接 `clusterText(值, x, y, 字号, 颜色)`。 */
internal fun DrawScope.clusterText(
    value: String,
    x: Float,
    y: Float,
    sizePx: Float,
    color: Color,
    align: Paint.Align = Paint.Align.LEFT,
    weight: ClusterText.Weight = ClusterText.Weight.Normal,
    letterSpacing: Float = 1f,
    alpha: Float = 1f,
) = ClusterText.renderText(this, value, x, y, sizePx, color, align, weight, letterSpacing, alpha)

/** 圆弧工具：0 在 12 点方向，顺时针为正。 */
internal fun arcSweep(startDeg: Float, sweepDeg: Float, radius: Float, center: Offset): Pair<Offset, Offset> {
    val a0 = Math.toRadians((startDeg - 90).toDouble())
    val a1 = Math.toRadians((startDeg + sweepDeg - 90).toDouble())
    val p0 = Offset(center.x + (radius * kotlin.math.cos(a0)).toFloat(), center.y + (radius * kotlin.math.sin(a0)).toFloat())
    val p1 = Offset(center.x + (radius * kotlin.math.cos(a1)).toFloat(), center.y + (radius * kotlin.math.sin(a1)).toFloat())
    return p0 to p1
}

internal fun lerpColor(from: Color, to: Color, t: Float): Color {
    val c = t.coerceIn(0f, 1f)
    return Color(
        red = from.red + (to.red - from.red) * c,
        green = from.green + (to.green - from.green) * c,
        blue = from.blue + (to.blue - from.blue) * c,
        alpha = from.alpha + (to.alpha - from.alpha) * c,
    )
}
