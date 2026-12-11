package io.github.hypercar.cluster

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.hypercar.navigation.NavigationSources
import kotlinx.coroutines.delay

/**
 * 表盘画面的唯一入口。放进自绘界面的虚拟屏，就是「投到仪表的那块屏」。
 *
 * 画布尺寸由虚拟屏决定（雅迪 5 寸通常 848×480，实际以仪表 /info 为准），
 * 主题内部按 height/480 等比缩放，天然适配 4.3 / 5 / 7 寸。
 */
@Composable
fun ClusterScreen(
    theme: ClusterTheme,
    modifier: Modifier = Modifier,
    telemetry: ClusterTelemetry? = null,
) {
    val context = LocalContext.current
    val shared = telemetry == null
    val t = telemetry ?: remember(context) { ClusterTelemetryHolder.acquire(context) }
    if (shared) {
        DisposableEffect(Unit) { onDispose { ClusterTelemetryHolder.release() } }
    }

    // 导航注入：CarWith / 高德 / 谷歌导航解析出的当前指令，500ms 采一次
    LaunchedEffect(t) {
        while (true) {
            val cue = runCatching { NavigationSources.snapshot() }.getOrNull()
            val active = cue != null && cue.state > 0 && cue.instruction.isNotBlank()
            t.setNav(
                text = if (active) cue?.instruction else null,
                distanceM = cue?.distanceMeters?.toInt(),
                active = active,
            )
            delay(500)
        }
    }

    // 帧时钟：驱动流光/呼吸/刻度点亮
    val nowMs by produceState(0L) {
        while (true) {
            withFrameNanos { value = System.nanoTime() / 1_000_000L }
        }
    }
    val snapshot = t.snapshot()

    Canvas(modifier = modifier.fillMaxSize()) {
        theme.render(snapshot.copy(uptimeMs = nowMs), ClusterMetrics(size))
    }
}

/** 设置页缩略预览：只画一帧样例数据，不跑帧循环、不注册定位，省电。 */
@Composable
fun ClusterPreview(
    theme: ClusterTheme,
    modifier: Modifier = Modifier,
    frame: DashFrame = PreviewFrame,
) {
    Canvas(modifier = modifier) {
        theme.render(frame, ClusterMetrics(size))
    }
}

/** 设置页预览用的样例数据：46km/h、68% 电量、导航中。 */
val PreviewFrame = DashFrame(
    speedKmh = 46f,
    powerW = 1420f,
    gForce = 0.4f,
    soc = 0.68f,
    rangeKm = 52f,
    tripKm = 12.4f,
    odoKm = 3812f,
    maxSpeedKmh = 63f,
    gear = "D",
    clock = "09:41",
    navText = "前方 200 米右转进入天府大道",
    navDistanceM = 200,
    navigating = true,
    uptimeMs = 3_000L,
)
