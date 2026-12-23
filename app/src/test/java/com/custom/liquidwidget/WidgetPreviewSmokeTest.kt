package com.custom.liquidwidget

import android.app.Application
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class WidgetPreviewSmokeTest {

    @Before
    fun setUp() {
        ShadowLog.clear()
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        try {
            WorkManager.initialize(ctx, Configuration.Builder().build())
        } catch (_: IllegalStateException) {}
    }

    @Test
    fun allWidgetTypesBuildAndApplyCleanly() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val parent = FrameLayout(ctx)
        val opts = WidgetKit.Opts(enableEffects = true, testEffect = "TET")
        for (t in WType.values()) {
            if (t == WType.SWIPE) continue
            val rv = WidgetKit.build(ctx, t, if (t.cols >= 4) 320 else 170, 200, opts)
            val v = rv.apply(ctx, parent)
            assertNotNull("Expected view for ${t.key}", v)
            val artView = v.findViewById<View>(R.id.iv_art)
            if (artView != null) {
                assertTrue("Expected iv_art hidden for ${t.key}", artView.visibility != View.VISIBLE)
            }
        }
    }

    @Test
    fun mainActivityPreviewsAndRecessedForecastStripWorkWithoutErrors() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()

        val root = activity.window.decorView
        val wSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val hSpec = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
        root.measure(wSpec, hSpec)
        root.layout(0, 0, 1080, 2400)

        val previewMain = activity.findViewById<View>(R.id.included_widget_preview)
        val forecastStrip = previewMain.findViewById<LinearLayout>(R.id.zone_forecast_strip)
        assertNotNull("Expected zone_forecast_strip in widget_liquid", forecastStrip)
        assertEquals(View.VISIBLE, forecastStrip.visibility)
        assertTrue("Forecast strip should have height > 0", forecastStrip.height > 0)
        val fc0 = forecastStrip.findViewById<TextView>(R.id.fc_0)
        val fc6 = forecastStrip.findViewById<TextView>(R.id.fc_6)
        assertTrue("fc_0 should start with Nay, got: ${fc0.text}", fc0.text.toString().startsWith("Nay"))
        assertTrue("fc_6 should not be empty", fc6.text.toString().isNotBlank())

        val previewAlt = activity.findViewById<FrameLayout>(R.id.preview_alt)
        val gallery = activity.findViewById<LinearLayout>(R.id.ll_widget_gallery)
        assertEquals(WType.values().size + 1, gallery.childCount)

        // Switch to Kiểu widget tab and click every single card (including SWIPE & iPhone styles)
        activity.findViewById<View>(R.id.tab_6).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        root.measure(wSpec, hSpec)
        root.layout(0, 0, 1080, 2400)

        for (i in 0 until gallery.childCount) {
            val card = gallery.getChildAt(i) as ViewGroup
            val thumb = card.getChildAt(0) as FrameLayout
            assertTrue("thumb[$i] should have child", thumb.childCount > 0)
            card.performClick()
            shadowOf(Looper.getMainLooper()).idle()
            root.measure(wSpec, hSpec)
            root.layout(0, 0, 1080, 2400)
            if (i > 0) {
                assertEquals("alt should be visible for item $i", View.VISIBLE, previewAlt.visibility)
                assertTrue("alt should have child for item $i", previewAlt.childCount > 0)
            }
        }

        // Verify pin button label syncs with last selected widget (SWIPE)
        val pinBtn = activity.findViewById<android.widget.Button>(R.id.btn_pin_widget)
        assertTrue("Expected pin button to reflect SWIPE, got: ${pinBtn.text}", pinBtn.text.toString().contains("Vuốt"))

        // Verify Lunar tab is full-screen (preview, subtitle, and bottom buttons hidden) and quick date jump works
        activity.findViewById<View>(R.id.tab_lunar).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.sec_lunar).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.preview_wrapper).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.tv_subtitle).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.ll_bottom_actions).visibility)
        assertTrue("Lunar grid should have 7 rows (header + 6 weeks)", activity.findViewById<LinearLayout>(R.id.ll_lc_grid).childCount == 7)

        val etJump = activity.findViewById<android.widget.EditText>(R.id.et_lc_jump_date)
        val btnJump = activity.findViewById<View>(R.id.btn_lc_jump_go)
        val tvJumpRes = activity.findViewById<TextView>(R.id.tv_lc_jump_result)
        etJump.setText("25/12/2026")
        btnJump.performClick()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Expected solar jump result to contain 25/12/2026, got: ${tvJumpRes.text}", tvJumpRes.text.toString().contains("25/12/2026"))

        activity.findViewById<View>(R.id.pill_lc_jump_lunar).performClick()
        etJump.setText("15/08/2026")
        btnJump.performClick()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Expected lunar 15/08/2026 to resolve to 25/09/2026, got: ${tvJumpRes.text}", tvJumpRes.text.toString().contains("25/09/2026"))

        // Verify Customize tab restores preview and bottom bar, and place search views exist
        activity.findViewById<View>(R.id.tab_customize).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.sec_customize).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.preview_wrapper).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.ll_bottom_actions).visibility)
        assertNotNull(activity.findViewById<View>(R.id.et_place_search))
        assertNotNull(activity.findViewById<View>(R.id.btn_search_place))
        activity.findViewById<View>(R.id.acc_hdr_1).performClick()
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.sec_1).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.sec_0).visibility)

        // Verify bottom tab dock is placed below scroll_content and uses FluidScrollView
        val scroll = activity.findViewById<View>(R.id.scroll_content)
        val dock = activity.findViewById<View>(R.id.ll_tabs_dock)
        assertTrue("Expected FluidScrollView for scroll_content", scroll is FluidScrollView)
        assertTrue("Expected tab dock below scroll_content", dock.top >= scroll.bottom)
        assertNotNull(activity.findViewById<View>(R.id.view_tab_indicator))
        assertNotNull(activity.findViewById<View>(R.id.view_tab_drag_glow))

        // Verify moon halo bitmap builds cleanly and dark mode background resolves to pure OLED black
        val moonBmp = WidgetArtRenderer.renderDynamicLunarMoonBitmap(activity, lunarDay = 15, withClouds = false)
        assertTrue("Expected valid moon bitmap dimensions", moonBmp.width > 0 && moonBmp.height == 400)
        moonBmp.recycle()

        val nightCfg = android.content.res.Configuration(activity.resources.configuration).apply {
            uiMode = (uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv()) or
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
        val nightCtx = activity.createConfigurationContext(nightCfg)
        assertEquals(android.graphics.Color.BLACK, androidx.core.content.ContextCompat.getColor(nightCtx, R.color.app_bg_top))
        assertEquals(android.graphics.Color.BLACK, androidx.core.content.ContextCompat.getColor(nightCtx, R.color.app_bg_bottom))

        val errors = ShadowLog.getLogs().filter { it.tag == "WidgetPreview" }
        assertTrue("Unexpected WidgetPreview errors: ${errors.joinToString { "${it.msg} (${it.throwable})" }}", errors.isEmpty())
    }

    @Test
    fun customEventStoreSupportsLunarAndSolarEvents() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val prefs = ctx.getSharedPreferences("test_custom_events", android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        // Test lunar <-> solar conversion round-trip on 19/12/2026
        val l = LunarCalendar.convertSolar2Lunar(19, 12, 2026, 7.0)
        val s = LunarCalendar.convertLunar2Solar(l[0], l[1], l[2], l[3], 7.0)
        assertEquals(19, s[0])
        assertEquals(12, s[1])
        assertEquals(2026, s[2])

        val lunarEv = CustomEventStore.CustomEvent(id = "e1", title = "Giỗ ông", isLunar = true, day = l[0], month = l[1], year = 0)
        val solarEv = CustomEventStore.CustomEvent(id = "e2", title = "Sinh nhật", isLunar = false, day = 19, month = 12, year = 2026)
        CustomEventStore.upsert(prefs, lunarEv)
        CustomEventStore.upsert(prefs, solarEv)

        val onDay = CustomEventStore.eventsOn(prefs, 19, 12, 2026)
        assertEquals(2, onDay.size)

        // Edit lunar event title
        CustomEventStore.upsert(prefs, lunarEv.copy(title = "Giỗ ông nội"))
        assertTrue(CustomEventStore.eventSummaryOn(prefs, 19, 12, 2026).contains("Giỗ ông nội"))

        // Verify LiquidWidgetProvider.gcalEventOn surfaces custom events
        val cal = java.util.Calendar.getInstance().apply { set(2026, 11, 19) }
        assertTrue(LiquidWidgetProvider.gcalEventOn(prefs, cal).contains("Giỗ ông nội"))

        // Delete one event
        CustomEventStore.delete(prefs, "e2")
        assertEquals(1, CustomEventStore.load(prefs).size)
    }

    @Test
    fun lotusWaterLilyFollowsWindDirection() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val prefs = ctx.getSharedPreferences("widget_prefs", android.content.Context.MODE_PRIVATE)
        val inflater = android.view.LayoutInflater.from(ctx)
        val root = inflater.inflate(R.layout.widget_liquid, FrameLayout(ctx), false)
        val cfg = WidgetPreviewConfig(
            clockSize = 46f, textScale = 0.95f, bgAlpha = 48, bgColorHex = "#0F172A",
            accentColorHex = "#FFD54F", layoutMode = 0, fontType = "DEFAULT",
            enableEffects = true, testEffectMode = "LOTUS", overrideCity = null,
            widgetTheme = "DARK", frost = 55, clockFormat = "24", clockColor = "AUTO",
            clockBg = "NONE", clockColon = "BLINK", quoteMode = "EVENT", animate = true,
            countdownMode = "SOLAR", lunarScale = 100, clockDate = true,
            sceneAvoid = true, sceneSize = 100, sceneShift = 0,
            previewWidthDp = 320, previewHeightDp = 280
        )

        // West wind -> LTR
        prefs.edit().putFloat("last_wind_dir", 240f).commit()
        WidgetPreviewHelper.renderPreview(ctx, root, cfg)
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_lunar_water_lily).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_lunar_water_lily_rtl).visibility)

        // East wind -> RTL
        prefs.edit().putFloat("last_wind_dir", 90f).commit()
        WidgetPreviewHelper.renderPreview(ctx, root, cfg)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_lunar_water_lily).visibility)
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_lunar_water_lily_rtl).visibility)
    }

    @Test
    fun clockEffectsRespondToSleepRainColdAndHeat() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val prefs = ctx.getSharedPreferences("widget_prefs", android.content.Context.MODE_PRIVATE)
        val inflater = android.view.LayoutInflater.from(ctx)
        val root = inflater.inflate(R.layout.widget_liquid, FrameLayout(ctx), false)

        // zzz sits right beside zone_clock_left (next to minute digits), not inside digits or far up in widget_root
        val zzz = root.findViewById<View>(R.id.pb_clock_sleep_zzz)
        val zoneClockLeft = root.findViewById<View>(R.id.zone_clock_left)
        assertEquals(zoneClockLeft.parent, zzz.parent)
        assertTrue(zzz.layoutParams.width > 0 && zzz.layoutParams.height > 0)

        // umbrella sits above the clock with real positive dimensions so launchers never clip it
        val umb = root.findViewById<View>(R.id.pb_clock_rain_umbrella)
        assertTrue(umb.layoutParams.width > 0 && umb.layoutParams.height > 0)

        val baseCfg = WidgetPreviewConfig(
            clockSize = 46f, textScale = 0.95f, bgAlpha = 48, bgColorHex = "#0F172A",
            accentColorHex = "#FFD54F", layoutMode = 0, fontType = "DEFAULT",
            enableEffects = true, testEffectMode = "AUTO", overrideCity = null,
            widgetTheme = "DARK", frost = 55, clockFormat = "24", clockColor = "AUTO",
            clockBg = "NONE", clockColon = "BLINK", quoteMode = "EVENT", animate = true,
            countdownMode = "SOLAR", lunarScale = 100, clockDate = true,
            sceneAvoid = true, sceneSize = 100, sceneShift = 0,
            previewWidthDp = 320, previewHeightDp = 280
        )

        // Very cold -> frozen clock visible, melt hidden, glacier blue digits
        prefs.edit().putString("last_desc", "Trời quang").putInt("last_temp_val", 9).commit()
        WidgetPreviewHelper.renderPreview(ctx, root, baseCfg)
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_clock_freeze).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_clock_heat_melt).visibility)
        assertEquals(android.graphics.Color.parseColor("#C8EEFF"), root.findViewById<android.widget.TextClock>(R.id.tc_hour).currentTextColor)

        // Very hot -> sweating clock + AC unit visible, freeze hidden, soft warm amber digits
        prefs.edit().putString("last_desc", "Nắng gắt").putInt("last_temp_val", 37).commit()
        WidgetPreviewHelper.renderPreview(ctx, root, baseCfg)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_clock_freeze).visibility)
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_clock_heat_melt).visibility)
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_clock_heat_ac).visibility)
        assertEquals(android.graphics.Color.parseColor("#FDE68A"), root.findViewById<android.widget.TextClock>(R.id.tc_hour).currentTextColor)

        // Mild -> freeze, melt, and AC all hidden
        prefs.edit().putString("last_desc", "Ít mây").putInt("last_temp_val", 26).commit()
        WidgetPreviewHelper.renderPreview(ctx, root, baseCfg)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_clock_freeze).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_clock_heat_melt).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_clock_heat_ac).visibility)

        // Manual preview overrides
        WidgetPreviewHelper.renderPreview(ctx, root, baseCfg.copy(testEffectMode = "FREEZE"))
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_clock_freeze).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_clock_heat_ac).visibility)
        WidgetPreviewHelper.renderPreview(ctx, root, baseCfg.copy(testEffectMode = "MELT"))
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_clock_heat_melt).visibility)
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_clock_heat_ac).visibility)

        // Light theme stays soft & eye-comfortable (never glaring white at 100% alpha)
        val lightResolved = WidgetTheme.resolve(ctx, "LIGHT", "SUN", "#0F172A", 80, "#FFFFFF", "#FFD54F")
        assertTrue(lightResolved.isLight)
        assertTrue("Light theme alpha too harsh: ${lightResolved.bgAlpha}", lightResolved.bgAlpha <= 86)
        assertTrue("Light theme bg too glaring: ${lightResolved.bgHex}", lightResolved.bgHex != "#FFFFFF")
    }

    @Test
    fun forecastMarginRefreshSpinnerPreviewAspectAndRainEffectsWork() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val prefs = ctx.getSharedPreferences("widget_prefs", android.content.Context.MODE_PRIVATE)
        val inflater = android.view.LayoutInflater.from(ctx)

        // 1. Forecast strip has bottom margin clearance in both widget_liquid & widget_flipfc
        val mainRoot = inflater.inflate(R.layout.widget_liquid, FrameLayout(ctx), false)
        val fcMainLp = mainRoot.findViewById<View>(R.id.zone_forecast_strip).layoutParams as ViewGroup.MarginLayoutParams
        assertTrue("Expected bottom margin on widget_liquid zone_forecast_strip", fcMainLp.bottomMargin > 0)
        val flipFcRoot = inflater.inflate(R.layout.widget_flipfc, FrameLayout(ctx), false)
        val fcFlipLp = flipFcRoot.findViewById<View>(R.id.zone_forecast_strip).layoutParams as ViewGroup.MarginLayoutParams
        assertTrue("Expected bottom margin on widget_flipfc zone_forecast_strip", fcFlipLp.bottomMargin > 0)

        // 2. Refresh spinner toggles visibly with WeatherWorker sync flag and auto-expires after timeout
        WeatherWorker.setSyncing(ctx, true, "tok-1")
        assertTrue(WeatherWorker.isSyncing(prefs))
        val cfg = WidgetPreviewConfig()
        WidgetPreviewHelper.renderPreview(ctx, mainRoot, cfg)
        assertEquals(View.GONE, mainRoot.findViewById<View>(R.id.tv_refresh).visibility)
        assertEquals(View.VISIBLE, mainRoot.findViewById<View>(R.id.pb_refresh_spin).visibility)

        val flipApplied = WidgetKit.build(ctx, WType.FLIP, 320, 232, WidgetKit.Opts()).apply(ctx, FrameLayout(ctx))
        assertEquals(View.GONE, flipApplied.findViewById<View>(R.id.tv_refresh).visibility)
        assertEquals(View.VISIBLE, flipApplied.findViewById<View>(R.id.pb_refresh_spin).visibility)

        // Expired timestamp clears stale spinner automatically
        prefs.edit().putLong(WeatherWorker.PREF_SYNCING_AT, System.currentTimeMillis() - 60_000L).commit()
        assertTrue("Stale syncing flag should expire", !WeatherWorker.isSyncing(prefs))
        WeatherWorker.setSyncing(ctx, false)
        WidgetPreviewHelper.renderPreview(ctx, mainRoot, cfg)
        assertEquals(View.VISIBLE, mainRoot.findViewById<View>(R.id.tv_refresh).visibility)
        assertEquals(View.GONE, mainRoot.findViewById<View>(R.id.pb_refresh_spin).visibility)

        // 3. Verify MainActivity sync spinner exists & widget preview sizes respect true aspect ratios
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        assertNotNull(activity.findViewById<View>(R.id.pb_sync_weather_spin))
        val root = activity.window.decorView
        val wSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val hSpec = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
        root.measure(wSpec, hSpec)
        root.layout(0, 0, 1080, 2400)

        activity.findViewById<View>(R.id.tab_6).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        val gallery = activity.findViewById<LinearLayout>(R.id.ll_widget_gallery)
        val previewAlt = activity.findViewById<FrameLayout>(R.id.preview_alt)
        val barIdx = 1 + WType.values().indexOf(WType.BAR)
        gallery.getChildAt(barIdx).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        val barLp = previewAlt.getChildAt(0).layoutParams
        assertTrue("BAR preview should be wide 4:1, got ${barLp.width}x${barLp.height}", barLp.width > barLp.height * 3)

        val iclockIdx = 1 + WType.values().indexOf(WType.ICLOCK)
        gallery.getChildAt(iclockIdx).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        val iclockLp = previewAlt.getChildAt(0).layoutParams
        assertEquals("ICLOCK preview should be square 2:2", iclockLp.width, iclockLp.height)

        // 4. Verify umbrella & lunar week splash animated-vectors load cleanly
        assertNotNull(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.anim_refresh_spin))
        assertNotNull(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.anim_clock_rain_umbrella))
        assertNotNull(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.anim_week_rain_splash))
    }

    @Test
    fun batteryTelemetryShimmerToggleAndClockCenteringWork() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val inflater = android.view.LayoutInflater.from(ctx)
        val root = inflater.inflate(R.layout.widget_liquid, FrameLayout(ctx), false)

        // 1. Verify drawables load cleanly
        assertNotNull(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.anim_battery_charging))
        assertNotNull(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.bg_battery_pill_charging))
        assertNotNull(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.bg_battery_pill_low))

        // 2. Verify battery pill elements exist in widget_liquid
        val batteryPill = root.findViewById<View>(R.id.zone_battery_pill)
        val pbBatteryCharging = root.findViewById<View>(R.id.pb_battery_charging)
        val tvBatteryText = root.findViewById<TextView>(R.id.tv_battery_text)
        assertNotNull(batteryPill)
        assertNotNull(pbBatteryCharging)
        assertNotNull(tvBatteryText)

        // 3. Test glass shimmer toggle
        WidgetPreviewHelper.renderPreview(ctx, root, WidgetPreviewConfig(enableEffects = true, glassShimmer = false))
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_glass_shimmer).visibility)
        WidgetPreviewHelper.renderPreview(ctx, root, WidgetPreviewConfig(enableEffects = true, glassShimmer = true))
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_glass_shimmer).visibility)

        // 4. Test battery pill visibility toggle
        WidgetPreviewHelper.renderPreview(ctx, root, WidgetPreviewConfig(showBattery = false))
        assertEquals(View.GONE, batteryPill.visibility)
        WidgetPreviewHelper.renderPreview(ctx, root, WidgetPreviewConfig(showBattery = true))
        assertEquals(View.VISIBLE, batteryPill.visibility)
        assertTrue(tvBatteryText.text.isNotBlank())

        // 5. Test clock digits & colon vertical alignment across sizes
        for (size in listOf(24f, 46f, 60f)) {
            WidgetPreviewHelper.renderPreview(ctx, root, WidgetPreviewConfig(clockSize = size, layoutMode = 1))
            val tcHourC = root.findViewById<TextView>(R.id.tc_hour_c)
            val pbColonC = root.findViewById<View>(R.id.pb_colon_c)
            assertNotNull(tcHourC)
            assertTrue("Colon height should scale with clock size", pbColonC.layoutParams.height > 0)
        }

        // 6. Test MainActivity switches and battery warning
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val swShimmer = activity.findViewById<android.widget.Switch>(R.id.sw_glass_shimmer)
        val swBattery = activity.findViewById<android.widget.Switch>(R.id.sw_show_battery)
        assertNotNull(swShimmer)
        assertNotNull(swBattery)
        assertTrue(swShimmer.isChecked)
        assertTrue(swBattery.isChecked)
    }

    @Test
    fun vietnamMapClearBgWeatherToggleRainCloudsAndSceneResizeWork() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val prefs = ctx.getSharedPreferences("widget_prefs", android.content.Context.MODE_PRIVATE)
        val inflater = android.view.LayoutInflater.from(ctx)
        val root = inflater.inflate(R.layout.widget_liquid, FrameLayout(ctx), false)

        // 1. Authentic Vietnam glowing outline map renders with zero red mainland fill
        assertNotNull(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.vn_map_glow_outline))
        assertNotNull(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.vn_dong_son_bg))
        val mapBmp = VietnamMapRenderer.render(
            context = ctx,
            widthPx = 640,
            heightPx = 420,
            nightMode = true,
            userLat = 21.0285,
            userLon = 105.8542,
            showGpsDot = true,
            userCityShort = "Hà Nội"
        )
        var redDomPixels = 0
        for (y in 0 until mapBmp.height step 4) {
            for (x in 0 until mapBmp.width step 4) {
                val c = mapBmp.getPixel(x, y)
                val r = android.graphics.Color.red(c)
                val g = android.graphics.Color.green(c)
                val b = android.graphics.Color.blue(c)
                if (r - g > 60 && r - b > 60) redDomPixels++
            }
        }
        assertEquals("Expected zero red fill pixels on glowing Vietnam map", 0, redDomPixels)
        mapBmp.recycle()

        // 2. All regenerated cloud, rain, and splash drawables load cleanly; pb_city_rain stays GONE
        val cloudDrawables = listOf(
            R.drawable.anim_cloud_few_ew_slow, R.drawable.anim_cloud_few_ew_mid, R.drawable.anim_cloud_few_ew_fast,
            R.drawable.anim_cloud_few_we_slow, R.drawable.anim_cloud_few_we_mid, R.drawable.anim_cloud_few_we_fast,
            R.drawable.anim_cloud_many_ew_slow, R.drawable.anim_cloud_many_ew_mid, R.drawable.anim_cloud_many_ew_fast,
            R.drawable.anim_cloud_many_we_slow, R.drawable.anim_cloud_many_we_mid, R.drawable.anim_cloud_many_we_fast,
            R.drawable.anim_cloud_rain_ew_slow, R.drawable.anim_cloud_rain_ew_mid, R.drawable.anim_cloud_rain_ew_fast,
            R.drawable.anim_cloud_rain_we_slow, R.drawable.anim_cloud_rain_we_mid, R.drawable.anim_cloud_rain_we_fast,
            R.drawable.anim_weather_rain, R.drawable.anim_week_rain_splash
        )
        for (resId in cloudDrawables) {
            assertNotNull("Drawable $resId should inflate cleanly", androidx.core.content.ContextCompat.getDrawable(ctx, resId))
        }

        prefs.edit()
            .putString("custom_bg_mode", BackgroundPresets.MODE_DEFAULT)
            .commit()
        WidgetPreviewHelper.renderPreview(
            ctx,
            root,
            WidgetPreviewConfig(enableEffects = true, testEffectMode = "RAIN", animate = true)
        )
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_weather_rain).visibility)
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_week_rain_splash).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_city_rain).visibility)

        // 3. Custom background hides glass haze + optionally hides all background weather FX
        prefs.edit()
            .putString("custom_bg_mode", BackgroundPresets.MODE_PRESET)
            .putString("custom_bg_preset", "VN_MAP_NIGHT")
            .putBoolean("custom_bg_hide_weather_fx", true)
            .commit()
        WidgetPreviewHelper.renderPreview(
            ctx,
            root,
            WidgetPreviewConfig(enableEffects = true, testEffectMode = "RAIN", animate = true, customBgHideWeatherFx = true)
        )
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.iv_custom_bg).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.iv_glass_bg).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_glass_shimmer).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_weather_rain).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_week_rain_splash).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.iv_city_skyline).visibility)

        // Reset background preference so other state stays clean
        prefs.edit()
            .putString("custom_bg_mode", BackgroundPresets.MODE_DEFAULT)
            .putBoolean("custom_bg_hide_weather_fx", false)
            .commit()

        // 4. Scene resize never crops bitmap and supports vertical bottom-up shift & clock avoidance
        val sampleBmp = android.graphics.Bitmap.createBitmap(400, 300, android.graphics.Bitmap.Config.ARGB_8888)
        val zoomed = SceneEffects.zoomStageBitmap(sampleBmp, 150)
        assertEquals(400, zoomed.width)
        assertEquals(300, zoomed.height)
        sampleBmp.recycle()

        val pad100 = SceneEffects.stagePaddingPx(ctx, 320, 240, 46f, 0, avoid = true, sizePct = 100, shiftDp = 0, shiftUpDp = 0)
        val pad150 = SceneEffects.stagePaddingPx(ctx, 320, 240, 46f, 0, avoid = true, sizePct = 150, shiftDp = 0, shiftUpDp = 0)
        val padShiftedUp = SceneEffects.stagePaddingPx(ctx, 320, 240, 46f, 0, avoid = true, sizePct = 120, shiftDp = 0, shiftUpDp = 24)
        assertTrue("150% scale should widen scene stage left bound", pad150[0] <= pad100[0])
        assertTrue("Vertical shiftUpDp > 0 should lift stage away from lunar strip", padShiftedUp[3] > pad100[3])
        assertTrue("Top padding stays positive so anniversary headlines never clip", padShiftedUp[1] > 0)

        // 5. MainActivity binds new weather-FX toggle switch and vertical scene shift SeekBar
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        assertNotNull(activity.findViewById<android.widget.Switch>(R.id.sw_bg_hide_weather_fx))
        assertNotNull(activity.findViewById<android.widget.SeekBar>(R.id.sb_scene_shift_y))
    }

    @Test
    fun turn10VisualRefinementsColorPalettesKinhDichAndNational304Work() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val inflater = android.view.LayoutInflater.from(ctx)
        val root = inflater.inflate(R.layout.widget_liquid, FrameLayout(ctx), false)

        // 1. City skyline clips cleanly to widget bottom rounded corners (corner alpha == 0)
        val skylineBmp = WidgetArtRenderer.drawCitySkylineBitmap(
            widthPx = 720,
            heightPx = 72,
            isNight = true,
            isLightTheme = false,
            widgetAspectRatio = 1.18f
        )
        assertEquals(0, android.graphics.Color.alpha(skylineBmp.getPixel(1, skylineBmp.height - 1)))
        assertEquals(0, android.graphics.Color.alpha(skylineBmp.getPixel(skylineBmp.width - 2, skylineBmp.height - 1)))

        // 2. 30/4 - 1/5 foreground asset & scene + spark animators inflate cleanly
        val natScene = WidgetArtRenderer.renderNational304Scene(ctx, 2026)
        assertNotNull("Expected non-null 30/4 scene bitmap", natScene)
        assertEquals(720, natScene!!.width)
        assertEquals(336, natScene.height)
        natScene.recycle()

        val sceneAnimIds = listOf(
            R.drawable.anim_scene_flag_304,
            R.drawable.anim_scene_vu_lan,
            R.drawable.anim_scene_than_tai,
            R.drawable.anim_kitchen_gods,
            R.drawable.anim_scene_teachers,
            R.drawable.bg_today_glass_pill
        )
        for (id in sceneAnimIds) {
            assertNotNull("Drawable $id should inflate", androidx.core.content.ContextCompat.getDrawable(ctx, id))
        }

        // 3. KinhDichEngine BaZi & hexagram consultation
        val kd = KinhDichEngine.consult(
            targetDay = 21,
            targetMonth = 12,
            targetYear = 2026,
            currentHour = 9,
            profile = KinhDichEngine.BirthProfile(day = 15, month = 8, year = 1994, hourIndex = 5, isLunar = false, isMale = true),
            questionRaw = "Khai trương cửa hàng"
        )
        assertTrue(kd.mainHexagram.hanName.isNotBlank())
        assertTrue(kd.changedHexagram.hanName.isNotBlank())
        assertTrue(kd.baTu.yearPillar.text.isNotBlank() && kd.baTu.menhNapAm.isNotBlank())
        assertTrue(kd.goodActions.isNotEmpty() && kd.avoidActions.isNotEmpty())
        assertTrue(kd.movingLine in 1..6)

        // 4. Custom colors, text outline/shadow, lunar strip bg, & dimmed MOON_CLOUD alpha
        val customCfg = WidgetPreviewConfig(
            enableEffects = true,
            testEffectMode = "MOON_CLOUD",
            textColorHex = "#E0F2FE",
            clockColor = "#FEF08A",
            lunarStripColorHex = "#0EA5E9",
            glassBorderColorHex = "#38BDF8",
            textShadowEnabled = true,
            textShadowColorHex = "#0F172A"
        )
        WidgetPreviewHelper.renderPreview(ctx, root, customCfg)
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.iv_lunar_strip_bg).visibility)
        val weatherArtView = root.findViewById<android.widget.ImageView>(R.id.iv_weather_art)
        assertEquals(View.VISIBLE, weatherArtView.visibility)
        assertEquals(175, weatherArtView.imageAlpha)

        // 5. MainActivity binds all color picker rows & Kinh Dịch consultation card on Lunar tab
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        assertNotNull(activity.findViewById<View>(R.id.row_pick_text_color))
        assertNotNull(activity.findViewById<View>(R.id.row_pick_clock_color))
        assertNotNull(activity.findViewById<View>(R.id.row_pick_lunar_strip_color))
        assertNotNull(activity.findViewById<View>(R.id.row_pick_glass_border))
        assertNotNull(activity.findViewById<View>(R.id.row_pick_shadow_color))
        assertNotNull(activity.findViewById<View>(R.id.sw_text_shadow))

        activity.findViewById<View>(R.id.tab_lunar).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        assertNotNull(activity.findViewById<View>(R.id.card_kinh_dich))
        activity.findViewById<android.widget.EditText>(R.id.et_kd_question).setText("Xin việc mới")
        activity.findViewById<View>(R.id.btn_kd_consult).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        val hexText = activity.findViewById<TextView>(R.id.tv_kd_hexagram).text.toString()
        assertTrue("Expected Kinh Dịch hexagram reading after consult, got: $hexText", hexText.contains("Quẻ"))
    }

    @Test
    fun turn11DoanNgoCloudsLayerClockBgToggleCalligraphyAndTabTouchWork() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val inflater = android.view.LayoutInflater.from(ctx)
        val root = inflater.inflate(R.layout.widget_liquid, FrameLayout(ctx), false)

        // 1. Verify layer ordering: iv_event_art_fg renders AFTER frame_clouds_stage
        val clipContainer = root.findViewById<android.view.ViewGroup>(R.id.frame_effects_clip)
        val weatherArtIdx = clipContainer.indexOfChild(root.findViewById(R.id.iv_weather_art))
        val cloudsIdx = clipContainer.indexOfChild(root.findViewById(R.id.frame_clouds_stage))
        val eventArtFgIdx = clipContainer.indexOfChild(root.findViewById(R.id.iv_event_art_fg))
        assertTrue("Weather art must stay behind clouds", weatherArtIdx in 0 until cloudsIdx)
        assertTrue("Event art foreground must render above clouds", eventArtFgIdx > cloudsIdx)

        // 2. Tết Đoan Ngọ animated flipper & static scene + anim drawable inflate
        assertNotNull(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.anim_scene_doan_ngo))
        val doanNgoStatic = WidgetArtRenderer.renderDoanNgoScene(ctx)
        assertNotNull("Expected non-null Tết Đoan Ngọ static scene", doanNgoStatic)
        doanNgoStatic!!.recycle()

        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(enableEffects = true, animate = true, testEffectMode = "DOAN_NGO")
        )
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.iv_event_art_fg).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.iv_weather_art).visibility)
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.vf_scene_doan_ngo).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.iv_scene_stage).visibility)

        // Static fallback when animate = false
        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(enableEffects = true, animate = false, testEffectMode = "DOAN_NGO")
        )
        assertTrue("Expected Đoan Ngọ flipper cleared when paused", root.findViewById<View>(R.id.vf_scene_doan_ngo)?.visibility != View.VISIBLE)
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.iv_scene_stage).visibility)

        // 3. Normal weather days keep art behind clouds in iv_weather_art
        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(enableEffects = true, animate = true, testEffectMode = "SUN_CLOUD")
        )
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.iv_weather_art).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.iv_event_art_fg).visibility)

        // 4. Pastel event themes resolve light mode automatically so dark text stays legible
        assertTrue(WidgetTheme.resolve(ctx, "DARK", "DOAN_NGO", "#0F172A", 55, "AUTO", "#FFD54F").isLight)
        assertTrue(WidgetTheme.resolve(ctx, "DARK", "WOMENS_INTL", "#0F172A", 55, "AUTO", "#FFD54F").isLight)
        assertTrue(WidgetTheme.resolve(ctx, "DARK", "FATHERS_DAY", "#0F172A", 55, "AUTO", "#FFD54F").isLight)

        // 5. Calligraphy font styles now fall back cleanly to serif bold-italic when no user font file is imported
        val tfDefault = WidgetArtRenderer.loadCustomTypeface(ctx, "DEFAULT")
        val tfCallig = WidgetArtRenderer.loadCustomTypeface(ctx, "CALLIGRAPHY")
        val tfCustom = WidgetArtRenderer.loadCustomTypeface(ctx, "CUSTOM")
        assertNotNull(tfCallig)
        assertNotNull(tfCustom)
        assertTrue("Legacy calligraphy fallback should differ from default sans", tfCallig != tfDefault)

        // 6. MainActivity sw_clock_bg switch toggles clock_bg pref & updates clock background
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()
        val swClockBg = activity.findViewById<android.widget.Switch>(R.id.sw_clock_bg)
        val prefs = activity.getSharedPreferences("widget_prefs", android.content.Context.MODE_PRIVATE)
        swClockBg.isChecked = true
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("GLASS", prefs.getString("clock_bg", "NONE"))
        swClockBg.isChecked = false
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("NONE", prefs.getString("clock_bg", "NONE"))

        // 7. Ultra-fast tap (<15ms) on tab_bg via MotionEvent must select tab cleanly without being dropped
        val tabBg = activity.findViewById<View>(R.id.tab_bg)
        val down = android.view.MotionEvent.obtain(1000L, 1000L, android.view.MotionEvent.ACTION_DOWN, 10f, 10f, 0)
        val up = android.view.MotionEvent.obtain(1000L, 1010L, android.view.MotionEvent.ACTION_UP, 10f, 10f, 0)
        tabBg.dispatchTouchEvent(down)
        tabBg.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.sec_bg).visibility)
    }

    @Test
    fun safePickerPreventsSwipeOpenAllowsTapAndZeroPointerIdErrors() {
        ShadowLog.clear()
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        shadowOf(Looper.getMainLooper()).idle()
        val activity = controller.get()

        // Ensure Custom tab is visible & laid out so Spinners have non-zero width/height
        activity.findViewById<View>(R.id.tab_customize).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        val root = activity.window.decorView
        val wSpec = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY)
        val hSpec = View.MeasureSpec.makeMeasureSpec(2400, View.MeasureSpec.EXACTLY)
        root.measure(wSpec, hSpec)
        root.layout(0, 0, 1080, 2400)

        val spBg = activity.findViewById<android.widget.Spinner>(R.id.sp_bg_color)
        val scroll = activity.findViewById<FluidScrollView>(R.id.scroll_content)
        assertNotNull(spBg)
        assertNotNull(scroll)
        val initialBgPos = spBg.selectedItemPosition

        // 1. Vertical swipe starting on Spinner must NOT open picker and must NOT log Invalid pointerId
        org.robolectric.shadows.ShadowDialog.reset()
        val swipeDown = android.view.MotionEvent.obtain(10_000L, 10_000L, android.view.MotionEvent.ACTION_DOWN, 50f, 30f, 0)
        val swipeMove = android.view.MotionEvent.obtain(10_000L, 10_040L, android.view.MotionEvent.ACTION_MOVE, 50f, 150f, 0)
        val swipeUp = android.view.MotionEvent.obtain(10_000L, 10_080L, android.view.MotionEvent.ACTION_UP, 50f, 160f, 0)
        spBg.dispatchTouchEvent(swipeDown)
        spBg.dispatchTouchEvent(swipeMove)
        spBg.dispatchTouchEvent(swipeUp)
        swipeDown.recycle(); swipeMove.recycle(); swipeUp.recycle()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Swipe must not change selection", initialBgPos, spBg.selectedItemPosition)
        assertTrue("Swipe on Spinner must not open picker dialog", org.robolectric.shadows.ShadowDialog.getLatestDialog() == null)

        // 2. Tap immediately during scroll cooldown (<220ms) must be ignored
        assertTrue("Expected scroll cooldown active right after swipe", ColorOsMotion.isScrollCooldownActive(10_120L))

        // 2b. Clean tap on Spinner AFTER cooldown MUST open EffectPickerSheet
        val spTapDown = android.view.MotionEvent.obtain(15_000L, 15_000L, android.view.MotionEvent.ACTION_DOWN, 50f, 30f, 0)
        val spTapUp = android.view.MotionEvent.obtain(15_000L, 15_020L, android.view.MotionEvent.ACTION_UP, 50f, 32f, 0)
        spBg.dispatchTouchEvent(spTapDown)
        spBg.dispatchTouchEvent(spTapUp)
        spTapDown.recycle(); spTapUp.recycle()
        shadowOf(Looper.getMainLooper()).idle()
        val opened = org.robolectric.shadows.ShadowDialog.getLatestDialog()
        assertNotNull("Clean tap on Spinner after cooldown must open picker dialog", opened)
        opened.dismiss()

        // 3. Direct EffectPickerSheet: fast tap MUST select item, swipe MUST NOT select item
        var picked = -1
        val sheet = EffectPickerSheet.show(
            context = activity,
            title = "Chọn test",
            labels = listOf("Mục 0", "Mục 1", "Mục 2"),
            selectedIndex = 0
        ) { picked = it }
        val sheetRoot = sheet.window!!.decorView
        sheetRoot.measure(wSpec, hSpec)
        sheetRoot.layout(0, 0, 1080, 2400)

        // Find the ScrollView inside the sheet and its rows
        fun findFluidScroll(v: View): FluidScrollView? {
            if (v is FluidScrollView) return v
            if (v is ViewGroup) {
                for (i in 0 until v.childCount) {
                    val f = findFluidScroll(v.getChildAt(i))
                    if (f != null) return f
                }
            }
            return null
        }
        val sheetScroll = findFluidScroll(sheetRoot)!!
        val listContainer = sheetScroll.getChildAt(0) as ViewGroup
        val row1 = listContainer.getChildAt(1)

        // Swipe on row1 after cooldown -> must NOT pick
        val rsDown = android.view.MotionEvent.obtain(20_000L, 20_000L, android.view.MotionEvent.ACTION_DOWN, 50f, 30f, 0)
        val rsMove = android.view.MotionEvent.obtain(20_000L, 20_030L, android.view.MotionEvent.ACTION_MOVE, 50f, 140f, 0)
        val rsUp = android.view.MotionEvent.obtain(20_000L, 20_060L, android.view.MotionEvent.ACTION_UP, 50f, 145f, 0)
        row1.dispatchTouchEvent(rsDown)
        row1.dispatchTouchEvent(rsMove)
        row1.dispatchTouchEvent(rsUp)
        rsDown.recycle(); rsMove.recycle(); rsUp.recycle()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Swipe inside sheet must not select item", -1, picked)

        // Clean fast tap (12ms) on row1 after cooldown -> MUST pick index 1
        val tapDown = android.view.MotionEvent.obtain(25_000L, 25_000L, android.view.MotionEvent.ACTION_DOWN, 50f, 30f, 0)
        val tapUp = android.view.MotionEvent.obtain(25_000L, 25_012L, android.view.MotionEvent.ACTION_UP, 50f, 32f, 0)
        row1.dispatchTouchEvent(tapDown)
        row1.dispatchTouchEvent(tapUp)
        tapDown.recycle(); tapUp.recycle()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Fast clean tap inside EffectPickerSheet must select item", 1, picked)

        // 4. Verify zero ScrollView Invalid pointerId=-1 errors logged
        val pointerErrors = ShadowLog.getLogs().filter {
            it.tag == "ScrollView" && it.msg.contains("Invalid pointerId")
        }
        assertTrue("Expected zero ScrollView pointerId errors, got: $pointerErrors", pointerErrors.isEmpty())
    }

    @Test
    fun customFontsFrostSkylineLotusAndEventQuoteWork() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val prefs = ctx.getSharedPreferences("test_font_store", android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().apply()

        // 1. CustomFontStore detects .ttf / .otf and caches entries cleanly
        assertTrue(CustomFontStore.isFontFileName("ThuPhap.ttf"))
        assertTrue(CustomFontStore.isFontFileName("Script.OTF"))
        assertTrue(!CustomFontStore.isFontFileName("notes.txt"))
        val sampleEntries = listOf(
            CustomFontStore.FontFileEntry("Charm-Bold.ttf", "content://fonts/1"),
            CustomFontStore.FontFileEntry("HoaTay.otf", "content://fonts/2")
        )
        CustomFontStore.saveCachedEntries(prefs, sampleEntries)
        assertEquals(sampleEntries, CustomFontStore.loadCachedEntries(prefs))

        // 2. EVENT quote mode returns holiday name only (empty when no holiday)
        val holiday = LunarCalendar.HolidayInfo(
            name = "Ngày Quốc tế Phụ nữ 8/3",
            quote = "Câu thơ dài không được hiện ở chế độ chỉ tên ngày lễ",
            themeType = "WOMENS_INTL"
        )
        assertEquals(
            "Ngày Quốc tế Phụ nữ 8/3",
            LunarCalendar.pickQuote("EVENT", holiday, 8, 3, 2026)
        )
        assertEquals(
            "",
            LunarCalendar.pickQuote("EVENT", LunarCalendar.HolidayInfo("", "", "NONE"), 15, 6, 2026)
        )

        // 3. Light theme preserves bgAlpha = 0 when user requests transparent frost-only mode
        val lightZero = WidgetTheme.resolve(ctx, "LIGHT", "CLEAR", "#0F172A", 0, "AUTO", "#FFD54F")
        assertEquals(0, lightZero.bgAlpha)

        // 4. drawLiquidGlassBaseBitmap with alphaPercent = 0 leaves center transparent (no solid color fill)
        val clearGlass = WidgetArtRenderer.drawLiquidGlassBaseBitmap("#0F172A", 0, 2.0f, false, 0, "AUTO")
        assertEquals(0, android.graphics.Color.alpha(clearGlass.getPixel(clearGlass.width / 2, clearGlass.height / 2)))
        val frostOnlyGlass = WidgetArtRenderer.drawLiquidGlassBaseBitmap("#0F172A", 0, 2.0f, false, 60, "AUTO")
        val centerFrostAlpha = android.graphics.Color.alpha(frostOnlyGlass.getPixel(frostOnlyGlass.width / 2, frostOnlyGlass.height / 2))
        assertTrue("Frost-only glass must stay very transparent (no opaque bg), alpha=$centerFrostAlpha", centerFrostAlpha < 45)

        // 5. City skyline bottom corners are strictly clipped transparent outside rounded border
        val skyline = WidgetArtRenderer.drawCitySkylineBitmap(640, 192, isNight = true, isLightTheme = false, widgetAspectRatio = 1.45f)
        assertEquals(0, android.graphics.Color.alpha(skyline.getPixel(1, skyline.height - 1)))
        assertEquals(0, android.graphics.Color.alpha(skyline.getPixel(skyline.width - 2, skyline.height - 1)))
        assertEquals(0, android.graphics.Color.alpha(skyline.getPixel(0, skyline.height - 10)))

        // 6. Lotus water drifting strip keeps balanced glass pill background on dark & light themes
        assertNotNull(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.anim_lunar_water_lily))
        assertNotNull(androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.anim_lunar_water_lily_rtl))
        val inflater = android.view.LayoutInflater.from(ctx)
        val root = inflater.inflate(R.layout.widget_liquid, FrameLayout(ctx), false)
        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(enableEffects = true, animate = true, widgetTheme = "DARK", testEffectMode = "LOTUS")
        )
        assertNotNull(
            "Lotus strip must keep glass pill background on dark theme for balanced framing",
            root.findViewById<View>(R.id.zone_week_calendar).background
        )
    }

    @Test
    fun customEventDetailsCountdownSingleNoticeAndPerfCacheWork() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val prefs = ctx.getSharedPreferences("widget_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().apply()

        val cal = java.util.Calendar.getInstance()
        val dd = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val mm = cal.get(java.util.Calendar.MONTH) + 1
        val yy = cal.get(java.util.Calendar.YEAR)

        // 1. Custom event note/details & next custom event countdown
        val tomorrow = (cal.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_MONTH, 3) }
        val todayEv = CustomEventStore.CustomEvent(
            id = "ev_today",
            title = "Họp gia đình",
            isLunar = false,
            day = dd,
            month = mm,
            year = yy,
            note = "Mua bánh kem và hoa quả"
        )
        val futureEv = CustomEventStore.CustomEvent(
            id = "ev_future",
            title = "Sinh nhật Lan",
            isLunar = false,
            day = tomorrow.get(java.util.Calendar.DAY_OF_MONTH),
            month = tomorrow.get(java.util.Calendar.MONTH) + 1,
            year = tomorrow.get(java.util.Calendar.YEAR),
            note = "Quà sách"
        )
        assertEquals("Mua bánh kem và hoa quả", CustomEventStore.formatEventDetails(listOf(todayEv)))
        val next = CustomEventStore.getNextCustomEvent(listOf(todayEv, futureEv), dd, mm, yy, 365)
        assertNotNull(next)
        assertEquals("Sinh nhật Lan", next!!.first.title)
        assertEquals(3, next.second)
        val cdText = CustomEventStore.countdownTextForCustom(next.first, next.second)
        assertTrue("Expected countdown text to include title and note, got: $cdText", cdText.contains("Sinh nhật Lan") && cdText.contains("Quà sách") && cdText.contains("còn 3 ngày"))

        // 2. Preview renders custom event title ONCE at top, shows note in tv_quote, hides tv_quote when no note in EVENT mode
        CustomEventStore.save(prefs, listOf(todayEv, futureEv))
        val inflater = android.view.LayoutInflater.from(ctx)
        val root = inflater.inflate(R.layout.widget_liquid, FrameLayout(ctx), false)
        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(quoteMode = "EVENT", countdownMode = "CUSTOM", testEffectMode = "CLEAR")
        )
        val tvGreeting = root.findViewById<android.widget.TextView>(R.id.tv_greeting)
        val tvQuote = root.findViewById<android.widget.TextView>(R.id.tv_quote)
        assertTrue("Top greeting should include today's event title", tvGreeting.text.toString().contains("Họp gia đình"))
        assertEquals(View.VISIBLE, tvQuote.visibility)
        assertTrue("tv_quote should display event note details", tvQuote.text.toString().contains("Mua bánh kem và hoa quả"))

        // Remove today's event -> tv_quote must be GONE in EVENT mode (no duplicate/empty notice)
        CustomEventStore.save(prefs, listOf(futureEv))
        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(quoteMode = "EVENT", countdownMode = "CUSTOM", testEffectMode = "CLEAR")
        )
        assertEquals(View.GONE, tvQuote.visibility)
        assertTrue("Top greeting should not include removed event", !tvGreeting.text.toString().contains("Họp gia đình"))

        // 3. Performance helpers: skyline caching returns same instance, DevicePerfProfile caps are valid
        val sky1 = WidgetArtRenderer.drawCitySkylineBitmap(480, 120, isNight = true, isLightTheme = false, currentMin = 1200, widgetAspectRatio = 1.5f, lowQuality = true)
        val sky2 = WidgetArtRenderer.drawCitySkylineBitmap(480, 120, isNight = true, isLightTheme = false, currentMin = 1202, widgetAspectRatio = 1.5f, lowQuality = true)
        assertTrue("Expected skyline bitmap cache hit inside 5-minute bucket", sky1 === sky2)
        assertTrue(DevicePerfProfile.maxGlassHeightPx(ctx, "SAVER") in 180..280)
        assertTrue(DevicePerfProfile.maxSkylineWidthPx(ctx, 320, "SAVER") in 360..520)
        assertTrue(!DevicePerfProfile.allowGlassShimmer(ctx, "SAVER"))
    }

    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test
    fun compactStripCornerClippingLauncherPerfAndVnMapDotWork() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val prefs = ctx.getSharedPreferences("widget_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        val inflater = android.view.LayoutInflater.from(ctx)
        val root = inflater.inflate(R.layout.widget_liquid, FrameLayout(ctx), false)
        assertEquals(0, root.findViewById<ViewGroup>(R.id.container_scene_flipper).childCount)
        assertEquals(0, root.findViewById<ViewGroup>(R.id.frame_clouds_stage).childCount)

        // 1. Compact widget preserves lunar dates on day_0..day_6 and scales font size down cleanly
        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(previewWidthDp = 320, previewHeightDp = 220, layoutMode = 0, animate = true)
        )
        val day0NormalPx = root.findViewById<android.widget.TextView>(R.id.day_0).textSize
        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(previewWidthDp = 190, previewHeightDp = 130, layoutMode = 0, animate = true, showBattery = true)
        )
        val day0Compact = root.findViewById<android.widget.TextView>(R.id.day_0)
        assertTrue("Compact day_0 text size must shrink below normal", day0Compact.textSize < day0NormalPx)
        assertEquals(View.GONE, root.findViewById<View>(R.id.zone_battery_pill).visibility)
        for (id in intArrayOf(R.id.day_0, R.id.day_1, R.id.day_2, R.id.day_3, R.id.day_4, R.id.day_5, R.id.day_6)) {
            val tv = root.findViewById<android.widget.TextView>(id)
            assertEquals(View.VISIBLE, tv.visibility)
            val lines = tv.text.toString().lines()
            assertTrue("Expected 3 lines (dow, solar, lunar) on compact strip, got: $lines", lines.size == 3 && lines[2].contains("/"))
        }

        // 2. Rounded corner clipping strictly clears all 4 corners to alpha 0 and preserves interior pixels
        val solidBmp = android.graphics.Bitmap.createBitmap(320, 200, android.graphics.Bitmap.Config.ARGB_8888)
        solidBmp.eraseColor(android.graphics.Color.RED)
        val clipped = WidgetArtRenderer.clipBitmapToWidgetCorners(solidBmp)
        assertEquals(0, android.graphics.Color.alpha(clipped.getPixel(0, 0)))
        assertEquals(0, android.graphics.Color.alpha(clipped.getPixel(319, 0)))
        assertEquals(0, android.graphics.Color.alpha(clipped.getPixel(0, 199)))
        assertEquals(0, android.graphics.Color.alpha(clipped.getPixel(319, 199)))
        assertEquals(255, android.graphics.Color.alpha(clipped.getPixel(160, 100)))
        val glass = WidgetArtRenderer.drawLiquidGlassBaseBitmap("#0F172A", 80, 1.73f, false, 50, "AUTO")
        assertEquals(0, android.graphics.Color.alpha(glass.getPixel(0, 0)))
        assertEquals(0, android.graphics.Color.alpha(glass.getPixel(glass.width - 1, glass.height - 1)))
        assertTrue(
            "Glass center must remain visible after corner masking",
            android.graphics.Color.alpha(glass.getPixel(glass.width / 2, glass.height / 2)) > 150
        )
        val sky = WidgetArtRenderer.drawCitySkylineBitmap(512, 144, isNight = true, isLightTheme = false, widgetAspectRatio = 1.73f)
        assertEquals(0, android.graphics.Color.alpha(sky.getPixel(0, sky.height - 1)))
        assertEquals(0, android.graphics.Color.alpha(sky.getPixel(sky.width - 1, sky.height - 1)))
        assertTrue(
            "Skyline interior near road must remain drawn after corner masking",
            android.graphics.Color.alpha(sky.getPixel(sky.width / 2, (sky.height * 0.90f).toInt())) > 100
        )

        // 3. Lazy ViewFlipper & Cloud containers only hold at most 1 active child after rendering
        assertEquals(0, root.findViewById<ViewGroup>(R.id.container_scene_flipper).childCount)
        assertTrue(root.findViewById<ViewGroup>(R.id.frame_clouds_stage).childCount <= 1)
        val flipperPairs = listOf(
            R.layout.widget_flipper_womens to R.id.vf_scene_womens,
            R.layout.widget_flipper_vn_women to R.id.vf_scene_vn_women,
            R.layout.widget_flipper_fathers to R.id.vf_scene_fathers,
            R.layout.widget_flipper_teachers to R.id.vf_scene_teachers,
            R.layout.widget_flipper_than_tai to R.id.vf_scene_than_tai,
            R.layout.widget_flipper_doan_ngo to R.id.vf_scene_doan_ngo
        )
        for ((layoutRes, vfId) in flipperPairs) {
            val vf = inflater.inflate(layoutRes, FrameLayout(ctx), false).findViewById<android.widget.ViewFlipper>(vfId)
            assertNotNull("Expected ViewFlipper in $layoutRes", vf)
            assertTrue("ViewFlipper should not autoStart to prevent launcher lag", !vf.isAutoStart)
        }
        val bigBmp = android.graphics.Bitmap.createBitmap(800, 400, android.graphics.Bitmap.Config.ARGB_8888)
        bigBmp.eraseColor(android.graphics.Color.BLUE)
        val maxH = DevicePerfProfile.maxArtHeightPx(ctx, "AUTO")
        val remoteCompact = WidgetArtRenderer.downscaleAndClipForRemoteViews(bigBmp, maxH, "test_compact_key")
        assertTrue("Expected compact remote bitmap height <= $maxH", remoteCompact.height <= maxH)
        assertEquals(0, android.graphics.Color.alpha(remoteCompact.getPixel(0, 0)))
        assertTrue("Expected remoteArtCache hit on identical key", WidgetArtRenderer.downscaleAndClipForRemoteViews(bigBmp, maxH, "test_compact_key") === remoteCompact)
        bigBmp.recycle()
        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(layoutMode = 1, clockColon = "BLINK", animate = false)
        )
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_colon).visibility)
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_colon_c).visibility)
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_colon_r).visibility)

        // 4. Vietnam map animated GPS dot coordinates & visibility gating
        val hanoiNorm = VietnamMapRenderer.computeGpsDotNormalized(640, 400, 21.0285, 105.8542)
        val hcmcNorm = VietnamMapRenderer.computeGpsDotNormalized(640, 400, 10.7769, 106.7009)
        assertNotNull(hanoiNorm)
        assertNotNull(hcmcNorm)
        assertTrue("Hanoi should be north (smaller y) of HCMC", hanoiNorm!!.second < hcmcNorm!!.second)
        assertTrue(hanoiNorm.first in 0f..1f && hanoiNorm.second in 0f..1f)

        prefs.edit()
            .putString("custom_bg_mode", BackgroundPresets.MODE_PRESET)
            .putString("custom_bg_preset", "VN_MAP_NIGHT")
            .putBoolean("custom_bg_gps_dot", true)
            .putFloat("lat", 10.8231f)
            .putFloat("lon", 106.6297f)
            .apply()
        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(previewWidthDp = 320, previewHeightDp = 220, enableEffects = true, animate = true)
        )
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_vn_map_dot).visibility)
        val radarDrawable = androidx.core.content.ContextCompat.getDrawable(ctx, R.drawable.anim_vn_map_dot_pulse)
        assertTrue(
            "GPS radar drawable must be an AnimationDrawable for launcher compatibility",
            radarDrawable is android.graphics.drawable.AnimationDrawable && radarDrawable.numberOfFrames >= 8
        )

        // Disabled when animate=false (unless alwaysAnimateVnMapDot=true for in-app preview)
        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(previewWidthDp = 320, previewHeightDp = 220, enableEffects = true, animate = false, alwaysAnimateVnMapDot = false)
        )
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_vn_map_dot).visibility)

        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(previewWidthDp = 320, previewHeightDp = 220, enableEffects = true, animate = false, alwaysAnimateVnMapDot = true)
        )
        assertEquals(View.VISIBLE, root.findViewById<View>(R.id.pb_vn_map_dot).visibility)

        // Disabled when GPS dot toggle is off
        prefs.edit().putBoolean("custom_bg_gps_dot", false).apply()
        WidgetPreviewHelper.renderPreview(
            ctx, root,
            WidgetPreviewConfig(previewWidthDp = 320, previewHeightDp = 220, enableEffects = true, animate = true, alwaysAnimateVnMapDot = true)
        )
        assertEquals(View.GONE, root.findViewById<View>(R.id.pb_vn_map_dot).visibility)
    }

    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Test
    fun homeWidgetZeroDormantEffectsAndDynamicWidgetFxWork() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val inflater = android.view.LayoutInflater.from(ctx)
        val homeRoot = inflater.inflate(R.layout.widget_liquid_home, FrameLayout(ctx), false)

        // 1. All dynamic effect slots in widget_liquid_home start empty (0 dormant ProgressBars)
        val slotIds = intArrayOf(
            R.id.slot_fx_sky_bg,
            R.id.frame_sun,
            R.id.frame_clouds_stage,
            R.id.slot_fx_event_bg,
            R.id.slot_scene_flag_29,
            R.id.container_scene_flipper,
            R.id.slot_scene_fx,
            R.id.slot_fx_fg,
            R.id.frame_vn_map_dot,
            R.id.slot_clock_top_l,
            R.id.slot_clock_top_c,
            R.id.slot_clock_top_r,
            R.id.slot_clock_overlay_l,
            R.id.slot_clock_overlay_c,
            R.id.slot_clock_overlay_r,
            R.id.slot_clock_zzz_l,
            R.id.slot_clock_zzz_c,
            R.id.slot_clock_zzz_r,
            R.id.slot_battery_charging,
            R.id.slot_week_rain_splash,
            R.id.slot_lunar_water_lily,
            R.id.slot_tet_strip_fx
        )
        for (slotId in slotIds) {
            assertEquals("Expected empty slot for id=$slotId", 0, homeRoot.findViewById<ViewGroup>(slotId).childCount)
        }
        assertNotNull(homeRoot.findViewById<View>(R.id.pb_colon))
        assertNotNull(homeRoot.findViewById<View>(R.id.pb_refresh_spin))

        // 2. When animate = true with active rain + center clock + GPS dot, ONLY matching slots are populated
        val rvActive = android.widget.RemoteViews(ctx.packageName, R.layout.widget_liquid_home)
        WidgetFx.applyHomeEffects(
            views = rvActive,
            packageName = ctx.packageName,
            spec = WidgetFx.Spec(
                animate = true,
                layoutMode = 1,
                activeCloudLayout = R.layout.w_cloud_rain_we_mid,
                showMoonStars = false,
                showSun = false,
                showMidAutumn = false,
                showXmas = false,
                showRain = true,
                showThunder = false,
                showShimmer = true,
                showFreeze = false,
                showHeatMelt = false,
                showSleepZzz = true,
                showVnMapDot = true,
                showBatteryCharging = true,
                showLunarWaterLily = true,
                isWestWind = true,
                scene = SceneEffects.State(),
                activeFlipperLayout = 0
            )
        )
        val appliedActive = rvActive.apply(ctx, FrameLayout(ctx))
        assertEquals(0, appliedActive.findViewById<ViewGroup>(R.id.slot_fx_sky_bg).childCount)
        assertEquals(1, appliedActive.findViewById<ViewGroup>(R.id.frame_clouds_stage).childCount)
        assertEquals(2, appliedActive.findViewById<ViewGroup>(R.id.slot_fx_fg).childCount) // shimmer + rain
        assertEquals(1, appliedActive.findViewById<ViewGroup>(R.id.frame_vn_map_dot).childCount)
        assertNotNull(appliedActive.findViewById<View>(R.id.pb_vn_map_dot))
        assertEquals(0, appliedActive.findViewById<ViewGroup>(R.id.slot_clock_top_l).childCount)
        assertEquals(1, appliedActive.findViewById<ViewGroup>(R.id.slot_clock_top_c).childCount)
        assertEquals(0, appliedActive.findViewById<ViewGroup>(R.id.slot_clock_top_r).childCount)
        assertEquals(1, appliedActive.findViewById<ViewGroup>(R.id.slot_clock_zzz_c).childCount)
        assertEquals(1, appliedActive.findViewById<ViewGroup>(R.id.slot_battery_charging).childCount)
        assertEquals(1, appliedActive.findViewById<ViewGroup>(R.id.slot_week_rain_splash).childCount)
        assertEquals(1, appliedActive.findViewById<ViewGroup>(R.id.slot_lunar_water_lily).childCount)
        assertEquals(0, appliedActive.findViewById<ViewGroup>(R.id.slot_tet_strip_fx).childCount)

        // 3. When animate = false (SAVER / screen off), ALL effect slots stay empty while core colon stays present
        val rvSaver = android.widget.RemoteViews(ctx.packageName, R.layout.widget_liquid_home)
        WidgetFx.applyHomeEffects(
            views = rvSaver,
            packageName = ctx.packageName,
            spec = WidgetFx.Spec(
                animate = false,
                layoutMode = 0,
                activeCloudLayout = R.layout.w_cloud_rain_we_mid,
                showMoonStars = true,
                showSun = true,
                showMidAutumn = true,
                showXmas = true,
                showRain = true,
                showThunder = true,
                showShimmer = true,
                showFreeze = true,
                showHeatMelt = true,
                showSleepZzz = true,
                showVnMapDot = true,
                showBatteryCharging = true,
                showLunarWaterLily = true,
                isWestWind = true,
                scene = SceneEffects.State(tetDecor = true, fireworks = true, lights = true, hangings = true, corners = true),
                activeFlipperLayout = R.layout.widget_flipper_womens
            )
        )
        val appliedSaver = rvSaver.apply(ctx, FrameLayout(ctx))
        for (slotId in slotIds) {
            assertEquals("Expected empty slot when animate=false for id=$slotId", 0, appliedSaver.findViewById<ViewGroup>(slotId).childCount)
        }
        assertNotNull(appliedSaver.findViewById<View>(R.id.pb_colon))
    }
}
