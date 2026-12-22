package com.custom.liquidwidget

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.TypedValue
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextClock
import android.widget.TextView
import java.util.Calendar
import java.util.Locale

data class WidgetPreviewConfig(
    val clockSize: Float = 46f,
    val textScale: Float = 0.95f,
    val bgAlpha: Int = 48,
    val bgColorHex: String = "#0F172A",
    val textColorHex: String = "#FFFFFF",
    val accentColorHex: String = "#FFD54F",
    val layoutMode: Int = 0,
    val fontType: String = "DEFAULT",
    val enableEffects: Boolean = true,
    val testEffectMode: String = "AUTO",
    val overrideCity: String? = null,
    val widgetTheme: String = "AUTO",
    val frost: Int = 55,
    val clockFormat: String = "24",
    val clockColor: String = "AUTO",
    val clockBg: String = "NONE",
    val clockColon: String = "BLINK",
    val colonSizePct: Int = 100,
    val quoteMode: String = "EVENT",
    val animate: Boolean = true,
    val countdownMode: String = "SOLAR",
    val lunarScale: Int = 100,
    val clockDate: Boolean = true,
    val sceneAvoid: Boolean = true,
    val sceneSize: Int = 100,
    val sceneShift: Int = 0,
    val sceneShiftY: Int = 0,
    val previewWidthDp: Int = 340,
    val previewHeightDp: Int = 245,
    val glassShimmer: Boolean = true,
    val showBattery: Boolean = true,
    val customBgHideWeatherFx: Boolean? = null,
    val lunarStripColorHex: String = "AUTO",
    val glassBorderColorHex: String = "AUTO",
    val textShadowEnabled: Boolean = true,
    val textShadowColorHex: String = "#B3000000"
)

object WidgetPreviewHelper {

    fun renderPreview(context: Context, root: View, cfg: WidgetPreviewConfig) {
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val typeface = LiquidWidgetProvider.loadCustomTypeface(context, cfg.fontType)

        val cal = Calendar.getInstance()
        val dd = cal.get(Calendar.DAY_OF_MONTH)
        val mm = cal.get(Calendar.MONTH) + 1
        val yy = cal.get(Calendar.YEAR)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val currentMin = hour * 60 + minute
        val latPref = prefs.getFloat("lat", 10.7769f).toDouble()
        val lonPref = prefs.getFloat("lon", 106.7009f).toDouble()
        val fallbackSun = SolarCalc.sunriseSunsetMinutes(latPref, lonPref, cal)
        val sunriseMin = prefs.getInt("last_sunrise_min", -1).let { if (it in 0..1439) it else fallbackSun.first }
        val sunsetMin = prefs.getInt("last_sunset_min", -1).let { if (it in 0..1439) it else fallbackSun.second }
        val isNight = (currentMin < sunriseMin || currentMin >= sunsetMin)
        val isSleepTime = (hour >= 22 || hour < 5)

        val lunarToday = LunarCalendar.getLunarInfo(dd, mm, yy)
        val holiday = LunarCalendar.getVietnameseHoliday(dd, mm, yy)
        val descStr = prefs.getString("last_desc", "Ít mây") ?: "Ít mây"

        val weatherEff = LiquidWidgetProvider.detectWeatherEffect(descStr, isNight)
        val isRealRain = (weatherEff == "RAIN" || weatherEff == "THUNDER")
        val cloudCover = prefs.getInt("last_cloud_cover", -1)

        val advanceTheme = LunarCalendar.getEventThemeWithAdvance(dd, mm, yy)
        val activeEffect = if (!cfg.enableEffects) "NONE"
        else if (cfg.testEffectMode != "AUTO") cfg.testEffectMode
        else if (advanceTheme != "NONE") advanceTheme
        else weatherEff

        val style = WidgetTheme.resolve(context, cfg.widgetTheme, activeEffect, cfg.bgColorHex, cfg.bgAlpha, cfg.textColorHex, cfg.accentColorHex)
        val mainColor = style.mainColor
        val accentColor = style.accentColor

        val dMetrics = context.resources.displayMetrics.density
        val actualWdp = if (root.width > 0) (root.width / dMetrics).toInt().coerceAtLeast(180) else cfg.previewWidthDp
        val actualHdp = if (root.height > 0) (root.height / dMetrics).toInt().coerceAtLeast(110) else cfg.previewHeightDp
        val aspectRatio = (actualWdp.toFloat() / actualHdp.toFloat()).coerceIn(0.55f, 4.5f)

        val customBgBmp = BackgroundPresets.resolveBitmap(context, prefs, aspectRatio, targetW = (actualWdp * 2).coerceIn(480, 960))
        val hideWeatherOnBg = cfg.customBgHideWeatherFx ?: prefs.getBoolean("custom_bg_hide_weather_fx", false)
        val suppressWeatherOnBg = (customBgBmp != null) && hideWeatherOnBg
        root.findViewById<ImageView>(R.id.iv_custom_bg)?.apply {
            if (customBgBmp != null) {
                setImageBitmap(customBgBmp)
                visibility = View.VISIBLE
            } else {
                visibility = View.GONE
            }
        }
        root.findViewById<ImageView>(R.id.iv_glass_bg)?.apply {
            if (customBgBmp != null) {
                visibility = View.GONE
            } else {
                setImageBitmap(
                    WidgetArtRenderer.drawLiquidGlassBaseBitmap(
                        style.bgHex,
                        style.bgAlpha,
                        aspectRatio,
                        style.isLight,
                        cfg.frost,
                        cfg.glassBorderColorHex
                    )
                )
                visibility = View.VISIBLE
            }
        }
        root.findViewById<ProgressBar>(R.id.pb_glass_shimmer)?.visibility =
            if (cfg.enableEffects && cfg.glassShimmer && !suppressWeatherOnBg) View.VISIBLE else View.GONE

        val weatherFxEnabled = cfg.enableEffects && !suppressWeatherOnBg
        val isWeatherOnlyEffect = activeEffect in setOf(
            "CLEAR", "SUN", "SUN_CLOUD", "CLOUD", "RAIN", "THUNDER",
            "MOON", "MOON_CLOUD", "FREEZE", "MELT", "LOTUS"
        )
        val skipOpaqueSkyArtOnBg = customBgBmp != null && (suppressWeatherOnBg && isWeatherOnlyEffect || (!suppressWeatherOnBg && activeEffect in setOf("CLOUD", "RAIN", "THUNDER")))
        val isEventScene = SceneEffects.isEventEffect(cfg.enableEffects, activeEffect)
        val artBmp = if (!cfg.enableEffects || skipOpaqueSkyArtOnBg) null else LiquidWidgetProvider.resolveArtBitmap(context, activeEffect, lunarToday.first, aspectRatio, weatherEff, yy)
        val artAlpha = when {
            customBgBmp != null && isWeatherOnlyEffect -> 150
            activeEffect == "MOON_CLOUD" -> 175
            activeEffect == "CLOUD" -> 205
            activeEffect == "SUN_CLOUD" -> 195
            activeEffect == "MOON" -> 215
            isEventScene -> 248
            else -> 245
        }
        val ivWeatherArt = root.findViewById<ImageView>(R.id.iv_weather_art)
        val ivEventArtFg = root.findViewById<ImageView>(R.id.iv_event_art_fg)
        if (artBmp != null && isEventScene) {
            ivWeatherArt?.visibility = View.GONE
            ivEventArtFg?.apply {
                setImageBitmap(artBmp)
                imageAlpha = artAlpha
                visibility = View.VISIBLE
            }
        } else if (artBmp != null) {
            ivEventArtFg?.visibility = View.GONE
            ivWeatherArt?.apply {
                setImageBitmap(artBmp)
                imageAlpha = artAlpha
                visibility = View.VISIBLE
            }
        } else {
            ivWeatherArt?.visibility = View.GONE
            ivEventArtFg?.visibility = View.GONE
        }

        val decorBmp = if (!cfg.enableEffects || (suppressWeatherOnBg && isWeatherOnlyEffect)) null else WidgetArtRenderer.resolveForegroundDecorBitmap(context, activeEffect, aspectRatio)
        root.findViewById<ImageView>(R.id.iv_weather_decor)?.apply {
            if (decorBmp != null) {
                setImageBitmap(decorBmp)
                visibility = View.VISIBLE
            } else {
                visibility = View.GONE
            }
        }

        val windDir = prefs.getFloat("last_wind_dir", 225f)
        val windSpeed = prefs.getFloat("last_wind_speed", 10f)
        val isWestWind = (windDir > 180f && windDir < 360f)
        val isTetScene = (activeEffect == "TET")

        val isHolidayOverlay = cfg.enableEffects && activeEffect != "NONE" && activeEffect != weatherEff && !isTetScene
        val cloudSpec = CloudEffects.resolve(
            enabled = weatherFxEnabled,
            activeEffect = activeEffect,
            weatherEff = weatherEff,
            isHolidayOverlay = isHolidayOverlay,
            cloudCover = cloudCover,
            windDirDeg = windDir,
            windSpeedKmh = windSpeed
        )
        val cloudBottomPx = (SceneEffects.lunarStripClearanceDp(actualWdp, actualHdp) * dMetrics).toInt()
        root.findViewById<View>(R.id.frame_clouds_stage)?.setPadding(0, 0, 0, cloudBottomPx)
        val activeCloudViewId = CloudEffects.activeViewId(cloudSpec)
        for (cid in CloudEffects.ALL_CLOUD_IDS) {
            root.findViewById<View>(cid)?.visibility = if (cid == activeCloudViewId) View.VISIBLE else View.GONE
        }

        val showRain = weatherFxEnabled && (activeEffect == "RAIN" || activeEffect == "THUNDER" || (activeEffect != "NONE" && isRealRain))
        val showThunder = weatherFxEnabled && (activeEffect == "THUNDER" || (activeEffect != "NONE" && weatherEff == "THUNDER"))
        val todayCal = Calendar.getInstance()
        val scene = SceneEffects.resolve(
            context, cfg.enableEffects, cfg.animate, activeEffect,
            todayCal.get(Calendar.DAY_OF_MONTH), todayCal.get(Calendar.MONTH) + 1, todayCal.get(Calendar.YEAR)
        )
        fun vis(on: Boolean) = if (on) View.VISIBLE else View.GONE
        val showMidAutumn = cfg.enableEffects && (activeEffect == "MID_AUTUMN")
        val showXmas = cfg.enableEffects && (activeEffect == "XMAS")
        val showMoonStars = weatherFxEnabled && (activeEffect == "MOON" || activeEffect == "MOON_CLOUD")

        root.findViewById<View>(R.id.pb_weather_rain)?.visibility = if (showRain) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_week_rain_splash)?.visibility = if (showRain) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_weather_thunder_flash)?.visibility = if (showThunder) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_weather_thunder)?.visibility = if (showThunder) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_weather_tet)?.visibility = vis(scene.tetDecor)
        root.findViewById<View>(R.id.pb_weather_firework)?.visibility = vis(scene.fireworks)
        root.findViewById<View>(R.id.pb_weather_firework_fg)?.visibility = vis(scene.fireworksFg)
        root.findViewById<View>(R.id.pb_tet_lights)?.visibility = vis(scene.lights)
        root.findViewById<View>(R.id.pb_tet_hangings)?.visibility = vis(scene.hangings)
        val useTeachersFlipper = scene.teachers && cfg.animate
        val useThanTaiFlipper = scene.thanTaiGif && cfg.animate
        val useWomensFlipper = scene.womens && cfg.animate
        val useVnWomenFlipper = scene.vnWomen && cfg.animate
        val useFathersFlipper = scene.fathers && cfg.animate
        val useDoanNgoFlipper = scene.doanNgo && cfg.animate
        val hideStageImg = useTeachersFlipper || useThanTaiFlipper || useWomensFlipper || useFathersFlipper || useDoanNgoFlipper
        root.findViewById<ImageView>(R.id.iv_scene_stage)?.apply {
            if (scene.sceneBitmap != null && !hideStageImg) {
                setImageBitmap(scene.sceneBitmap)
                scaleX = 1f
                scaleY = 1f
                translationX = 0f
                visibility = View.VISIBLE
            } else visibility = View.GONE
        }
        fun bindFlipper(id: Int, show: Boolean) {
            root.findViewById<android.widget.ViewFlipper>(id)?.apply {
                if (show) {
                    scaleX = 1f
                    scaleY = 1f
                    visibility = View.VISIBLE
                    if (!isFlipping) startFlipping()
                } else {
                    if (isFlipping) stopFlipping()
                    visibility = View.GONE
                }
            }
        }
        bindFlipper(R.id.vf_scene_womens, useWomensFlipper)
        bindFlipper(R.id.vf_scene_vn_women, useVnWomenFlipper)
        bindFlipper(R.id.vf_scene_fathers, useFathersFlipper)
        bindFlipper(R.id.vf_scene_teachers, useTeachersFlipper)
        bindFlipper(R.id.vf_scene_than_tai, useThanTaiFlipper)
        bindFlipper(R.id.vf_scene_doan_ngo, useDoanNgoFlipper)
        root.findViewById<View>(R.id.pb_scene_petals)?.visibility = vis(scene.petals)
        root.findViewById<View>(R.id.pb_scene_fire)?.visibility = vis(scene.fire)
        root.findViewById<View>(R.id.pb_scene_clean)?.visibility = vis(scene.clean)
        root.findViewById<View>(R.id.pb_scene_sad)?.visibility = vis(scene.sad)
        root.findViewById<View>(R.id.pb_scene_flag)?.visibility = vis(scene.flag)
        root.findViewById<View>(R.id.pb_scene_flag_29)?.visibility = vis(scene.flag29)
        root.findViewById<View>(R.id.pb_scene_flag_304)?.visibility = vis(scene.flag304)
        root.findViewById<View>(R.id.pb_scene_sparkle)?.visibility = vis(scene.sparkle)
        root.findViewById<View>(R.id.pb_scene_kitchen_gods)?.visibility = vis(scene.kitchenGods)
        root.findViewById<View>(R.id.pb_scene_bronze_drum)?.visibility = vis(scene.bronzeDrum)
        root.findViewById<View>(R.id.pb_scene_womens)?.visibility = vis(scene.womens)
        root.findViewById<View>(R.id.pb_scene_vn_women)?.visibility = vis(scene.vnWomen)
        root.findViewById<View>(R.id.pb_scene_fathers)?.visibility = vis(scene.fathers)
        root.findViewById<View>(R.id.pb_scene_mothers)?.visibility = vis(scene.mothers)
        root.findViewById<View>(R.id.pb_scene_vu_lan)?.visibility = vis(scene.vuLan)
        root.findViewById<View>(R.id.pb_scene_than_tai)?.visibility = vis(scene.thanTai)
        root.findViewById<View>(R.id.pb_scene_doan_ngo)?.visibility = vis(scene.doanNgo)
        root.findViewById<View>(R.id.pb_scene_teachers)?.visibility = vis(scene.teachers)
        root.findViewById<View>(R.id.pb_scene_valentine)?.visibility = vis(scene.valentine)
        intArrayOf(R.id.pb_tet_corner_tl, R.id.pb_tet_corner_tr, R.id.pb_tet_corner_bl, R.id.pb_tet_corner_br).forEach {
            root.findViewById<View>(it)?.visibility = vis(scene.corners)
        }
        val stagePad = SceneEffects.stagePaddingPx(
            context, actualWdp, actualHdp,
            cfg.clockSize, cfg.layoutMode, cfg.sceneAvoid, cfg.sceneSize, cfg.sceneShift, cfg.sceneShiftY
        )
        root.findViewById<View>(R.id.frame_scene_stage)?.setPadding(stagePad[0], stagePad[1], stagePad[2], stagePad[3])
        root.findViewById<View>(R.id.pb_weather_mid_autumn)?.visibility = if (showMidAutumn) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_weather_xmas)?.visibility = if (showXmas) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_weather_moon)?.visibility = if (showMoonStars) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.frame_sun)?.let { fs ->
            val sp = SunRenderer.overlayPaddingPx(context, cfg.previewWidthDp, cfg.previewHeightDp, aspectRatio)
            fs.setPadding(sp[0], sp[1], sp[2], sp[3])
        }
        root.findViewById<View>(R.id.pb_weather_sun)?.visibility = if (weatherFxEnabled && (activeEffect == "SUN" || activeEffect == "SUN_CLOUD" || activeEffect == "CLEAR")) View.VISIBLE else View.GONE

        val curTempVal = prefs.getInt("last_temp_val", 28)
        val maxTempVal = prefs.getInt("last_max_val", 32)
        val isVeryCold = curTempVal <= 12 || descStr.contains("tuyết", true) || descStr.contains("băng", true)
        val isVeryHot = curTempVal >= 34
        val showFreeze = weatherFxEnabled && (activeEffect == "FREEZE" || (activeEffect != "MELT" && !showRain && isVeryCold))
        val showHeatMelt = weatherFxEnabled && (activeEffect == "MELT" || (!showRain && !showFreeze && isVeryHot))

        intArrayOf(R.id.pb_clock_rain_umbrella, R.id.pb_clock_rain_umbrella_c, R.id.pb_clock_rain_umbrella_r).forEach { id ->
            root.findViewById<View>(id)?.visibility = if (showRain) View.VISIBLE else View.GONE
        }
        intArrayOf(R.id.pb_clock_heat_ac, R.id.pb_clock_heat_ac_c, R.id.pb_clock_heat_ac_r).forEach { id ->
            root.findViewById<View>(id)?.visibility = if (showHeatMelt) View.VISIBLE else View.GONE
        }
        intArrayOf(R.id.pb_clock_freeze, R.id.pb_clock_freeze_c, R.id.pb_clock_freeze_r).forEach { id ->
            root.findViewById<View>(id)?.visibility = if (showFreeze) View.VISIBLE else View.GONE
        }
        intArrayOf(R.id.pb_clock_heat_melt, R.id.pb_clock_heat_melt_c, R.id.pb_clock_heat_melt_r).forEach { id ->
            root.findViewById<View>(id)?.visibility = if (showHeatMelt) View.VISIBLE else View.GONE
        }
        intArrayOf(R.id.pb_clock_sleep_zzz, R.id.pb_clock_sleep_zzz_c, R.id.pb_clock_sleep_zzz_r).forEach { id ->
            root.findViewById<View>(id)?.visibility = if (weatherFxEnabled && isSleepTime) View.VISIBLE else View.GONE
        }

        val effectiveClockSize = cfg.clockSize
        val hourPattern = when (cfg.clockFormat) { "12" -> "hh"; "12N" -> "h"; else -> "HH" }
        val baseClockColor = WidgetTheme.clockColor(cfg.clockColor, style)
        val clockColor = when {
            showFreeze -> if (style.isLight) android.graphics.Color.parseColor("#0284C7") else android.graphics.Color.parseColor("#C8EEFF")
            showHeatMelt -> if (style.isLight) android.graphics.Color.parseColor("#C2410C") else android.graphics.Color.parseColor("#FDE68A")
            else -> baseClockColor
        }
        val shadowCol = WidgetTheme.parseColorSafe(cfg.textShadowColorHex, Color.argb(185, 0, 0, 0))
        fun applyShadow(tv: TextView, radius: Float = 3.6f) {
            if (cfg.textShadowEnabled) {
                tv.setShadowLayer(radius, 1f, 1.4f, shadowCol)
            } else {
                tv.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
            }
        }
        val hourIds = setOf(R.id.tc_hour, R.id.tc_hour_c, R.id.tc_hour_r)
        intArrayOf(R.id.tc_hour, R.id.tc_hour_c, R.id.tc_hour_r, R.id.tc_minute, R.id.tc_minute_c, R.id.tc_minute_r).forEach { id ->
            root.findViewById<TextClock>(id)?.apply {
                setTextColor(clockColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, effectiveClockSize)
                this.typeface = typeface
                if (id in hourIds) {
                    format12Hour = hourPattern
                    format24Hour = hourPattern
                }
            }
        }
        val shadowHourIds = setOf(R.id.tc_hour_shadow, R.id.tc_hour_shadow_c, R.id.tc_hour_shadow_r)
        intArrayOf(
            R.id.tc_hour_shadow, R.id.tc_hour_shadow_c, R.id.tc_hour_shadow_r,
            R.id.tc_minute_shadow, R.id.tc_minute_shadow_c, R.id.tc_minute_shadow_r
        ).forEach { id ->
            root.findViewById<TextClock>(id)?.apply {
                visibility = if (cfg.textShadowEnabled) View.VISIBLE else View.GONE
                setTextColor(shadowCol)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, effectiveClockSize)
                this.typeface = typeface
                if (id in shadowHourIds) {
                    format12Hour = hourPattern
                    format24Hour = hourPattern
                }
            }
        }
        val d = context.resources.displayMetrics.density
        val clockGlass = cfg.clockBg == "GLASS"
        val clockBgRes = if (clockGlass) {
            if (style.isLight) R.drawable.bg_clock_glass_light else R.drawable.bg_clock_glass_dark
        } else 0
        val padH = if (clockGlass) (effectiveClockSize * 0.24f * d).toInt() else 0
        val padV = if (clockGlass) (effectiveClockSize * 0.08f * d).toInt() else 0
        intArrayOf(R.id.zone_clock_left, R.id.zone_clock_center, R.id.zone_clock_right).forEach { id ->
            root.findViewById<View>(id)?.apply {
                setBackgroundResource(clockBgRes)
                setPadding(padH, padV, padH, padV)
            }
        }
        val isHidden = cfg.clockColon == "HIDDEN"
        val isSolid = cfg.clockColon == "SOLID"
        val colonScale = (cfg.colonSizePct / 100f).coerceIn(0.5f, 1.6f)
        val colonH = (effectiveClockSize * 0.72f * d * colonScale).toInt().coerceAtLeast((14 * d).toInt())
        val colonW = (colonH * 14f / 36f).toInt().coerceAtLeast((6 * d).toInt())
        for (id in intArrayOf(R.id.pb_colon, R.id.pb_colon_c, R.id.pb_colon_r)) {
            root.findViewById<ProgressBar>(id)?.let { pb ->
                pb.visibility = if (!isHidden && !isSolid) View.VISIBLE else View.GONE
                pb.layoutParams = pb.layoutParams.apply {
                    width = colonW
                    height = colonH
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    pb.indeterminateTintList = ColorStateList.valueOf(clockColor)
                }
            }
        }
        for (id in intArrayOf(R.id.iv_colon, R.id.iv_colon_c, R.id.iv_colon_r)) {
            root.findViewById<ImageView>(id)?.let { iv ->
                iv.visibility = if (!isHidden && isSolid) View.VISIBLE else View.GONE
                iv.layoutParams = iv.layoutParams.apply {
                    width = colonW
                    height = colonH
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    iv.imageTintList = ColorStateList.valueOf(clockColor)
                }
            }
        }

        root.findViewById<View>(R.id.layout_header_left)?.visibility = if (cfg.layoutMode == 0) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.layout_header_center)?.visibility = if (cfg.layoutMode == 1) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.layout_header_right)?.visibility = if (cfg.layoutMode == 2) View.VISIBLE else View.GONE

        val quote = LunarCalendar.pickQuote(cfg.quoteMode, holiday, dd, mm, yy)
        val holidayNameForDisplay = if (holiday.themeType == "NONE") holiday.name else ""
        val festival = if (holidayNameForDisplay.isNotEmpty()) holidayNameForDisplay else LiquidWidgetProvider.gcalEventOn(prefs, cal)
        val greeting = LiquidWidgetProvider.composeGreeting(
            LiquidWidgetProvider.buildSmartGreeting(hour, activeEffect, weatherEff, curTempVal, maxTempVal), cal, festival, accentColor, false
        )
        root.findViewById<TextView>(R.id.tv_quote)?.apply {
            if (quote.isNotEmpty()) {
                text = "“$quote”"
                val useCalligraphy = cfg.fontType == "CALLIGRAPHY" || cfg.fontType == "CALLIGRAPHY_SOFT" || (cfg.quoteMode == "RANDOM" && cfg.fontType == "DEFAULT")
                this.typeface = if (useCalligraphy) {
                    WidgetArtRenderer.loadCustomTypeface(context, if (cfg.fontType == "CALLIGRAPHY_SOFT") "CALLIGRAPHY_SOFT" else "CALLIGRAPHY")
                } else {
                    typeface
                }
                setTextSize(TypedValue.COMPLEX_UNIT_SP, (if (useCalligraphy) 12.5f else 10.5f) * cfg.textScale)
                setTextColor((mainColor and 0x00FFFFFF) or (0xE0 shl 24))
                applyShadow(this, 3.2f)
                visibility = View.VISIBLE
            } else visibility = View.GONE
        }

        val bInfo = PowerPolicy.batteryInfo(context)
        val zoneBatteryPill = root.findViewById<View>(R.id.zone_battery_pill)
        val pbBatteryCharging = root.findViewById<ProgressBar>(R.id.pb_battery_charging)
        val tvBatteryText = root.findViewById<TextView>(R.id.tv_battery_text)
        if (zoneBatteryPill != null && tvBatteryText != null) {
            if (cfg.showBattery && bInfo.percent >= 0) {
                zoneBatteryPill.visibility = View.VISIBLE
                val tempFormatted = if (bInfo.tempC > 0f) String.format(Locale.forLanguageTag("vi"), "%.1f°C", bInfo.tempC) else "--"
                when {
                    bInfo.charging -> {
                        zoneBatteryPill.setBackgroundResource(R.drawable.bg_battery_pill_charging)
                        pbBatteryCharging?.visibility = View.VISIBLE
                        tvBatteryText.text = "⚡ Đang sạc ${bInfo.percent}% · $tempFormatted"
                        tvBatteryText.setTextColor(android.graphics.Color.parseColor("#4ADE80"))
                    }
                    bInfo.percent in 0..20 -> {
                        zoneBatteryPill.setBackgroundResource(R.drawable.bg_battery_pill_low)
                        pbBatteryCharging?.visibility = View.GONE
                        tvBatteryText.text = "⚠️ Pin yếu ${bInfo.percent}% · $tempFormatted"
                        tvBatteryText.setTextColor(android.graphics.Color.parseColor("#FB7185"))
                    }
                    else -> {
                        zoneBatteryPill.setBackgroundResource(R.drawable.bg_glass_pill)
                        pbBatteryCharging?.visibility = View.GONE
                        tvBatteryText.text = "🔋 Pin ${bInfo.percent}% · $tempFormatted"
                        tvBatteryText.setTextColor((mainColor and 0x00FFFFFF) or (0xEB shl 24))
                    }
                }
            } else {
                zoneBatteryPill.visibility = View.GONE
            }
        }

        val dayOfWeek = arrayOf("", "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")[cal.get(Calendar.DAY_OF_WEEK)]
        val nextEv = if (cfg.countdownMode != "OFF") LunarCalendar.getNextEvent(dd, mm, yy) { c -> LiquidWidgetProvider.gcalEventOn(prefs, c) } else null
        val countdownStr = nextEv?.let { LunarCalendar.countdownText(it.first, it.second) } ?: ""
        val solarBase = "$dayOfWeek, $dd tháng $mm, $yy"
        val solarStr = if (cfg.countdownMode == "SOLAR" && countdownStr.isNotEmpty()) "$solarBase · $countdownStr" else solarBase
        val solarBitmapStr = if (cfg.countdownMode == "SOLAR" && countdownStr.isNotEmpty()) "$solarBase\n$countdownStr" else solarBase
        val baseLunarStr = lunarToday.third

        val gcalEvent = LiquidWidgetProvider.gcalEventOn(prefs, cal)
        val folkEvent = LunarCalendar.getFolkBuddhistObservance(dd, mm, yy)
        val lunarCountdown = if (cfg.countdownMode == "LUNAR") countdownStr else ""
        val displayLunarOrHoliday = LunarCalendar.formatLunarDisplay(
            baseLunarStr = baseLunarStr,
            holidayName = holidayNameForDisplay,
            gcalEvent = gcalEvent,
            folkBuddhistEvent = folkEvent,
            countdownStr = lunarCountdown
        )
        val compactLunarOrHoliday = displayLunarOrHoliday.replace("\n", " · ")
        val tempStr = prefs.getString("last_temp", "28°") ?: "28°"
        val cityStr = cfg.overrideCity ?: (prefs.getString("last_city", "🏙️ TP. Hồ Chí Minh") ?: "🏙️ TP. Hồ Chí Minh")
        val rangeStr = prefs.getString("last_range", "↑32° ↓24°") ?: "↑32° ↓24°"

        root.findViewById<TextView>(R.id.tv_greeting)?.apply {
            text = greeting
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f * cfg.textScale)
            setTextColor(mainColor)
            this.typeface = typeface
            applyShadow(this, 3.8f)
        }
        root.findViewById<TextView>(R.id.tv_top_weather)?.apply {
            text = LiquidWidgetProvider.buildTopWeatherLabel(weatherEff, tempStr, descStr)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f * cfg.textScale)
            setTextColor(mainColor)
            this.typeface = typeface
            applyShadow(this, 2.8f)
            visibility = if (isEventScene) View.VISIBLE else View.GONE
        }

        val isWeatherSyncing = WeatherWorker.isSyncing(prefs)
        root.findViewById<View>(R.id.frame_refresh_btn)?.setBackgroundResource(
            if (isWeatherSyncing) R.drawable.bg_refresh_pill_active else R.drawable.bg_glass_pill
        )
        root.findViewById<TextView>(R.id.tv_refresh)?.apply {
            setTextColor(mainColor)
            visibility = if (isWeatherSyncing) View.GONE else View.VISIBLE
        }
        root.findViewById<ProgressBar>(R.id.pb_refresh_spin)?.apply {
            visibility = if (isWeatherSyncing) View.VISIBLE else View.GONE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                indeterminateTintList = ColorStateList.valueOf(mainColor)
            }
        }

        root.findViewById<ImageView>(R.id.iv_solar_custom)?.setImageBitmap(
            WidgetArtRenderer.drawTextBitmap(context, solarBitmapStr, 12.5f * cfg.textScale, mainColor, typeface, cfg.textShadowEnabled, shadowCol)
        )
        root.findViewById<ImageView>(R.id.iv_lunar_custom)?.setImageBitmap(
            WidgetArtRenderer.drawTextBitmap(context, displayLunarOrHoliday, 12f * cfg.textScale * (cfg.lunarScale / 100f), accentColor, typeface, cfg.textShadowEnabled, shadowCol)
        )

        // Dải hoa sen + nước trôi vào ngày 14, 15, 28, 29, (30/cận Mùng 1) & Mùng 1 Âm lịch; hoặc khi xem trước LOTUS
        val isMajorFestival = holiday.themeType != "NONE" ||
            activeEffect in setOf(
                "TET", "MID_AUTUMN", "NATIONAL", "NATIONAL_29", "UNCLE_HO",
                "NEW_YEAR", "XMAS", "KITCHEN_GODS", "BRONZE_DRUM",
                "WOMENS_INTL", "VN_WOMEN", "FATHERS_DAY", "MOTHERS_DAY",
                "VU_LAN", "THAN_TAI", "DOAN_NGO", "TEACHERS_DAY", "VALENTINE"
            ) ||
            gcalEvent.isNotEmpty()
        val showLunarWaterLily = weatherFxEnabled &&
            cfg.animate &&
            ((activeEffect == "LOTUS") || (LunarCalendar.isLotusWaterLilyDay(dd, mm, yy) && !isMajorFestival))
        root.findViewById<View>(R.id.pb_lunar_water_lily)?.visibility =
            if (showLunarWaterLily && isWestWind) View.VISIBLE else View.GONE
        root.findViewById<View>(R.id.pb_lunar_water_lily_rtl)?.visibility =
            if (showLunarWaterLily && !isWestWind) View.VISIBLE else View.GONE
        val hasCustomStrip = (activeEffect != "LOTUS" || style.isLight) &&
            (!cfg.lunarStripColorHex.equals("AUTO", true) || !cfg.glassBorderColorHex.equals("AUTO", true))
        root.findViewById<ImageView>(R.id.iv_lunar_strip_bg)?.apply {
            if (hasCustomStrip) {
                setImageBitmap(WidgetArtRenderer.drawLunarStripBgBitmap(720, 120, cfg.lunarStripColorHex, cfg.glassBorderColorHex, style.isLight))
                visibility = View.VISIBLE
            } else {
                visibility = View.GONE
            }
        }
        root.findViewById<View>(R.id.zone_week_calendar)?.setBackgroundResource(
            if (hasCustomStrip || (showLunarWaterLily && !style.isLight)) 0 else R.drawable.bg_glass_pill
        )
        val showLunarSnowCap = (cfg.enableEffects && activeEffect == "XMAS") || (weatherFxEnabled && (
            activeEffect == "FREEZE" ||
            curTempVal <= 8 ||
            descStr.contains("tuyết", true)
        ))
        root.findViewById<ImageView>(R.id.iv_lunar_snow_cap)?.apply {
            if (showLunarSnowCap) {
                setImageBitmap(WidgetArtRenderer.drawLunarSnowCapBitmap(720, 96, style.isLight))
                visibility = View.VISIBLE
            } else {
                visibility = View.GONE
            }
        }

        val sideWeatherVis = if (isEventScene) View.GONE else View.VISIBLE
        root.findViewById<ImageView>(R.id.iv_temp_custom)?.apply {
            setImageBitmap(WidgetArtRenderer.drawTextBitmap(context, tempStr, 31f * cfg.textScale, mainColor, typeface, cfg.textShadowEnabled, shadowCol))
            visibility = sideWeatherVis
        }

        fun bindTv(id: Int, txt: String, sp: Float, col: Int, vis: Int = View.VISIBLE) {
            root.findViewById<TextView>(id)?.apply {
                text = txt
                setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * cfg.textScale)
                setTextColor(col)
                this.typeface = typeface
                applyShadow(this, 3.2f)
                visibility = vis
            }
        }

        bindTv(R.id.tv_weather_desc, descStr, 12f, mainColor, sideWeatherVis)
        bindTv(R.id.tv_city, cityStr, 11f, mainColor, sideWeatherVis)
        bindTv(R.id.tv_temp_range, rangeStr, 11f, mainColor, sideWeatherVis)
        val subCenterText = if (isEventScene) "$solarStr · $compactLunarOrHoliday" else "$solarStr · $compactLunarOrHoliday · $tempStr $descStr"
        bindTv(R.id.tv_sub_center, subCenterText, 11.5f, mainColor)
        bindTv(R.id.tv_weather_left_r, "$tempStr · $descStr · $cityStr", 12f, mainColor, sideWeatherVis)
        bindTv(R.id.tv_solar_left_r, solarStr, 11.5f, mainColor)
        bindTv(R.id.tv_lunar_left_r, displayLunarOrHoliday, 11f, accentColor)
        bindTv(R.id.tv_range_right_r, rangeStr, 11f, mainColor, sideWeatherVis)

        val weekCal = Calendar.getInstance()
        val currentDow = weekCal.get(Calendar.DAY_OF_WEEK)
        val offsetToMon = if (currentDow == Calendar.SUNDAY) -6 else Calendar.MONDAY - currentDow
        val todayIndexInWeek = if (currentDow == Calendar.SUNDAY) 6 else currentDow - Calendar.MONDAY
        weekCal.add(Calendar.DAY_OF_MONTH, offsetToMon)

        val dayIds = intArrayOf(R.id.day_0, R.id.day_1, R.id.day_2, R.id.day_3, R.id.day_4, R.id.day_5, R.id.day_6)
        val labels = arrayOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

        for (i in 0..6) {
            val d = weekCal.get(Calendar.DAY_OF_MONTH)
            val m = weekCal.get(Calendar.MONTH) + 1
            val y = weekCal.get(Calendar.YEAR)
            val lunar = LunarCalendar.getLunarInfo(d, m, y)

            val nextCal = (weekCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            val nextLunar = LunarCalendar.getLunarInfo(nextCal.get(Calendar.DAY_OF_MONTH), nextCal.get(Calendar.MONTH) + 1, nextCal.get(Calendar.YEAR))
            val isGoldDotDay = (lunar.first == 14 || lunar.first == 15 || lunar.first == 1 || nextLunar.first == 1)
            val dayHoliday = LunarCalendar.getVietnameseHoliday(d, m, y)
            val gcalDayKey = String.format(Locale.US, "gcal_vn_%04d%02d%02d", y, m, d)
            val isMajorDayHoliday = dayHoliday.themeType == "TET" || dayHoliday.themeType == "NATIONAL" || dayHoliday.themeType == "NATIONAL_29" || dayHoliday.themeType == "NEW_YEAR" || !prefs.getString(gcalDayKey, null).isNullOrBlank()

            val baseText = "${labels[i]}\n$d\n${lunar.first}/${lunar.second}"
            root.findViewById<TextView>(dayIds[i])?.apply {
                if (isGoldDotDay) {
                    val fullText = "$baseText●"
                    val spannable = SpannableString(fullText)
                    val dotStart = fullText.length - 1
                    spannable.setSpan(ForegroundColorSpan(if (style.isLight) Color.parseColor("#B45309") else Color.parseColor("#FDE047")), dotStart, fullText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    spannable.setSpan(RelativeSizeSpan(1.12f), dotStart, fullText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    text = spannable
                } else {
                    text = baseText
                }
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f * cfg.textScale)
                this.typeface = typeface
                applyShadow(this, 2.8f)
                if (i == todayIndexInWeek) {
                    setBackgroundResource(R.drawable.bg_today_glass_pill)
                    setTextColor(accentColor)
                } else {
                    setBackgroundResource(0)
                    val isRedDay = (i == 6) || isMajorDayHoliday
                    setTextColor(if (isRedDay) style.redDayColor else mainColor)
                }
            }
            weekCal.add(Calendar.DAY_OF_MONTH, 1)
        }

        root.findViewById<View>(R.id.zone_forecast_strip)?.setBackgroundResource(
            if (style.isLight) R.drawable.bg_recessed_strip_light else R.drawable.bg_recessed_strip_dark
        )
        val fcIds = intArrayOf(R.id.fc_0, R.id.fc_1, R.id.fc_2, R.id.fc_3, R.id.fc_4, R.id.fc_5, R.id.fc_6)
        for (i in 0..6) {
            val colHeader = if (i == 0) "Nay" else labels[(todayIndexInWeek + i) % 7]
            val raw = prefs.getString("fc_$i", "⛅\n--°\n--°")
            val content = "$colHeader\n$raw"
            root.findViewById<TextView>(fcIds[i])?.apply {
                text = content
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f * cfg.textScale)
                setTextColor(if (i == 0) accentColor else mainColor)
                this.typeface = typeface
                applyShadow(this, 2.6f)
            }
        }
        root.findViewById<ImageView>(R.id.iv_city_skyline)?.apply {
            if (!suppressWeatherOnBg) {
                setImageBitmap(
                    WidgetArtRenderer.drawCitySkylineBitmap(
                        widthPx = (cfg.previewWidthDp * 2).coerceIn(480, 960),
                        heightPx = 192,
                        isNight = isNight,
                        isLightTheme = style.isLight,
                        currentMin = currentMin,
                        sunriseMin = sunriseMin,
                        sunsetMin = sunsetMin,
                        weatherEffect = "NONE",
                        widgetAspectRatio = aspectRatio
                    )
                )
                visibility = View.VISIBLE
            } else {
                visibility = View.GONE
            }
        }
        root.findViewById<View>(R.id.pb_city_rain)?.visibility = View.GONE
        if (!cfg.animate) {
            pausePreviewAnimations(root)
            if (!hasCustomStrip) {
                root.findViewById<View>(R.id.zone_week_calendar)?.setBackgroundResource(R.drawable.bg_glass_pill)
            }
        }
    }

    /** Dừng toàn bộ hiệu ứng & ViewFlipper khi ứng dụng chạy nền hoặc tắt màn hình để tránh hao pin / nóng máy. */
    fun pausePreviewAnimations(root: View) {
        SceneEffects.ANIMATED_IDS.forEach { id ->
            val v = root.findViewById<View>(id)
            if (v is android.widget.ViewFlipper && v.isFlipping) v.stopFlipping()
            v?.visibility = View.GONE
        }
        root.findViewById<View>(R.id.pb_lunar_water_lily)?.visibility = View.GONE
        root.findViewById<View>(R.id.pb_lunar_water_lily_rtl)?.visibility = View.GONE
        root.findViewById<View>(R.id.pb_glass_shimmer)?.visibility = View.GONE
        root.findViewById<View>(R.id.pb_city_rain)?.visibility = View.GONE
        root.findViewById<View>(R.id.pb_battery_charging)?.visibility = View.GONE
    }
}
