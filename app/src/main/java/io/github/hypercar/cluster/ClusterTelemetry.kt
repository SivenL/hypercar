package io.github.hypercar.cluster

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.SystemClock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 表盘数据源。
 *
 * 职责边界：
 * - 速度 / 里程 / 极速：GPS（LocationManager），不依赖车辆蓝牙，装好就能用；
 * - 功率 / 纵向 G：暂时从 IMU 的加速度估计，接入车辆蓝牙遥测后由外部调用 [setPower] 覆盖；
 * - 导航：由 CarWith / 高德通知解析出的指令通过 [setNav] 注入。
 *
 * 所有写入都是 @Volatile 的简单标量，读取在绘制线程，避免每帧加锁。
 */
class ClusterTelemetry(private val context: Context) {

    private val lm = context.getSystemService(LocationManager::class.java)

    @Volatile private var speedKmh = 0f
    @Volatile private var maxSpeedKmh = 0f
    @Volatile private var tripKm = 0f
    @Volatile private var odoKm = 0f
    @Volatile private var powerW: Float? = null
    @Volatile private var gForce = 0f
    @Volatile private var soc: Float? = null
    @Volatile private var rangeKm: Float? = null
    @Volatile private var gear = ""
    @Volatile private var navText: String? = null
    @Volatile private var navDistanceM: Int? = null
    @Volatile private var navigating = false

    private var lastLocationMs = 0L
    private var lastSpeed = 0f
    private var running = false

    private val clockFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    private val listener = LocationListener { loc -> onLocation(loc) }

    /** 开始接收定位。调用方需已持有定位权限。 */
    @SuppressLint("MissingPermission")
    fun start() {
        if (running) return
        running = true
        val providers = buildList {
            if (lm.allProviders.contains(LocationManager.GPS_PROVIDER)) add(LocationManager.GPS_PROVIDER)
            if (lm.allProviders.contains(LocationManager.NETWORK_PROVIDER)) add(LocationManager.NETWORK_PROVIDER)
        }
        providers.forEach { p ->
            runCatching {
                lm.requestLocationUpdates(p, 200L, 0f, listener, android.os.Looper.getMainLooper())
            }
        }
        odoKm = TripStore.readOdo(context)
    }

    fun stop() {
        if (!running) return
        running = false
        runCatching { lm.removeUpdates(listener) }
        TripStore.writeOdo(context, odoKm)
    }

    private fun onLocation(loc: Location) {
        val nowMs = SystemClock.elapsedRealtime()
        val mps = if (loc.hasSpeed()) loc.speed else 0f
        val kmh = mps * 3.6f
        // GPS 在静止时会漂移出 1~2km/h，低于 2.5km/h 视为静止
        speedKmh = if (kmh < 2.5f) 0f else kmh
        if (speedKmh > maxSpeedKmh) maxSpeedKmh = speedKmh

        if (lastLocationMs != 0L) {
            val dt = (nowMs - lastLocationMs) / 1000f
            if (dt in 0.05f..5f) {
                val avgKmh = (lastSpeed + speedKmh) / 2f
                val delta = avgKmh * dt / 3600f
                tripKm += delta
                odoKm += delta
            }
        }
        lastSpeed = speedKmh
        lastLocationMs = nowMs
    }

    /** 车辆蓝牙 / 控制器遥测接入点：功率为负表示动能回收。 */
    fun setPower(watts: Float?) { powerW = watts }

    /** IMU 纵向加速度，单位 G。 */
    fun setGForce(g: Float) { gForce = g }

    fun setBattery(soc: Float?, range: Float?) {
        this.soc = soc
        this.rangeKm = range
    }

    fun setGear(label: String) { gear = label }

    /** 导航注入：CarWith 或高德通知解析结果。 */
    fun setNav(text: String?, distanceM: Int?, active: Boolean) {
        navText = text
        navDistanceM = distanceM
        navigating = active
    }

    fun resetTrip() { tripKm = 0f; maxSpeedKmh = 0f }

    fun snapshot(): DashFrame = DashFrame(
        speedKmh = speedKmh,
        powerW = powerW,
        gForce = gForce,
        soc = soc,
        rangeKm = rangeKm,
        tripKm = tripKm,
        odoKm = odoKm,
        maxSpeedKmh = maxSpeedKmh,
        gear = gear,
        clock = clockFormat.format(Date()),
        navText = navText,
        navDistanceM = navDistanceM,
        navigating = navigating,
    )
}

/** 进程级单例：投屏服务、设置页预览、导航注入共用同一份遥测，避免重复注册定位。 */
object ClusterTelemetryHolder {
    @Volatile private var instance: ClusterTelemetry? = null
    private var refs = 0

    @Synchronized
    fun acquire(context: Context): ClusterTelemetry {
        val t = instance ?: ClusterTelemetry(context.applicationContext).also { instance = it }
        if (refs == 0) t.start()
        refs++
        return t
    }

    @Synchronized
    fun release() {
        if (refs == 0) return
        refs--
        if (refs == 0) instance?.stop()
    }
}

/** 里程持久化，避免每次上车清零。 */
private object TripStore {
    private const val PREF = "cluster_odometer"
    private const val KEY_ODO = "odo_km"

    fun readOdo(context: Context): Float =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getFloat(KEY_ODO, 0f)

    fun writeOdo(context: Context, km: Float) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putFloat(KEY_ODO, km).apply()
    }
}
