package com.custom.liquidwidget

import kotlin.math.sin

/**
 * Quyết định lớp mây trôi NGANG (Đông ↔ Tây, không bay chéo) từ mép trên widget tới dải lịch âm theo:
 * - Hướng gió thực tế (windDirDeg là hướng gió THỔI TỚI TỪ đâu -> mây trôi ngược lại 180°):
 *   vx = -sin(rad): vx <= 0 => Đông sang Tây (E_TO_W); vx > 0 => Tây sang Đông (W_TO_E).
 * - Tốc độ gió (SLOW / MID / FAST).
 * - Lượng mây & điều kiện thời tiết: ít mây (FEW), nhiều mây (MANY), mưa/giông (RAIN -> mây đen).
 */
object CloudEffects {

    enum class Density { NONE, FEW, MANY, RAIN }
    enum class Dir { E_TO_W, W_TO_E }
    enum class Speed { SLOW, MID, FAST }

    data class Spec(val density: Density, val dir: Dir, val speed: Speed)

    val ALL_CLOUD_IDS: IntArray = intArrayOf(
        R.id.pb_cloud_few_ew_slow, R.id.pb_cloud_few_ew_mid, R.id.pb_cloud_few_ew_fast,
        R.id.pb_cloud_few_we_slow, R.id.pb_cloud_few_we_mid, R.id.pb_cloud_few_we_fast,
        R.id.pb_cloud_many_ew_slow, R.id.pb_cloud_many_ew_mid, R.id.pb_cloud_many_ew_fast,
        R.id.pb_cloud_many_we_slow, R.id.pb_cloud_many_we_mid, R.id.pb_cloud_many_we_fast,
        R.id.pb_cloud_rain_ew_slow, R.id.pb_cloud_rain_ew_mid, R.id.pb_cloud_rain_ew_fast,
        R.id.pb_cloud_rain_we_slow, R.id.pb_cloud_rain_we_mid, R.id.pb_cloud_rain_we_fast
    )

    fun directionFromWind(windDirDeg: Float): Dir {
        val rad = Math.toRadians(windDirDeg.toDouble())
        // 90° (gió từ Đông) => vx = -1 => mây trôi Đông -> Tây (phải -> trái)
        // 270° (gió từ Tây) => vx = +1 => mây trôi Tây -> Đông (trái -> phải)
        val vx = -sin(rad)
        return if (vx > 0.01) Dir.W_TO_E else Dir.E_TO_W
    }

    fun speedFromWind(windSpeedKmh: Float): Speed = when {
        windSpeedKmh < 10f -> Speed.SLOW
        windSpeedKmh <= 20f -> Speed.MID
        else -> Speed.FAST
    }

    fun resolve(
        enabled: Boolean,
        activeEffect: String,
        weatherEff: String,
        isHolidayOverlay: Boolean,
        cloudCover: Int,
        windDirDeg: Float,
        windSpeedKmh: Float
    ): Spec {
        if (!enabled || activeEffect == "NONE") {
            return Spec(Density.NONE, Dir.E_TO_W, Speed.MID)
        }
        val isAutoWeather = (activeEffect == weatherEff)
        val isTetScene = (activeEffect == "TET")
        val useWeatherCloud = isAutoWeather || isHolidayOverlay || isTetScene

        val density = when {
            activeEffect == "RAIN" || activeEffect == "THUNDER" -> Density.RAIN
            useWeatherCloud && (weatherEff == "RAIN" || weatherEff == "THUNDER") -> Density.RAIN
            activeEffect == "CLOUD" -> Density.MANY
            useWeatherCloud && weatherEff == "CLOUD" -> Density.MANY
            activeEffect == "MOON_CLOUD" && (cloudCover < 0 || cloudCover >= 45) -> Density.MANY
            useWeatherCloud && weatherEff == "MOON_CLOUD" && cloudCover >= 45 -> Density.MANY
            useWeatherCloud && cloudCover >= 65 -> Density.MANY
            activeEffect == "SUN_CLOUD" || activeEffect == "MOON_CLOUD" -> Density.FEW
            useWeatherCloud && (weatherEff == "SUN_CLOUD" || weatherEff == "MOON_CLOUD") -> Density.FEW
            useWeatherCloud && cloudCover in 25..64 -> Density.FEW
            else -> Density.NONE
        }
        return Spec(density, directionFromWind(windDirDeg), speedFromWind(windSpeedKmh))
    }

    fun activeViewId(spec: Spec): Int = when (spec.density) {
        Density.NONE -> 0
        Density.FEW -> when (spec.dir) {
            Dir.E_TO_W -> when (spec.speed) {
                Speed.SLOW -> R.id.pb_cloud_few_ew_slow
                Speed.MID -> R.id.pb_cloud_few_ew_mid
                Speed.FAST -> R.id.pb_cloud_few_ew_fast
            }
            Dir.W_TO_E -> when (spec.speed) {
                Speed.SLOW -> R.id.pb_cloud_few_we_slow
                Speed.MID -> R.id.pb_cloud_few_we_mid
                Speed.FAST -> R.id.pb_cloud_few_we_fast
            }
        }
        Density.MANY -> when (spec.dir) {
            Dir.E_TO_W -> when (spec.speed) {
                Speed.SLOW -> R.id.pb_cloud_many_ew_slow
                Speed.MID -> R.id.pb_cloud_many_ew_mid
                Speed.FAST -> R.id.pb_cloud_many_ew_fast
            }
            Dir.W_TO_E -> when (spec.speed) {
                Speed.SLOW -> R.id.pb_cloud_many_we_slow
                Speed.MID -> R.id.pb_cloud_many_we_mid
                Speed.FAST -> R.id.pb_cloud_many_we_fast
            }
        }
        Density.RAIN -> when (spec.dir) {
            Dir.E_TO_W -> when (spec.speed) {
                Speed.SLOW -> R.id.pb_cloud_rain_ew_slow
                Speed.MID -> R.id.pb_cloud_rain_ew_mid
                Speed.FAST -> R.id.pb_cloud_rain_ew_fast
            }
            Dir.W_TO_E -> when (spec.speed) {
                Speed.SLOW -> R.id.pb_cloud_rain_we_slow
                Speed.MID -> R.id.pb_cloud_rain_we_mid
                Speed.FAST -> R.id.pb_cloud_rain_we_fast
            }
        }
    }

    fun activeLayoutRes(spec: Spec): Int = when (spec.density) {
        Density.NONE -> 0
        Density.FEW -> when (spec.dir) {
            Dir.E_TO_W -> when (spec.speed) {
                Speed.SLOW -> R.layout.w_cloud_few_ew_slow
                Speed.MID -> R.layout.w_cloud_few_ew_mid
                Speed.FAST -> R.layout.w_cloud_few_ew_fast
            }
            Dir.W_TO_E -> when (spec.speed) {
                Speed.SLOW -> R.layout.w_cloud_few_we_slow
                Speed.MID -> R.layout.w_cloud_few_we_mid
                Speed.FAST -> R.layout.w_cloud_few_we_fast
            }
        }
        Density.MANY -> when (spec.dir) {
            Dir.E_TO_W -> when (spec.speed) {
                Speed.SLOW -> R.layout.w_cloud_many_ew_slow
                Speed.MID -> R.layout.w_cloud_many_ew_mid
                Speed.FAST -> R.layout.w_cloud_many_ew_fast
            }
            Dir.W_TO_E -> when (spec.speed) {
                Speed.SLOW -> R.layout.w_cloud_many_we_slow
                Speed.MID -> R.layout.w_cloud_many_we_mid
                Speed.FAST -> R.layout.w_cloud_many_we_fast
            }
        }
        Density.RAIN -> when (spec.dir) {
            Dir.E_TO_W -> when (spec.speed) {
                Speed.SLOW -> R.layout.w_cloud_rain_ew_slow
                Speed.MID -> R.layout.w_cloud_rain_ew_mid
                Speed.FAST -> R.layout.w_cloud_rain_ew_fast
            }
            Dir.W_TO_E -> when (spec.speed) {
                Speed.SLOW -> R.layout.w_cloud_rain_we_slow
                Speed.MID -> R.layout.w_cloud_rain_we_mid
                Speed.FAST -> R.layout.w_cloud_rain_we_fast
            }
        }
    }
}
