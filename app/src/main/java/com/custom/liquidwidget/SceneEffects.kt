package com.custom.liquidwidget

import android.content.Context
import android.graphics.Bitmap

/**
 * Quyết định cảnh + hiệu ứng nào hiện trên "sân khấu" đứng trên dải lịch kính lỏng.
 *  - TET      : cảnh theo ngày âm lịch (dọn nhà -> giao thừa đủ cả nhà -> mùng 5 buồn hiu) + pháo hoa
 *  - NATIONAL : lá cờ đỏ sao vàng tung bay + pháo hoa Tết (30/4, 1/5, 2/9, 24/11...)
 *  - NEW_YEAR : chữ Happy New Year + pháo hoa Tết (1/1 dương lịch)
 */
object SceneEffects {

    data class State(
        val sceneBitmap: Bitmap? = null,
        val tetDecor: Boolean = false,      // đèn lồng + lì xì đung đưa (toàn widget)
        val fireworks: Boolean = false,
        val fireworksFg: Boolean = false,   // pháo hoa tiền cảnh (30/4 - 1/5, Quốc Khánh 2/9)
        val lights: Boolean = false,        // dây đèn chớp tắt quanh dải lịch
        val hangings: Boolean = false,      // vật trang trí đung đưa cuối dải lịch
        val petals: Boolean = false,        // hoa mai rơi
        val fire: Boolean = false,          // lửa + hơi nước nồi bánh chưng
        val clean: Boolean = false,         // chổi quét nhà + bụi
        val sad: Boolean = false,           // mây xám + mưa phùn
        val flag: Boolean = false,          // cờ Việt Nam tung bay
        val flag29: Boolean = false,        // cờ Việt Nam bay phía sau Bác Hồ ngày 2/9
        val flag304: Boolean = false,       // cờ Việt Nam vẫy khớp cán cờ 30/4 - 1/5
        val sparkle: Boolean = false,       // lấp lánh năm mới
        val corners: Boolean = false,       // cành mai / đào ở 4 góc
        val kitchenGods: Boolean = false,   // đưa Táo về trời (23 tháng Chạp ÂL)
        val bronzeDrum: Boolean = false,    // trống đồng Việt Nam (10/3 ÂL · 25/11)
        val womens: Boolean = false,        // 8/3 Quốc tế Phụ nữ (hoa đung đưa)
        val vnWomen: Boolean = false,       // 20/10 Phụ nữ Việt Nam (áo dài & tóc bay)
        val fathers: Boolean = false,       // 21/6 Ngày của Cha (mái tóc đung đưa)
        val mothers: Boolean = false,       // 9/5 Ngày của Mẹ (dây len đung đưa)
        val vuLan: Boolean = false,         // 15/7 ÂL Vu Lan báo hiếu
        val thanTai: Boolean = false,       // 10/1 ÂL Vía Thần Tài (vàng rơi)
        val thanTaiGif: Boolean = false,    // 10/1 ÂL Ông Thần Tài hoạt hình GIF
        val doanNgo: Boolean = false,       // 5/5 ÂL Tết Đoan Ngọ
        val teachers: Boolean = false,      // 20/11 Nhà giáo Việt Nam (sách vở lơ lửng)
        val valentine: Boolean = false      // 14/2 Lễ Tình Nhân
    )

    private val WEATHER_ONLY_EFFECTS = setOf(
        "NONE", "CLEAR", "SUN", "SUN_CLOUD", "CLOUD", "RAIN", "THUNDER",
        "MOON", "MOON_CLOUD", "FREEZE", "MELT"
    )

    fun isEventEffect(enabled: Boolean, activeEffect: String): Boolean =
        enabled && activeEffect !in WEATHER_ONLY_EFFECTS

    /** Mọi lớp hiệu ứng chuyển động (trừ dấu hai chấm đồng hồ) - tắt hết khi tiết kiệm pin. */
    val ANIMATED_IDS = intArrayOf(
        R.id.pb_weather_moon,
        R.id.pb_weather_sun,
        R.id.pb_weather_thunder_flash,
        R.id.pb_weather_thunder,
        *CloudEffects.ALL_CLOUD_IDS,
        R.id.pb_weather_mid_autumn,
        R.id.pb_weather_tet,
        R.id.pb_weather_xmas,
        R.id.pb_weather_firework,
        R.id.pb_weather_firework_fg,
        R.id.pb_scene_petals,
        R.id.pb_scene_fire,
        R.id.pb_scene_clean,
        R.id.pb_scene_sad,
        R.id.pb_scene_flag,
        R.id.pb_scene_flag_29,
        R.id.pb_scene_flag_304,
        R.id.pb_scene_sparkle,
        R.id.pb_tet_corner_tl,
        R.id.pb_tet_corner_tr,
        R.id.pb_tet_corner_bl,
        R.id.pb_tet_corner_br,
        R.id.pb_glass_shimmer,
        R.id.pb_weather_rain,
        R.id.pb_clock_rain_umbrella,
        R.id.pb_clock_heat_ac,
        R.id.pb_clock_freeze,
        R.id.pb_clock_heat_melt,
        R.id.pb_clock_sleep_zzz,
        R.id.pb_clock_rain_umbrella_c,
        R.id.pb_clock_heat_ac_c,
        R.id.pb_clock_freeze_c,
        R.id.pb_clock_heat_melt_c,
        R.id.pb_clock_sleep_zzz_c,
        R.id.pb_clock_rain_umbrella_r,
        R.id.pb_clock_heat_ac_r,
        R.id.pb_clock_freeze_r,
        R.id.pb_clock_heat_melt_r,
        R.id.pb_clock_sleep_zzz_r,
        R.id.pb_week_rain_splash,
        R.id.pb_tet_lights,
        R.id.pb_tet_hangings,
        R.id.pb_scene_kitchen_gods,
        R.id.pb_scene_bronze_drum,
        R.id.pb_scene_womens,
        R.id.vf_scene_womens,
        R.id.pb_scene_vn_women,
        R.id.vf_scene_vn_women,
        R.id.pb_scene_fathers,
        R.id.vf_scene_fathers,
        R.id.pb_scene_mothers,
        R.id.pb_scene_vu_lan,
        R.id.vf_scene_than_tai,
        R.id.pb_scene_than_tai,
        R.id.pb_scene_doan_ngo,
        R.id.vf_scene_doan_ngo,
        R.id.pb_scene_teachers,
        R.id.vf_scene_teachers,
        R.id.pb_scene_valentine,
        R.id.pb_city_rain,
        R.id.pb_vn_map_dot
    )

    /**
     * @param animate false = chế độ tiết kiệm pin: giữ lại hình tĩnh, tắt mọi hiệu ứng chuyển động
     */
    fun resolve(context: Context, enabled: Boolean, animate: Boolean, effect: String, dd: Int, mm: Int, yy: Int): State {
        if (!enabled) return State()
        val full = resolveFull(context, effect, dd, mm, yy, animate)
        return if (animate) full else State(sceneBitmap = full.sceneBitmap)
    }

    /** Chiều cao vùng dải lịch âm + dự báo 7 ngày phía dưới (dp), tự co giãn theo kích thước widget. */
    fun lunarStripClearanceDp(widgetWdp: Int, widgetHdp: Int): Float {
        val fitFactor = minOf(widgetWdp / 320f, widgetHdp / 220f).coerceIn(0.72f, 1.08f)
        return (114f * fitFactor).coerceAtMost(widgetHdp * 0.56f).coerceAtLeast(62f)
    }

    /** Trả nguyên bitmap để ImageView fitCenter cân chỉnh vừa khít vùng sân khấu, không cắt mất tiêu đề kỷ niệm phía trên. */
    fun zoomStageBitmap(src: Bitmap, sizePct: Int): Bitmap = src

    /** Vùng đặt cảnh (px): tính từ mép trên dải lịch âm lên tới viền trên widget, tự tránh đồng hồ khi bật tự tùy chỉnh, kéo tối đa vừa đủ kích thước không cắt chữ. Trả về [trái, trên, phải, dưới]. */
    fun stagePaddingPx(
        context: Context,
        widgetWdp: Int,
        widgetHdp: Int,
        clockSizeSp: Float,
        layoutMode: Int,
        avoid: Boolean,
        sizePct: Int,
        shiftDp: Int,
        shiftUpDp: Int = 0
    ): IntArray {
        val d = context.resources.displayMetrics.density
        val clearanceDp = lunarStripClearanceDp(widgetWdp, widgetHdp)
        val regionH = (widgetHdp - clearanceDp - 2f).coerceAtLeast(52f)
        val regionW = (widgetWdp - 8).coerceAtLeast(100).toFloat()
        val pct = sizePct.coerceIn(50, 150)

        var avoidL = 4f
        var avoidR = 4f
        var avoidT = 4f
        val avoidB = 2f
        if (avoid) {
            val clockW = clockSizeSp * 2.25f + 14f
            when (layoutMode) {
                1 -> avoidT = (clockSizeSp * 0.98f + 10f).coerceAtMost(regionH * 0.40f)
                2 -> avoidR = (clockW * 0.46f).coerceAtMost(regionW * 0.36f)
                else -> avoidL = (clockW * 0.46f).coerceAtMost(regionW * 0.36f)
            }
        }

        var padL = avoidL
        var padR = avoidR
        var padT = avoidT
        var padB = avoidB

        if (pct > 100) {
            // Mở rộng vừa đủ sát giới hạn từ mép trên widget (2dp) đến ngay sát mép dải lịch âm (0dp extra)
            val expandT = ((pct - 100) / 50f).coerceIn(0f, 1f)
            padL = avoidL * (1f - expandT) + 2f * expandT
            padR = avoidR * (1f - expandT) + 2f * expandT
            padT = avoidT * (1f - expandT) + 2f * expandT
            padB = avoidB * (1f - expandT)
        } else if (pct < 100) {
            val shrinkFrac = (100 - pct) / 100f
            val availH = (regionH - avoidT - avoidB).coerceAtLeast(44f)
            val availW = (regionW - avoidL - avoidR).coerceAtLeast(60f)
            val shrinkV = shrinkFrac * availH * 0.72f
            val shrinkH = shrinkFrac * availW * 0.72f
            padT += shrinkV * 0.5f
            padB += shrinkV * 0.5f
            padL += shrinkH * 0.5f
            padR += shrinkH * 0.5f
        }

        if (shiftDp >= 0) padL += shiftDp else padR += -shiftDp
        val maxSide = regionW * 0.58f
        padL = padL.coerceAtMost(maxSide)
        padR = padR.coerceAtMost(maxSide)
        if (regionW - padL - padR < 88f) {
            val over = 88f - (regionW - padL - padR)
            val total = padL + padR
            if (total > 0f) {
                padL = (padL - over * padL / total).coerceAtLeast(2f)
                padR = (padR - over * padR / total).coerceAtLeast(2f)
            }
        }

        // Dịch cảnh từ dưới lên (dải lịch âm -> lên cao), tự dồn khoảng trống trên để không làm mất chữ kỷ niệm
        if (shiftUpDp != 0) {
            if (shiftUpDp > 0) {
                padB += shiftUpDp
                val reclaimTop = (padT - 2f).coerceAtLeast(0f)
                val eatTop = minOf(reclaimTop, shiftUpDp * 0.75f)
                padT = (padT - eatTop).coerceAtLeast(2f)
            } else {
                val pushDown = -shiftUpDp.toFloat()
                val dropB = minOf(padB, pushDown)
                padB -= dropB
                padT += (pushDown - dropB) * 0.5f
            }
        }
        val minStageH = 44f
        val maxExtraBottom = (regionH - padT - minStageH).coerceAtLeast(0f)
        padB = padB.coerceIn(0f, maxExtraBottom)
        padT = padT.coerceIn(2f, (regionH - minStageH).coerceAtLeast(2f))

        val finalBottomDp = (clearanceDp + padB).coerceAtMost(widgetHdp * 0.80f)
        return intArrayOf((padL * d).toInt(), (padT * d).toInt(), (padR * d).toInt(), (finalBottomDp * d).toInt())
    }

    private fun resolveFull(context: Context, effect: String, dd: Int, mm: Int, yy: Int, animate: Boolean): State {
        return when (effect) {
            "TET" -> {
                val scene = LunarCalendar.getTetScene(dd, mm, yy)
                val key = when (scene) {
                    LunarCalendar.SCENE_EMPTY -> "empty"
                    LunarCalendar.SCENE_CLEAN -> "clean"
                    LunarCalendar.SCENE_SAD -> "sad"
                    else -> "full"
                }
                val full = scene == LunarCalendar.SCENE_FULL
                val sad = scene == LunarCalendar.SCENE_SAD
                State(
                    sceneBitmap = TetReunionRenderer.loadScene(context, "tet_scene_$key"),
                    tetDecor = true,
                    fireworks = full,
                    lights = !sad,
                    hangings = !sad,
                    petals = full,
                    fire = full,
                    clean = scene == LunarCalendar.SCENE_CLEAN,
                    sad = sad,
                    corners = !sad
                )
            }
            "NATIONAL" -> State(
                sceneBitmap = WidgetArtRenderer.renderNational304Scene(context, yy),
                fireworksFg = true,
                flag304 = true
            )
            "NATIONAL_29" -> State(
                sceneBitmap = WidgetArtRenderer.renderIndependenceSep2Scene(context, yy),
                fireworksFg = true,
                flag29 = true,
                sparkle = true
            )
            "UNCLE_HO" -> State(petals = true, sparkle = true)
            "XMAS" -> State(lights = true, sparkle = true)
            "WOMENS_INTL" -> State(
                sceneBitmap = WidgetArtRenderer.renderWomens83Scene(context),
                womens = true,
                sparkle = true
            )
            "VN_WOMEN" -> State(
                sceneBitmap = if (animate) {
                    WidgetArtRenderer.renderVnWomen2010YearOverlay(yy)
                } else {
                    WidgetArtRenderer.renderVnWomen2010Scene(context, yy)
                },
                vnWomen = true,
                sparkle = true
            )
            "FATHERS_DAY" -> State(
                sceneBitmap = WidgetArtRenderer.renderFathersDayScene(context),
                fathers = true,
                sparkle = true
            )
            "MOTHERS_DAY" -> State(
                sceneBitmap = WidgetArtRenderer.renderMothersDayScene(context),
                mothers = true,
                sparkle = true
            )
            "VU_LAN" -> State(vuLan = true, sparkle = true)
            "THAN_TAI" -> State(
                sceneBitmap = WidgetArtRenderer.renderThanTaiStaticScene(context),
                thanTai = true,
                thanTaiGif = true,
                lights = true,
                sparkle = true
            )
            "DOAN_NGO" -> State(
                sceneBitmap = WidgetArtRenderer.renderDoanNgoScene(context),
                doanNgo = true,
                sparkle = true
            )
            "TEACHERS_DAY" -> State(
                sceneBitmap = WidgetArtRenderer.renderTeachersDayScene(context),
                teachers = true,
                sparkle = true
            )
            "VALENTINE" -> State(valentine = true, sparkle = true)
            "NEW_YEAR" -> State(
                sceneBitmap = WidgetArtRenderer.renderNewYearScene(context, yy),
                fireworks = true, lights = true, sparkle = true
            )
            "KITCHEN_GODS" -> State(
                sceneBitmap = WidgetArtRenderer.renderKitchenGodsScene(context),
                kitchenGods = true, lights = true, sparkle = true
            )
            "BRONZE_DRUM" -> State(
                bronzeDrum = true, sparkle = true
            )
            else -> State()
        }
    }
}
