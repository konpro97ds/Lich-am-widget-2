package com.custom.liquidwidget

import android.widget.RemoteViews

/**
 * Nạp động các micro-layout hiệu ứng (`fx_*.xml`, `widget_flipper_*`, `w_cloud_*`)
 * vào các slot trống trong `widget_liquid_home.xml` qua `RemoteViews.addView`.
 * Giúp System Launcher không phải inflate hàng chục ProgressBar hiệu ứng khi ẩn hoặc ở chế độ tiết kiệm pin.
 */
object WidgetFx {

    private val ALL_CLOCK_SLOTS = intArrayOf(
        R.id.slot_clock_top_l, R.id.slot_clock_top_c, R.id.slot_clock_top_r,
        R.id.slot_clock_overlay_l, R.id.slot_clock_overlay_c, R.id.slot_clock_overlay_r,
        R.id.slot_clock_zzz_l, R.id.slot_clock_zzz_c, R.id.slot_clock_zzz_r
    )

    data class Spec(
        val animate: Boolean,
        val layoutMode: Int,
        val activeCloudLayout: Int,
        val showMoonStars: Boolean,
        val showSun: Boolean,
        val showMidAutumn: Boolean,
        val showXmas: Boolean,
        val showRain: Boolean,
        val showThunder: Boolean,
        val showShimmer: Boolean,
        val showFreeze: Boolean,
        val showHeatMelt: Boolean,
        val showSleepZzz: Boolean,
        val showVnMapDot: Boolean,
        val showBatteryCharging: Boolean,
        val showLunarWaterLily: Boolean,
        val isWestWind: Boolean,
        val scene: SceneEffects.State,
        val activeFlipperLayout: Int
    )

    fun activeFlipperLayoutRes(scene: SceneEffects.State, animate: Boolean): Int {
        if (!animate) return 0
        return when {
            scene.womens -> R.layout.widget_flipper_womens
            scene.vnWomen -> R.layout.widget_flipper_vn_women
            scene.fathers -> R.layout.widget_flipper_fathers
            scene.teachers -> R.layout.widget_flipper_teachers
            scene.thanTaiGif -> R.layout.widget_flipper_than_tai
            scene.doanNgo -> R.layout.widget_flipper_doan_ngo
            else -> 0
        }
    }

    fun applyHomeEffects(views: RemoteViews, packageName: String, spec: Spec) {
        fun addFx(slotId: Int, layoutRes: Int) {
            views.addView(slotId, RemoteViews(packageName, layoutRes))
        }

        views.removeAllViews(R.id.slot_fx_sky_bg)
        views.removeAllViews(R.id.frame_sun)
        views.removeAllViews(R.id.frame_clouds_stage)
        views.removeAllViews(R.id.slot_fx_event_bg)
        views.removeAllViews(R.id.slot_scene_flag_29)
        views.removeAllViews(R.id.container_scene_flipper)
        views.removeAllViews(R.id.slot_scene_fx)
        views.removeAllViews(R.id.slot_fx_fg)
        views.removeAllViews(R.id.frame_vn_map_dot)
        for (slotId in ALL_CLOCK_SLOTS) {
            views.removeAllViews(slotId)
        }
        views.removeAllViews(R.id.slot_battery_charging)
        views.removeAllViews(R.id.slot_week_rain_splash)
        views.removeAllViews(R.id.slot_lunar_water_lily)
        views.removeAllViews(R.id.slot_tet_strip_fx)

        if (!spec.animate) return

        val scene = spec.scene
        if (spec.showMoonStars) addFx(R.id.slot_fx_sky_bg, R.layout.fx_weather_moon)
        if (spec.showSun) addFx(R.id.frame_sun, R.layout.fx_weather_sun)
        if (spec.activeCloudLayout != 0) addFx(R.id.frame_clouds_stage, spec.activeCloudLayout)

        if (spec.showMidAutumn) addFx(R.id.slot_fx_event_bg, R.layout.fx_weather_mid_autumn)
        if (scene.tetDecor) addFx(R.id.slot_fx_event_bg, R.layout.fx_weather_tet)
        if (spec.showXmas) addFx(R.id.slot_fx_event_bg, R.layout.fx_weather_xmas)
        if (scene.fireworks) addFx(R.id.slot_fx_event_bg, R.layout.fx_weather_firework)

        if (scene.flag29) addFx(R.id.slot_scene_flag_29, R.layout.fx_scene_flag_29)
        if (spec.activeFlipperLayout != 0) addFx(R.id.container_scene_flipper, spec.activeFlipperLayout)

        if (scene.petals) addFx(R.id.slot_scene_fx, R.layout.fx_scene_petals)
        if (scene.fire) addFx(R.id.slot_scene_fx, R.layout.fx_scene_fire)
        if (scene.clean) addFx(R.id.slot_scene_fx, R.layout.fx_scene_clean)
        if (scene.sad) addFx(R.id.slot_scene_fx, R.layout.fx_scene_sad)
        if (scene.flag) addFx(R.id.slot_scene_fx, R.layout.fx_scene_flag)
        if (scene.flag304) addFx(R.id.slot_scene_fx, R.layout.fx_scene_flag_304)
        if (scene.sparkle) addFx(R.id.slot_scene_fx, R.layout.fx_scene_sparkle)
        if (scene.kitchenGods) addFx(R.id.slot_scene_fx, R.layout.fx_scene_kitchen_gods)
        if (scene.bronzeDrum) addFx(R.id.slot_scene_fx, R.layout.fx_scene_bronze_drum)
        if (scene.womens) addFx(R.id.slot_scene_fx, R.layout.fx_scene_womens)
        if (scene.vnWomen) addFx(R.id.slot_scene_fx, R.layout.fx_scene_vn_women)
        if (scene.fathers) addFx(R.id.slot_scene_fx, R.layout.fx_scene_fathers)
        if (scene.mothers) addFx(R.id.slot_scene_fx, R.layout.fx_scene_mothers)
        if (scene.vuLan) addFx(R.id.slot_scene_fx, R.layout.fx_scene_vu_lan)
        if (scene.thanTai) addFx(R.id.slot_scene_fx, R.layout.fx_scene_than_tai)
        if (scene.doanNgo) addFx(R.id.slot_scene_fx, R.layout.fx_scene_doan_ngo)
        if (scene.teachers) addFx(R.id.slot_scene_fx, R.layout.fx_scene_teachers)
        if (scene.valentine) addFx(R.id.slot_scene_fx, R.layout.fx_scene_valentine)

        if (scene.fireworksFg) addFx(R.id.slot_fx_fg, R.layout.fx_weather_firework_fg)
        if (spec.showThunder) {
            addFx(R.id.slot_fx_fg, R.layout.fx_weather_thunder_flash)
            addFx(R.id.slot_fx_fg, R.layout.fx_weather_thunder)
        }
        if (scene.corners) addFx(R.id.slot_fx_fg, R.layout.fx_tet_corners)
        if (spec.showShimmer) addFx(R.id.slot_fx_fg, R.layout.fx_glass_shimmer)
        if (spec.showRain) addFx(R.id.slot_fx_fg, R.layout.fx_weather_rain)

        if (spec.showVnMapDot) addFx(R.id.frame_vn_map_dot, R.layout.fx_vn_map_dot)

        val topSlot = when (spec.layoutMode) {
            1 -> R.id.slot_clock_top_c
            2 -> R.id.slot_clock_top_r
            else -> R.id.slot_clock_top_l
        }
        val overlaySlot = when (spec.layoutMode) {
            1 -> R.id.slot_clock_overlay_c
            2 -> R.id.slot_clock_overlay_r
            else -> R.id.slot_clock_overlay_l
        }
        val zzzSlot = when (spec.layoutMode) {
            1 -> R.id.slot_clock_zzz_c
            2 -> R.id.slot_clock_zzz_r
            else -> R.id.slot_clock_zzz_l
        }
        if (spec.showRain) {
            addFx(topSlot, if (spec.layoutMode == 2) R.layout.fx_clock_rain_umbrella_r else R.layout.fx_clock_rain_umbrella)
        }
        if (spec.showHeatMelt) {
            addFx(topSlot, if (spec.layoutMode == 2) R.layout.fx_clock_heat_ac_r else R.layout.fx_clock_heat_ac)
        }
        if (spec.showFreeze) addFx(overlaySlot, R.layout.fx_clock_freeze)
        if (spec.showHeatMelt) addFx(overlaySlot, R.layout.fx_clock_heat_melt)
        if (spec.showSleepZzz) {
            val zzzRes = when (spec.layoutMode) {
                1 -> R.layout.fx_clock_sleep_zzz_c
                2 -> R.layout.fx_clock_sleep_zzz_r
                else -> R.layout.fx_clock_sleep_zzz
            }
            addFx(zzzSlot, zzzRes)
        }

        if (spec.showBatteryCharging) addFx(R.id.slot_battery_charging, R.layout.fx_battery_charging)
        if (spec.showRain) addFx(R.id.slot_week_rain_splash, R.layout.fx_week_rain_splash)
        if (spec.showLunarWaterLily) {
            addFx(R.id.slot_lunar_water_lily, if (spec.isWestWind) R.layout.fx_lunar_water_lily else R.layout.fx_lunar_water_lily_rtl)
        }
        if (scene.lights) addFx(R.id.slot_tet_strip_fx, R.layout.fx_tet_lights)
        if (scene.hangings) addFx(R.id.slot_tet_strip_fx, R.layout.fx_tet_hangings)
    }
}
