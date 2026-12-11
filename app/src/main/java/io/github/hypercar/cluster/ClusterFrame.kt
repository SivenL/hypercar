package io.github.hypercar.cluster

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

/**
 * 一帧表盘需要的全部数据。所有字段都是「已格式化前的原始值」，
 * 由主题决定怎么排版、怎么取整，方便同一份数据喂多套主题。
 *
 * 数据来源见 [ClusterTelemetry]：GPS 测速为主，后续可接 CarWith 导航指令、
 * 手机 IMU 的纵向 G 值，以及（可选）车辆蓝牙遥测。
 */
@Immutable
data class DashFrame(
    /** 车速 km/h */
    val speedKmh: Float = 0f,
    /** 实时功率 W，正=输出，负=回收；null 表示无功率源（此时主题改画 ±G） */
    val powerW: Float? = null,
    /** 纵向加速度 G */
    val gForce: Float = 0f,
    /** 电量 0..1，null 表示未知 */
    val soc: Float? = null,
    /** 剩余续航 km */
    val rangeKm: Float? = null,
    /** 本次里程 km */
    val tripKm: Float = 0f,
    /** 总里程 km */
    val odoKm: Float = 0f,
    /** 本次最高速 */
    val maxSpeedKmh: Float = 0f,
    /** 档位标签："P" / "A" / "D" / "S" …，空串表示隐藏 */
    val gear: String = "",
    /** 时钟 HH:mm */
    val clock: String = "",
    /** 导航：下一条指令文字与距离（米），null 表示未导航 */
    val navText: String? = null,
    val navDistanceM: Int? = null,
    /** 是否处于导航中——导航中主题应把主视觉让出一部分给路线区 */
    val navigating: Boolean = false,
    /** 采样时刻，用于呼吸/流光类动效 */
    val uptimeMs: Long = 0L,
)

/**
 * 848×480 基准坐标 → 实际画布的换算。
 * 雅迪 5 寸屏的实际像素尺寸来自仪表 /info，可能是 848×480 的等比放大，
 * 所以所有主题一律按「高度对齐」缩放，横向按实际宽高比居中排布。
 */
class ClusterMetrics(val size: Size) {
    /** 以 480 为基准的缩放比 */
    val u: Float = size.height / 480f
    /** 基准坐标换算 */
    fun px(base: Float): Float = base * u
    /** 当前画布等效基准宽度（848 为理想值） */
    val baseWidth: Float = size.width / u
    /** 横向安全区（仪表四角可能有圆角/遮挡） */
    val safeLeft: Float = px(8f)
    val safeRight: Float get() = size.width - px(8f)
}

/** 各主题共用的配色语义，避免每个主题各写一套硬编码颜色。 */
object ClusterPalette {
    val ink = Color(0xFFF2F4F7)
    val inkDim = Color(0xFF8A929C)
    val track = Color(0xFF23272E)
    val redline = Color(0xFFFF3B30)
    val warn = Color(0xFFFFB020)
    val ok = Color(0xFF35D07F)
    val recover = Color(0xFF2ED3B7)
    val cyan = Color(0xFF37E1FF)
    val violet = Color(0xFF8A6BFF)
}
