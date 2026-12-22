package com.custom.liquidwidget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color

/**
 * Giao diện SÁNG / TỐI của widget.
 *  - AUTO  : theo chế độ tối của hệ thống
 *  - LIGHT : kính sáng, chữ tối
 *  - DARK  : kính tối, chữ sáng
 * Các cảnh đêm / lễ hội (trăng, giông, Tết, Quốc khánh, Năm mới, Giáng sinh, Trung thu) có nền tranh tối
 * nên luôn dùng kính tối để chữ và hình đọc rõ.
 */
object WidgetTheme {

    data class Resolved(
        val isLight: Boolean,
        val bgHex: String,
        val bgAlpha: Int,
        val mainColor: Int,
        val accentColor: Int,
        val redDayColor: Int
    )

    private val ALWAYS_DARK = setOf(
        "MOON", "MOON_CLOUD", "THUNDER", "TET", "NATIONAL", "NATIONAL_29",
        "UNCLE_HO", "NEW_YEAR", "XMAS", "MID_AUTUMN", "KITCHEN_GODS", "BRONZE_DRUM",
        "VU_LAN", "THAN_TAI", "TEACHERS_DAY", "VALENTINE"
    )

    private val ALWAYS_LIGHT_PASTEL = setOf(
        "WOMENS_INTL", "VN_WOMEN", "DOAN_NGO", "FATHERS_DAY", "MOTHERS_DAY"
    )

    fun parseColorSafe(hex: String?, fallback: Int): Int {
        if (hex.isNullOrBlank()) return fallback
        return try {
            Color.parseColor(hex.trim())
        } catch (_: Exception) {
            fallback
        }
    }

    fun formatHex(color: Int, includeAlpha: Boolean = false): String = if (includeAlpha) {
        String.format("#%08X", color)
    } else {
        String.format("#%06X", 0xFFFFFF and color)
    }

    fun systemIsNight(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    fun resolve(
        context: Context,
        mode: String,
        activeEffect: String,
        bgHex: String,
        bgAlpha: Int,
        textHex: String,
        accentHex: String
    ): Resolved {
        val wantLight = when (mode) {
            "LIGHT" -> true
            "DARK" -> false
            else -> !systemIsNight(context)
        }
        val light = (wantLight || activeEffect in ALWAYS_LIGHT_PASTEL) && activeEffect !in ALWAYS_DARK
        val accent = parseColorSafe(accentHex, Color.parseColor("#FFD54F"))
        if (!light) {
            val darkMain = if (textHex.equals("AUTO", true)) Color.WHITE else parseColorSafe(textHex, Color.WHITE)
            return Resolved(false, bgHex, bgAlpha, darkMain, accent, Color.parseColor("#FF8A80"))
        }
        val base = parseColorSafe(bgHex, Color.parseColor("#0F172A"))
        val frosted = mix(base, Color.parseColor("#DDE6F2"), 0.62f)
        val hex = String.format("#%06X", 0xFFFFFF and frosted)
        val main = if (textHex.equals("AUTO", true) || textHex.equals("#FFFFFF", true)) {
            Color.parseColor("#0F172A")
        } else {
            parseColorSafe(textHex, Color.parseColor("#0F172A"))
        }
        val acc = if (accentHex.equals("#FFFFFF", true)) Color.parseColor("#1D4ED8") else mix(accent, Color.BLACK, 0.42f)
        val resolvedAlpha = if (bgAlpha <= 0) 0 else (bgAlpha + 10).coerceAtMost(86)
        return Resolved(true, hex, resolvedAlpha, main, acc, Color.parseColor("#B91C1C"))
    }

    /** Màu chữ đồng hồ theo lựa chọn hoặc mã màu #RRGGBB; nền sáng thì tự cân chỉnh cho dễ đọc. */
    fun clockColor(mode: String, style: Resolved): Int {
        if (mode.startsWith("#")) {
            val custom = parseColorSafe(mode, style.mainColor)
            return if (style.isLight && Color.red(custom) + Color.green(custom) + Color.blue(custom) > 650) {
                mix(custom, Color.BLACK, 0.48f)
            } else custom
        }
        val raw = when (mode) {
            "ACCENT" -> return style.accentColor
            "GOLD" -> Color.parseColor("#FFD54F")
            "ICE" -> Color.parseColor("#7DD3FC")
            "ROSE" -> Color.parseColor("#FDA4AF")
            "MINT" -> Color.parseColor("#6EE7B7")
            else -> return style.mainColor
        }
        return if (style.isLight) mix(raw, Color.BLACK, 0.45f) else raw
    }

    private fun mix(a: Int, b: Int, t: Float): Int {
        val r = (Color.red(a) * (1 - t) + Color.red(b) * t).toInt()
        val g = (Color.green(a) * (1 - t) + Color.green(b) * t).toInt()
        val bl = (Color.blue(a) * (1 - t) + Color.blue(b) * t).toInt()
        return Color.rgb(r, g, bl)
    }
}
