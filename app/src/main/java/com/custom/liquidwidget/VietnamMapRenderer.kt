package com.custom.liquidwidget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.min

/**
 * Vẽ bản đồ Việt Nam chính xác theo tọa độ kinh/vĩ độ thực tế (giữ nguyên tỉ lệ hình chữ S, không méo),
 * thể hiện rõ chủ quyền:
 *  - Đảo Phú Quốc, Côn Đảo
 *  - Quần đảo Hoàng Sa (Việt Nam)
 *  - Quần đảo Trường Sa (Việt Nam)
 *  - Chấm sáng radar GPS hiển thị đúng vị trí hiện tại của người dùng trên widget.
 */
object VietnamMapRenderer {

    // Tỉ lệ khung hình gốc của vn_map_glow_outline (923 x 1170)
    private const val MAP_ASPECT = 923f / 1170f

    // Hệ số hiệu chuẩn tọa độ GPS (lat, lon) -> chuẩn hóa (u, v) trên vn_map_glow_outline
    private fun toNormalizedUV(lat: Double, lon: Double): Pair<Float, Float> {
        val u = (0.077513 * lon + 0.000302 * lat - 7.916041).toFloat()
        val v = (0.001172 * lon - 0.064011 * lat + 1.392686).toFloat()
        return u to v
    }

    private fun computeMapRect(w: Int, h: Int): RectF {
        val padY = h * 0.045f
        val availH = (h - padY * 2f).coerceAtLeast(80f)
        val availW = (w * 0.88f).coerceAtLeast(100f)
        val drawH = min(availH, availW / MAP_ASPECT)
        val drawW = drawH * MAP_ASPECT
        val mapLeft = ((w - drawW) * 0.58f).coerceIn(w * 0.06f, (w - drawW - w * 0.03f).coerceAtLeast(0f))
        val mapTop = (h - drawH) * 0.5f
        return RectF(mapLeft, mapTop, mapLeft + drawW, mapTop + drawH)
    }

    /** Trả về tọa độ chuẩn hóa (0..1, 0..1) của chấm GPS trên khung bản đồ để đặt hiệu ứng radar động khớp chính xác. */
    fun computeGpsDotNormalized(widthPx: Int, heightPx: Int, userLat: Double, userLon: Double): Pair<Float, Float>? {
        if (userLat == 0.0 && userLon == 0.0) return null
        val w = widthPx.coerceIn(240, 1280)
        val h = heightPx.coerceIn(140, 960)
        val mapRect = computeMapRect(w, h)
        val (u, v) = toNormalizedUV(userLat, userLon)
        val margin = w * 0.035f
        val ux = (mapRect.left + u * mapRect.width()).coerceIn(margin, w - margin)
        val uy = (mapRect.top + v * mapRect.height()).coerceIn(margin, h - margin)
        return (ux / w.toFloat()) to (uy / h.toFloat())
    }

    fun render(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        nightMode: Boolean,
        userLat: Double,
        userLon: Double,
        showGpsDot: Boolean,
        userCityShort: String? = null
    ): Bitmap {
        val w = widthPx.coerceIn(240, 1280)
        val h = heightPx.coerceIn(140, 960)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // 1. Nền đại dương Biển Đông sâu thẳm, sang trọng (không nền đỏ)
        val oceanTop = if (nightMode) Color.parseColor("#020B18") else Color.parseColor("#073654")
        val oceanMid = if (nightMode) Color.parseColor("#061E38") else Color.parseColor("#0B5A7A")
        val oceanBot = if (nightMode) Color.parseColor("#031326") else Color.parseColor("#0E4A66")
        val oceanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(oceanTop, oceanMid, oceanBot),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), oceanPaint)

        // Đặt bản đồ cân đối bên phải nhẹ để chừa vùng thoáng cho đồng hồ bên trái
        val mapRect = computeMapRect(w, h)
        val mapLeft = mapRect.left
        val mapTop = mapRect.top
        val drawW = mapRect.width()
        val drawH = mapRect.height()

        fun uvToX(u: Float): Float = mapLeft + u * drawW
        fun uvToY(v: Float): Float = mapTop + v * drawH
        fun toX(lon: Double, lat: Double = 16.0): Float = uvToX(toNormalizedUV(lat, lon).first)
        fun toY(lat: Double, lon: Double = 107.0): Float = uvToY(toNormalizedUV(lat, lon).second)

        // 2. Họa tiết Trống đồng Đông Sơn chìm dịu nhẹ trên nền Biển Đông
        val opts = android.graphics.BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.vn_dong_son_bg, opts)?.let { drumBmp ->
            val drumPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                alpha = if (nightMode) 68 else 88
            }
            canvas.drawBitmap(drumBmp, null, mapRect, drumPaint)
            drumBmp.recycle()
        }

        // 3. Quầng ánh sáng xanh ngọc quanh Biển Đông & dải chữ S
        val seaGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                uvToX(0.48f), uvToY(0.52f), drawH * 0.58f,
                intArrayOf(
                    if (nightMode) Color.argb(58, 56, 189, 248) else Color.argb(72, 125, 211, 252),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), seaGlow)

        // 4. Lưới kinh vĩ tuyến mờ tinh tế
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (nightMode) Color.argb(22, 148, 163, 184) else Color.argb(36, 224, 242, 254)
            strokeWidth = maxOf(1f, w / 920f)
            style = Paint.Style.STROKE
        }
        for (lon in 102..118 step 2) {
            val gx = toX(lon.toDouble())
            if (gx in 0f..w.toFloat()) canvas.drawLine(gx, 0f, gx, h.toFloat(), gridPaint)
        }
        for (lat in 8..24 step 2) {
            val gy = toY(lat.toDouble())
            if (gy in 0f..h.toFloat()) canvas.drawLine(0f, gy, w.toFloat(), gy, gridPaint)
        }

        // 5. Bản đồ Việt Nam chuẩn hình thật 63 tỉnh thành + Hoàng Sa + Trường Sa + Phú Quốc viền sáng (không nền đỏ)
        android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.vn_map_glow_outline, opts)?.let { mapBmp ->
            val mapPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                alpha = 255
            }
            canvas.drawBitmap(mapBmp, null, mapRect, mapPaint)
            mapBmp.recycle()
        }

        // 6. Vòng sáng chủ quyền mờ quanh Hoàng Sa & Trường Sa
        val zonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (w / 540f).coerceIn(1f, 2f)
            color = if (nightMode) Color.argb(120, 125, 211, 252) else Color.argb(150, 224, 242, 254)
            pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
        }
        val hsCx = uvToX(0.7757f)
        val hsCy = uvToY(0.4536f)
        val hsRx = drawW * 0.135f
        val hsRy = drawH * 0.068f
        canvas.drawOval(RectF(hsCx - hsRx, hsCy - hsRy, hsCx + hsRx, hsCy + hsRy), zonePaint)

        val tsCx = uvToX(0.8366f)
        val tsCy = uvToY(0.8911f)
        val tsRx = drawW * 0.195f
        val tsRy = drawH * 0.105f
        canvas.drawOval(RectF(tsCx - tsRx, tsCy - tsRy, tsCx + tsRx, tsCy + tsRy), zonePaint)

        // Nhãn chủ quyền sắc nét khớp vị trí thật trên ảnh bản đồ
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = (drawH * 0.036f).coerceIn(9.5f, 18f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = if (nightMode) Color.parseColor("#E0F2FE") else Color.parseColor("#FFFFFF")
            setShadowLayer(4f, 0f, 1.5f, Color.argb(215, 0, 0, 0))
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("QUẦN ĐẢO HOÀNG SA", hsCx, uvToY(0.365f), labelPaint)
        canvas.drawText("QUẦN ĐẢO TRƯỜNG SA", uvToX(0.818f), uvToY(0.768f), labelPaint)

        val smallLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = (drawH * 0.030f).coerceIn(8.5f, 15f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.parseColor("#E0F2FE")
            setShadowLayer(3f, 0f, 1f, Color.argb(210, 0, 0, 0))
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Phú Quốc", uvToX(0.088f), uvToY(0.865f), smallLabelPaint)

        // 7. Chấm sáng radar GPS hiển thị đúng vị trí hiện tại của người dùng trên widget
        if (showGpsDot && userLat != 0.0 && userLon != 0.0) {
            val (u, v) = toNormalizedUV(userLat, userLon)
            val margin = w * 0.035f
            val ux = uvToX(u).coerceIn(margin, w - margin)
            val uy = uvToY(v).coerceIn(margin, h - margin)

            val outerR = (w * 0.062f).coerceIn(20f, 56f)
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    ux, uy, outerR,
                    intArrayOf(
                        Color.argb(225, 56, 255, 198),
                        Color.argb(120, 14, 165, 233),
                        Color.argb(0, 14, 165, 233)
                    ),
                    floatArrayOf(0f, 0.36f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(ux, uy, outerR, glowPaint)

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (w / 440f).coerceIn(1.3f, 2.5f)
                color = Color.argb(200, 110, 231, 183)
            }
            canvas.drawCircle(ux, uy, outerR * 0.42f, ringPaint)
            ringPaint.color = Color.argb(120, 125, 211, 252)
            canvas.drawCircle(ux, uy, outerR * 0.68f, ringPaint)

            val coreR = (w * 0.0085f).coerceIn(4.2f, 8.0f)
            val whiteRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
            }
            canvas.drawCircle(ux, uy, coreR * 1.46f, whiteRing)
            val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#38BDF8")
            }
            canvas.drawCircle(ux, uy, coreR, corePaint)

            val pinLabel = if (!userCityShort.isNullOrBlank()) "Bạn · $userCityShort" else "Vị trí của bạn"
            val pinTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = (w * 0.021f).coerceIn(10f, 17f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                color = Color.WHITE
                setShadowLayer(4f, 0f, 1.5f, Color.argb(230, 0, 0, 0))
                textAlign = if (ux > w * 0.66f) Paint.Align.RIGHT else Paint.Align.LEFT
            }
            val tx = if (ux > w * 0.66f) ux - coreR * 2.3f else ux + coreR * 2.3f
            canvas.drawText(pinLabel, tx, uy - coreR * 0.55f, pinTextPaint)
        }

        // 8. Nhãn "VIỆT NAM" mờ tinh tế ở góc phải dưới
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = (w * 0.026f).coerceIn(11f, 22f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = if (nightMode) Color.argb(95, 186, 230, 253) else Color.argb(120, 255, 255, 255)
            letterSpacing = 0.16f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("VIỆT NAM", w - w * 0.045f, h - h * 0.06f, titlePaint)

        return bmp
    }
}
