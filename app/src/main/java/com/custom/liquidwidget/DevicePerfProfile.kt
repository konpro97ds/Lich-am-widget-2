package com.custom.liquidwidget

import android.app.ActivityManager
import android.content.Context
import android.os.PowerManager

/**
 * Hồ sơ hiệu năng tự động nhận diện máy yếu / RAM thấp để giảm tải cho Launcher (trang chủ)
 * và giữ app mượt mà không khựng lag.
 */
object DevicePerfProfile {

    @Volatile
    private var cachedLowEnd: Boolean? = null

    fun isLowEnd(context: Context): Boolean {
        cachedLowEnd?.let { return it }
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val low = if (am == null) {
            false
        } else if (am.isLowRamDevice) {
            true
        } else {
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            mi.totalMem in 1L..3_200_000_000L
        }
        cachedLowEnd = low
        return low
    }

    fun isPowerSave(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return pm?.isPowerSaveMode == true
    }

    fun shouldThrottle(context: Context, powerMode: String = "AUTO"): Boolean =
        powerMode == "SAVER" || isLowEnd(context) || (powerMode == "AUTO" && isPowerSave(context))

    fun glassCacheMaxBytes(context: Context): Int =
        if (isLowEnd(context)) 5 * 1024 * 1024 else 10 * 1024 * 1024

    fun maxGlassHeightPx(context: Context, powerMode: String = "AUTO"): Int =
        if (shouldThrottle(context, powerMode)) 220 else 280

    fun maxSkylineWidthPx(context: Context, baseWidthDp: Int, powerMode: String = "AUTO"): Int {
        val scaled = (baseWidthDp * if (shouldThrottle(context, powerMode)) 1.5f else 1.8f).toInt()
        return if (shouldThrottle(context, powerMode)) scaled.coerceIn(360, 520) else scaled.coerceIn(420, 720)
    }

    fun maxSkylineHeightPx(context: Context, powerMode: String = "AUTO"): Int =
        if (shouldThrottle(context, powerMode)) 112 else 144

    fun lunarStripSize(context: Context, powerMode: String = "AUTO"): Pair<Int, Int> =
        if (shouldThrottle(context, powerMode)) 420 to 72 else 540 to 90

    fun snowCapSize(context: Context, powerMode: String = "AUTO"): Pair<Int, Int> =
        if (shouldThrottle(context, powerMode)) 420 to 56 else 540 to 72

    fun allowGlassShimmer(context: Context, powerMode: String = "AUTO"): Boolean =
        powerMode == "ALWAYS_ON" || (!isLowEnd(context) && !isPowerSave(context) && powerMode != "SAVER")

    fun previewDebounceMs(context: Context): Long =
        if (isLowEnd(context)) 95L else 36L
}
