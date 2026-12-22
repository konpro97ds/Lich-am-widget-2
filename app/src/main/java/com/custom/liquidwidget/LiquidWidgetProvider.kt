package com.custom.liquidwidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class LiquidWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, LiquidWidgetProvider::class.java))

        when (intent.action) {
            Intent.ACTION_SCREEN_OFF,
            "com.custom.liquidwidget.FREEZE_ANIMATIONS" -> {
                if (intent.action == Intent.ACTION_SCREEN_OFF) {
                    PowerPolicy.isScreenOff = true
                    cancelPeriodicRefresh(context)
                }
                if (intent.action == "com.custom.liquidwidget.FREEZE_ANIMATIONS") {
                    PowerPolicy.isAppForeground = true
                    cancelPeriodicRefresh(context)
                }
                for (id in ids) updateAppWidget(context, manager, id)
            }
            "com.custom.liquidwidget.UNFREEZE_ANIMATIONS",
            "com.custom.liquidwidget.PLAY_EFFECT",
            Intent.ACTION_USER_PRESENT,
            Intent.ACTION_SCREEN_ON,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "com.custom.liquidwidget.TICK_CLOCK" -> {
                val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                if (intent.action == "com.custom.liquidwidget.TICK_CLOCK" && (!pm.isInteractive || PowerPolicy.isScreenOff)) {
                    // Màn hình đang tắt -> bỏ qua hoàn toàn để không hao pin / nóng máy
                    return
                }
                if (intent.action == Intent.ACTION_SCREEN_ON) {
                    PowerPolicy.isScreenOff = false
                    lastUnlockUpdateMs = System.currentTimeMillis()
                }
                if (intent.action == Intent.ACTION_USER_PRESENT) {
                    PowerPolicy.isScreenOff = false
                    val now = System.currentTimeMillis()
                    // Tránh dựng lại widget 2 lần liên tiếp ngay khi bật màn hình rồi mở khóa (< 4s)
                    if (now - lastUnlockUpdateMs < 4_000L) return
                    lastUnlockUpdateMs = now
                }
                if (intent.action == "com.custom.liquidwidget.UNFREEZE_ANIMATIONS") PowerPolicy.isAppForeground = false
                for (id in ids) updateAppWidget(context, manager, id)
                ensurePeriodicWeatherSync(context)
                if (pm.isInteractive && !PowerPolicy.isScreenOff) {
                    schedulePeriodicRefresh(context)
                }
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
        ensurePeriodicWeatherSync(context)
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        if (System.currentTimeMillis() - prefs.getLong("weather_updated_at", 0L) > 30 * 60_000L) {
            WeatherWorker.enqueue(context, forceLocation = false, showSpinner = false)
        }
        schedulePeriodicRefresh(context)
    }

    companion object {
        @Volatile
        private var lastUnlockUpdateMs: Long = 0L

        private fun buildClockPendingIntent(context: Context): PendingIntent {
            val clockPackages = listOf(
                "com.coloros.alarmclock", "com.oplus.alarmclock", "com.oneplus.deskclock",
                "com.google.android.deskclock", "com.android.deskclock", "com.sec.android.app.clockpackage"
            )
            for (pkg in clockPackages) {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    return PendingIntent.getActivity(context, 11, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                }
            }
            val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            return PendingIntent.getActivity(context, 11, alarmIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun buildCalendarPendingIntent(context: Context): PendingIntent {
            val calPackages = listOf(
                "com.coloros.calendar", "com.oplus.calendar", "com.google.android.calendar",
                "com.samsung.android.calendar", "com.android.calendar"
            )
            for (pkg in calPackages) {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    return PendingIntent.getActivity(context, 12, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                }
            }
            val catIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (catIntent.resolveActivity(context.packageManager) != null) {
                return PendingIntent.getActivity(context, 12, catIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
            ContentUris.appendId(builder, System.currentTimeMillis())
            val calIntent = Intent(Intent.ACTION_VIEW).setData(builder.build()).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            return PendingIntent.getActivity(context, 12, calIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun buildWeatherPendingIntent(context: Context): PendingIntent {
            val weatherPackages = listOf(
                "com.coloros.weather2", "com.coloros.weather", "com.oplus.weather",
                "com.heytap.weather", "com.google.android.apps.weather", "com.miui.weather2", "com.sec.android.daemonapp"
            )
            for (pkg in weatherPackages) {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    return PendingIntent.getActivity(context, 13, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                }
            }
            val catIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_WEATHER).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (catIntent.resolveActivity(context.packageManager) != null) {
                return PendingIntent.getActivity(context, 13, catIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            }
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=thoi+tiet")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            return PendingIntent.getActivity(context, 13, webIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        /**
         * Dòng 1: lời chào + thứ/ngày. Dòng 2 (nếu có): tên ngày lễ / lễ hội, chữ to hơn và màu nhấn.
         */
        fun composeGreeting(base: String, cal: Calendar, festival: String, accentColor: Int, showDate: Boolean = true): CharSequence {
            val dow = arrayOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")[cal.get(Calendar.DAY_OF_WEEK) - 1]
            val date = String.format(Locale.US, "%s %02d/%02d", dow, cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1)
            val line1 = if (showDate) "$base · $date" else base
            if (festival.isBlank()) return line1
            val sb = android.text.SpannableStringBuilder(line1).append("\n")
            val start = sb.length
            sb.append(festival)
            sb.setSpan(android.text.style.ForegroundColorSpan(accentColor), start, sb.length, android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(android.text.style.RelativeSizeSpan(1.12f), start, sb.length, android.text.Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            return sb
        }

        fun buildSmartGreeting(hour: Int, activeEffect: String, weatherEff: String, curTemp: Int, maxTemp: Int): String {
            val isSleepTime = (hour >= 22 || hour < 5)
            if (isSleepTime) {
                return when {
                    activeEffect == "THUNDER" || weatherEff == "THUNDER" ->
                        "Chúc ngủ ngon 💤 · Mưa bão lớn, hạn chế ra ngoài ⚙"
                    activeEffect == "RAIN" || weatherEff == "RAIN" ->
                        "Chúc ngủ ngon 💤 · Ngoài trời đang mưa, nhớ đóng kín cửa ⚙"
                    else ->
                        "Chúc ngủ ngon 💤 · Nghỉ ngơi sớm nhé ⚙"
                }
            }
            val baseGreeting = when (hour) {
                in 5..10 -> "Chào buổi sáng"
                in 11..13 -> "Chào buổi trưa"
                in 14..17 -> "Chào buổi chiều"
                else -> "Chào buổi tối"
            }
            val weatherAdvice = when {
                activeEffect == "THUNDER" || weatherEff == "THUNDER" ->
                    "Mưa bão lớn, hạn chế ra ngoài khi không cần thiết"
                activeEffect == "RAIN" || weatherEff == "RAIN" ->
                    "Trời đang mưa, nhớ mang theo ô khi ra ngoài nhé"
                activeEffect == "FREEZE" || curTemp <= 12 ->
                    "Trời rét đậm ${curTemp}°C, nhớ mặc ấm khi ra ngoài nhé"
                activeEffect == "MELT" || curTemp >= 34 || maxTemp >= 35 ->
                    "Trời nắng gắt ${maxOf(curTemp, maxTemp)}°C, nhớ che chắn & uống đủ nước"
                else -> ""
            }
            return if (weatherAdvice.isNotEmpty()) "$baseGreeting · $weatherAdvice ⚙" else "$baseGreeting ⚙"
        }

        /** Sự kiện tùy chỉnh (Âm/Dương) & Google Calendar đúng NGÀY được hỏi; rỗng nếu không có. */
        fun gcalEventOn(prefs: android.content.SharedPreferences, cal: Calendar): String {
            val yy = cal.get(Calendar.YEAR)
            val mm = cal.get(Calendar.MONTH) + 1
            val dd = cal.get(Calendar.DAY_OF_MONTH)
            val custom = CustomEventStore.eventSummaryOn(prefs, dd, mm, yy)
            val key = String.format(Locale.US, "gcal_vn_%04d%02d%02d", yy, mm, dd)
            val gcal = prefs.getString(key, null)?.trim().orEmpty()
            return when {
                custom.isNotEmpty() && gcal.isNotEmpty() && !custom.equals(gcal, ignoreCase = true) -> "$custom · $gcal"
                custom.isNotEmpty() -> custom
                else -> gcal
            }
        }

        fun resolveGoogleCalendarEvent(prefs: android.content.SharedPreferences, cal: Calendar): String {
            val todayEvent = gcalEventOn(prefs, cal)
            if (todayEvent.isNotEmpty()) return todayEvent

            val checkCal = cal.clone() as Calendar
            for (offset in 1..14) {
                checkCal.add(Calendar.DAY_OF_MONTH, 1)
                val ev = gcalEventOn(prefs, checkCal)
                if (ev.isNotEmpty()) return "Còn $offset ngày: $ev"
            }
            return ""
        }

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_liquid)
            val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)

            val opts = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val isLand = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            val rawW = if (isLand) opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320) else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320)
            val rawH = if (isLand) opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 200) else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 220)
            val minW = rawW.coerceAtLeast(180)
            val minH = rawH.coerceAtLeast(110)
            val aspectRatio = (minW.toFloat() / minH.toFloat()).coerceIn(0.55f, 4.5f)

            val fitFactor = minOf(minW / 320f, minH / 220f).coerceIn(0.72f, 1.08f)
            val clockSize = (prefs.getInt("clock_size", 46).toFloat() * fitFactor).coerceIn(24f, 64f)
            val textScale = ((prefs.getInt("text_scale", 95) / 100f) * fitFactor.coerceAtMost(1.0f)).coerceIn(0.70f, 1.30f)
            val bgAlpha = prefs.getInt("bg_alpha", 48)
            val bgColorHex = prefs.getString("bg_color", "#0F172A") ?: "#0F172A"
            val textColorHex = prefs.getString("text_color", "AUTO") ?: "AUTO"
            val accentColorHex = prefs.getString("accent_color", "#FFD54F") ?: "#FFD54F"
            val lunarStripColorHex = prefs.getString("lunar_strip_color", "AUTO") ?: "AUTO"
            val glassBorderColorHex = prefs.getString("glass_border_color", "AUTO") ?: "AUTO"
            val textShadowEnabled = prefs.getBoolean("text_shadow_enabled", true)
            val textShadowColorHex = prefs.getString("text_shadow_color", "#B3000000") ?: "#B3000000"
            val shadowColorInt = WidgetTheme.parseColorSafe(textShadowColorHex, Color.argb(185, 0, 0, 0))
            val layoutMode = prefs.getInt("layout_mode", 0)
            val fontType = prefs.getString("font_type", "DEFAULT") ?: "DEFAULT"
            val enableEffects = prefs.getBoolean("enable_effects", true)
            val testEffectMode = prefs.getString("test_effect", "AUTO") ?: "AUTO"

            val typeface = WidgetArtRenderer.loadCustomTypeface(context, fontType)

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
            val descStr = prefs.getString("last_desc", "Đang tải...") ?: "Đang tải..."

            val weatherEff = detectWeatherEffect(descStr, isNight)
            val isRealRain = (weatherEff == "RAIN" || weatherEff == "THUNDER")
            val cloudCover = prefs.getInt("last_cloud_cover", -1)

            val advanceTheme = LunarCalendar.getEventThemeWithAdvance(dd, mm, yy)
            val activeEffect = if (!enableEffects) "NONE"
            else if (testEffectMode != "AUTO") testEffectMode
            else if (advanceTheme != "NONE") advanceTheme
            else weatherEff

            // Giao diện sáng / tối + độ mờ kính
            val styleKey = prefs.getString("widget_style", "LIQUID") ?: "LIQUID"
            val themeMode = when (styleKey) {
                "LIGHT" -> "LIGHT"
                "DARK", "CLEAR" -> "DARK"
                else -> prefs.getString("widget_theme", "AUTO") ?: "AUTO"
            }
            val frostPct = if (styleKey == "CLEAR") 0 else prefs.getInt("frost", 55)
            val alphaPct = when (styleKey) { "CLEAR" -> 10; "LIGHT" -> maxOf(bgAlpha, 55); else -> bgAlpha }
            val style = WidgetTheme.resolve(context, themeMode, activeEffect, bgColorHex, alphaPct, textColorHex, accentColorHex)
            val mainColor = style.mainColor
            val accentColor = style.accentColor

            val powerMode = prefs.getString("power_mode", "AUTO") ?: "AUTO"
            val lowQuality = DevicePerfProfile.shouldThrottle(context, powerMode)
            val bgTargetW = if (lowQuality) (minW * 1.35f).toInt().coerceIn(320, 520) else (minW * 1.7f).toInt().coerceIn(420, 720)
            val rawCustomBgBmp = BackgroundPresets.resolveBitmap(context, prefs, aspectRatio, targetW = bgTargetW)
            val customBgBmp = rawCustomBgBmp?.let { src ->
                val clipped = WidgetArtRenderer.clipBitmapToWidgetCorners(src)
                if (clipped !== src) src.recycle()
                clipped
            }
            val hideWeatherOnBg = prefs.getBoolean("custom_bg_hide_weather_fx", false)
            val suppressWeatherOnBg = (customBgBmp != null) && hideWeatherOnBg
            if (customBgBmp != null) {
                views.setImageViewBitmap(R.id.iv_custom_bg, customBgBmp)
                views.setViewVisibility(R.id.iv_custom_bg, View.VISIBLE)
                views.setViewVisibility(R.id.iv_glass_bg, View.GONE)
            } else {
                views.setViewVisibility(R.id.iv_custom_bg, View.GONE)
                views.setImageViewBitmap(
                    R.id.iv_glass_bg,
                    WidgetArtRenderer.drawLiquidGlassBaseBitmap(
                        hexColor = style.bgHex,
                        alphaPercent = style.bgAlpha,
                        aspectRatio = aspectRatio,
                        light = style.isLight,
                        frostPercent = frostPct,
                        borderColorHex = glassBorderColorHex,
                        maxHeightPx = DevicePerfProfile.maxGlassHeightPx(context, powerMode),
                        lowQuality = lowQuality
                    )
                )
                views.setViewVisibility(R.id.iv_glass_bg, View.VISIBLE)
            }
            val animate = PowerPolicy.animationsAllowed(context, prefs)
            val bgModePref = prefs.getString("custom_bg_mode", BackgroundPresets.MODE_DEFAULT) ?: BackgroundPresets.MODE_DEFAULT
            val bgPresetPref = prefs.getString("custom_bg_preset", "VN_MAP_NIGHT") ?: "VN_MAP_NIGHT"
            val bgGpsDotOn = prefs.getBoolean("custom_bg_gps_dot", true)
            val showVnMapDot = customBgBmp != null &&
                bgModePref == BackgroundPresets.MODE_PRESET &&
                (bgPresetPref == "VN_MAP_NIGHT" || bgPresetPref == "VN_MAP_DAY") &&
                bgGpsDotOn &&
                animate &&
                enableEffects
            if (showVnMapDot) {
                val mapW = bgTargetW.coerceIn(240, 960)
                val mapH = (mapW / aspectRatio.coerceIn(0.6f, 4.2f)).toInt().coerceIn(140, 720)
                val mapLat = prefs.getFloat("lat", 10.8231f).toDouble()
                val mapLon = prefs.getFloat("lon", 106.6297f).toDouble()
                val dotNorm = VietnamMapRenderer.computeGpsDotNormalized(mapW, mapH, mapLat, mapLon)
                if (dotNorm != null) {
                    val densityPx = context.resources.displayMetrics.density
                    val innerWdp = (minW - 8).coerceAtLeast(160).toFloat()
                    val innerHdp = (minH - 8).coerceAtLeast(96).toFloat()
                    val maxPadL = ((innerWdp - 48f).coerceAtLeast(0f) * densityPx).toInt()
                    val maxPadT = ((innerHdp - 48f).coerceAtLeast(0f) * densityPx).toInt()
                    val padL = ((dotNorm.first * innerWdp - 24f) * densityPx).toInt().coerceIn(0, maxPadL)
                    val padT = ((dotNorm.second * innerHdp - 24f) * densityPx).toInt().coerceIn(0, maxPadT)
                    views.setViewPadding(R.id.frame_vn_map_dot, padL, padT, 0, 0)
                    views.setViewVisibility(R.id.pb_vn_map_dot, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.pb_vn_map_dot, View.GONE)
                }
            } else {
                views.setViewVisibility(R.id.pb_vn_map_dot, View.GONE)
            }
            val glassShimmer = prefs.getBoolean("glass_shimmer", true)
            val showShimmer = enableEffects && glassShimmer && !suppressWeatherOnBg && DevicePerfProfile.allowGlassShimmer(context, powerMode)
            views.setViewVisibility(R.id.pb_glass_shimmer, if (showShimmer) View.VISIBLE else View.GONE)

            val weatherFxEnabled = enableEffects && !suppressWeatherOnBg
            val isWeatherOnlyEffect = activeEffect in setOf(
                "CLEAR", "SUN", "SUN_CLOUD", "CLOUD", "RAIN", "THUNDER",
                "MOON", "MOON_CLOUD", "FREEZE", "MELT", "LOTUS"
            )
            val skipOpaqueSkyArtOnBg = customBgBmp != null && (suppressWeatherOnBg && isWeatherOnlyEffect || (!suppressWeatherOnBg && activeEffect in setOf("CLOUD", "RAIN", "THUNDER")))
            val rawArtBmp = if (!enableEffects || skipOpaqueSkyArtOnBg) null else WidgetArtRenderer.resolveArtBitmap(context, activeEffect, lunarToday.first, aspectRatio, weatherEff, yy)
            val clippedArtBmp = rawArtBmp?.let { WidgetArtRenderer.clipBitmapToWidgetCorners(it) }
            val isHolidayOverlay = enableEffects && activeEffect != "NONE" && activeEffect != weatherEff && activeEffect != "TET"
            val showRain = weatherFxEnabled && (activeEffect == "RAIN" || activeEffect == "THUNDER" || (activeEffect != "NONE" && isRealRain))
            val showThunder = weatherFxEnabled && (activeEffect == "THUNDER" || (activeEffect != "NONE" && weatherEff == "THUNDER"))
            val scene = SceneEffects.resolve(context, enableEffects, animate, activeEffect, dd, mm, yy)
            val showMidAutumn = enableEffects && (activeEffect == "MID_AUTUMN")
            val showXmas = enableEffects && (activeEffect == "XMAS")
            val showMoonStars = weatherFxEnabled && (activeEffect == "MOON" || activeEffect == "MOON_CLOUD")

            val isEventScene = SceneEffects.isEventEffect(enableEffects, activeEffect)
            if (clippedArtBmp != null) {
                val artAlpha = when {
                    customBgBmp != null && isWeatherOnlyEffect -> 150
                    activeEffect == "MOON_CLOUD" -> 175
                    activeEffect == "CLOUD" -> 205
                    activeEffect == "SUN_CLOUD" -> 195
                    activeEffect == "MOON" -> 215
                    isEventScene -> 248
                    else -> 245
                }
                if (isEventScene) {
                    views.setViewVisibility(R.id.iv_weather_art, View.GONE)
                    views.setImageViewBitmap(R.id.iv_event_art_fg, clippedArtBmp)
                    views.setInt(R.id.iv_event_art_fg, "setImageAlpha", artAlpha)
                    views.setViewVisibility(R.id.iv_event_art_fg, View.VISIBLE)
                } else {
                    views.setViewVisibility(R.id.iv_event_art_fg, View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_art, clippedArtBmp)
                    views.setInt(R.id.iv_weather_art, "setImageAlpha", artAlpha)
                    views.setViewVisibility(R.id.iv_weather_art, View.VISIBLE)
                }
            } else {
                views.setViewVisibility(R.id.iv_weather_art, View.GONE)
                views.setViewVisibility(R.id.iv_event_art_fg, View.GONE)
            }

            val decorBmp = if (!enableEffects || (suppressWeatherOnBg && isWeatherOnlyEffect)) null else WidgetArtRenderer.resolveForegroundDecorBitmap(context, activeEffect, aspectRatio)
            if (decorBmp != null) {
                views.setImageViewBitmap(R.id.iv_weather_decor, decorBmp)
                views.setViewVisibility(R.id.iv_weather_decor, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.iv_weather_decor, View.GONE)
            }

            val windDir = prefs.getFloat("last_wind_dir", 225f)
            val windSpeed = prefs.getFloat("last_wind_speed", 10f)
            val isWestWind = (windDir > 180f && windDir < 360f)
            val isTetScene = (activeEffect == "TET")

            val cloudSpec = CloudEffects.resolve(
                enabled = weatherFxEnabled,
                activeEffect = activeEffect,
                weatherEff = weatherEff,
                isHolidayOverlay = isHolidayOverlay,
                cloudCover = cloudCover,
                windDirDeg = windDir,
                windSpeedKmh = windSpeed
            )
            val activeCloudViewId = CloudEffects.activeViewId(cloudSpec)
            val dPx = context.resources.displayMetrics.density
            val cloudBottomPx = (SceneEffects.lunarStripClearanceDp(minW, minH) * dPx).toInt()
            views.setViewPadding(R.id.frame_clouds_stage, 0, 0, 0, cloudBottomPx)
            for (cid in CloudEffects.ALL_CLOUD_IDS) {
                views.setViewVisibility(cid, if (cid == activeCloudViewId) View.VISIBLE else View.GONE)
            }
            val showSun = weatherFxEnabled && !isTetScene && (activeEffect == "SUN" || activeEffect == "SUN_CLOUD" || activeEffect == "CLEAR")
            views.setViewVisibility(R.id.pb_weather_sun, if (showSun) View.VISIBLE else View.GONE)
            if (showSun) {
                val sp = SunRenderer.overlayPaddingPx(context, minW, minH, aspectRatio)
                views.setViewPadding(R.id.frame_sun, sp[0], sp[1], sp[2], sp[3])
            }

            fun vis(on: Boolean) = if (on) View.VISIBLE else View.GONE
            views.setViewVisibility(R.id.pb_weather_firework, vis(scene.fireworks))
            views.setViewVisibility(R.id.pb_weather_firework_fg, vis(scene.fireworksFg))
            views.setViewVisibility(R.id.pb_weather_rain, if (showRain) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_week_rain_splash, if (showRain) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_weather_thunder_flash, if (showThunder) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_weather_thunder, if (showThunder) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_weather_tet, vis(scene.tetDecor))
            views.setViewVisibility(R.id.pb_tet_lights, vis(scene.lights))
            views.setViewVisibility(R.id.pb_tet_hangings, vis(scene.hangings))
            val sceneSizePct = prefs.getInt("scene_size", 100).coerceIn(50, 150)
            val useTeachersFlipper = scene.teachers && animate
            val useThanTaiFlipper = scene.thanTaiGif && animate
            val useWomensFlipper = scene.womens && animate
            val useVnWomenFlipper = scene.vnWomen && animate
            val useFathersFlipper = scene.fathers && animate
            val useDoanNgoFlipper = scene.doanNgo && animate
            val hideStageImg = useTeachersFlipper || useThanTaiFlipper || useWomensFlipper || useFathersFlipper || useDoanNgoFlipper
            if (scene.sceneBitmap != null && !hideStageImg) {
                val bmp = SceneEffects.zoomStageBitmap(scene.sceneBitmap, sceneSizePct)
                views.setImageViewBitmap(R.id.iv_scene_stage, bmp)
                views.setViewVisibility(R.id.iv_scene_stage, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.iv_scene_stage, View.GONE)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setViewLayoutMargin(R.id.frame_scene_stage, RemoteViews.MARGIN_LEFT, 0f, TypedValue.COMPLEX_UNIT_DIP)
                views.setViewLayoutMargin(R.id.frame_scene_stage, RemoteViews.MARGIN_RIGHT, 0f, TypedValue.COMPLEX_UNIT_DIP)
                views.setViewLayoutMargin(R.id.frame_scene_stage, RemoteViews.MARGIN_TOP, 0f, TypedValue.COMPLEX_UNIT_DIP)
            }
            views.setViewVisibility(R.id.vf_scene_womens, vis(useWomensFlipper))
            views.setViewVisibility(R.id.vf_scene_vn_women, vis(useVnWomenFlipper))
            views.setViewVisibility(R.id.vf_scene_fathers, vis(useFathersFlipper))
            views.setViewVisibility(R.id.vf_scene_teachers, vis(useTeachersFlipper))
            views.setViewVisibility(R.id.vf_scene_than_tai, vis(useThanTaiFlipper))
            views.setViewVisibility(R.id.vf_scene_doan_ngo, vis(useDoanNgoFlipper))
            views.setViewVisibility(R.id.pb_scene_petals, vis(scene.petals))
            views.setViewVisibility(R.id.pb_scene_fire, vis(scene.fire))
            views.setViewVisibility(R.id.pb_scene_clean, vis(scene.clean))
            views.setViewVisibility(R.id.pb_scene_sad, vis(scene.sad))
            views.setViewVisibility(R.id.pb_scene_flag, vis(scene.flag))
            views.setViewVisibility(R.id.pb_scene_flag_29, vis(scene.flag29))
            views.setViewVisibility(R.id.pb_scene_flag_304, vis(scene.flag304))
            views.setViewVisibility(R.id.pb_scene_sparkle, vis(scene.sparkle))
            views.setViewVisibility(R.id.pb_scene_kitchen_gods, vis(scene.kitchenGods))
            views.setViewVisibility(R.id.pb_scene_bronze_drum, vis(scene.bronzeDrum))
            views.setViewVisibility(R.id.pb_scene_womens, vis(scene.womens))
            views.setViewVisibility(R.id.pb_scene_vn_women, vis(scene.vnWomen))
            views.setViewVisibility(R.id.pb_scene_fathers, vis(scene.fathers))
            views.setViewVisibility(R.id.pb_scene_mothers, vis(scene.mothers))
            views.setViewVisibility(R.id.pb_scene_vu_lan, vis(scene.vuLan))
            views.setViewVisibility(R.id.pb_scene_than_tai, vis(scene.thanTai))
            views.setViewVisibility(R.id.pb_scene_doan_ngo, vis(scene.doanNgo))
            views.setViewVisibility(R.id.pb_scene_teachers, vis(scene.teachers))
            views.setViewVisibility(R.id.pb_scene_valentine, vis(scene.valentine))
            for (cid in intArrayOf(R.id.pb_tet_corner_tl, R.id.pb_tet_corner_tr, R.id.pb_tet_corner_bl, R.id.pb_tet_corner_br)) {
                views.setViewVisibility(cid, vis(scene.corners))
            }
            // Vùng đặt cảnh: tự tránh đồng hồ (to nhỏ tuỳ chỉnh), cho phép thu phóng & đẩy từ dưới lên không cắt chữ
            val stagePad = SceneEffects.stagePaddingPx(
                context, minW, minH, clockSize, layoutMode,
                prefs.getBoolean("scene_avoid", true), prefs.getInt("scene_size", 100),
                prefs.getInt("scene_shift", 0), prefs.getInt("scene_shift_y", 0)
            )
            views.setViewPadding(R.id.frame_scene_stage, stagePad[0], stagePad[1], stagePad[2], stagePad[3])
            views.setViewVisibility(R.id.pb_weather_mid_autumn, if (showMidAutumn) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.pb_weather_xmas, if (showXmas) View.VISIBLE else View.GONE)

            if (showMoonStars) {
                views.setViewVisibility(R.id.pb_weather_moon, View.GONE)
                views.setViewVisibility(R.id.pb_weather_moon, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.pb_weather_moon, View.GONE)
            }

            val curTempVal = prefs.getInt("last_temp_val", 28)
            val maxTempVal = prefs.getInt("last_max_val", 32)
            val isVeryCold = curTempVal <= 12 || descStr.contains("tuyết", true) || descStr.contains("băng", true)
            val isVeryHot = curTempVal >= 34
            val showFreeze = weatherFxEnabled && (activeEffect == "FREEZE" || (activeEffect != "MELT" && !showRain && isVeryCold))
            val showHeatMelt = weatherFxEnabled && (activeEffect == "MELT" || (!showRain && !showFreeze && isVeryHot))

            val umbrellaIds = intArrayOf(R.id.pb_clock_rain_umbrella, R.id.pb_clock_rain_umbrella_c, R.id.pb_clock_rain_umbrella_r)
            val acIds = intArrayOf(R.id.pb_clock_heat_ac, R.id.pb_clock_heat_ac_c, R.id.pb_clock_heat_ac_r)
            val freezeIds = intArrayOf(R.id.pb_clock_freeze, R.id.pb_clock_freeze_c, R.id.pb_clock_freeze_r)
            val meltIds = intArrayOf(R.id.pb_clock_heat_melt, R.id.pb_clock_heat_melt_c, R.id.pb_clock_heat_melt_r)
            for (uId in umbrellaIds) views.setViewVisibility(uId, if (showRain) View.VISIBLE else View.GONE)
            for (aId in acIds) views.setViewVisibility(aId, if (showHeatMelt) View.VISIBLE else View.GONE)
            for (fId in freezeIds) views.setViewVisibility(fId, if (showFreeze) View.VISIBLE else View.GONE)
            for (mId in meltIds) views.setViewVisibility(mId, if (showHeatMelt) View.VISIBLE else View.GONE)
            val zzzIds = intArrayOf(R.id.pb_clock_sleep_zzz, R.id.pb_clock_sleep_zzz_c, R.id.pb_clock_sleep_zzz_r)
            for (zId in zzzIds) views.setViewVisibility(zId, if (weatherFxEnabled && isSleepTime) View.VISIBLE else View.GONE)

            val hourIds = intArrayOf(R.id.tc_hour, R.id.tc_hour_c, R.id.tc_hour_r)
            val minIds = intArrayOf(R.id.tc_minute, R.id.tc_minute_c, R.id.tc_minute_r)
            // Tuỳ chỉnh đồng hồ: định dạng giờ, màu, nền kính, dấu hai chấm
            val hourPattern = when (prefs.getString("clock_format", "24")) { "12" -> "hh"; "12N" -> "h"; else -> "HH" }
            val baseClockColor = WidgetTheme.clockColor(prefs.getString("clock_color", "AUTO") ?: "AUTO", style)
            val clockColor = when {
                showFreeze -> if (style.isLight) android.graphics.Color.parseColor("#0284C7") else android.graphics.Color.parseColor("#C8EEFF")
                showHeatMelt -> if (style.isLight) android.graphics.Color.parseColor("#C2410C") else android.graphics.Color.parseColor("#FDE68A")
                else -> baseClockColor
            }
            for (hId in hourIds) {
                views.setTextColor(hId, clockColor)
                views.setTextViewTextSize(hId, TypedValue.COMPLEX_UNIT_SP, clockSize)
                views.setCharSequence(hId, "setFormat24Hour", hourPattern)
                views.setCharSequence(hId, "setFormat12Hour", hourPattern)
            }
            for (mId in minIds) {
                views.setTextColor(mId, clockColor)
                views.setTextViewTextSize(mId, TypedValue.COMPLEX_UNIT_SP, clockSize)
                views.setCharSequence(mId, "setFormat24Hour", "mm")
                views.setCharSequence(mId, "setFormat12Hour", "mm")
            }
            val shadowHourIds = intArrayOf(R.id.tc_hour_shadow, R.id.tc_hour_shadow_c, R.id.tc_hour_shadow_r)
            val shadowMinIds = intArrayOf(R.id.tc_minute_shadow, R.id.tc_minute_shadow_c, R.id.tc_minute_shadow_r)
            for (shId in shadowHourIds) {
                views.setViewVisibility(shId, if (textShadowEnabled) View.VISIBLE else View.GONE)
                views.setTextColor(shId, shadowColorInt)
                views.setTextViewTextSize(shId, TypedValue.COMPLEX_UNIT_SP, clockSize)
                views.setCharSequence(shId, "setFormat24Hour", hourPattern)
                views.setCharSequence(shId, "setFormat12Hour", hourPattern)
            }
            for (smId in shadowMinIds) {
                views.setViewVisibility(smId, if (textShadowEnabled) View.VISIBLE else View.GONE)
                views.setTextColor(smId, shadowColorInt)
                views.setTextViewTextSize(smId, TypedValue.COMPLEX_UNIT_SP, clockSize)
                views.setCharSequence(smId, "setFormat24Hour", "mm")
                views.setCharSequence(smId, "setFormat12Hour", "mm")
            }
            val clockGlass = prefs.getString("clock_bg", "NONE") == "GLASS"
            val clockBgRes = if (clockGlass) {
                if (style.isLight) R.drawable.bg_clock_glass_light else R.drawable.bg_clock_glass_dark
            } else 0
            val padH = if (clockGlass) (clockSize * 0.24f * context.resources.displayMetrics.density).toInt() else 0
            val padV = if (clockGlass) (clockSize * 0.08f * context.resources.displayMetrics.density).toInt() else 0
            for (zId in intArrayOf(R.id.zone_clock_left, R.id.zone_clock_center, R.id.zone_clock_right)) {
                views.setInt(zId, "setBackgroundResource", clockBgRes)
                views.setViewPadding(zId, padH, padV, padH, padV)
            }
            val colonMode = prefs.getString("clock_colon", "BLINK") ?: "BLINK"
            val isHidden = colonMode == "HIDDEN"
            val isSolid = colonMode == "SOLID"
            val colonScale = (prefs.getInt("colon_size", 100) / 100f).coerceIn(0.5f, 1.6f)
            val colonHdp = (clockSize * 0.72f * colonScale).coerceAtLeast(14f)
            val colonWdp = (colonHdp * 14f / 36f).coerceAtLeast(6f)
            val colonPbIds = intArrayOf(R.id.pb_colon, R.id.pb_colon_c, R.id.pb_colon_r)
            for (idx in colonPbIds.indices) {
                val cId = colonPbIds[idx]
                val isActiveLayout = (idx == layoutMode)
                views.setViewVisibility(cId, if (isActiveLayout && !isHidden && !isSolid) View.VISIBLE else View.GONE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setColorStateList(cId, "setIndeterminateTintList", android.content.res.ColorStateList.valueOf(clockColor))
                    views.setViewLayoutWidth(cId, colonWdp, TypedValue.COMPLEX_UNIT_DIP)
                    views.setViewLayoutHeight(cId, colonHdp, TypedValue.COMPLEX_UNIT_DIP)
                }
            }
            val colonIvIds = intArrayOf(R.id.iv_colon, R.id.iv_colon_c, R.id.iv_colon_r)
            for (idx in colonIvIds.indices) {
                val ivId = colonIvIds[idx]
                val isActiveLayout = (idx == layoutMode)
                views.setViewVisibility(ivId, if (isActiveLayout && !isHidden && isSolid) View.VISIBLE else View.GONE)
                views.setInt(ivId, "setColorFilter", clockColor)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setViewLayoutWidth(ivId, colonWdp, TypedValue.COMPLEX_UNIT_DIP)
                    views.setViewLayoutHeight(ivId, colonHdp, TypedValue.COMPLEX_UNIT_DIP)
                }
            }

            views.setViewVisibility(R.id.layout_header_left, if (layoutMode == 0) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.layout_header_center, if (layoutMode == 1) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.layout_header_right, if (layoutMode == 2) View.VISIBLE else View.GONE)

            val quoteMode = prefs.getString("quote_mode", "EVENT") ?: "EVENT"
            val quote = LunarCalendar.pickQuote(quoteMode, holiday, dd, mm, yy)
            val customEventsToday = CustomEventStore.eventsOn(prefs, dd, mm, yy)
            val customTitlesToday = customEventsToday.joinToString(" · ") { it.title }
            val customDetailsToday = CustomEventStore.formatEventDetails(customEventsToday)
            val gcalOnlyKey = String.format(Locale.US, "gcal_vn_%04d%02d%02d", yy, mm, dd)
            val gcalOnlyToday = prefs.getString(gcalOnlyKey, null)?.trim().orEmpty()
            val holidayNameForDisplay = if (holiday.themeType == "NONE") holiday.name else ""
            val topEventTitle = when {
                customTitlesToday.isNotEmpty() -> customTitlesToday
                gcalOnlyToday.isNotEmpty() -> gcalOnlyToday
                holidayNameForDisplay.isNotEmpty() -> holidayNameForDisplay
                else -> ""
            }
            val greeting = composeGreeting(buildSmartGreeting(hour, activeEffect, weatherEff, curTempVal, maxTempVal), cal, topEventTitle, accentColor, false)

            val dayOfWeek = arrayOf("", "Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")[cal.get(Calendar.DAY_OF_WEEK)]
            val cdMode = prefs.getString("countdown_mode", "SOLAR") ?: "SOLAR"
            val nextEv = if (cdMode == "SOLAR" || cdMode == "LUNAR") LunarCalendar.getNextEvent(dd, mm, yy) { c -> gcalEventOn(prefs, c) } else null
            val nextCustomEv = if (cdMode != "OFF") CustomEventStore.getNextCustomEvent(prefs, dd, mm, yy, 365) else null
            val countdownStr = nextEv?.let { LunarCalendar.countdownText(it.first, it.second) } ?: ""
            val customCountdownStr = nextCustomEv?.let { CustomEventStore.countdownTextForCustom(it.first, it.second) } ?: ""
            val customIsSooner = nextCustomEv != null && (nextEv == null || nextCustomEv.second <= nextEv.second)
            val solarCountdown = when (cdMode) {
                "CUSTOM" -> customCountdownStr
                "SOLAR" -> if (customIsSooner) customCountdownStr else countdownStr
                "LUNAR" -> if (!customIsSooner && customCountdownStr.isNotEmpty()) customCountdownStr else ""
                else -> ""
            }
            val lunarCountdown = when (cdMode) {
                "LUNAR" -> if (customIsSooner) customCountdownStr else countdownStr
                "SOLAR" -> if (!customIsSooner && customCountdownStr.isNotEmpty()) customCountdownStr else ""
                else -> ""
            }
            val lunarScale = prefs.getInt("lunar_scale", 100) / 100f
            val solarBase = "$dayOfWeek, $dd tháng $mm, $yy"
            val solarStr = if (solarCountdown.isNotEmpty()) "$solarBase · $solarCountdown" else solarBase
            val solarBitmapStr = if (solarCountdown.isNotEmpty()) "$solarBase\n$solarCountdown" else solarBase
            val baseLunarStr = lunarToday.third

            val gcalEvent = gcalEventOn(prefs, cal)
            val displayLunarOrHoliday = LunarCalendar.formatLunarDisplay(
                baseLunarStr = baseLunarStr,
                holidayName = "",
                gcalEvent = "",
                folkBuddhistEvent = "",
                countdownStr = lunarCountdown
            )
            val compactLunarOrHoliday = displayLunarOrHoliday.replace("\n", " · ")
            val tempStr = prefs.getString("last_temp", "--°") ?: "--°"
            val cityStr = prefs.getString("last_city", "🏙️ TP. Hồ Chí Minh") ?: "🏙️ TP. Hồ Chí Minh"
            val rangeStr = prefs.getString("last_range", "↑--° ↓--°") ?: "↑--° ↓--°"

            views.setTextViewText(R.id.tv_greeting, greeting)
            views.setTextViewTextSize(R.id.tv_greeting, TypedValue.COMPLEX_UNIT_SP, 12.5f * textScale)
            views.setTextColor(R.id.tv_greeting, mainColor)
            views.setTextViewText(R.id.tv_top_weather, buildTopWeatherLabel(weatherEff, tempStr, descStr))
            views.setTextViewTextSize(R.id.tv_top_weather, TypedValue.COMPLEX_UNIT_SP, 10f * textScale)
            views.setTextColor(R.id.tv_top_weather, mainColor)
            views.setViewVisibility(R.id.tv_top_weather, if (isEventScene) View.VISIBLE else View.GONE)
            val isWeatherSyncing = WeatherWorker.isSyncing(prefs)
            views.setInt(R.id.frame_refresh_btn, "setBackgroundResource", if (isWeatherSyncing) R.drawable.bg_refresh_pill_active else R.drawable.bg_glass_pill)
            views.setTextColor(R.id.tv_refresh, mainColor)
            views.setViewVisibility(R.id.tv_refresh, if (isWeatherSyncing) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.pb_refresh_spin, if (isWeatherSyncing) View.VISIBLE else View.GONE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(R.id.pb_refresh_spin, "setIndeterminateTintList", android.content.res.ColorStateList.valueOf(mainColor))
            }
            views.setOnClickPendingIntent(
                R.id.tv_refresh,
                PendingIntent.getBroadcast(context, 8001, Intent(context, RefreshReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            views.setOnClickPendingIntent(
                R.id.frame_refresh_btn,
                PendingIntent.getBroadcast(context, 8001, Intent(context, RefreshReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            )
            val quoteTextToShow = when {
                customDetailsToday.isNotBlank() -> "📝 $customDetailsToday"
                quoteMode == "EVENT" -> ""
                quote.isNotEmpty() -> "“$quote”"
                else -> ""
            }
            if (quoteTextToShow.isNotEmpty()) {
                views.setTextViewText(R.id.tv_quote, quoteTextToShow)
                views.setTextViewTextSize(R.id.tv_quote, TypedValue.COMPLEX_UNIT_SP, 10.5f * textScale)
                views.setTextColor(R.id.tv_quote, (mainColor and 0x00FFFFFF) or (0xE0 shl 24))
                views.setViewVisibility(R.id.tv_quote, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.tv_quote, View.GONE)
            }

            val showBattery = prefs.getBoolean("show_battery", true)
            val bInfo = PowerPolicy.batteryInfo(context)
            val activePillId = R.id.zone_battery_pill
            val activePbId = R.id.pb_battery_charging
            val activeTvId = R.id.tv_battery_text
            if (showBattery && bInfo.percent >= 0 && minH >= 135) {
                views.setViewVisibility(activePillId, View.VISIBLE)
                val tempFormatted = if (bInfo.tempC > 0f) String.format(Locale.forLanguageTag("vi"), "%.1f°C", bInfo.tempC) else "--"
                when {
                    bInfo.charging -> {
                        views.setInt(activePillId, "setBackgroundResource", R.drawable.bg_battery_pill_charging)
                        views.setViewVisibility(activePbId, if (animate) View.VISIBLE else View.GONE)
                        views.setTextViewText(activeTvId, "⚡ Đang sạc ${bInfo.percent}% · $tempFormatted")
                        views.setTextColor(activeTvId, android.graphics.Color.parseColor("#4ADE80"))
                    }
                    bInfo.percent in 0..20 -> {
                        views.setInt(activePillId, "setBackgroundResource", R.drawable.bg_battery_pill_low)
                        views.setViewVisibility(activePbId, View.GONE)
                        views.setTextViewText(activeTvId, "⚠️ Pin yếu ${bInfo.percent}% · $tempFormatted")
                        views.setTextColor(activeTvId, android.graphics.Color.parseColor("#FB7185"))
                    }
                    else -> {
                        views.setInt(activePillId, "setBackgroundResource", R.drawable.bg_glass_pill)
                        views.setViewVisibility(activePbId, View.GONE)
                        views.setTextViewText(activeTvId, "🔋 Pin ${bInfo.percent}% · $tempFormatted")
                        views.setTextColor(activeTvId, (mainColor and 0x00FFFFFF) or (0xEB shl 24))
                    }
                }
            } else {
                views.setViewVisibility(activePillId, View.GONE)
            }

            views.setImageViewBitmap(
                R.id.iv_solar_custom,
                WidgetArtRenderer.drawTextBitmap(context, solarBitmapStr, 12.5f * textScale, mainColor, typeface, textShadowEnabled, shadowColorInt)
            )
            views.setImageViewBitmap(
                R.id.iv_lunar_custom,
                WidgetArtRenderer.drawTextBitmap(context, displayLunarOrHoliday, 12f * textScale * lunarScale, accentColor, typeface, textShadowEnabled, shadowColorInt)
            )

            // Hiệu ứng hoa sen + nước trôi ở dải lịch âm vào ngày 14, 15, 28, 29, (30/cận Mùng 1) & Mùng 1 Âm lịch; hoặc khi xem trước LOTUS
            val isMajorFestival = holiday.themeType != "NONE" ||
                activeEffect in setOf(
                    "TET", "MID_AUTUMN", "NATIONAL", "NATIONAL_29", "UNCLE_HO",
                    "NEW_YEAR", "XMAS", "KITCHEN_GODS", "BRONZE_DRUM",
                    "WOMENS_INTL", "VN_WOMEN", "FATHERS_DAY", "MOTHERS_DAY",
                    "VU_LAN", "THAN_TAI", "DOAN_NGO", "TEACHERS_DAY", "VALENTINE"
                ) ||
                gcalEvent.isNotEmpty()
            val showLunarWaterLily = weatherFxEnabled &&
                animate &&
                ((activeEffect == "LOTUS") || (LunarCalendar.isLotusWaterLilyDay(dd, mm, yy) && !isMajorFestival))
            views.setViewVisibility(
                R.id.pb_lunar_water_lily,
                if (showLunarWaterLily && isWestWind) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.pb_lunar_water_lily_rtl,
                if (showLunarWaterLily && !isWestWind) View.VISIBLE else View.GONE
            )
            val hasCustomStrip = !lunarStripColorHex.equals("AUTO", true) || !glassBorderColorHex.equals("AUTO", true)
            if (hasCustomStrip) {
                val (stripW, stripH) = DevicePerfProfile.lunarStripSize(context, powerMode)
                views.setImageViewBitmap(
                    R.id.iv_lunar_strip_bg,
                    WidgetArtRenderer.drawLunarStripBgBitmap(stripW, stripH, lunarStripColorHex, glassBorderColorHex, style.isLight)
                )
                views.setViewVisibility(R.id.iv_lunar_strip_bg, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.iv_lunar_strip_bg, View.GONE)
            }
            views.setInt(
                R.id.zone_week_calendar,
                "setBackgroundResource",
                if (hasCustomStrip) 0 else R.drawable.bg_glass_pill
            )
            val showLunarSnowCap = (enableEffects && activeEffect == "XMAS") || (weatherFxEnabled && (
                activeEffect == "FREEZE" ||
                curTempVal <= 8 ||
                descStr.contains("tuyết", true)
            ))
            if (showLunarSnowCap) {
                val (snowW, snowH) = DevicePerfProfile.snowCapSize(context, powerMode)
                views.setImageViewBitmap(
                    R.id.iv_lunar_snow_cap,
                    WidgetArtRenderer.drawLunarSnowCapBitmap(snowW, snowH, style.isLight)
                )
                views.setViewVisibility(R.id.iv_lunar_snow_cap, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.iv_lunar_snow_cap, View.GONE)
            }

            val sideWeatherVis = if (isEventScene) View.GONE else View.VISIBLE
            views.setImageViewBitmap(
                R.id.iv_temp_custom,
                WidgetArtRenderer.drawTextBitmap(context, tempStr, 31f * textScale, mainColor, typeface, textShadowEnabled, shadowColorInt)
            )
            views.setTextViewText(R.id.tv_weather_desc, descStr)
            views.setTextViewText(R.id.tv_city, cityStr)
            views.setTextViewText(R.id.tv_temp_range, rangeStr)
            views.setTextViewTextSize(R.id.tv_weather_desc, TypedValue.COMPLEX_UNIT_SP, 12f * textScale)
            views.setTextViewTextSize(R.id.tv_city, TypedValue.COMPLEX_UNIT_SP, 11f * textScale)
            views.setTextViewTextSize(R.id.tv_temp_range, TypedValue.COMPLEX_UNIT_SP, 11f * textScale)
            views.setTextColor(R.id.tv_weather_desc, mainColor)
            views.setTextColor(R.id.tv_city, mainColor)
            views.setTextColor(R.id.tv_temp_range, mainColor)
            views.setViewVisibility(R.id.iv_temp_custom, sideWeatherVis)
            views.setViewVisibility(R.id.tv_weather_desc, sideWeatherVis)
            views.setViewVisibility(R.id.tv_city, sideWeatherVis)
            views.setViewVisibility(R.id.tv_temp_range, sideWeatherVis)

            val subCenterText = if (isEventScene) "$solarStr · $compactLunarOrHoliday" else "$solarStr · $compactLunarOrHoliday · $tempStr $descStr"
            views.setTextViewText(R.id.tv_sub_center, subCenterText)
            views.setTextViewTextSize(R.id.tv_sub_center, TypedValue.COMPLEX_UNIT_SP, 11.5f * textScale)
            views.setTextColor(R.id.tv_sub_center, mainColor)

            views.setTextViewText(R.id.tv_weather_left_r, "$tempStr · $descStr · $cityStr")
            views.setTextViewText(R.id.tv_solar_left_r, solarStr)
            views.setTextViewText(R.id.tv_lunar_left_r, displayLunarOrHoliday)
            views.setTextViewText(R.id.tv_range_right_r, rangeStr)
            views.setTextViewTextSize(R.id.tv_weather_left_r, TypedValue.COMPLEX_UNIT_SP, 12f * textScale)
            views.setTextViewTextSize(R.id.tv_solar_left_r, TypedValue.COMPLEX_UNIT_SP, 11.5f * textScale)
            views.setTextViewTextSize(R.id.tv_lunar_left_r, TypedValue.COMPLEX_UNIT_SP, 11f * textScale)
            views.setTextViewTextSize(R.id.tv_range_right_r, TypedValue.COMPLEX_UNIT_SP, 11f * textScale)
            views.setTextColor(R.id.tv_weather_left_r, mainColor)
            views.setTextColor(R.id.tv_solar_left_r, mainColor)
            views.setTextColor(R.id.tv_lunar_left_r, accentColor)
            views.setTextColor(R.id.tv_range_right_r, mainColor)
            views.setViewVisibility(R.id.tv_weather_left_r, sideWeatherVis)
            views.setViewVisibility(R.id.tv_range_right_r, sideWeatherVis)

            val weekCal = Calendar.getInstance()
            val currentDow = weekCal.get(Calendar.DAY_OF_WEEK)
            val offsetToMon = if (currentDow == Calendar.SUNDAY) -6 else Calendar.MONDAY - currentDow
            val todayIndexInWeek = if (currentDow == Calendar.SUNDAY) 6 else currentDow - Calendar.MONDAY
            weekCal.add(Calendar.DAY_OF_MONTH, offsetToMon)

            val dayIds = intArrayOf(R.id.day_0, R.id.day_1, R.id.day_2, R.id.day_3, R.id.day_4, R.id.day_5, R.id.day_6)
            val labels = arrayOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

            val colWScale = (minW / 310f).coerceIn(0.68f, 1.0f)
            val stripHScale = (minH / 210f).coerceIn(0.72f, 1.0f)
            val dayTextSp = (10.5f * textScale * minOf(colWScale, stripHScale) / fitFactor.coerceAtMost(1.0f)).coerceIn(7.0f, 11.5f)
            val fcTextSp = (9.5f * textScale * minOf(colWScale, stripHScale) / fitFactor.coerceAtMost(1.0f)).coerceIn(6.5f, 10.5f)
            val stripPadVPx = ((if (minH < 170) 1f else 2f) * dPx).toInt()
            val stripPadHPx = ((if (minW < 250) 2f else 3f) * dPx).toInt()
            views.setViewPadding(R.id.zone_week_calendar, stripPadHPx, stripPadVPx, stripPadHPx, stripPadVPx)
            views.setViewPadding(R.id.zone_forecast_strip, stripPadHPx, stripPadVPx, stripPadHPx, stripPadVPx)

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
                val isMajorHoliday = dayHoliday.themeType == "TET" || dayHoliday.themeType == "NATIONAL" || dayHoliday.themeType == "NATIONAL_29" || dayHoliday.themeType == "NEW_YEAR" || !prefs.getString(gcalDayKey, null).isNullOrBlank()

                val baseText = "${labels[i]}\n$d\n${lunar.first}/${lunar.second}"
                if (isGoldDotDay) {
                    val fullText = "$baseText●"
                    val spannable = SpannableString(fullText)
                    val dotStart = fullText.length - 1
                    spannable.setSpan(ForegroundColorSpan(if (style.isLight) Color.parseColor("#B45309") else Color.parseColor("#FDE047")), dotStart, fullText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    spannable.setSpan(RelativeSizeSpan(1.12f), dotStart, fullText.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    views.setTextViewText(dayIds[i], spannable)
                } else {
                    views.setTextViewText(dayIds[i], baseText)
                }

                views.setTextViewTextSize(dayIds[i], TypedValue.COMPLEX_UNIT_SP, dayTextSp)

                if (i == todayIndexInWeek) {
                    views.setInt(dayIds[i], "setBackgroundResource", R.drawable.bg_today_glass_pill)
                    views.setTextColor(dayIds[i], accentColor)
                } else {
                    views.setInt(dayIds[i], "setBackgroundResource", 0)
                    val isRedDay = (i == 6) || isMajorHoliday
                    views.setTextColor(dayIds[i], if (isRedDay) style.redDayColor else mainColor)
                }
                weekCal.add(Calendar.DAY_OF_MONTH, 1)
            }

            views.setInt(
                R.id.zone_forecast_strip,
                "setBackgroundResource",
                if (style.isLight) R.drawable.bg_recessed_strip_light else R.drawable.bg_recessed_strip_dark
            )
            val fcIds = intArrayOf(R.id.fc_0, R.id.fc_1, R.id.fc_2, R.id.fc_3, R.id.fc_4, R.id.fc_5, R.id.fc_6)
            for (i in 0..6) {
                val colHeader = if (i == 0) "Nay" else labels[(todayIndexInWeek + i) % 7]
                val raw = prefs.getString("fc_$i", "⛅\n--°\n--°")
                views.setTextViewText(fcIds[i], "$colHeader\n$raw")
                views.setTextViewTextSize(fcIds[i], TypedValue.COMPLEX_UNIT_SP, fcTextSp)
                views.setTextColor(fcIds[i], if (i == 0) accentColor else mainColor)
            }

            // Dải nhà phố nhỏ dưới dự báo 7 ngày; đã tắt hiệu ứng mưa dãy nhà để giữ nền & mưa full widget tự nhiên
            if (!suppressWeatherOnBg) {
                views.setImageViewBitmap(
                    R.id.iv_city_skyline,
                    WidgetArtRenderer.drawCitySkylineBitmap(
                        widthPx = DevicePerfProfile.maxSkylineWidthPx(context, minW, powerMode),
                        heightPx = DevicePerfProfile.maxSkylineHeightPx(context, powerMode),
                        isNight = isNight,
                        isLightTheme = style.isLight,
                        currentMin = currentMin,
                        sunriseMin = sunriseMin,
                        sunsetMin = sunsetMin,
                        weatherEffect = "NONE",
                        widgetAspectRatio = aspectRatio,
                        lowQuality = lowQuality
                    )
                )
                views.setViewVisibility(R.id.iv_city_skyline, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.iv_city_skyline, View.GONE)
            }
            views.setViewVisibility(R.id.pb_city_rain, View.GONE)

            val playEffectIntent = Intent(context, LiquidWidgetProvider::class.java).apply { action = "com.custom.liquidwidget.PLAY_EFFECT" }
            val playEffectPi = PendingIntent.getBroadcast(context, 14, playEffectIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val settingsPi = PendingIntent.getActivity(context, 10, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val clockPi = buildClockPendingIntent(context)
            val calPi = buildCalendarPendingIntent(context)
            val weatherPi = buildWeatherPendingIntent(context)

            views.setOnClickPendingIntent(R.id.widget_root, playEffectPi)
            views.setOnClickPendingIntent(R.id.tv_greeting, settingsPi)
            views.setOnClickPendingIntent(R.id.tv_top_weather, weatherPi)
            views.setOnClickPendingIntent(R.id.zone_clock_left, clockPi)
            views.setOnClickPendingIntent(R.id.zone_clock_center, clockPi)
            views.setOnClickPendingIntent(R.id.zone_clock_right, clockPi)
            views.setOnClickPendingIntent(R.id.zone_calendar_left, calPi)
            views.setOnClickPendingIntent(R.id.zone_week_calendar, calPi)
            views.setOnClickPendingIntent(R.id.zone_forecast_strip, weatherPi)
            views.setOnClickPendingIntent(R.id.tv_sub_center, calPi)
            views.setOnClickPendingIntent(R.id.zone_info_left_in_right_mode, calPi)
            views.setOnClickPendingIntent(R.id.zone_weather_right, weatherPi)

            // Tiết kiệm pin: tắt mọi lớp hiệu ứng chuyển động, giữ lại hình tĩnh
            if (!animate) {
                for (aid in SceneEffects.ANIMATED_IDS) views.setViewVisibility(aid, View.GONE)
                views.setViewVisibility(R.id.pb_lunar_water_lily, View.GONE)
                views.setViewVisibility(R.id.pb_lunar_water_lily_rtl, View.GONE)
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun detectWeatherEffect(desc: String, isNight: Boolean = false): String = when {
            desc.contains("Giông") || desc.contains("bão") -> "THUNDER"
            desc.contains("mưa") || desc.contains("Mưa") -> "RAIN"
            desc.contains("quang") -> if (isNight) "MOON" else "CLEAR"
            desc.contains("nắng") -> if (isNight) "MOON" else "SUN"
            desc.contains("Ít mây") || desc.contains("Có mây") -> if (isNight) "MOON_CLOUD" else "SUN_CLOUD"
            desc.contains("mây") || desc.contains("Sương") -> if (isNight) "MOON_CLOUD" else "CLOUD"
            else -> if (isNight) "MOON" else "NONE"
        }

        fun buildTopWeatherLabel(weatherEff: String, tempStr: String, descStr: String): String {
            val icon = when (weatherEff) {
                "THUNDER" -> "⛈️"
                "RAIN" -> "🌧️"
                "CLOUD" -> "☁️"
                "SUN_CLOUD" -> "⛅"
                "MOON_CLOUD" -> "🌙☁️"
                "MOON" -> "🌙"
                "CLEAR", "SUN" -> "☀️"
                else -> "🌤️"
            }
            val cleanDesc = descStr.trim()
            return if (cleanDesc.isNotEmpty() && !cleanDesc.equals("Đang tải...", ignoreCase = true)) {
                "$icon $tempStr · $cleanDesc"
            } else {
                "$icon $tempStr"
            }
        }

        fun loadCustomTypeface(context: Context, fontType: String): Typeface =
            WidgetArtRenderer.loadCustomTypeface(context, fontType)

        fun drawTextBitmap(context: Context, text: String, spSize: Float, color: Int, tf: Typeface): Bitmap =
            WidgetArtRenderer.drawTextBitmap(context, text, spSize, color, tf)

        fun resolveArtBitmap(
            context: Context,
            effectType: String,
            lunarDay: Int,
            aspectRatio: Float = 2.15f,
            weatherEffect: String = "NONE",
            year: Int = Calendar.getInstance().get(Calendar.YEAR)
        ): Bitmap? =
            WidgetArtRenderer.resolveArtBitmap(context, effectType, lunarDay, aspectRatio, weatherEffect, year)

        fun resolveForegroundDecorBitmap(context: Context, effectType: String, aspectRatio: Float = 2.15f): Bitmap? =
            WidgetArtRenderer.resolveForegroundDecorBitmap(context, effectType, aspectRatio)

        fun drawLiquidGlassBaseBitmap(hexColor: String, alphaPercent: Int, aspectRatio: Float = 2.15f, light: Boolean = false, frostPercent: Int = 55): Bitmap =
            WidgetArtRenderer.drawLiquidGlassBaseBitmap(hexColor, alphaPercent, aspectRatio, light, frostPercent)

        fun ensurePeriodicWeatherSync(context: Context) {
            val wm = WorkManager.getInstance(context)
            val constraints = androidx.work.Constraints.Builder()
                .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()
            val periodic = PeriodicWorkRequestBuilder<WeatherWorker>(1, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork("WeatherSync", ExistingPeriodicWorkPolicy.KEEP, periodic)
        }

        fun scheduleWeatherUpdate(context: Context) {
            ensurePeriodicWeatherSync(context)
            WeatherWorker.enqueue(context, forceLocation = false, showSpinner = false)
        }

        fun cancelPeriodicRefresh(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, LiquidWidgetProvider::class.java).apply { action = "com.custom.liquidwidget.TICK_CLOCK" }
            val pi = PendingIntent.getBroadcast(context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            am.cancel(pi)
        }

        fun schedulePeriodicRefresh(context: Context) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
            if (!pm.isInteractive || PowerPolicy.isScreenOff || PowerPolicy.isAppForeground) {
                cancelPeriodicRefresh(context)
                return
            }
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, LiquidWidgetProvider::class.java).apply { action = "com.custom.liquidwidget.TICK_CLOCK" }
            val pi = PendingIntent.getBroadcast(context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            // Dùng báo thức KHÔNG đánh thức CPU (AlarmManager.RTC) mỗi 30 phút (cửa sổ mềm 10 phút) để tiết kiệm pin & tránh nóng máy
            val nextRefresh = System.currentTimeMillis() + 30 * 60 * 1000L
            am.setWindow(AlarmManager.RTC, nextRefresh, 10 * 60 * 1000L, pi)
        }
    }
}
