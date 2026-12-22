package com.custom.liquidwidget

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * Quản lý hình nền tuỳ chọn của widget:
 *  - DEFAULT : nền kính lỏng mặc định (trong suốt / mờ sương)
 *  - PRESET  : thư viện mẫu sẵn có (Bản đồ Việt Nam Ngày/Đêm kèm Hoàng Sa, Trường Sa, Phú Quốc & chấm sáng GPS,
 *              Vịnh Hạ Long, Phố cổ Hội An, Sa Pa, Phú Quốc, Cực quang, Hoàng hôn biển)
 *  - GALLERY : ảnh do người dùng chọn từ thiết bị bằng Photo Picker không cần quyền
 */
object BackgroundPresets {

    const val MODE_DEFAULT = "DEFAULT"
    const val MODE_PRESET = "PRESET"
    const val MODE_GALLERY = "GALLERY"

    const val CUSTOM_FILE_NAME = "custom_widget_bg.jpg"

    data class Preset(
        val id: String,
        val title: String,
        val subtitle: String,
        val drawableRes: Int = 0
    )

    val PRESETS: List<Preset> = listOf(
        Preset(MODE_DEFAULT, "Kính lỏng mặc định", "Trong suốt, đổi màu theo chủ đề"),
        Preset("VN_MAP_NIGHT", "Bản đồ Việt Nam (Đêm)", "Hoàng Sa · Trường Sa · Phú Quốc · Chấm GPS"),
        Preset("VN_MAP_DAY", "Bản đồ Việt Nam (Ngày)", "Biển Đông xanh · Đảo & chấm sáng GPS"),
        Preset("HA_LONG", "Vịnh Hạ Long", "Hoàng hôn kỳ quan thiên nhiên", R.drawable.bg_preset_halong),
        Preset("HOI_AN", "Phố cổ Hội An", "Đêm đèn lồng soi bóng sông Hoài", R.drawable.bg_preset_hoian),
        Preset("SAPA", "Bình minh Sa Pa", "Biển mây trên ruộng bậc thang", R.drawable.bg_preset_sapa),
        Preset("PHU_QUOC", "Hoàng hôn Phú Quốc", "Biển trời chiều tím vàng êm đềm", R.drawable.bg_preset_phuquoc),
        Preset("AURORA", "Cực quang Bắc Âu", "Dải ánh sáng xanh ngọc huyền ảo"),
        Preset("SUNSET_OCEAN", "Đêm ngân hà", "Bầu trời tím xanh tĩnh lặng")
    )

    fun customFile(context: Context): File = File(context.filesDir, CUSTOM_FILE_NAME)

    fun hasCustomImage(context: Context): Boolean = customFile(context).let { it.exists() && it.length() > 100 }

    fun saveGalleryImage(context: Context, uri: Uri): Boolean {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false
            val maxDim = 960
            var sample = 1
            while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return false
            val ratio = (maxDim.toFloat() / max(raw.width, raw.height)).coerceAtMost(1f)
            val finalBmp = if (ratio < 1f) {
                Bitmap.createScaledBitmap(raw, (raw.width * ratio).toInt().coerceAtLeast(1), (raw.height * ratio).toInt().coerceAtLeast(1), true)
            } else raw
            val out = customFile(context)
            FileOutputStream(out).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            if (finalBmp !== raw) raw.recycle()
            finalBmp.recycle()
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Trả về bitmap nền (đã phủ lớp tối `dimPct` cho chữ sắc nét), hoặc `null` nếu đang dùng nền Kính lỏng mặc định. */
    fun resolveBitmap(
        context: Context,
        prefs: SharedPreferences,
        aspectRatio: Float,
        targetW: Int = 720,
        modeOverride: String? = null,
        presetOverride: String? = null,
        dimOverride: Int? = null,
        gpsDotOverride: Boolean? = null
    ): Bitmap? {
        val mode = modeOverride ?: (prefs.getString("custom_bg_mode", MODE_DEFAULT) ?: MODE_DEFAULT)
        if (mode == MODE_DEFAULT) return null

        val preset = presetOverride ?: (prefs.getString("custom_bg_preset", "VN_MAP_NIGHT") ?: "VN_MAP_NIGHT")
        val dimPct = (dimOverride ?: prefs.getInt("custom_bg_dim", 12)).coerceIn(0, 80)
        val showGps = gpsDotOverride ?: prefs.getBoolean("custom_bg_gps_dot", true)

        val w = targetW.coerceIn(240, 960)
        val h = (w / aspectRatio.coerceIn(0.6f, 4.2f)).toInt().coerceIn(140, 720)

        val rawBmp: Bitmap = when {
            mode == MODE_GALLERY -> {
                val f = customFile(context)
                if (!f.exists() || f.length() < 100) return null
                decodeSampled(f, w, h) ?: return null
            }
            preset == "VN_MAP_NIGHT" || preset == "VN_MAP_DAY" -> {
                val lat = prefs.getFloat("lat", 10.8231f).toDouble()
                val lon = prefs.getFloat("lon", 106.6297f).toDouble()
                val cityShort = prefs.getString("last_city", null)
                    ?.replace("🏙️", "")
                    ?.replace("📍", "")
                    ?.trim()
                    ?.substringBefore("(")
                    ?.trim()
                VietnamMapRenderer.render(
                    context = context,
                    widthPx = w,
                    heightPx = h,
                    nightMode = preset == "VN_MAP_NIGHT",
                    userLat = lat,
                    userLon = lon,
                    showGpsDot = showGps,
                    userCityShort = cityShort
                )
            }
            preset == "AURORA" -> renderGradientPreset(
                w, h,
                intArrayOf(Color.parseColor("#020617"), Color.parseColor("#064E3B"), Color.parseColor("#0F766E"), Color.parseColor("#312E81"))
            )
            preset == "SUNSET_OCEAN" -> renderGradientPreset(
                w, h,
                intArrayOf(Color.parseColor("#0F172A"), Color.parseColor("#3B0764"), Color.parseColor("#7C2D12"), Color.parseColor("#1E1B4B"))
            )
            else -> {
                val p = PRESETS.firstOrNull { it.id == preset && it.drawableRes != 0 } ?: return null
                val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                val decoded = BitmapFactory.decodeResource(context.resources, p.drawableRes, opts) ?: return null
                centerCrop(decoded, w, h)
            }
        }

        val out = if (rawBmp.width == w && rawBmp.height == h && rawBmp.isMutable) rawBmp else centerCrop(rawBmp, w, h)
        if (dimPct > 0) {
            val canvas = Canvas(out)
            val scrimPaint = Paint().apply {
                color = Color.argb((dimPct * 255 / 100).coerceIn(0, 220), 6, 10, 20)
            }
            canvas.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), scrimPaint)
        }
        return out
    }

    fun renderThumbnail(context: Context, prefs: SharedPreferences, preset: Preset, w: Int = 260, h: Int = 156): Bitmap {
        if (preset.id == MODE_DEFAULT) {
            return WidgetArtRenderer.drawLiquidGlassBaseBitmap("#0F172A", 58, w.toFloat() / h, false, 60)
        }
        return resolveBitmap(
            context = context,
            prefs = prefs,
            aspectRatio = w.toFloat() / h,
            targetW = w,
            modeOverride = MODE_PRESET,
            presetOverride = preset.id,
            dimOverride = 10,
            gpsDotOverride = true
        ) ?: WidgetArtRenderer.drawLiquidGlassBaseBitmap("#0F172A", 58, w.toFloat() / h, false, 60)
    }

    private fun renderGradientPreset(w: Int, h: Int, colors: IntArray): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), colors, null, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        // Dải cực quang mờ mềm
        val ribbon = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h * 0.25f, w.toFloat(), h * 0.65f,
                intArrayOf(Color.TRANSPARENT, Color.argb(95, 52, 211, 153), Color.argb(80, 129, 140, 248), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, h * 0.1f, w.toFloat(), h * 0.78f, ribbon)
        return bmp
    }

    private fun decodeSampled(file: File, reqW: Int, reqH: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > reqW * 2 && bounds.outHeight / sample > reqH * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun centerCrop(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val scale = max(targetW.toFloat() / src.width, targetH.toFloat() / src.height)
        val sw = src.width * scale
        val sh = src.height * scale
        val left = (targetW - sw) * 0.5f
        val top = (targetH - sh) * 0.5f
        val dst = android.graphics.RectF(left, top, left + sw, top + sh)
        canvas.drawBitmap(src, null, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        if (src !== out && !src.isRecycled && src.isMutable) {
            // callers handle reuse safely
        }
        return out
    }
}
