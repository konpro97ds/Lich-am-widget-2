package com.custom.liquidwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar
import java.util.Locale

/**
 * Dựng RemoteViews cho các kiểu widget mới. Một đường code duy nhất: dùng cho cả widget thật
 * lẫn bản xem trước trong ứng dụng (RemoteViews.apply), nên hai bên luôn giống nhau.
 * Các view không có trong layout của kiểu đó sẽ tự bị bỏ qua.
 */
object WidgetKit {

    private val DOW = arrayOf("Chủ Nhật", "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy")
    private val DOW_S = arrayOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")

    data class Opts(
        val widgetStyle: String = "LIQUID",      // LIQUID | LIGHT | DARK | CLEAR
        val themeMode: String = "AUTO",
        val bgAlpha: Int = 48,
        val frost: Int = 55,
        val bgColorHex: String = "#0F172A",
        val textColorHex: String = "#FFFFFF",
        val accentColorHex: String = "#FFD54F",
        val clockFormat: String = "24",
        val clockColor: String = "AUTO",
        val clockDate: Boolean = true,
        val lunarScale: Int = 100,
        val countdownMode: String = "SOLAR",     // OFF | SOLAR | LUNAR
        val quoteMode: String = "EVENT",
        val enableEffects: Boolean = true,
        val testEffect: String = "AUTO",
        val lunarStripColorHex: String = "AUTO",
        val glassBorderColorHex: String = "AUTO",
        val textShadowEnabled: Boolean = true,
        val textShadowColorHex: String = "#B3000000"
    )

    fun optsFromPrefs(p: SharedPreferences) = Opts(
        widgetStyle = p.getString("widget_style", "LIQUID") ?: "LIQUID",
        themeMode = p.getString("widget_theme", "AUTO") ?: "AUTO",
        bgAlpha = p.getInt("bg_alpha", 48),
        frost = p.getInt("frost", 55),
        bgColorHex = p.getString("bg_color", "#0F172A") ?: "#0F172A",
        textColorHex = p.getString("text_color", "AUTO") ?: "AUTO",
        accentColorHex = p.getString("accent_color", "#FFD54F") ?: "#FFD54F",
        clockFormat = p.getString("clock_format", "24") ?: "24",
        clockColor = p.getString("clock_color", "AUTO") ?: "AUTO",
        clockDate = p.getBoolean("clock_date", true),
        lunarScale = p.getInt("lunar_scale", 100),
        countdownMode = p.getString("countdown_mode", "SOLAR") ?: "SOLAR",
        quoteMode = p.getString("quote_mode", "EVENT") ?: "EVENT",
        enableEffects = p.getBoolean("enable_effects", true),
        testEffect = p.getString("test_effect", "AUTO") ?: "AUTO",
        lunarStripColorHex = p.getString("lunar_strip_color", "AUTO") ?: "AUTO",
        glassBorderColorHex = p.getString("glass_border_color", "AUTO") ?: "AUTO",
        textShadowEnabled = p.getBoolean("text_shadow_enabled", true),
        textShadowColorHex = p.getString("text_shadow_color", "#B3000000") ?: "#B3000000"
    )

    private fun updateSwipe(context: Context, mgr: AppWidgetManager, id: Int) {
        val o = mgr.getAppWidgetOptions(id)
        val isLand = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val w = (if (isLand) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 280) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 280)).coerceAtLeast(160)
        val h = (if (isLand) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 200) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 200)).coerceAtLeast(140)
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val page = prefs.getInt("swipe_page_$id", 0)
        val activeType = if (page == 1) WType.MONTH else WType.FLIP
        val opts = optsFromPrefs(prefs)
        mgr.updateAppWidget(
            id,
            build(
                context = context,
                type = activeType,
                widthDp = w,
                heightDp = h,
                o = opts,
                appWidgetId = id,
                monthOffset = prefs.getInt("month_offset_$id", 0),
                collection = false,
                compactPreview = false,
                isSwipe = true
            )
        )
    }

    private fun act(context: Context, rv: RemoteViews, viewId: Int, action: String, widgetId: Int, collection: Boolean) {
        if (collection) {
            rv.setOnClickFillInIntent(viewId, Intent().putExtra("act", action).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        } else {
            rv.setOnClickPendingIntent(viewId, ActionReceiver.pending(context, action, widgetId))
        }
    }

    fun update(context: Context, mgr: AppWidgetManager, id: Int, type: WType) {
        if (type == WType.SWIPE) { updateSwipe(context, mgr, id); return }
        val o = mgr.getAppWidgetOptions(id)
        val isLand = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val defW = if (type.cols == 2) 150 else 280
        val defH = 50 + 65 * (type.rows - 1)
        val w = if (isLand) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, defW) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, defW)
        val h = if (isLand) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, defH) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, defH)
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        mgr.updateAppWidget(id, build(context, type, w.coerceAtLeast(100), h.coerceAtLeast(56), optsFromPrefs(prefs), id, prefs.getInt("month_offset_$id", 0)))
    }

    private fun emojiFor(desc: String): String {
        val d = desc.lowercase(Locale("vi"))
        return when {
            d.contains("giông") || d.contains("sấm") -> "⛈️"
            d.contains("mưa") -> "🌧️"
            d.contains("tuyết") -> "❄️"
            d.contains("sương") -> "🌫️"
            d.contains("nắng") || d.contains("quang") -> "☀️"
            d.contains("mây") -> "⛅"
            else -> "🌤️"
        }
    }

    fun build(context: Context, type: WType, widthDp: Int, heightDp: Int, o: Opts, appWidgetId: Int = -1, monthOffset: Int = 0, collection: Boolean = false, compactPreview: Boolean = false, isSwipe: Boolean = false): RemoteViews {
        val rv = RemoteViews(context.packageName, type.layoutRes)
        val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)

        val cal = Calendar.getInstance()
        val dd = cal.get(Calendar.DAY_OF_MONTH)
        val mm = cal.get(Calendar.MONTH) + 1
        val yy = cal.get(Calendar.YEAR)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val dowIdx = cal.get(Calendar.DAY_OF_WEEK) - 1
        val isNight = hour >= 18 || hour < 6

        val lunar = LunarCalendar.getLunarInfo(dd, mm, yy)
        val holiday = LunarCalendar.getVietnameseHoliday(dd, mm, yy)
        val holidayNameForDisplay = if (holiday.themeType == "NONE") holiday.name else ""
        val desc = prefs.getString("last_desc", "Đang tải...") ?: "Đang tải..."
        val weatherEff = LiquidWidgetProvider.detectWeatherEffect(desc, isNight)

        // ---- kiểu kính: Kính lỏng / Sáng / Tối / Trong suốt ----
        val (mode, alpha, frost) = when (o.widgetStyle) {
            "LIGHT" -> Triple("LIGHT", maxOf(o.bgAlpha, 55), o.frost)
            "DARK" -> Triple("DARK", o.bgAlpha, o.frost)
            "CLEAR" -> Triple("DARK", 10, 0)
            else -> Triple(o.themeMode, o.bgAlpha, o.frost)
        }
        val light = if (mode == "AUTO") !WidgetTheme.systemIsNight(context) else mode == "LIGHT"
        val resolvedMode = if (light) "LIGHT" else "DARK"
        // Hiệu ứng thời tiết / lễ hội chỉ áp dụng cho widget chính Lịch Âm & Thời tiết
        val style = if (type == WType.ICLOCK) {
            WidgetTheme.Resolved(
                isLight = false,
                bgHex = "#16161A",
                bgAlpha = 94,
                mainColor = android.graphics.Color.WHITE,
                accentColor = android.graphics.Color.parseColor("#FF3B30"),
                redDayColor = android.graphics.Color.parseColor("#FF3B30")
            )
        } else {
            WidgetTheme.resolve(context, resolvedMode, "NONE", o.bgColorHex, alpha, o.textColorHex, o.accentColorHex)
        }
        val effectiveFrost = if (type == WType.ICLOCK) 8 else frost
        val main = style.mainColor
        val accent = style.accentColor
        val soft = (main and 0x00FFFFFF) or (0xCC shl 24)
        val clockColor = WidgetTheme.clockColor(o.clockColor, style)

        val aspect = (widthDp.toFloat() / heightDp.toFloat()).coerceIn(0.55f, 4.5f)
        val rawGlass = WidgetArtRenderer.drawLiquidGlassBaseBitmap(style.bgHex, style.bgAlpha, aspect, style.isLight, effectiveFrost, o.glassBorderColorHex)
        val glassBmp = if (compactPreview && maxOf(rawGlass.width, rawGlass.height) > 260) {
            val s = 260f / maxOf(rawGlass.width, rawGlass.height)
            android.graphics.Bitmap.createScaledBitmap(rawGlass, (rawGlass.width * s).toInt().coerceAtLeast(1), (rawGlass.height * s).toInt().coerceAtLeast(1), true)
        } else rawGlass
        rv.setImageViewBitmap(R.id.iv_glass_bg, glassBmp)
        rv.setViewVisibility(R.id.iv_art, View.GONE)

        fun txt(id: Int, text: CharSequence, color: Int = main, sp: Float? = null) {
            rv.setTextViewText(id, text)
            rv.setTextColor(id, color)
            if (sp != null) rv.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sp)
        }

        // ---- đồng hồ ----
        val hp = when (o.clockFormat) { "12" -> "hh"; "12N" -> "h"; else -> "HH" }
        fun fmt(id: Int, pattern: String, color: Int?) {
            rv.setCharSequence(id, "setFormat24Hour", pattern)
            rv.setCharSequence(id, "setFormat12Hour", pattern)
            if (color != null) rv.setTextColor(id, color)
        }
        fmt(R.id.tc_h, hp, null)
        fmt(R.id.tc_m, "mm", null)
        fmt(R.id.tc_clock, "$hp:mm", clockColor)
        fmt(R.id.tc_sec, "$hp:mm:ss", clockColor)

        // ---- ngày tháng ----
        val dateShort = String.format(Locale.US, "%s %02d/%02d", DOW_S[dowIdx], dd, mm)
        if (o.clockDate) txt(R.id.tv_clock_date, dateShort, main)
        else rv.setViewVisibility(R.id.tv_clock_date, View.GONE)

        val customEventsToday = CustomEventStore.eventsOn(prefs, dd, mm, yy)
        val customTitlesToday = customEventsToday.joinToString(" · ") { it.title }
        val customDetailsToday = CustomEventStore.formatEventDetails(customEventsToday)
        val gcalOnlyKey = String.format(Locale.US, "gcal_vn_%04d%02d%02d", yy, mm, dd)
        val gcalOnlyToday = prefs.getString(gcalOnlyKey, null)?.trim().orEmpty()
        val topEventTitle = when {
            customTitlesToday.isNotEmpty() -> customTitlesToday
            gcalOnlyToday.isNotEmpty() -> gcalOnlyToday
            holidayNameForDisplay.isNotEmpty() -> holidayNameForDisplay
            else -> ""
        }

        val nextEv = if (o.countdownMode == "SOLAR" || o.countdownMode == "LUNAR")
            LunarCalendar.getNextEvent(dd, mm, yy) { c -> LiquidWidgetProvider.gcalEventOn(prefs, c) } else null
        val nextCustomEv = if (o.countdownMode != "OFF")
            CustomEventStore.getNextCustomEvent(prefs, dd, mm, yy, 365) else null
        val countdown = nextEv?.let { LunarCalendar.countdownText(it.first, it.second) } ?: ""
        val customCountdown = nextCustomEv?.let { CustomEventStore.countdownTextForCustom(it.first, it.second) } ?: ""
        val customIsSooner = nextCustomEv != null && (nextEv == null || nextCustomEv.second <= nextEv.second)
        val solarCountdown = when (o.countdownMode) {
            "CUSTOM" -> customCountdown
            "SOLAR" -> if (customIsSooner) customCountdown else countdown
            "LUNAR" -> if (!customIsSooner && customCountdown.isNotEmpty()) customCountdown else ""
            else -> ""
        }
        val lunarCountdown = when (o.countdownMode) {
            "LUNAR" -> if (customIsSooner) customCountdown else countdown
            "SOLAR" -> if (!customIsSooner && customCountdown.isNotEmpty()) customCountdown else ""
            else -> ""
        }
        val solarBase = String.format(Locale.US, "%s, %02d/%02d/%d", DOW[dowIdx], dd, mm, yy)
        val twoLineSolar = type == WType.FLIP || type == WType.FLIPFC || type == WType.DUAL || type == WType.STATS
        val solar = if (solarCountdown.isNotEmpty()) {
            if (twoLineSolar) "$solarBase\n$solarCountdown" else "$solarBase · $solarCountdown"
        } else solarBase
        txt(R.id.tv_solar, solar, main)
        val lunarBase = lunar.third
        val lunarLine = if (lunarCountdown.isNotEmpty()) "$lunarBase · $lunarCountdown" else lunarBase
        txt(R.id.tv_lunar, lunarLine, accent, 10.5f * o.lunarScale / 100f)

        // ---- lời chào + ghi chú sự kiện / ca dao ----
        val curTemp = prefs.getInt("last_temp_val", 28)
        val maxTemp = prefs.getInt("last_max_val", 32)
        rv.setTextViewText(
            R.id.tv_greeting,
            LiquidWidgetProvider.composeGreeting(
                LiquidWidgetProvider.buildSmartGreeting(hour, "NONE", weatherEff, curTemp, maxTemp), cal, topEventTitle, accent, false
            )
        )
        rv.setTextColor(R.id.tv_greeting, main)
        val quote = LunarCalendar.pickQuote(o.quoteMode, holiday, dd, mm, yy)
        val quoteTextToShow = when {
            customDetailsToday.isNotBlank() -> "📝 $customDetailsToday"
            o.quoteMode == "EVENT" -> ""
            quote.isNotEmpty() -> "“$quote”"
            else -> ""
        }
        if (quoteTextToShow.isNotEmpty()) {
            txt(R.id.tv_quote, quoteTextToShow, soft)
            rv.setViewVisibility(R.id.tv_quote, View.VISIBLE)
        } else rv.setViewVisibility(R.id.tv_quote, View.GONE)

        // ---- thời tiết ----
        val temp = prefs.getString("last_temp", "--°") ?: "--°"
        txt(R.id.tv_temp, if (type == WType.DUAL) "${temp}C" else temp, main)
        txt(R.id.tv_desc, desc, soft)
        txt(R.id.tv_range, prefs.getString("last_range", "") ?: "", soft)
        txt(R.id.tv_city, (prefs.getString("last_city", "") ?: "").replace("🏙️ ", ""), soft)
        txt(R.id.tv_emoji, emojiFor(desc), main)
        val aqi = prefs.getInt("last_aqi", -1)
        val uv = prefs.getFloat("last_uv", -1f)
        val rain = prefs.getInt("last_rain", -1)
        val windKmh = prefs.getFloat("last_wind_speed", -1f)
        val humidity = prefs.getInt("last_humidity", -1)
        txt(R.id.tv_aqi, if (aqi >= 0) "AQI $aqi" else "AQI --", soft)
        txt(R.id.tv_uv, if (uv >= 0f) String.format(Locale("vi"), "UV %.1f", uv) else "UV --", soft)
        txt(R.id.tv_wind, if (windKmh >= 0f) "Gió ${Math.round(windKmh)} km/h" else "Gió --", soft)
        txt(R.id.tv_rain, if (rain >= 0) "Mưa $rain%" else "Mưa --", soft)

        // ---- pin ----
        val b = PowerPolicy.batteryInfo(context)
        val tempBat = if (b.tempC > 0f) String.format(Locale("vi"), "%.1f°C", b.tempC) else "--"
        rv.setProgressBar(R.id.pb_batt, 100, b.percent.coerceIn(0, 100), false)
        txt(R.id.tv_batt, "Pin ${if (b.percent >= 0) b.percent else "--"}%${if (b.charging) " ⚡" else ""} · $tempBat", soft)
        val stats = listOf(
            "${if (b.percent >= 0) b.percent else "--"}%" to "Pin",
            tempBat to "Nhiệt pin",
            (if (humidity >= 0) "$humidity%" else "--") to "Độ ẩm",
            (if (windKmh >= 0f) "${Math.round(windKmh)} km/h" else "--") to "Gió"
        )
        val statV = intArrayOf(R.id.tv_stat_0_v, R.id.tv_stat_1_v, R.id.tv_stat_2_v, R.id.tv_stat_3_v)
        val statL = intArrayOf(R.id.tv_stat_0_l, R.id.tv_stat_1_l, R.id.tv_stat_2_l, R.id.tv_stat_3_l)
        for (i in 0 until 4) {
            txt(statV[i], stats[i].first, main)
            txt(statL[i], stats[i].second, soft)
        }

        // ---- Đồng hồ iPhone: thứ đỏ, ngày "26 . 8" ----
        txt(R.id.tv_iwd, DOW[dowIdx], android.graphics.Color.parseColor("#FF3B30"))
        txt(R.id.tv_idate, "$dd . $mm", main)
        if (type == WType.ICLOCK) rv.setTextColor(R.id.tc_clock, main)

        // ---- nút ⟳ cập nhật thời tiết ----
        val isSyncing = WeatherWorker.isSyncing(prefs)
        rv.setInt(R.id.frame_refresh_btn, "setBackgroundResource", if (isSyncing) R.drawable.bg_refresh_pill_active else R.drawable.bg_glass_pill)
        rv.setTextColor(R.id.tv_refresh, main)
        rv.setViewVisibility(R.id.tv_refresh, if (isSyncing) View.GONE else View.VISIBLE)
        rv.setViewVisibility(R.id.pb_refresh_spin, if (isSyncing) View.VISIBLE else View.GONE)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            rv.setColorStateList(R.id.pb_refresh_spin, "setIndeterminateTintList", android.content.res.ColorStateList.valueOf(main))
        }
        act(context, rv, R.id.tv_refresh, "refresh", appWidgetId, collection)
        act(context, rv, R.id.frame_refresh_btn, "refresh", appWidgetId, collection)

        // ---- nút ⇅ đổi trang (chỉ hiển thị trên kiểu widget vuốt/chuyển full khung) ----
        if (isSwipe) {
            rv.setViewVisibility(R.id.btn_swipe_toggle, View.VISIBLE)
            rv.setTextColor(R.id.btn_swipe_toggle, main)
            act(context, rv, R.id.btn_swipe_toggle, "swipe_toggle", appWidgetId, collection)
        } else {
            rv.setViewVisibility(R.id.btn_swipe_toggle, View.GONE)
        }

        // ---- ngày âm gọn ----
        txt(R.id.tv_lunar_day, lunar.first.toString(), accent)
        txt(R.id.tv_lunar_month, "Tháng ${lunar.second} Âm lịch", main, 11f * o.lunarScale / 100f)
        txt(R.id.tv_canchi, lunar.third.substringAfter("· ", lunar.third), soft)
        val holidayLine = if (holidayNameForDisplay.isNotEmpty()) holidayNameForDisplay else countdown
        txt(R.id.tv_holiday, holidayLine, accent)

        // ---- dự báo 7 ngày ----
        val fcIds = intArrayOf(R.id.fc_0, R.id.fc_1, R.id.fc_2, R.id.fc_3, R.id.fc_4, R.id.fc_5, R.id.fc_6)
        for (i in 0 until 7) {
            val header = DOW_S[(dowIdx + i) % 7]
            val stored = prefs.getString("fc_$i", "⛅\n--°\n--°") ?: "⛅\n--°\n--°"
            txt(fcIds[i], "$header\n$stored", if (i == 0) accent else main)
        }

        // ---- lịch tháng ----
        if (type.hasMonthNav) {
            buildMonth(context, rv, type, cal, monthOffset, main, soft, style.redDayColor, accent)
            act(context, rv, R.id.btn_prev, "month_prev", appWidgetId, collection)
            act(context, rv, R.id.btn_next, "month_next", appWidgetId, collection)
            act(context, rv, R.id.btn_today, "month_today", appWidgetId, collection)
            rv.setTextColor(R.id.btn_prev, main)
            rv.setTextColor(R.id.btn_next, main)
            rv.setTextColor(R.id.btn_today, accent)
        }

        // ---- chạm vào widget để mở ứng dụng ----
        if (!collection) {
            val pi = PendingIntent.getActivity(
                context, 100 + type.ordinal, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            rv.setOnClickPendingIntent(R.id.widget_root, pi)
        }
        return rv
    }

    private fun buildMonth(
        context: Context, rv: RemoteViews, type: WType, today: Calendar, offset: Int,
        main: Int, soft: Int, red: Int, accent: Int
    ) {
        val tY = today.get(Calendar.YEAR)
        val tM = today.get(Calendar.MONTH) + 1
        val tD = today.get(Calendar.DAY_OF_MONTH)
        val shown = Calendar.getInstance().apply { set(tY, tM - 1, 1); add(Calendar.MONTH, offset) }
        val yy = shown.get(Calendar.YEAR)
        val mm = shown.get(Calendar.MONTH) + 1
        val lunarMid = LunarCalendar.getLunarInfo(15, mm, yy)
        val iphone = type == WType.ICAL

        val title = if (iphone) "THÁNG $mm" + (if (yy != tY) " · $yy" else "") else "Tháng $mm / $yy"
        rv.setTextViewText(R.id.tv_month_title, title)
        rv.setTextColor(R.id.tv_month_title, if (iphone) android.graphics.Color.parseColor("#FF3B30") else main)
        rv.setTextViewText(R.id.tv_month_lunar, "Âm lịch: tháng ${lunarMid.second}")
        rv.setTextColor(R.id.tv_month_lunar, accent)
        val wk = intArrayOf(R.id.wk_0, R.id.wk_1, R.id.wk_2, R.id.wk_3, R.id.wk_4, R.id.wk_5, R.id.wk_6)
        for (i in 0 until 7) rv.setTextColor(wk[i], if (i == 6 && !iphone) red else if (iphone) main else soft)

        val offsetDays = (shown.get(Calendar.DAY_OF_WEEK) + 5) % 7      // T2 = 0
        val start = (shown.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -offsetDays) }
        val cellIds = intArrayOf(
            R.id.cell_0, R.id.cell_1, R.id.cell_2, R.id.cell_3, R.id.cell_4, R.id.cell_5, R.id.cell_6,
            R.id.cell_7, R.id.cell_8, R.id.cell_9, R.id.cell_10, R.id.cell_11, R.id.cell_12, R.id.cell_13,
            R.id.cell_14, R.id.cell_15, R.id.cell_16, R.id.cell_17, R.id.cell_18, R.id.cell_19, R.id.cell_20,
            R.id.cell_21, R.id.cell_22, R.id.cell_23, R.id.cell_24, R.id.cell_25, R.id.cell_26, R.id.cell_27,
            R.id.cell_28, R.id.cell_29, R.id.cell_30, R.id.cell_31, R.id.cell_32, R.id.cell_33, R.id.cell_34,
            R.id.cell_35, R.id.cell_36, R.id.cell_37, R.id.cell_38, R.id.cell_39, R.id.cell_40, R.id.cell_41
        )
        for (i in 0 until 42) {
            val c = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            val d = c.get(Calendar.DAY_OF_MONTH)
            val m = c.get(Calendar.MONTH) + 1
            val y = c.get(Calendar.YEAR)
            val inMonth = m == mm
            val l = LunarCalendar.getLunarInfo(d, m, y)
            val lunarText = if (l.first == 1) "${l.first}/${l.second}" else l.first.toString()
            val isSunday = i % 7 == 6
            val hol = LunarCalendar.getVietnameseHoliday(d, m, y)
            val isToday = d == tD && m == tM && y == tY
            val color = when {
                isToday && iphone -> android.graphics.Color.WHITE
                isSunday || hol.themeType != "NONE" -> red
                else -> main
            }
            val numLen = d.toString().length + 1
            val sb = SpannableStringBuilder("$d\n$lunarText")
            sb.setSpan(RelativeSizeSpan(if (iphone) 0.58f else 0.62f), numLen, sb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(ForegroundColorSpan(if (l.first == 1) accent else soft), numLen, sb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            rv.setTextViewText(cellIds[i], sb)
            rv.setTextColor(cellIds[i], if (inMonth) color else (color and 0x00FFFFFF) or (0x55 shl 24))
            val bg = when {
                isToday && iphone -> R.drawable.bg_today_red
                isToday -> R.drawable.bg_today_glass_pill
                else -> 0
            }
            rv.setInt(cellIds[i], "setBackgroundResource", bg)
        }
    }
}
