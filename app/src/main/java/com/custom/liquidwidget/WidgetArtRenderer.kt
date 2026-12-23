package com.custom.liquidwidget

import android.content.Context
import android.graphics.*
import java.io.File
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object WidgetArtRenderer {

    private val glassBaseCache = object : android.util.LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount.coerceAtLeast(1)
        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Bitmap, newValue: Bitmap?) {}
    }

    private val textBitmapCache = object : android.util.LruCache<String, Bitmap>(2 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount.coerceAtLeast(1)
        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Bitmap, newValue: Bitmap?) {}
    }

    private val skylineCache = object : android.util.LruCache<String, Bitmap>(3 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount.coerceAtLeast(1)
        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Bitmap, newValue: Bitmap?) {}
    }

    private val remoteArtCache = object : android.util.LruCache<String, Bitmap>(6 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount.coerceAtLeast(1)
        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Bitmap, newValue: Bitmap?) {}
    }

    fun drawLunarWaterLilyBitmap(
        widthPx: Int,
        heightPx: Int,
        lunarDay: Int,
        isNight: Boolean,
        isLightTheme: Boolean,
        phaseMillis: Long = System.currentTimeMillis()
    ): Bitmap {
        val w = widthPx.coerceAtLeast(180)
        val h = heightPx.coerceAtLeast(48)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val clipRect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val cornerRadius = h * 0.32f
        val clipPath = Path().apply {
            addRoundRect(clipRect, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val waterTop = when {
            isLightTheme -> Color.argb(150, 56, 189, 248)
            isNight -> Color.argb(165, 14, 116, 144)
            else -> Color.argb(155, 34, 211, 238)
        }
        val waterBottom = when {
            isLightTheme -> Color.argb(215, 2, 132, 199)
            isNight -> Color.argb(225, 8, 47, 73)
            else -> Color.argb(215, 6, 182, 212)
        }
        val waterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), waterTop, waterBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(clipRect, waterPaint)

        val wavePhase = (phaseMillis % 6000L) / 6000.0 * (2.0 * PI)
        val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
            strokeCap = Paint.Cap.ROUND
            color = if (isLightTheme) Color.argb(175, 255, 255, 255) else Color.argb(145, 224, 242, 254)
        }
        for (row in 0..2) {
            val baseY = h * (0.28f + row * 0.28f)
            val path = Path()
            var x = 0f
            val step = 12f
            while (x <= w + step) {
                val y = baseY + sin(x * 0.045 + wavePhase + row * 1.3).toFloat() * 2.5f
                if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                x += step
            }
            canvas.drawPath(path, ripplePaint)
        }

        val flowerCount = if (lunarDay == 15) 3 else 2
        val driftSpeed = (phaseMillis % 24000L) / 24000f

        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isLightTheme) Color.argb(235, 21, 128, 61) else Color.argb(235, 34, 197, 94)
        }
        val petalOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (lunarDay == 15) Color.argb(248, 244, 114, 182) else Color.argb(248, 251, 207, 232)
        }
        val petalInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (lunarDay == 15) Color.argb(252, 251, 113, 133) else Color.argb(252, 249, 168, 212)
        }
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.argb(255, 250, 204, 21)
        }

        val minSide = minOf(w.toFloat(), h.toFloat())

        for (i in 0 until flowerCount) {
            val rawX = ((i.toFloat() / flowerCount) + driftSpeed) % 1.0f
            val cx = rawX * (w + 60f) - 30f
            val cy = h * (0.48f + (if (i % 2 == 0) -0.08f else 0.10f)) +
                cos(wavePhase + i * 2.1).toFloat() * 2.5f

            val radius = minSide * 0.25f

            canvas.drawOval(
                cx - radius * 1.45f,
                cy - radius * 0.25f,
                cx + radius * 1.45f,
                cy + radius * 0.95f,
                leafPaint
            )

            val petals = 7
            for (p in 0 until petals) {
                val angle = -PI + (p.toDouble() / (petals - 1)) * PI
                val px = cx + cos(angle).toFloat() * radius * 0.65f
                val py = cy + sin(angle).toFloat() * radius * 0.55f
                canvas.drawCircle(px, py, radius * 0.36f, petalOuterPaint)
            }

            canvas.drawCircle(cx, cy - radius * 0.1f, radius * 0.42f, petalInnerPaint)
            canvas.drawCircle(cx, cy - radius * 0.16f, radius * 0.20f, centerPaint)
        }

        canvas.restore()
        return bmp
    }

    fun loadCustomTypeface(context: Context, fontType: String): Typeface {
        if (fontType == "CUSTOM" || fontType == "CALLIGRAPHY" || fontType == "CALLIGRAPHY_SOFT") {
            val customFile = CustomFontStore.customFontFile(context)
            if (customFile.exists() && customFile.length() > 100) {
                try {
                    val tf = Typeface.createFromFile(customFile)
                    if (tf != null) return tf
                } catch (_: Exception) {}
            }
        }
        return when (fontType) {
            "SERIF" -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            "MONO" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            "LIGHT" -> Typeface.create("sans-serif-thin", Typeface.NORMAL)
            "ITALIC", "CALLIGRAPHY", "CALLIGRAPHY_SOFT" -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            else -> Typeface.create("sans-serif-medium", Typeface.BOLD)
        }
    }

    /** Vẽ chữ thành ảnh. Hỗ trợ nhiều dòng (\n) + viền chữ & đổ bóng tùy chỉnh màu. */
    fun drawTextBitmap(
        context: Context,
        text: String,
        spSize: Float,
        color: Int,
        tf: Typeface,
        shadowEnabled: Boolean = true,
        shadowColor: Int = Color.argb(185, 0, 0, 0)
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val cacheKey = "${text}|${(spSize * 10).toInt()}|$color|${tf.hashCode()}|$shadowEnabled|$shadowColor|${(density * 10).toInt()}"
        textBitmapCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val lines = text.split("\n")
        val shAlpha = Color.alpha(shadowColor).coerceIn(110, 245)
        val strokeColor = Color.argb(shAlpha, Color.red(shadowColor), Color.green(shadowColor), Color.blue(shadowColor))
        fun fillPaintFor(idx: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = spSize * density * (if (idx == 0) 1f else 0.84f)
            this.color = if (idx == 0) color else Color.argb((Color.alpha(color) * 0.92f).toInt(), Color.red(color), Color.green(color), Color.blue(color))
            typeface = tf
        }
        fun strokePaintFor(idx: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = spSize * density * (if (idx == 0) 1f else 0.84f)
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.6f * density, spSize * density * 0.085f).coerceAtMost(3.6f * density)
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            this.color = strokeColor
            typeface = tf
            if (!DevicePerfProfile.isLowEnd(context)) {
                setShadowLayer(3.4f * density, 1.0f * density, 1.4f * density, shadowColor)
            }
        }
        val fillPaints = lines.indices.map { fillPaintFor(it) }
        val strokePaints = if (shadowEnabled) lines.indices.map { strokePaintFor(it) } else emptyList()
        val width = (fillPaints.indices.maxOf { fillPaints[it].measureText(lines[it]) } + 16 * density).toInt().coerceAtLeast(12)
        val heights = fillPaints.map { it.fontMetrics.descent - it.fontMetrics.ascent + 2.5f * density }
        val height = (heights.sum() + 6 * density).toInt().coerceAtLeast(12)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        var y = 2 * density
        for (i in lines.indices) {
            val baseline = y - fillPaints[i].fontMetrics.ascent
            if (shadowEnabled) {
                canvas.drawText(lines[i], 3 * density, baseline, strokePaints[i])
            }
            canvas.drawText(lines[i], 3 * density, baseline, fillPaints[i])
            y += heights[i]
        }
        textBitmapCache.put(cacheKey, bmp)
        return bmp
    }

    fun load3DArtBitmap(context: Context, resName: String): Bitmap? {
        val resId = context.resources.getIdentifier(resName, "drawable", context.packageName)
        if (resId == 0) return null
        return try {
            val bmp = BitmapFactory.decodeResource(context.resources, resId)
            if (bmp != null && bmp.width >= 32 && bmp.height >= 32) bmp else null
        } catch (_: Exception) {
            null
        }
    }

    fun resolveArtBitmap(
        context: Context,
        effectType: String,
        lunarDay: Int,
        aspectRatio: Float = 2.15f,
        weatherEffect: String = "NONE",
        year: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    ): Bitmap? {
        if (effectType == "MOON") {
            return renderDynamicLunarMoonBitmap(context, lunarDay, withClouds = false, aspectRatio = aspectRatio)
        }
        if (effectType == "MOON_CLOUD") {
            return renderDynamicLunarMoonBitmap(context, lunarDay, withClouds = true, aspectRatio = aspectRatio)
        }
        if (effectType == "MID_AUTUMN") {
            return renderMidAutumnMoonBitmap(aspectRatio = aspectRatio)
        }
        if (effectType == "TET" || effectType == "NEW_YEAR") {
            return TetReunionRenderer.renderBackground(context, aspectRatio = aspectRatio, weatherEffect = weatherEffect)
        }
        if (effectType == "NATIONAL") {
            return renderNational304Backdrop(aspectRatio = aspectRatio)
        }
        if (effectType == "CLEAR" || effectType == "SUN" || effectType == "SUN_CLOUD") {
            return SunRenderer.render(aspectRatio, SunRenderer.cloudLevel(effectType))
        }
        if (effectType == "CLOUD") {
            return renderRealisticCloudBackdrop(isNight = isNightHourNow(), aspectRatio = aspectRatio)
        }
        if (effectType == "RAIN" || effectType == "THUNDER") {
            return renderStormCloudBitmap(isThunder = (effectType == "THUNDER"), aspectRatio = aspectRatio)
        }
        if (effectType == "KITCHEN_GODS") {
            return renderKitchenGodsBitmap(aspectRatio = aspectRatio)
        }
        if (effectType == "BRONZE_DRUM") {
            return renderBronzeDrumBitmap(context, aspectRatio = aspectRatio)
        }
        if (effectType == "LOTUS") {
            return renderLotusBackdropBitmap(aspectRatio = aspectRatio)
        }
        if (effectType == "UNCLE_HO") {
            return renderUncleHoMay19Bitmap(context, aspectRatio, year)
        }
        if (effectType == "NATIONAL_29") {
            return renderIndependenceSep2Backdrop(aspectRatio, year)
        }
        if (effectType == "XMAS") {
            return renderImageBackdropBitmap(
                context, "img_xmas_scene", aspectRatio,
                zoomBoost = 1.02f, focusX = 0.50f, darkLeftStrength = 0.34f, darkRightStrength = 0.36f
            )
        }
        if (effectType == "WOMENS_INTL" || effectType == "VN_WOMEN") {
            val isVn = effectType == "VN_WOMEN"
            return renderGradientGlowBackdrop(
                aspectRatio = aspectRatio,
                topColor = if (isVn) Color.rgb(252, 232, 235) else Color.rgb(254, 234, 242),
                midColor = if (isVn) Color.rgb(253, 240, 242) else Color.rgb(255, 244, 248),
                bottomColor = if (isVn) Color.rgb(245, 214, 222) else Color.rgb(252, 224, 236),
                glowColor = if (isVn) Color.argb(120, 255, 250, 251) else Color.argb(120, 255, 252, 253),
                glowCx = 0.56f,
                glowCy = 0.45f,
                leftScrim = 0f
            )
        }
        if (effectType == "VU_LAN") {
            return renderImageBackdropBitmap(
                context, "img_vu_lan_bg", aspectRatio,
                zoomBoost = 1.02f, focusX = 0.44f, darkLeftStrength = 0.34f, darkRightStrength = 0.28f
            )
        }
        if (effectType == "THAN_TAI") {
            return renderGradientGlowBackdrop(
                aspectRatio = aspectRatio,
                topColor = Color.rgb(168, 22, 18),
                midColor = Color.rgb(142, 16, 16),
                bottomColor = Color.rgb(86, 8, 12),
                glowColor = Color.argb(165, 253, 224, 71),
                glowCx = 0.56f,
                glowCy = 0.34f,
                leftScrim = 0.18f
            )
        }
        if (effectType == "DOAN_NGO") {
            return renderGradientGlowBackdrop(
                aspectRatio = aspectRatio,
                topColor = Color.rgb(220, 200, 162),
                midColor = Color.rgb(232, 216, 184),
                bottomColor = Color.rgb(212, 188, 144),
                glowColor = Color.argb(110, 252, 244, 222),
                glowCx = 0.56f,
                glowCy = 0.44f,
                leftScrim = 0f
            )
        }
        if (effectType == "TEACHERS_DAY") {
            return renderGradientGlowBackdrop(
                aspectRatio = aspectRatio,
                topColor = Color.rgb(55, 76, 74),
                midColor = Color.rgb(46, 68, 66),
                bottomColor = Color.rgb(41, 61, 59),
                glowColor = Color.argb(38, 130, 158, 152),
                glowCx = 0.50f,
                glowCy = 0.45f,
                leftScrim = 0f
            )
        }
        if (effectType == "FATHERS_DAY") {
            return renderHorizontalGradientBackdrop(
                aspectRatio = aspectRatio,
                leftColor = Color.rgb(200, 232, 228),
                midColor = Color.rgb(184, 224, 232),
                rightColor = Color.rgb(112, 198, 228)
            )
        }
        if (effectType == "MOTHERS_DAY") {
            return renderGradientGlowBackdrop(
                aspectRatio = aspectRatio,
                topColor = Color.rgb(188, 218, 246),
                midColor = Color.rgb(208, 233, 251),
                bottomColor = Color.rgb(176, 210, 240),
                glowColor = Color.argb(105, 242, 250, 255),
                glowCx = 0.52f,
                glowCy = 0.46f,
                leftScrim = 0f
            )
        }
        if (effectType == "VALENTINE") {
            return renderGradientGlowBackdrop(
                aspectRatio = aspectRatio,
                topColor = Color.argb(228, 131, 24, 67),
                midColor = Color.argb(225, 88, 22, 62),
                bottomColor = Color.argb(232, 42, 12, 42),
                glowColor = Color.argb(136, 251, 113, 133),
                glowCx = 0.66f,
                glowCy = 0.54f,
                leftScrim = 0.40f
            )
        }

        return null
    }

    private fun isNightHourNow(): Boolean {
        val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return h >= 18 || h < 6
    }

    /** Bầu trời nhiều mây 3D chân thực nhiều tầng khối mây mịn màng. */
    fun renderRealisticCloudBackdrop(isNight: Boolean, aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1080)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                if (isNight) {
                    intArrayOf(
                        Color.argb(232, 9, 15, 28),
                        Color.argb(226, 18, 32, 54),
                        Color.argb(220, 28, 44, 68),
                        Color.argb(234, 12, 19, 34)
                    )
                } else {
                    intArrayOf(
                        Color.argb(224, 52, 84, 122),
                        Color.argb(218, 88, 118, 152),
                        Color.argb(214, 118, 144, 174),
                        Color.argb(226, 46, 70, 102)
                    )
                },
                floatArrayOf(0f, 0.36f, 0.70f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), skyPaint)

        // Ánh sáng khuếch tán dịu nhẹ xuyên qua tầng mây (giảm chói)
        val sunDiffPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.56f, h * 0.14f, w * 0.52f,
                if (isNight) {
                    intArrayOf(Color.argb(42, 148, 175, 210), Color.argb(0, 148, 175, 210))
                } else {
                    intArrayOf(Color.argb(66, 226, 232, 240), Color.argb(24, 203, 213, 225), Color.argb(0, 203, 213, 225))
                },
                if (isNight) floatArrayOf(0f, 1f) else floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.56f, h * 0.14f, w * 0.52f, sunDiffPaint)

        fun drawSoftCloudBank(
            cx: Float,
            cy: Float,
            scale: Float,
            alphaFactor: Float
        ) {
            val shadowCol = if (isNight) Color.argb((195 * alphaFactor).toInt(), 18, 28, 44)
            else Color.argb((178 * alphaFactor).toInt(), 84, 104, 128)
            val midCol = if (isNight) Color.argb((172 * alphaFactor).toInt(), 46, 62, 86)
            else Color.argb((178 * alphaFactor).toInt(), 168, 184, 202)
            val crestCol = if (isNight) Color.argb((118 * alphaFactor).toInt(), 108, 128, 158)
            else Color.argb((152 * alphaFactor).toInt(), 218, 226, 236)

            val shadowP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = shadowCol
                maskFilter = BlurMaskFilter(22f * scale, BlurMaskFilter.Blur.NORMAL)
            }
            val midP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = midCol
                maskFilter = BlurMaskFilter(17f * scale, BlurMaskFilter.Blur.NORMAL)
            }
            val crestP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = crestCol
                maskFilter = BlurMaskFilter(13f * scale, BlurMaskFilter.Blur.NORMAL)
            }

            // Bóng đáy mây phẳng tự nhiên
            canvas.drawOval(RectF(cx - 175f * scale, cy + 4f * scale, cx + 178f * scale, cy + 46f * scale), shadowP)
            // Khối mây dải ngang mềm tự nhiên (không bị chấm tròn)
            val wisps = arrayOf(
                floatArrayOf(-88f, 8f, 78f, 24f),
                floatArrayOf(-28f, -4f, 96f, 28f),
                floatArrayOf(34f, -8f, 102f, 30f),
                floatArrayOf(96f, 4f, 76f, 22f)
            )
            for (p in wisps) {
                val wx = cx + p[0] * scale
                val wy = cy + p[1] * scale
                val rx = p[2] * scale
                val ry = p[3] * scale
                canvas.drawOval(RectF(wx - rx, wy - ry, wx + rx, wy + ry), midP)
            }
            for (p in wisps) {
                val wx = cx + p[0] * scale
                val wy = cy + (p[1] - 7f) * scale
                val rx = p[2] * 0.78f * scale
                val ry = p[3] * 0.68f * scale
                canvas.drawOval(RectF(wx - rx, wy - ry, wx + rx, wy + ry), crestP)
            }
        }

        // Các tầng mây dày phủ kín bầu trời nhiều mây
        drawSoftCloudBank(w * 0.04f, h * 0.14f, 1.02f, 0.78f)
        drawSoftCloudBank(w * 0.24f, h * 0.10f, 1.12f, 0.86f)
        drawSoftCloudBank(w * 0.48f, h * 0.14f, 1.18f, 0.90f)
        drawSoftCloudBank(w * 0.74f, h * 0.12f, 1.14f, 0.88f)
        drawSoftCloudBank(w * 0.95f, h * 0.16f, 1.04f, 0.80f)
        drawSoftCloudBank(w * 0.14f, h * 0.28f, 1.04f, 0.78f)
        drawSoftCloudBank(w * 0.38f, h * 0.25f, 1.10f, 0.84f)
        drawSoftCloudBank(w * 0.64f, h * 0.28f, 1.16f, 0.88f)
        drawSoftCloudBank(w * 0.88f, h * 0.26f, 1.06f, 0.80f)
        drawSoftCloudBank(w * 0.22f, h * 0.42f, 0.96f, 0.70f)
        drawSoftCloudBank(w * 0.50f, h * 0.38f, 1.06f, 0.78f)
        drawSoftCloudBank(w * 0.78f, h * 0.42f, 0.98f, 0.72f)
        drawSoftCloudBank(w * 0.12f, h * 0.54f, 0.88f, 0.58f)
        drawSoftCloudBank(w * 0.42f, h * 0.52f, 0.90f, 0.58f)
        drawSoftCloudBank(w * 0.70f, h * 0.52f, 0.90f, 0.58f)

        // Sương mù mỏng ở chân trời giúp hòa quyện chữ đồng hồ & thời tiết
        val horizonMist = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h * 0.48f, 0f, h.toFloat(),
                if (isNight) intArrayOf(Color.TRANSPARENT, Color.argb(120, 15, 23, 42))
                else intArrayOf(Color.TRANSPARENT, Color.argb(105, 30, 48, 72)),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, h * 0.48f, w.toFloat(), h.toFloat(), horizonMist)
        applySymmetricEdgeVignette(canvas, w, h, leftStrength = 0.28f, rightStrength = 0.30f)
        return out
    }

    fun renderStormCloudBitmap(isThunder: Boolean, aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1080)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Bầu trời giông bão & mây mưa đen chân thực với chiều sâu u ám
        val stormSky = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                if (isThunder) {
                    intArrayOf(
                        Color.argb(245, 9, 14, 26),
                        Color.argb(240, 17, 24, 39),
                        Color.argb(232, 26, 35, 50),
                        Color.argb(245, 8, 12, 22)
                    )
                } else {
                    intArrayOf(
                        Color.argb(238, 15, 23, 38),
                        Color.argb(232, 24, 35, 52),
                        Color.argb(226, 36, 48, 66),
                        Color.argb(238, 12, 18, 30)
                    )
                },
                floatArrayOf(0f, 0.35f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), stormSky)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val scale = (0.94f + tallFactor * 0.18f).coerceIn(0.92f, 1.16f)

        val deepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isThunder) Color.argb(238, 6, 10, 20) else Color.argb(224, 12, 18, 32)
            maskFilter = BlurMaskFilter(22f * scale, BlurMaskFilter.Blur.NORMAL)
        }
        val midPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isThunder) Color.argb(218, 22, 30, 44) else Color.argb(206, 34, 46, 62)
            maskFilter = BlurMaskFilter(17f * scale, BlurMaskFilter.Blur.NORMAL)
        }
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isThunder) Color.argb(120, 96, 112, 134) else Color.argb(138, 120, 138, 160)
            maskFilter = BlurMaskFilter(12f * scale, BlurMaskFilter.Blur.NORMAL)
        }

        fun drawNimbusCluster(cx: Float, cy: Float, clusterScale: Float) {
            val s = scale * clusterScale
            canvas.drawOval(RectF(cx - 115f * s, cy - 32f * s, cx + 25f * s, cy + 6f * s), rimPaint)
            canvas.drawOval(RectF(cx - 35f * s, cy - 40f * s, cx + 115f * s, cy + 4f * s), rimPaint)

            canvas.drawOval(RectF(cx - 145f * s, cy - 18f * s, cx + 15f * s, cy + 32f * s), midPaint)
            canvas.drawOval(RectF(cx - 45f * s, cy - 26f * s, cx + 135f * s, cy + 28f * s), midPaint)
            canvas.drawOval(RectF(cx + 35f * s, cy - 14f * s, cx + 165f * s, cy + 34f * s), midPaint)

            canvas.drawOval(RectF(cx - 155f * s, cy - 2f * s, cx + 170f * s, cy + 44f * s), deepPaint)
        }

        drawNimbusCluster(w * 0.24f, h * 0.20f, 1.04f)
        drawNimbusCluster(w * 0.72f, h * 0.17f, 1.12f)
        drawNimbusCluster(w * 0.48f, h * 0.30f, 0.88f)

        applySymmetricEdgeVignette(canvas, w, h, leftStrength = 0.24f, rightStrength = 0.26f)
        return out
    }

    fun renderMidAutumnMoonBitmap(aspectRatio: Float = 2.15f): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val scale = (0.92f + tallFactor * 0.18f).coerceIn(0.92f, 1.12f)

        val cx = w * (0.68f - tallFactor * 0.12f)
        val cy = h * (0.20f + tallFactor * 0.03f)
        val r = 56f * scale

        val outerHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r * 2.25f,
                intArrayOf(
                    Color.argb(68, 254, 240, 138),
                    Color.argb(30, 253, 224, 71),
                    Color.argb(10, 250, 204, 21),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0.28f, 0.56f, 0.80f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r * 2.25f, outerHaloPaint)

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r * 1.48f,
                intArrayOf(
                    Color.argb(115, 255, 251, 220),
                    Color.argb(48, 254, 240, 138),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0.58f, 0.82f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r * 1.48f, haloPaint)

        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx - r * 0.22f, cy - r * 0.22f, r * 1.18f,
                intArrayOf(
                    Color.rgb(255, 252, 232),
                    Color.rgb(254, 240, 138),
                    Color.rgb(245, 190, 24)
                ),
                floatArrayOf(0f, 0.70f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r, moonPaint)

        canvas.save()
        val moonClip = Path().apply { addCircle(cx, cy, r - 0.5f, Path.Direction.CW) }
        canvas.clipPath(moonClip)

        val silPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 115, 50, 14)
            style = Paint.Style.FILL
        }

        val hillRect = RectF(cx - r * 1.15f, cy + r * 0.52f, cx + r * 1.15f, cy + r * 1.40f)
        canvas.drawOval(hillRect, silPaint)

        val treeTrunk = Path().apply {
            moveTo(cx + r * 0.24f, cy + r * 0.60f)
            quadTo(cx + r * 0.30f, cy + r * 0.26f, cx + r * 0.14f, cy - r * 0.03f)
            lineTo(cx + r * 0.21f, cy - r * 0.05f)
            quadTo(cx + r * 0.32f, cy + r * 0.14f, cx + r * 0.35f, cy + r * 0.14f)
            quadTo(cx + r * 0.43f, cy + r * 0.02f, cx + r * 0.51f, cy - r * 0.04f)
            lineTo(cx + r * 0.55f, cy - r * 0.01f)
            quadTo(cx + r * 0.44f, cy + r * 0.24f, cx + r * 0.47f, cy + r * 0.60f)
            close()
        }
        canvas.drawPath(treeTrunk, silPaint)

        val canopyPath = Path().apply {
            addOval(RectF(cx - r * 0.12f, cy - r * 0.23f, cx + r * 0.25f, cy - r * 0.01f), Path.Direction.CW)
            addOval(RectF(cx + r * 0.04f, cy - r * 0.41f, cx + r * 0.47f, cy - r * 0.08f), Path.Direction.CW)
            addOval(RectF(cx + r * 0.27f, cy - r * 0.27f, cx + r * 0.68f, cy + r * 0.02f), Path.Direction.CW)
            addOval(RectF(cx - r * 0.02f, cy - r * 0.31f, cx + r * 0.29f, cy - r * 0.06f), Path.Direction.CW)
        }
        canvas.drawPath(canopyPath, silPaint)

        val rootPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 115, 50, 14)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * scale
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx + r * 0.04f, cy - r * 0.03f, cx + r * 0.03f, cy + r * 0.16f, rootPaint)
        canvas.drawLine(cx + r * 0.49f, cy - r * 0.01f, cx + r * 0.50f, cy + r * 0.19f, rootPaint)

        val cuoiX = cx + r * 0.11f
        val cuoiY = cy + r * 0.40f
        canvas.drawCircle(cuoiX, cuoiY - r * 0.08f, r * 0.065f, silPaint)
        canvas.drawCircle(cuoiX + r * 0.045f, cuoiY - r * 0.12f, r * 0.030f, silPaint)
        val cuoiPath = Path().apply {
            moveTo(cuoiX - r * 0.03f, cuoiY - r * 0.02f)
            quadTo(cuoiX + r * 0.08f, cuoiY + r * 0.02f, cuoiX + r * 0.10f, cuoiY + r * 0.15f)
            lineTo(cuoiX - r * 0.13f, cuoiY + r * 0.15f)
            quadTo(cuoiX - r * 0.14f, cuoiY + r * 0.05f, cuoiX - r * 0.06f, cuoiY + r * 0.04f)
            close()
        }
        canvas.drawPath(cuoiPath, silPaint)

        val rx = cx - r * 0.14f
        val ry = cy + r * 0.49f
        canvas.drawOval(RectF(rx - r * 0.055f, ry - r * 0.04f, rx + r * 0.045f, ry + r * 0.05f), silPaint)
        canvas.drawCircle(rx + r * 0.035f, ry - r * 0.055f, r * 0.034f, silPaint)
        canvas.drawOval(RectF(rx + r * 0.01f, ry - r * 0.14f, rx + r * 0.035f, ry - r * 0.06f), silPaint)
        canvas.drawOval(RectF(rx + r * 0.038f, ry - r * 0.135f, rx + r * 0.062f, ry - r * 0.06f), silPaint)

        val hx = cx - r * 0.34f
        val hy = cy - r * 0.24f
        canvas.drawCircle(hx + r * 0.06f, hy - r * 0.11f, r * 0.046f, silPaint)
        canvas.drawCircle(hx + r * 0.03f, hy - r * 0.165f, r * 0.028f, silPaint)
        canvas.drawCircle(hx + r * 0.01f, hy - r * 0.19f, r * 0.018f, silPaint)

        val upperBody = Path().apply {
            moveTo(hx + r * 0.04f, hy - r * 0.065f)
            lineTo(hx + r * 0.08f, hy - r * 0.055f)
            quadTo(hx + r * 0.16f, hy - r * 0.04f, hx + r * 0.21f, hy - r * 0.08f)
            quadTo(hx + r * 0.17f, hy + r * 0.01f, hx + r * 0.08f, hy + r * 0.01f)
            lineTo(hx + r * 0.04f, hy + r * 0.06f)
            lineTo(hx - r * 0.02f, hy + r * 0.05f)
            quadTo(hx - r * 0.10f, hy + r * 0.02f, hx - r * 0.14f, hy - r * 0.03f)
            quadTo(hx - r * 0.07f, hy - r * 0.04f, hx + r * 0.02f, hy - r * 0.065f)
            close()
        }
        canvas.drawPath(upperBody, silPaint)

        val skirtPath = Path().apply {
            moveTo(hx - r * 0.02f, hy + r * 0.05f)
            lineTo(hx + r * 0.04f, hy + r * 0.06f)
            cubicTo(
                hx + r * 0.02f, hy + r * 0.16f,
                hx - r * 0.12f, hy + r * 0.24f,
                hx - r * 0.28f, hy + r * 0.25f
            )
            quadTo(hx - r * 0.23f, hy + r * 0.20f, hx - r * 0.27f, hy + r * 0.17f)
            quadTo(hx - r * 0.20f, hy + r * 0.14f, hx - r * 0.23f, hy + r * 0.10f)
            cubicTo(
                hx - r * 0.13f, hy + r * 0.12f,
                hx - r * 0.06f, hy + r * 0.09f,
                hx - r * 0.02f, hy + r * 0.05f
            )
            close()
        }
        canvas.drawPath(skirtPath, silPaint)

        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 115, 50, 14)
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * scale
            strokeCap = Paint.Cap.ROUND
        }
        val ribbon1 = Path().apply {
            moveTo(hx + r * 0.18f, hy - r * 0.06f)
            cubicTo(
                hx + r * 0.14f, hy - r * 0.22f,
                hx - r * 0.10f, hy - r * 0.25f,
                hx - r * 0.26f, hy - r * 0.10f
            )
        }
        val ribbon2 = Path().apply {
            moveTo(hx - r * 0.12f, hy - r * 0.02f)
            cubicTo(
                hx - r * 0.20f, hy - r * 0.12f,
                hx - r * 0.30f, hy + r * 0.02f,
                hx - r * 0.36f, hy + r * 0.10f
            )
        }
        canvas.drawPath(ribbon1, ribbonPaint)
        canvas.drawPath(ribbon2, ribbonPaint)

        canvas.restore()

        drawMidAutumnCloudSwirl(canvas, cx - r * 0.95f, cy + r * 0.72f, 24f * scale)
        drawMidAutumnCloudSwirl(canvas, cx + r * 0.92f, cy + r * 0.68f, 20f * scale)

        return out
    }

    fun resolveForegroundDecorBitmap(context: Context, effectType: String, aspectRatio: Float = 2.15f): Bitmap? {
        if (effectType != "MID_AUTUMN") return null

        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val scale = (0.92f + tallFactor * 0.18f).coerceIn(0.92f, 1.12f)

        val cx = w * (0.68f - tallFactor * 0.12f)
        val cy = h * (0.20f + tallFactor * 0.03f)
        val r = 56f * scale

        drawMiniRoundLantern(canvas, w * 0.38f, h * 0.08f, 10f * scale)
        drawMiniStarLantern(canvas, w * 0.45f, h * 0.14f, 11f * scale)

        drawMiniStarLantern(canvas, cx - r * 1.48f, cy + r * 0.12f, 15f * scale)
        drawMiniRoundLantern(canvas, cx - r * 1.15f, cy - r * 0.72f, 10f * scale)
        drawMiniRoundLantern(canvas, cx + r * 1.44f, cy + r * 0.08f, 14f * scale)
        drawMiniStarLantern(canvas, cx + r * 1.16f, cy - r * 0.74f, 10f * scale)

        return out
    }

    private fun drawMidAutumnCloudSwirl(canvas: Canvas, cx: Float, cy: Float, size: Float) {
        val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, cy - size * 0.4f, cx, cy + size * 0.4f,
                intArrayOf(
                    Color.argb(175, 254, 249, 195),
                    Color.argb(95, 253, 224, 71)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val p = Path().apply {
            addOval(RectF(cx - size, cy - size * 0.25f, cx + size, cy + size * 0.25f), Path.Direction.CW)
            addOval(RectF(cx - size * 0.6f, cy - size * 0.45f, cx + size * 0.35f, cy + size * 0.15f), Path.Direction.CW)
            addOval(RectF(cx - size * 0.1f, cy - size * 0.38f, cx + size * 0.75f, cy + size * 0.18f), Path.Direction.CW)
        }
        canvas.drawPath(p, cloudPaint)
    }

    private fun drawMiniStarLantern(canvas: Canvas, sx: Float, sy: Float, r: Float) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(253, 224, 71)
            strokeWidth = 1.8f
        }
        canvas.drawLine(sx, sy - r * 1.6f, sx, sy - r, linePaint)

        val path = Path()
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) r else r * 0.42f
            val ang = (i * 36.0 - 90.0) * PI / 180.0
            val px = sx + (cos(ang) * rad).toFloat()
            val py = sy + (sin(ang) * rad).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(239, 68, 68) }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 240, 138)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        canvas.drawPath(path, fillPaint)
        canvas.drawPath(path, strokePaint)
        canvas.drawCircle(sx, sy, r * 0.22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(254, 249, 195) })
    }

    private fun drawMiniRoundLantern(canvas: Canvas, lx: Float, ly: Float, r: Float) {
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 204, 21)
            strokeWidth = 2.0f
        }
        canvas.drawLine(lx, ly - r * 1.6f, lx, ly - r, goldPaint)
        canvas.drawLine(lx, ly + r, lx, ly + r * 1.65f, goldPaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(220, 38, 38) }
        val ribPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(140, 253, 224, 71)
            style = Paint.Style.STROKE
            strokeWidth = 1.0f
        }
        val bodyRect = RectF(lx - r * 0.88f, ly - r, lx + r * 0.88f, ly + r)
        canvas.drawOval(bodyRect, bodyPaint)
        canvas.drawOval(RectF(lx - r * 0.42f, ly - r, lx + r * 0.42f, ly + r), ribPaint)
        canvas.drawRect(RectF(lx - r * 0.45f, ly - r * 1.12f, lx + r * 0.45f, ly - r * 0.85f), goldPaint)
        canvas.drawRect(RectF(lx - r * 0.45f, ly + r * 0.85f, lx + r * 0.45f, ly + r * 1.12f), goldPaint)
    }

    fun renderDynamicLunarMoonBitmap(
        context: Context,
        lunarDay: Int,
        withClouds: Boolean,
        aspectRatio: Float = 2.15f
    ): Bitmap {
        val h = 400
        val w = (h * aspectRatio).toInt().coerceIn(440, 1020)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Lớp nền đêm dịu tối giúp trăng mờ & mây nhiều hòa quyện tự nhiên, giảm chói sáng
        val nightVeil = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                if (withClouds) {
                    intArrayOf(
                        Color.argb(156, 7, 11, 24),
                        Color.argb(136, 12, 20, 38),
                        Color.argb(176, 6, 10, 22)
                    )
                } else {
                    intArrayOf(
                        Color.argb(104, 8, 12, 26),
                        Color.argb(82, 14, 22, 42),
                        Color.argb(118, 7, 11, 24)
                    )
                },
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), nightVeil)

        val tallFactor = ((2.10f - aspectRatio) / 0.90f).coerceIn(0f, 1f)
        val scale = (0.88f + tallFactor * 0.22f).coerceIn(0.88f, 1.12f)

        val cx = w * (0.73f - tallFactor * 0.15f)
        val cy = h * (0.19f + tallFactor * 0.03f)
        val r = (if (withClouds) 44f else 48f) * scale

        val phase = MoonPhase.compute()
        val isWaxing = phase.waxing
        val illumination = phase.illumination

        val fullMoonDisc = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val mdCanvas = Canvas(fullMoonDisc)

        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (withClouds) Color.rgb(218, 220, 218) else Color.rgb(232, 232, 226)
        }
        mdCanvas.drawCircle(cx, cy, r, basePaint)

        val mariaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            maskFilter = BlurMaskFilter(r * 0.22f, BlurMaskFilter.Blur.NORMAL)
        }
        val mariaBlobs = arrayOf(
            floatArrayOf(-0.34f, -0.14f, 0.36f, 95f),
            floatArrayOf(-0.12f, -0.32f, 0.28f, 105f),
            floatArrayOf(0.16f, -0.22f, 0.24f, 95f),
            floatArrayOf(0.28f, -0.04f, 0.25f, 100f),
            floatArrayOf(0.24f, 0.20f, 0.22f, 80f),
            floatArrayOf(-0.22f, 0.22f, 0.26f, 75f)
        )
        for (blob in mariaBlobs) {
            mariaPaint.color = Color.argb(blob[3].toInt(), 148, 154, 165)
            mdCanvas.drawCircle(cx + blob[0] * r, cy + blob[1] * r, blob[2] * r, mariaPaint)
        }

        val rng = Random(20261129L)
        val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            maskFilter = BlurMaskFilter(r * 0.08f, BlurMaskFilter.Blur.NORMAL)
        }
        for (i in 0 until 45) {
            val ang = rng.nextDouble() * 2.0 * PI
            val dist = rng.nextDouble() * 0.85 * r
            val px = (cx + cos(ang) * dist).toFloat()
            val py = (cy + sin(ang) * dist).toFloat()
            val pr = ((0.05 + rng.nextDouble() * 0.11) * r).toFloat()
            val shade = 155 + rng.nextInt(55)
            grainPaint.color = Color.argb(55, shade, shade, shade + 4)
            mdCanvas.drawCircle(px, py, pr, grainPaint)
        }

        val circleClipMask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(circleClipMask).drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        mdCanvas.drawBitmap(circleClipMask, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })

        // Hào quang dịu nhẹ tỏa ra từ mặt trăng (giảm độ sáng để không chói)
        val moonBrightCap = if (withClouds) 0.56f else 0.72f
        val glowStrength = ((0.40f + illumination.toFloat() * 0.50f) * moonBrightCap).coerceIn(0.28f, 0.72f)
        val litDirX = if (isWaxing) 1f else -1f

        val outerMistHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r * 2.55f,
                intArrayOf(
                    Color.argb((60 * glowStrength).toInt(), 203, 213, 225),
                    Color.argb((28 * glowStrength).toInt(), 148, 163, 184),
                    Color.argb((10 * glowStrength).toInt(), 100, 116, 139),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0.24f, 0.52f, 0.78f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r * 2.55f, outerMistHalo)

        val innerCoronaHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx + litDirX * r * 0.14f, cy, r * 1.65f,
                intArrayOf(
                    Color.argb((98 * glowStrength).toInt(), 226, 232, 240),
                    Color.argb((48 * glowStrength).toInt(), 203, 213, 225),
                    Color.argb((18 * glowStrength).toInt(), 148, 163, 184),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0.38f, 0.64f, 0.84f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx + litDirX * r * 0.14f, cy, r * 1.65f, innerCoronaHalo)

        val rimBloomHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx + litDirX * r * 0.08f, cy, r * 1.24f,
                intArrayOf(
                    Color.argb((84 * glowStrength).toInt(), 241, 245, 249),
                    Color.argb((34 * glowStrength).toInt(), 203, 213, 225),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0.68f, 0.86f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx + litDirX * r * 0.08f, cy, r * 1.24f, rimBloomHalo)

        val solidCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(238, 12, 18, 32)
        }
        canvas.drawCircle(cx, cy, r - 0.5f, solidCorePaint)

        val darkSidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = 68
            colorFilter = PorterDuffColorFilter(Color.argb(185, 30, 41, 59), PorterDuff.Mode.SRC_ATOP)
        }
        canvas.drawBitmap(fullMoonDisc, 0f, 0f, darkSidePaint)

        val rimStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * scale
            color = Color.argb(75, 226, 232, 240)
        }
        canvas.drawCircle(cx, cy, r - 0.5f, rimStroke)

        val litMoonDisc = fullMoonDisc.copy(Bitmap.Config.ARGB_8888, true)
        val litCanvas = Canvas(litMoonDisc)
        val litMask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val maskCanvas = Canvas(litMask)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(2.4f * scale, BlurMaskFilter.Blur.NORMAL)
        }

        if (illumination >= 0.98) {
            maskCanvas.drawCircle(cx, cy, r, maskPaint)
        } else if (illumination > 0.02) {
            val path = Path()
            val steps = 84
            val rx = ((2.0 * illumination - 1.0) * r).toFloat()

            if (isWaxing) {
                for (i in 0..steps) {
                    val ang = -PI / 2.0 + PI * i / steps
                    val px = cx + (r * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                for (i in steps downTo 0) {
                    val ang = -PI / 2.0 + PI * i / steps
                    val px = cx - (rx * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    path.lineTo(px, py)
                }
            } else {
                for (i in 0..steps) {
                    val ang = PI / 2.0 + PI * i / steps
                    val px = cx + (r * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                for (i in steps downTo 0) {
                    val ang = PI / 2.0 + PI * i / steps
                    val px = cx - (rx * cos(ang)).toFloat()
                    val py = cy + (r * sin(ang)).toFloat()
                    path.lineTo(px, py)
                }
            }
            path.close()
            maskCanvas.drawPath(path, maskPaint)
        }

        litCanvas.drawBitmap(litMask, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
        canvas.drawBitmap(litMoonDisc, 0f, 0f, null)

        if (withClouds) {
            fun drawNightMistBank(mx: Float, my: Float, sx: Float, sy: Float, alpha: Int) {
                val pDark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(alpha, 24, 34, 54)
                    maskFilter = BlurMaskFilter(20f * scale, BlurMaskFilter.Blur.NORMAL)
                }
                val pMist = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((alpha * 0.72f).toInt(), 71, 85, 110)
                    maskFilter = BlurMaskFilter(15f * scale, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawOval(RectF(mx - sx, my - sy, mx + sx, my + sy), pDark)
                canvas.drawOval(RectF(mx - sx * 0.78f, my - sy * 0.88f, mx + sx * 0.82f, my + sy * 0.45f), pMist)
            }
            // Mây đêm dày hơn che mờ nhẹ một phần ánh trăng & trải khắp nền
            drawNightMistBank(w * 0.16f, h * 0.18f, w * 0.22f, 28f * scale, 165)
            drawNightMistBank(w * 0.44f, h * 0.14f, w * 0.24f, 30f * scale, 155)
            drawNightMistBank(w * 0.82f, h * 0.16f, w * 0.20f, 26f * scale, 160)
            drawNightMistBank(cx - r * 0.25f, cy + r * 0.65f, r * 2.4f, 24f * scale, 175)
            drawNightMistBank(w * 0.28f, h * 0.36f, w * 0.26f, 28f * scale, 148)
            drawNightMistBank(w * 0.66f, h * 0.34f, w * 0.25f, 28f * scale, 158)

            val cloudsBmp = load3DArtBitmap(context, "art_night_clouds")
            if (cloudsBmp != null) {
                val cloudScale = scale * 0.78f
                val m = Matrix().apply {
                    postTranslate(-cloudsBmp.width * 0.72f, -cloudsBmp.height * 0.36f)
                    postScale(cloudScale, cloudScale)
                    postTranslate(cx - 10f * scale, cy + r * 0.85f)
                }
                canvas.drawBitmap(
                    cloudsBmp,
                    m,
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = 190 }
                )
            }
        }

        return out
    }

    private var frostTile: Bitmap? = null

    /** Ô nhiễu hạt mịn lặp lại, tạo cảm giác kính mờ (frosted). */
    private fun frostNoiseTile(): Bitmap {
        frostTile?.let { return it }
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rng = Random(1234L)
        val px = IntArray(size * size)
        for (i in px.indices) {
            val v = rng.nextInt(256)
            px[i] = if (v > 128) Color.argb((v - 128) / 3, 255, 255, 255) else Color.argb((128 - v) / 5, 0, 0, 0)
        }
        bmp.setPixels(px, 0, size, 0, 0, size, size)
        frostTile = bmp
        return bmp
    }

    /**
     * Kính lỏng mờ: nền màu trong suốt + các đốm sáng bị khúc xạ mờ phía sau + hạt sương mịn
     * + vệt phản chiếu cong như giọt nước + viền sáng. [frostPercent] 0..100 = độ mờ/sương của kính.
     */
    fun drawLiquidGlassBaseBitmap(
        hexColor: String,
        alphaPercent: Int,
        aspectRatio: Float = 2.15f,
        light: Boolean = false,
        frostPercent: Int = 55,
        borderColorHex: String = "AUTO",
        maxHeightPx: Int = 280,
        lowQuality: Boolean = false
    ): Bitmap {
        val frost = (frostPercent / 100f).coerceIn(0f, 1f)
        val aspect = aspectRatio.coerceIn(0.55f, 4.5f)
        val aspectBucket = (aspect * 10f).toInt()
        val hhCap = maxHeightPx.coerceIn(180, 360)
        val cacheKey = "$hexColor|$alphaPercent|$aspectBucket|$light|$frostPercent|$borderColorHex|$hhCap|$lowQuality"
        glassBaseCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val (w, h) = if (aspect >= 1f) {
            val hh = hhCap
            (hh * aspect).toInt().coerceIn(hhCap, 880) to hh
        } else {
            val ww = hhCap
            ww to (ww / aspect).toInt().coerceIn(hhCap, 560)
        }
        val radius = minOf(w, h) * 0.125f
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(2f, 2f, w - 2f, h - 2f)

        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)

        val baseColor = Color.parseColor(hexColor)
        val alpha = (alphaPercent * 255 / 100).coerceIn(0, 255)
        val fillFactor = (alphaPercent / 100f).coerceIn(0f, 1f)
        val r = Color.red(baseColor)
        val g = Color.green(baseColor)
        val b = Color.blue(baseColor)

        if (alpha > 0) {
            val glassBasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(
                        Color.argb((alpha * 1.12f).toInt().coerceAtMost(255), (r + 18).coerceAtMost(255), (g + 22).coerceAtMost(255), (b + 30).coerceAtMost(255)),
                        Color.argb(alpha, r, g, b),
                        Color.argb((alpha * 1.15f).toInt().coerceAtMost(255), (r * 0.88f).toInt(), (g * 0.88f).toInt(), (b * 0.92f).toInt())
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, glassBasePaint)

            val blobAlpha = ((30 + 70 * frost) * fillFactor).toInt()
            if (blobAlpha > 0) {
                val blobs = arrayOf(
                    floatArrayOf(0.18f, 0.28f, 0.34f, if (light) 255f else 120f, if (light) 214f else 190f, 255f),
                    floatArrayOf(0.82f, 0.72f, 0.38f, 255f, if (light) 200f else 170f, if (light) 220f else 120f),
                    floatArrayOf(0.55f, 0.10f, 0.22f, 190f, 255f, 230f)
                )
                for (bl in blobs) {
                    val col = Color.argb((blobAlpha * if (light) 0.8f else 0.55f).toInt(), bl[3].toInt(), bl[4].toInt(), bl[5].toInt())
                    val blobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        if (lowQuality) {
                            shader = RadialGradient(
                                w * bl[0], h * bl[1], h * bl[2] * 1.35f,
                                intArrayOf(col, Color.TRANSPARENT),
                                null, Shader.TileMode.CLAMP
                            )
                        } else {
                            color = col
                            maskFilter = BlurMaskFilter(h * 0.30f, BlurMaskFilter.Blur.NORMAL)
                        }
                    }
                    canvas.drawCircle(w * bl[0], h * bl[1], h * bl[2] * if (lowQuality) 1.35f else 1f, blobPaint)
                }
            }

            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w * 0.85f, h * 0.85f,
                    intArrayOf(
                        Color.argb(((if (light) 120 else 58) * fillFactor).toInt(), 255, 255, 255),
                        Color.argb((12 * fillFactor).toInt(), 255, 255, 255),
                        Color.argb(0, 255, 255, 255),
                        Color.argb(((if (light) 70 else 32) * fillFactor).toInt(), 255, 255, 255)
                    ),
                    floatArrayOf(0f, 0.35f, 0.7f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, sheenPaint)
        }

        // Hạt sương kính mờ vẫn hoạt động kể cả khi nền trong suốt 0% ("chỉ mờ nền, không có nền màu")
        if (frost > 0f) {
            val noisePaint = Paint().apply {
                shader = BitmapShader(frostNoiseTile(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                val noiseFactor = if (alpha == 0) 0.65f * frost else (0.25f + 0.75f * frost)
                this.alpha = (255 * noiseFactor).toInt().coerceIn(0, 255)
            }
            canvas.drawRect(rect, noisePaint)
        }

        if (alpha > 0) {
            val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h * 0.5f,
                    intArrayOf(Color.argb(((60 + 70 * frost) * fillFactor).toInt(), 255, 255, 255), Color.argb(0, 255, 255, 255)),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawOval(RectF(w * 0.04f, -h * 0.28f, w * 0.78f, h * 0.30f), dropPaint)

            val depthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, h * 0.55f, 0f, h.toFloat(),
                    intArrayOf(Color.argb(0, 0, 0, 0), Color.argb(((if (light) 26 else 52) * fillFactor).toInt(), 0, 0, 0)),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, depthPaint)
        }

        val hasCustomBorder = !borderColorHex.equals("AUTO", true) && borderColorHex.startsWith("#")
        val customBorderCol = if (hasCustomBorder) WidgetTheme.parseColorSafe(borderColorHex, Color.WHITE) else Color.WHITE
        val borderRed = Color.red(customBorderCol)
        val borderGreen = Color.green(customBorderCol)
        val borderBlue = Color.blue(customBorderCol)

        val innerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(
                    Color.argb(if (hasCustomBorder) 200 else if (light) 190 else 105, borderRed, borderGreen, borderBlue),
                    Color.TRANSPARENT,
                    Color.argb(if (hasCustomBorder) 115 else if (light) 90 else 50, borderRed, borderGreen, borderBlue)
                ),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(4f, 4f, w - 4f, h - 4f), radius - 2f, radius - 2f, innerRimPaint)

        canvas.restore()

        // Cắt bo tròn 4 góc bằng BitmapShader đảm bảo trong suốt tuyệt đối ngoài viền mà không làm mất pixel bên trong
        val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val outCanvas = Canvas(outBmp)
        val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        outCanvas.drawRoundRect(rect, radius, radius, shaderPaint)
        bmp.recycle()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (hasCustomBorder) 3.4f else 2.6f
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.argb(if (hasCustomBorder) 245 else 235, borderRed, borderGreen, borderBlue),
                    Color.argb(if (hasCustomBorder) 110 else 55, borderRed, borderGreen, borderBlue),
                    Color.argb(if (hasCustomBorder) 200 else 165, borderRed, borderGreen, borderBlue)
                ),
                null, Shader.TileMode.CLAMP
            )
        }
        outCanvas.drawRoundRect(rect, radius, radius, borderPaint)
        glassBaseCache.put(cacheKey, outBmp)
        return outBmp
    }

    /** Cắt bo tròn 4 góc bitmap bằng BitmapShader khớp viền widget (tránh tràn góc trên mọi launcher). */
    fun clipBitmapToWidgetCorners(src: Bitmap, radiusRatio: Float = 0.125f, insetPx: Float = 2f): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 4 || h <= 4) return src
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val radius = minOf(w, h) * radiusRatio
        val rect = RectF(insetPx, insetPx, w - insetPx, h - insetPx)
        val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(rect, radius, radius, shaderPaint)
        return out
    }

    fun getCachedRemoteBitmap(cacheKey: String): Bitmap? =
        remoteArtCache.get(cacheKey)?.takeUnless { it.isRecycled }

    fun putCachedRemoteBitmap(cacheKey: String, bmp: Bitmap) {
        if (!bmp.isRecycled) remoteArtCache.put(cacheKey, bmp)
    }

    /** Thu gọn bitmap hiệu ứng nền cho RemoteViews (giảm dung lượng Binder IPC) và bo 4 góc + lưu cache LRU. */
    fun downscaleAndClipForRemoteViews(
        src: Bitmap,
        maxHeightPx: Int,
        cacheKey: String? = null
    ): Bitmap {
        if (cacheKey != null) {
            getCachedRemoteBitmap(cacheKey)?.let { return it }
        }
        val targetH = maxHeightPx.coerceAtLeast(96)
        val scaled = if (src.height > targetH && src.width > 4) {
            val scale = targetH.toFloat() / src.height.toFloat()
            val targetW = (src.width * scale).toInt().coerceAtLeast(4)
            Bitmap.createScaledBitmap(src, targetW, targetH, true)
        } else {
            src
        }
        val clipped = clipBitmapToWidgetCorners(scaled)
        if (scaled !== src && scaled !== clipped && !scaled.isRecycled) {
            scaled.recycle()
        }
        if (cacheKey != null && !clipped.isRecycled) {
            remoteArtCache.put(cacheKey, clipped)
        }
        return clipped
    }

    /** Vẽ nền kính bo tròn cho dải lịch âm khi người dùng tùy chỉnh màu dải lịch âm hoặc kính viền nền. */
    fun drawLunarStripBgBitmap(
        widthPx: Int,
        heightPx: Int,
        stripHex: String,
        borderHex: String,
        isLight: Boolean
    ): Bitmap {
        val w = widthPx.coerceAtLeast(240)
        val h = heightPx.coerceAtLeast(72)
        val cacheKey = "strip|$w|$h|$stripHex|$borderHex|$isLight"
        glassBaseCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val radius = h * 0.30f
        val rect = RectF(1.5f, 1.5f, w - 1.5f, h - 1.5f)
        val hasCustomFill = !stripHex.equals("AUTO", true) && stripHex.startsWith("#")
        val fillBase = if (hasCustomFill) {
            WidgetTheme.parseColorSafe(stripHex, Color.argb(72, 255, 255, 255))
        } else if (isLight) {
            Color.argb(74, 255, 255, 255)
        } else {
            Color.argb(66, 255, 255, 255)
        }
        val fr = Color.red(fillBase)
        val fg = Color.green(fillBase)
        val fb = Color.blue(fillBase)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.argb(if (hasCustomFill) 108 else 72, fr, fg, fb),
                    Color.argb(if (hasCustomFill) 78 else 44, fr, fg, fb),
                    Color.argb(if (hasCustomFill) 98 else 64, fr, fg, fb)
                ),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        val hasCustomBorder = !borderHex.equals("AUTO", true) && borderHex.startsWith("#")
        val borderCol = if (hasCustomBorder) {
            WidgetTheme.parseColorSafe(borderHex, Color.WHITE)
        } else if (isLight) {
            Color.argb(180, 255, 255, 255)
        } else {
            Color.argb(145, 255, 255, 255)
        }
        val br = Color.red(borderCol)
        val bg = Color.green(borderCol)
        val bb = Color.blue(borderCol)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (hasCustomBorder) 2.6f else 1.8f
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.argb(235, br, bg, bb),
                    Color.argb(95, br, bg, bb),
                    Color.argb(185, br, bg, bb)
                ),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, strokePaint)
        glassBaseCache.put(cacheKey, bmp)
        return bmp
    }

    /** Nền cam ấm đồng bộ trọn vẹn với ảnh minh họa "ÔNG TÁO VỀ TRỜI" (23 tháng Chạp Âm lịch). */
    private fun renderKitchenGodsBitmap(aspectRatio: Float): Bitmap {
        val aspect = aspectRatio.coerceIn(0.55f, 4.5f)
        val (w, h) = if (aspect >= 1f) {
            val hh = 420
            (hh * aspect).toInt().coerceIn(420, 1080) to hh
        } else {
            val ww = 420
            ww to (ww / aspect).toInt().coerceIn(420, 780)
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(
                    Color.rgb(238, 106, 38),
                    Color.rgb(235, 100, 35),
                    Color.rgb(225, 92, 30)
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Quầng sáng vàng cam ấm phía sau Ông Táo hòa tan mượt không lộ viền
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.52f, h * 0.42f, w * 0.46f,
                intArrayOf(
                    Color.argb(90, 255, 232, 174),
                    Color.argb(38, 251, 146, 60),
                    Color.argb(0, 235, 100, 35)
                ),
                floatArrayOf(0f, 0.50f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.52f, h * 0.42f, w * 0.46f, glowPaint)
        return bmp
    }

    /** Ảnh Ông Táo Về Trời cưỡi cá chép vàng cân đối full chiều cao, hòa tan mượt không còn đường cắt dọc/ngang. */
    fun renderKitchenGodsScene(context: Context): Bitmap? {
        val src = load3DArtBitmap(context, "img_kitchen_gods") ?: return null
        return composeFeatheredStageBitmap(
            src = src,
            horizontalFade = 0.22f,
            verticalFade = 0.14f
        )
    }

    /** Ảnh tĩnh Tết Đoan Ngọ (dùng khi tắt chuyển động / tiết kiệm pin). */
    fun renderDoanNgoScene(context: Context): Bitmap? {
        val src = load3DArtBitmap(context, "doan_ngo_f0") ?: return null
        return composeFeatheredStageBitmap(
            src = src,
            horizontalFade = 0.10f,
            verticalFade = 0.08f
        )
    }

    /** Ảnh tĩnh Ông Thần Tài (dùng khi tắt chuyển động / tiết kiệm pin). */
    fun renderThanTaiStaticScene(context: Context): Bitmap? {
        val src = load3DArtBitmap(context, "than_tai_f0") ?: return null
        val outW = 720
        val outH = 336
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val scale = minOf(outH.toFloat() / src.height, outW.toFloat() / src.width)
        val drawW = src.width * scale
        val drawH = src.height * scale
        val dx = (outW - drawW) * 0.5f
        val dy = (outH - drawH) * 0.5f
        canvas.drawBitmap(src, null, RectF(dx, dy, dx + drawW, dy + drawH), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /** Nền Trống Đồng Đông Sơn & Hoa Sen theo ảnh mẫu chuẩn (10/3 ÂL · 25/11). */
    private fun renderBronzeDrumBitmap(context: Context, aspectRatio: Float): Bitmap {
        val aspect = aspectRatio.coerceIn(0.55f, 4.5f)
        val (w, h) = if (aspect >= 1f) {
            val hh = 420
            (hh * aspect).toInt().coerceIn(420, 1080) to hh
        } else {
            val ww = 420
            ww to (ww / aspect).toInt().coerceIn(420, 780)
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val src = load3DArtBitmap(context, "art_bronze_drum")
        if (src != null) {
            // Center-crop giữ nguyên mặt Trống Đồng bên trái và hoa sen sáng góc dưới phải
            val scale = maxOf(w.toFloat() / src.width, h.toFloat() / src.height)
            val drawW = src.width * scale
            val drawH = src.height * scale
            val dx = (w - drawW) * 0.25f
            val dy = (h - drawH) * 0.55f
            val dest = RectF(dx, dy, dx + drawW, dy + drawH)
            canvas.drawBitmap(src, null, dest, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

            // Phủ mờ nhẹ phần trên/trái giúp đồng hồ và lịch chữ trắng luôn sắc nét
            val vignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    intArrayOf(
                        Color.argb(95, 36, 0, 0),
                        Color.argb(30, 50, 0, 0),
                        Color.argb(72, 28, 0, 0)
                    ),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vignette)

            val clockShade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w * 0.22f, h * 0.34f, h * 0.65f,
                    intArrayOf(
                        Color.argb(85, 38, 0, 0),
                        Color.argb(0, 38, 0, 0)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(w * 0.22f, h * 0.34f, h * 0.65f, clockShade)
            return bmp
        }

        // Dự phòng nếu không đọc được ảnh tài nguyên
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.argb(240, 110, 0, 0),
                    Color.argb(235, 138, 8, 8),
                    Color.argb(240, 74, 0, 0)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        return bmp
    }

    /** Nền mặt hồ ngọc bích dịu nhẹ khi xem trước chế độ Hoa sen & nước trôi. */
    private fun renderLotusBackdropBitmap(aspectRatio: Float): Bitmap {
        val aspect = aspectRatio.coerceIn(0.55f, 4.5f)
        val (w, h) = if (aspect >= 1f) {
            val hh = 420
            (hh * aspect).toInt().coerceIn(420, 1080) to hh
        } else {
            val ww = 420
            ww to (ww / aspect).toInt().coerceIn(420, 780)
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(
                    Color.argb(145, 14, 116, 144),
                    Color.argb(175, 12, 74, 110),
                    Color.argb(195, 7, 45, 72)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f, h * 0.78f, w * 0.45f,
                intArrayOf(Color.argb(85, 244, 114, 182), Color.argb(0, 14, 165, 233)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.5f, h * 0.78f, w * 0.45f, sheen)
        return bmp
    }

    /** Nền mặt trời rực rỡ cam vàng hòa quyện dải đất đỏ thẫm hài hòa cho 30/4 - 1/5 (không lộ nền gốc). */
    private fun renderNational304Backdrop(aspectRatio: Float): Bitmap {
        val aspect = aspectRatio.coerceIn(0.55f, 4.5f)
        val (w, h) = if (aspect >= 1f) {
            val hh = 420
            (hh * aspect).toInt().coerceIn(420, 1080) to hh
        } else {
            val ww = 420
            ww to (ww / aspect).toInt().coerceIn(420, 780)
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    Color.rgb(174, 48, 12),
                    Color.rgb(226, 118, 14),
                    Color.rgb(242, 158, 22),
                    Color.rgb(198, 66, 14)
                ),
                floatArrayOf(0f, 0.34f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Quầng tia nắng vàng ấm lệch sang góc phải khớp sân khấu 30/4 - 1/5
        val sunCx = w * 0.60f
        val sunCy = h * 0.38f
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                sunCx, sunCy, w * 0.60f,
                intArrayOf(
                    Color.argb(170, 254, 224, 92),
                    Color.argb(85, 249, 168, 24),
                    Color.argb(0, 198, 66, 14)
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(sunCx, sunCy, w * 0.60f, glow)

        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(22, 255, 246, 198)
        }
        val rayLen = w * 1.15f
        for (i in 0 until 24) {
            val a0 = i * (2.0 * PI / 24.0)
            val a1 = a0 + (2.0 * PI / 48.0)
            val p = Path().apply {
                moveTo(sunCx, sunCy)
                lineTo(sunCx + (cos(a0) * rayLen).toFloat(), sunCy + (sin(a0) * rayLen).toFloat())
                lineTo(sunCx + (cos(a1) * rayLen).toFloat(), sunCy + (sin(a1) * rayLen).toFloat())
                close()
            }
            canvas.drawPath(p, rayPaint)
        }

        // Dải đất đỏ thẫm mượt mà phía dưới đồng bộ đường chân trời của ảnh 30/4
        val hillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h * 0.74f, 0f, h.toFloat(),
                intArrayOf(Color.rgb(138, 8, 12), Color.rgb(78, 4, 8)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val hillPath = Path().apply {
            moveTo(0f, h * 0.84f)
            cubicTo(w * 0.22f, h * 0.79f, w * 0.44f, h * 0.84f, w * 0.66f, h * 0.79f)
            cubicTo(w * 0.82f, h * 0.76f, w * 0.92f, h * 0.80f, w.toFloat(), h * 0.77f)
            lineTo(w.toFloat(), h.toFloat())
            lineTo(0f, h.toFloat())
            close()
        }
        canvas.drawPath(hillPath, hillPaint)

        applySymmetricEdgeVignette(canvas, w, h, leftStrength = 0.48f, rightStrength = 0.16f)
        return bmp
    }

    /**
     * Khung sân khấu 30/4 - 1/5 (tỉ lệ 360:168): cảnh xe tăng 390 + chiến sĩ phất cờ + dinh Độc Lập trong suốt
     * kết hợp dòng chữ kỷ niệm XX năm ngày giải phóng miền Nam (tự cập nhật theo năm).
     */
    fun renderNational304Scene(
        context: Context,
        year: Int = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    ): Bitmap? {
        val srcRaw = load3DArtBitmap(context, "img_national_304_15") ?: return null
        val outW = 720
        val outH = 336
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val layer304 = canvas.saveLayer(0f, 0f, outW.toFloat(), outH.toFloat(), null)
        if (srcRaw.width == outW && srcRaw.height == outH) {
            canvas.drawBitmap(srcRaw, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        } else {
            val fitScale = minOf(outW.toFloat() / srcRaw.width, outH.toFloat() / srcRaw.height)
            val drawW = (srcRaw.width * fitScale).toInt().coerceAtLeast(1)
            val drawH = (srcRaw.height * fitScale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(srcRaw, drawW, drawH, true)
            val dx = (outW - drawW) * 0.5f
            val dy = ((outH - drawH) * 0.52f).coerceAtLeast(0f)
            canvas.drawBitmap(scaled, dx, dy, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
        // Làm mờ mềm cạnh trái/dưới để dải đồi đỏ của ảnh hòa vào nền không bị vết cắt thẳng đứng
        val mask304 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = LinearGradient(
                0f, 0f, outW.toFloat(), 0f,
                intArrayOf(Color.TRANSPARENT, Color.argb(120, 0, 0, 0), Color.BLACK, Color.BLACK),
                floatArrayOf(0f, 0.055f, 0.13f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), mask304)
        canvas.restoreToCount(layer304)

        // Dòng chữ "KỶ NIỆM XX NĂM NGÀY GIẢI PHÓNG MIỀN NAM 30/4 - 1/5" gọn đẹp ở phần trời bên phải
        val yrs = (year - 1975).coerceAtLeast(1)
        val textCx = outW * 0.755f
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                textCx, outH * 0.42f, outH * 0.46f,
                intArrayOf(
                    Color.argb(120, 127, 29, 29),
                    Color.argb(56, 153, 27, 27),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(textCx, outH * 0.42f, outH * 0.46f, halo)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            style = Paint.Style.STROKE
            strokeWidth = 4.2f
            strokeJoin = Paint.Join.ROUND
            color = Color.argb(225, 105, 8, 8)
            setShadowLayer(6f, 0f, 2f, Color.argb(190, 69, 10, 10))
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            style = Paint.Style.FILL
        }

        fun drawCommemorativeLine(line: String, y: Float, sizePx: Float, fillColor: Int) {
            strokePaint.textSize = sizePx
            fillPaint.textSize = sizePx
            fillPaint.color = fillColor
            canvas.drawText(line, textCx, y, strokePaint)
            canvas.drawText(line, textCx, y, fillPaint)
        }

        drawCommemorativeLine("KỶ NIỆM $yrs NĂM", outH * 0.27f, 33f, Color.rgb(254, 240, 138))
        drawCommemorativeLine("NGÀY GIẢI PHÓNG MIỀN NAM", outH * 0.39f, 20f, Color.WHITE)
        drawCommemorativeLine("30/4 - 1/5", outH * 0.55f, 39f, Color.rgb(253, 224, 71))
        drawCommemorativeLine("THỐNG NHẤT ĐẤT NƯỚC · $year", outH * 0.66f, 15f, Color.rgb(255, 237, 213))
        return out
    }

    /** Nền kỷ niệm Ngày sinh Chủ tịch Hồ Chí Minh (19/5): full nền đồng bộ kem vàng - lụa đỏ ấm mượt không lộ viền. */
    private fun renderUncleHoMay19Bitmap(
        context: Context,
        aspectRatio: Float,
        year: Int
    ): Bitmap? {
        val src = load3DArtBitmap(context, "img_uncle_ho_may19") ?: return null
        val aspect = aspectRatio.coerceIn(0.55f, 4.5f)
        val (w, h) = if (aspect >= 1f) {
            val hh = 420
            (hh * aspect).toInt().coerceIn(420, 1080) to hh
        } else {
            val ww = 420
            ww to (ww / aspect).toInt().coerceIn(420, 780)
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Nền chuyển sắc kem vàng - mơ ấm - đỏ son liền mạch với dải lụa và ánh sen của ảnh gốc
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(
                    Color.rgb(238, 212, 162),
                    Color.rgb(232, 186, 122),
                    Color.rgb(206, 112, 68),
                    Color.rgb(162, 34, 28)
                ),
                floatArrayOf(0f, 0.44f, 0.76f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Quầng sáng kem vàng rộng ở nửa trên giúp giữa và hai bên hòa tan vào nhau
        val creamGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.50f, h * 0.36f, w * 0.56f,
                intArrayOf(
                    Color.argb(175, 252, 238, 204),
                    Color.argb(85, 244, 212, 152),
                    Color.argb(0, 232, 186, 122)
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.50f, h * 0.36f, w * 0.56f, creamGlow)

        // Sóng lụa đỏ thẫm nhẹ hai góc dưới nối liền dải lụa của ảnh Bác Hồ
        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h * 0.62f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.argb(145, 182, 32, 24), Color.argb(65, 214, 72, 42), Color.argb(155, 178, 28, 22)),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val ribbonPath = Path().apply {
            moveTo(0f, h * 0.68f)
            cubicTo(w * 0.25f, h * 0.78f, w * 0.72f, h * 0.76f, w.toFloat(), h * 0.64f)
            lineTo(w.toFloat(), h.toFloat())
            lineTo(0f, h.toFloat())
            close()
        }
        canvas.drawPath(ribbonPath, ribbonPaint)

        // Vẽ trọn ảnh Bác Hồ + chữ kỷ niệm lên khung riêng trước khi thu gọn vào chính giữa widget
        val fgW = src.width
        val fgH = src.height
        val fgBmp = Bitmap.createBitmap(fgW, fgH, Bitmap.Config.ARGB_8888)
        val fgCanvas = Canvas(fgBmp)
        fgCanvas.drawBitmap(src, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        val yrs = (year - 1890).coerceAtLeast(1)
        val cx = fgW * 0.64f
        val topY = fgH * 0.16f

        val textHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, topY + fgH * 0.21f, fgH * 0.34f,
                intArrayOf(
                    Color.argb(150, 255, 248, 224),
                    Color.argb(72, 255, 241, 200),
                    Color.argb(0, 255, 241, 200)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        fgCanvas.drawCircle(cx, topY + fgH * 0.21f, fgH * 0.34f, textHalo)

        val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val sansBold = Typeface.create("sans-serif", Typeface.BOLD)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            color = Color.rgb(159, 18, 57)
            textSize = fgH * 0.068f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
            setShadowLayer(4f, 0f, 1.5f, Color.argb(170, 255, 250, 235))
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            color = Color.rgb(185, 28, 28)
            textSize = fgH * 0.23f
            textAlign = Paint.Align.CENTER
            setShadowLayer(6f, 0f, 2f, Color.argb(165, 255, 248, 220))
        }
        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            color = Color.rgb(153, 27, 27)
            textSize = fgH * 0.066f
            textAlign = Paint.Align.LEFT
            setShadowLayer(4f, 0f, 1.5f, Color.argb(170, 255, 250, 235))
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBold
            color = Color.rgb(136, 19, 55)
            textSize = fgH * 0.044f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.03f
            setShadowLayer(3f, 0f, 1f, Color.argb(190, 255, 250, 235))
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            color = Color.rgb(146, 64, 14)
            textSize = fgH * 0.052f
            textAlign = Paint.Align.CENTER
            setShadowLayer(3f, 0f, 1f, Color.argb(195, 255, 250, 235))
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 180, 83, 9)
            strokeWidth = (fgH * 0.005f).coerceAtLeast(2f)
        }

        val yTitle = topY + fgH * 0.05f
        val titleW = titlePaint.measureText("KỶ NIỆM")
        fgCanvas.drawText("KỶ NIỆM", cx, yTitle, titlePaint)
        fgCanvas.drawLine(cx - titleW * 0.5f - fgW * 0.03f, yTitle - fgH * 0.022f, cx - titleW * 0.5f - fgW * 0.008f, yTitle - fgH * 0.022f, linePaint)
        fgCanvas.drawLine(cx + titleW * 0.5f + fgW * 0.008f, yTitle - fgH * 0.022f, cx + titleW * 0.5f + fgW * 0.03f, yTitle - fgH * 0.022f, linePaint)

        val numStr = "$yrs"
        val numW = numPaint.measureText(numStr)
        val unitW = unitPaint.measureText("NĂM")
        val comboLeft = cx - (numW + unitW + fgW * 0.008f) * 0.5f
        val yNum = yTitle + fgH * 0.21f
        fgCanvas.drawText(numStr, comboLeft + numW * 0.5f, yNum, numPaint)
        fgCanvas.drawText("NĂM", comboLeft + numW + fgW * 0.008f, yNum - fgH * 0.03f, unitPaint)

        fgCanvas.drawText("NGÀY SINH CHỦ TỊCH HỒ CHÍ MINH", cx, yNum + fgH * 0.07f, subPaint)
        fgCanvas.drawText("19/5/1890 - 19/5/$year", cx, yNum + fgH * 0.14f, datePaint)

        // Cân đối gọn giữa mép trên widget và mép trên dải lịch âm (~3%..57% chiều cao widget)
        val zoneTop = h * 0.03f
        val zoneH = h * 0.54f
        val scale = minOf((zoneH * 0.96f) / fgH, (w * 0.74f) / fgW)
        val drawW = fgW * scale
        val drawH = fgH * scale
        val dx = (w - drawW) * 0.88f
        val dy = zoneTop + (zoneH - drawH) * 0.5f

        val layer = canvas.saveLayer(0f, 0f, w.toFloat(), h.toFloat(), null)
        canvas.drawBitmap(fgBmp, null, RectF(dx, dy, dx + drawW, dy + drawH), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        val hMask = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = LinearGradient(
                dx, 0f, dx + drawW, 0f,
                intArrayOf(
                    Color.TRANSPARENT, Color.argb(40, 0, 0, 0), Color.argb(145, 0, 0, 0), Color.BLACK,
                    Color.BLACK, Color.argb(145, 0, 0, 0), Color.argb(40, 0, 0, 0), Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.08f, 0.18f, 0.28f, 0.78f, 0.88f, 0.95f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(dx, dy, dx + drawW, dy + drawH, hMask)
        val vMask = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = LinearGradient(
                0f, dy, 0f, dy + drawH,
                intArrayOf(
                    Color.TRANSPARENT, Color.argb(55, 0, 0, 0), Color.BLACK,
                    Color.BLACK, Color.argb(55, 0, 0, 0), Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.09f, 0.20f, 0.84f, 0.94f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(dx, dy, dx + drawW, dy + drawH, vMask)
        canvas.restoreToCount(layer)

        applySymmetricEdgeVignette(canvas, w, h, leftStrength = 0.30f, rightStrength = 0.08f)
        return bmp
    }

    /** Nền Quốc Khánh 2/9: tối ưu độ tương phản cho đồng hồ bên trái & lời chào trên cùng, không đè chữ lên tiêu đề. */
    private fun renderIndependenceSep2Backdrop(aspectRatio: Float, year: Int): Bitmap {
        val aspect = aspectRatio.coerceIn(0.55f, 4.5f)
        val (w, h) = if (aspect >= 1f) {
            val hh = 420
            (hh * aspect).toInt().coerceIn(420, 1080) to hh
        } else {
            val ww = 420
            ww to (ww / aspect).toInt().coerceIn(420, 780)
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(Color.rgb(92, 18, 16), Color.rgb(142, 104, 68), Color.rgb(104, 78, 52)),
                floatArrayOf(0f, 0.54f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Quầng sáng vàng ấm lệch sang góc phải làm nổi bật Bác Hồ & lá cờ phía sau
        val centerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.65f, h * 0.58f, w * 0.44f,
                intArrayOf(
                    Color.argb(135, 245, 208, 132),
                    Color.argb(55, 212, 136, 62),
                    Color.argb(0, 142, 104, 68)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * 0.65f, h * 0.58f, w * 0.44f, centerGlow)

        applySymmetricEdgeVignette(canvas, w, h, leftStrength = 0.44f, rightStrength = 0.16f)
        return bmp
    }

    /**
     * Sân khấu tiền cảnh Quốc Khánh 2/9 (tỉ lệ 360:168 khớp pb_scene_flag_29):
     * - Đẩy dòng "KỶ NIỆM XX NĂM QUỐC KHÁNH 2/9" lên cao hơn (tính động từ 1945).
     * - Phủ giấy cũ lên vùng chữ mờ trên bản Tuyên Ngôn và vẽ lại nội dung Tuyên Ngôn Độc Lập sắc nét, dễ đọc.
     * - Giữ nguyên vẹn Bác Hồ và tiêu đề "TUYÊN-NGÔN ĐỘC-LẬP" gốc.
     */
    fun renderIndependenceSep2Scene(context: Context, year: Int): Bitmap? {
        val src = load3DArtBitmap(context, "img_uncle_ho_sep2") ?: return null
        val fgW = src.width
        val fgH = src.height
        val fgBmp = Bitmap.createBitmap(fgW, fgH, Bitmap.Config.ARGB_8888)
        val fgCanvas = Canvas(fgBmp)
        fgCanvas.drawBitmap(src, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        val yrs = (year - 1945).coerceAtLeast(1)

        // Vẽ lại nội dung sắc nét lên tờ Tuyên Ngôn Độc Lập (giữ nguyên tiêu đề gốc "TUYÊN-NGÔN ĐỘC-LẬP" phía trên)
        fgCanvas.save()
        fgCanvas.rotate(8.4f, fgW * 0.68f, fgH * 0.42f)
        val bodyRect = RectF(fgW * 0.502f, fgH * 0.255f, fgW * 0.865f, fgH * 0.945f)
        val parchmentBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                bodyRect.left, bodyRect.top, bodyRect.right, bodyRect.bottom,
                intArrayOf(
                    Color.rgb(230, 206, 162),
                    Color.rgb(225, 200, 156),
                    Color.rgb(214, 186, 138)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        fgCanvas.drawRoundRect(bodyRect, 6f, 6f, parchmentBg)

        val serifRegular = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val inkColor = Color.rgb(52, 34, 20)
        val crimsonInk = Color.rgb(142, 22, 18)

        val sepLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 92, 62, 36)
            strokeWidth = 2.2f
        }
        fgCanvas.drawLine(bodyRect.left + 12f, bodyRect.top + 8f, bodyRect.right - 12f, bodyRect.top + 8f, sepLinePaint)

        val docTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            color = crimsonInk
            textSize = fgH * 0.036f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.03f
        }
        val docCenter = (bodyRect.left + bodyRect.right) * 0.5f
        fgCanvas.drawText("“TUYÊN-NGÔN ĐỘC-LẬP”", docCenter, bodyRect.top + fgH * 0.048f, docTitlePaint)
        fgCanvas.drawLine(bodyRect.left + 44f, bodyRect.top + fgH * 0.062f, bodyRect.right - 44f, bodyRect.top + fgH * 0.062f, sepLinePaint)

        val docLines = listOf(
            "« Tất cả mọi người đều sinh ra",
            "có quyền bình đẳng. Tạo hóa cho họ",
            "những quyền không ai có thể xâm",
            "phạm được; trong những quyền ấy,",
            "có quyền được sống, quyền tự do",
            "và quyền mưu cầu hạnh phúc. »",
            "",
            "“Nước Việt-Nam có quyền hưởng",
            "tự-do và độc-lập, và sự thật đã",
            "thành một nước tự-do độc-lập.",
            "Toàn thể dân-tộc Việt-Nam quyết",
            "đem tất cả tinh-thần và lực-lượng,",
            "tính-mạng và của-cải để giữ vững",
            "quyền tự-do, độc-lập ấy!”"
        )
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifRegular
            color = inkColor
            textSize = fgH * 0.029f
            textAlign = Paint.Align.LEFT
        }
        var lineY = bodyRect.top + fgH * 0.105f
        val lineStep = fgH * 0.038f
        for (line in docLines) {
            if (line.isEmpty()) {
                lineY += lineStep * 0.45f
            } else {
                fgCanvas.drawText(line, bodyRect.left + 16f, lineY, bodyPaint)
                lineY += lineStep
            }
        }
        val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            color = crimsonInk
            textSize = fgH * 0.030f
            textAlign = Paint.Align.CENTER
        }
        fgCanvas.drawText("2/9/1945  –  2/9/$year  ($yrs NĂM)", docCenter, bodyRect.bottom - fgH * 0.042f, sigPaint)
        fgCanvas.restore()

        // Tách chỉ lá cờ đỏ, ngôi sao vàng tĩnh & phần trời phía trên; giữ nguyên Bác Hồ và toàn bộ tờ Tuyên Ngôn
        val px = IntArray(fgW * fgH)
        fgBmp.getPixels(px, 0, fgW, 0, 0, fgW, fgH)
        for (y in 0 until fgH) {
            val yn = y.toFloat() / fgH
            val paperLeftX = 0.498f - (yn - 0.112f) * 0.115f
            for (x in 0 until fgW) {
                val xn = x.toFloat() / fgW
                val idx = y * fgW + x
                val c = px[idx]
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                val paperTopY = 0.110f + (xn - 0.498f) * 0.250f

                if (xn >= paperLeftX && yn >= paperTopY) {
                    continue
                }
                if (yn < 0.055f || (xn >= paperLeftX && yn < paperTopY)) {
                    px[idx] = Color.TRANSPARENT
                    continue
                }

                val isStaticRedFlag = (r - g > 38 && r - b > 60 && r > 90)
                val isStaticStar = xn in 0.28f..0.495f && yn in 0.14f..0.51f &&
                    (r > 150 && g > 125 && b < 115 && (r - b) > 55 && (g - b) > 40)

                if (yn < 0.72f && (isStaticRedFlag || isStaticStar)) {
                    px[idx] = Color.TRANSPARENT
                }
            }
        }
        fgBmp.setPixels(px, 0, fgW, 0, 0, fgW, fgH)

        val outW = 720
        val outH = 336
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Dòng "KỶ NIỆM XX NĂM QUỐC KHÁNH 2/9" đặt cao hơn ngay sát mép trên sân khấu
        val bannerText = "KỶ NIỆM $yrs NĂM QUỐC KHÁNH 2/9"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifBold
            color = Color.rgb(254, 240, 138)
            textSize = 22f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.04f
            setShadowLayer(4f, 0f, 1.5f, Color.argb(215, 70, 10, 8))
        }
        val tw = textPaint.measureText(bannerText)
        val bx = outW * 0.50f
        val by = 24f
        val pillRect = RectF(bx - tw * 0.56f, 2f, bx + tw * 0.56f, 32f)
        canvas.drawRoundRect(pillRect, 15f, 15f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(188, 138, 18, 18) })
        canvas.drawRoundRect(pillRect, 15f, 15f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.8f
            color = Color.argb(225, 253, 224, 71)
        })
        canvas.drawText(bannerText, bx, by, textPaint)

        // Đặt Bác Hồ + Tuyên Ngôn Độc Lập cân đối giữa dòng kỷ niệm và mép trên dải lịch âm
        val availH = outH - 36f
        val scale = minOf(availH / fgH, (outW * 0.92f) / fgW)
        val drawW = fgW * scale
        val drawH = fgH * scale
        val dx = (outW - drawW) * 0.50f
        val dy = 36f + (availH - drawH) * 0.50f

        val layer = canvas.saveLayer(0f, 0f, outW.toFloat(), outH.toFloat(), null)
        canvas.drawBitmap(fgBmp, null, RectF(dx, dy, dx + drawW, dy + drawH), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        val hMask = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = LinearGradient(
                dx, 0f, dx + drawW, 0f,
                intArrayOf(
                    Color.TRANSPARENT, Color.argb(60, 0, 0, 0), Color.BLACK,
                    Color.BLACK, Color.argb(60, 0, 0, 0), Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.055f, 0.13f, 0.87f, 0.945f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(dx, dy, dx + drawW, dy + drawH, hMask)
        val vMask = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = LinearGradient(
                0f, dy, 0f, dy + drawH,
                intArrayOf(Color.TRANSPARENT, Color.BLACK, Color.BLACK, Color.TRANSPARENT),
                floatArrayOf(0f, 0.07f, 0.92f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(dx, dy, dx + drawW, dy + drawH, vMask)
        canvas.restoreToCount(layer)
        return out
    }

    /** Cảnh Năm mới 1/1 (tỉ lệ 360:168): dòng chữ "Happy New Year" kèm năm mới xuống dòng phía dưới. */
    fun renderNewYearScene(context: Context, year: Int): Bitmap? {
        val src = load3DArtBitmap(context, "scene_new_year") ?: return null
        val outW = 720
        val outH = 336
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val drawW = 660f
        val drawH = drawW * (src.height.toFloat() / src.width)
        val dx = (outW - drawW) * 0.5f
        val dy = -drawH * 0.25f
        canvas.drawBitmap(
            src, null, RectF(dx, dy, dx + drawW, dy + drawH),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )

        val yearStr = "$year"
        val serifItalic = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
        val cx = outW * 0.5f
        val baselineY = outH * 0.87f

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifItalic
            textSize = 86f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
            style = Paint.Style.STROKE
            strokeWidth = 10f
            strokeJoin = Paint.Join.ROUND
            color = Color.rgb(104, 11, 7)
            setShadowLayer(8f, 0f, 3f, Color.argb(180, 60, 4, 2))
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifItalic
            textSize = 86f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
            shader = LinearGradient(
                0f, baselineY - 70f, 0f, baselineY + 8f,
                intArrayOf(Color.rgb(255, 245, 178), Color.rgb(253, 210, 74), Color.rgb(245, 132, 26)),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawText(yearStr, cx, baselineY, strokePaint)
        canvas.drawText(yearStr, cx, baselineY, fillPaint)
        return out
    }

    /** Vẽ lớp tuyết phủ bồng bềnh lửng lơ bo tròn hoàn toàn (không góc vuông, không cạnh thẳng) dọc mép trên dải lịch âm. */
    fun drawLunarSnowCapBitmap(widthPx: Int, heightPx: Int, isLightTheme: Boolean): Bitmap {
        val w = widthPx.coerceAtLeast(320)
        val h = heightPx.coerceAtLeast(72)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val snowShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLightTheme) Color.argb(105, 148, 163, 184) else Color.argb(135, 125, 211, 252)
            maskFilter = BlurMaskFilter(6f, BlurMaskFilter.Blur.NORMAL)
        }
        val snowBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h * 0.08f, 0f, h * 0.72f,
                intArrayOf(
                    Color.argb(250, 255, 255, 255),
                    Color.argb(232, 241, 245, 249),
                    Color.argb(185, 203, 213, 225)
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        val snowHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(245, 255, 255, 255)
            maskFilter = BlurMaskFilter(4f, BlurMaskFilter.Blur.NORMAL)
        }

        // Đường bao khép kín hoàn toàn bo tròn ở cả viền trên lẫn viền dưới (không chạm cạnh thẳng y=0 hay góc vuông)
        val capPath = Path().apply {
            moveTo(w * 0.024f, h * 0.34f)
            // Đỉnh trên: gợn mô tuyết bồng bềnh từ trái sang phải
            cubicTo(w * 0.045f, h * 0.14f, w * 0.115f, h * 0.09f, w * 0.19f, h * 0.15f)
            cubicTo(w * 0.27f, h * 0.20f, w * 0.34f, h * 0.08f, w * 0.44f, h * 0.13f)
            cubicTo(w * 0.53f, h * 0.17f, w * 0.61f, h * 0.07f, w * 0.71f, h * 0.13f)
            cubicTo(w * 0.80f, h * 0.19f, w * 0.89f, h * 0.09f, w * 0.962f, h * 0.22f)
            // Đầu phải bo tròn mềm mại
            cubicTo(w * 0.986f, h * 0.28f, w * 0.984f, h * 0.46f, w * 0.955f, h * 0.50f)
            // Viền dưới lửng lơ uốn lượn từ phải về trái
            cubicTo(w * 0.90f, h * 0.55f, w * 0.85f, h * 0.34f, w * 0.78f, h * 0.44f)
            cubicTo(w * 0.71f, h * 0.56f, w * 0.64f, h * 0.68f, w * 0.56f, h * 0.48f)
            cubicTo(w * 0.49f, h * 0.32f, w * 0.43f, h * 0.62f, w * 0.35f, h * 0.52f)
            cubicTo(w * 0.27f, h * 0.42f, w * 0.21f, h * 0.66f, w * 0.14f, h * 0.48f)
            cubicTo(w * 0.09f, h * 0.36f, w * 0.055f, h * 0.54f, w * 0.028f, h * 0.47f)
            // Đầu trái bo tròn khép kín
            cubicTo(w * 0.012f, h * 0.43f, w * 0.014f, h * 0.37f, w * 0.024f, h * 0.34f)
            close()
        }
        canvas.save()
        canvas.translate(0f, 3.5f)
        canvas.drawPath(capPath, snowShadowPaint)
        canvas.restore()
        canvas.drawPath(capPath, snowBodyPaint)

        // Các ụ tuyết phồng xốp lửng lơ trên thân tuyết
        val drifts = floatArrayOf(0.10f, 0.25f, 0.39f, 0.54f, 0.68f, 0.84f)
        for ((i, xr) in drifts.withIndex()) {
            val rx = w * (0.045f + (i % 2) * 0.012f)
            val ry = h * (0.11f + (i % 3) * 0.025f)
            val cy = h * (0.24f + (i % 2) * 0.03f)
            canvas.drawOval(RectF(w * xr - rx, cy - ry, w * xr + rx, cy + ry), snowHighlightPaint)
        }

        // Giọt băng tròn mềm thõng nhẹ ở vài đỉnh rủ
        val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, h * 0.44f, 0f, h * 0.88f,
                intArrayOf(Color.argb(215, 240, 249, 255), Color.argb(115, 186, 230, 253)),
                null,
                Shader.TileMode.CLAMP
            )
            maskFilter = BlurMaskFilter(1.2f, BlurMaskFilter.Blur.NORMAL)
        }
        val dropPositions = arrayOf(
            floatArrayOf(0.17f, 0.50f, 0.74f),
            floatArrayOf(0.39f, 0.48f, 0.78f),
            floatArrayOf(0.62f, 0.54f, 0.84f),
            floatArrayOf(0.86f, 0.45f, 0.70f)
        )
        for (dp in dropPositions) {
            val ix = w * dp[0]
            val top = h * dp[1]
            val bot = h * dp[2]
            canvas.drawRoundRect(RectF(ix - 3.2f, top, ix + 3.2f, bot), 3.2f, 3.2f, dropPaint)
        }
        return bmp
    }

    private fun applySymmetricEdgeVignette(
        canvas: Canvas,
        w: Int,
        h: Int,
        leftStrength: Float,
        rightStrength: Float
    ) {
        val leftAlpha = (255 * leftStrength).toInt().coerceIn(0, 185)
        if (leftAlpha > 0) {
            val leftShade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w * 0.42f, 0f,
                    intArrayOf(
                        Color.argb(leftAlpha, 10, 14, 28),
                        Color.argb((leftAlpha * 0.48f).toInt(), 10, 14, 28),
                        Color.argb(0, 10, 14, 28)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), leftShade)
        }
        val rightAlpha = (255 * rightStrength).toInt().coerceIn(0, 185)
        if (rightAlpha > 0) {
            val rightShade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    w.toFloat(), 0f, w * 0.58f, 0f,
                    intArrayOf(
                        Color.argb(rightAlpha, 10, 14, 28),
                        Color.argb((rightAlpha * 0.48f).toInt(), 10, 14, 28),
                        Color.argb(0, 10, 14, 28)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), rightShade)
        }
        val tbShade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(Color.argb(56, 0, 0, 0), Color.TRANSPARENT, Color.argb(82, 0, 0, 0)),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), tbShade)
    }

    /** Vẽ ảnh nền full khung giữ nét sắc, tự cắt nhẹ viền nếu cần và làm dịu hai bên cho đồng hồ & thời tiết. */
    private fun renderImageBackdropBitmap(
        context: Context,
        resName: String,
        aspectRatio: Float,
        zoomBoost: Float = 1.0f,
        focusX: Float = 0.5f,
        darkLeftStrength: Float = 0.35f,
        darkRightStrength: Float = 0.36f
    ): Bitmap? {
        val src = load3DArtBitmap(context, resName) ?: return null
        val aspect = aspectRatio.coerceIn(0.55f, 4.5f)
        val (w, h) = if (aspect >= 1f) {
            val hh = 420
            (hh * aspect).toInt().coerceIn(420, 1080) to hh
        } else {
            val ww = 420
            ww to (ww / aspect).toInt().coerceIn(420, 780)
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val scale = maxOf(w.toFloat() / src.width, h.toFloat() / src.height) * zoomBoost
        val drawW = src.width * scale
        val drawH = src.height * scale
        val dx = (w - drawW) * focusX.coerceIn(0f, 1f)
        val dy = (h - drawH) * 0.5f
        val dest = RectF(dx, dy, dx + drawW, dy + drawH)
        canvas.drawBitmap(src, null, dest, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        applySymmetricEdgeVignette(canvas, w, h, leftStrength = darkLeftStrength, rightStrength = darkRightStrength)
        return bmp
    }

    /** Nền chuyển sắc + quầng sáng ấm cho các dịp lễ Việt Nam. */
    private fun renderGradientGlowBackdrop(
        aspectRatio: Float,
        topColor: Int,
        midColor: Int,
        bottomColor: Int,
        glowColor: Int,
        glowCx: Float,
        glowCy: Float,
        leftScrim: Float = 0f
    ): Bitmap {
        val aspect = aspectRatio.coerceIn(0.55f, 4.5f)
        val (w, h) = if (aspect >= 1f) {
            val hh = 420
            (hh * aspect).toInt().coerceIn(420, 1080) to hh
        } else {
            val ww = 420
            ww to (ww / aspect).toInt().coerceIn(420, 780)
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(topColor, midColor, bottomColor),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * glowCx, h * glowCy, h * 0.85f,
                intArrayOf(glowColor, Color.argb(0, Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor))),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w * glowCx, h * glowCy, h * 0.85f, glowPaint)
        if (leftScrim > 0.01f) {
            applySymmetricEdgeVignette(canvas, w, h, leftStrength = leftScrim, rightStrength = leftScrim * 0.35f)
        }
        return bmp
    }

    /** Nền chuyển sắc ngang mượt giúp ảnh thiệp có tông màu khác nhau giữa trái và phải hòa tan không lộ viền cắt. */
    private fun renderHorizontalGradientBackdrop(
        aspectRatio: Float,
        leftColor: Int,
        midColor: Int,
        rightColor: Int
    ): Bitmap {
        val aspect = aspectRatio.coerceIn(0.55f, 4.5f)
        val (w, h) = if (aspect >= 1f) {
            val hh = 420
            (hh * aspect).toInt().coerceIn(420, 1080) to hh
        } else {
            val ww = 420
            ww to (ww / aspect).toInt().coerceIn(420, 780)
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                intArrayOf(leftColor, midColor, rightColor),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
        return bmp
    }

    /** Vẽ ảnh thiệp & làm mờ mềm 4 mép theo đường cong cosine đa điểm đặt gọn trong khung sân khấu 720x336 (không lộ dải cắt ngang/dọc). */
    private fun composeFeatheredStageBitmap(
        src: Bitmap,
        srcRect: Rect? = null,
        horizontalFade: Float = 0.16f,
        verticalFade: Float = 0.11f
    ): Bitmap {
        val outW = 720
        val outH = 336
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val sw = (srcRect?.width() ?: src.width).toFloat().coerceAtLeast(1f)
        val sh = (srcRect?.height() ?: src.height).toFloat().coerceAtLeast(1f)
        val scale = minOf(outH.toFloat() / sh, outW.toFloat() / sw)
        val drawW = sw * scale
        val drawH = sh * scale
        val dx = (outW - drawW) * 0.5f
        val dy = (outH - drawH) * 0.5f
        val dest = RectF(dx, dy, dx + drawW, dy + drawH)

        val layer = canvas.saveLayer(0f, 0f, outW.toFloat(), outH.toFloat(), null)
        canvas.drawBitmap(src, srcRect, dest, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        val hf = horizontalFade.coerceIn(0.06f, 0.30f)
        val hMask = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = LinearGradient(
                dx, 0f, dx + drawW, 0f,
                intArrayOf(
                    Color.TRANSPARENT, Color.argb(38, 0, 0, 0), Color.argb(136, 0, 0, 0), Color.BLACK,
                    Color.BLACK, Color.argb(136, 0, 0, 0), Color.argb(38, 0, 0, 0), Color.TRANSPARENT
                ),
                floatArrayOf(0f, hf * 0.32f, hf * 0.68f, hf, 1f - hf, 1f - hf * 0.68f, 1f - hf * 0.32f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(dest, hMask)

        val vf = verticalFade.coerceIn(0.05f, 0.25f)
        val vMask = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = LinearGradient(
                0f, dy, 0f, dy + drawH,
                intArrayOf(
                    Color.TRANSPARENT, Color.argb(38, 0, 0, 0), Color.argb(136, 0, 0, 0), Color.BLACK,
                    Color.BLACK, Color.argb(136, 0, 0, 0), Color.argb(38, 0, 0, 0), Color.TRANSPARENT
                ),
                floatArrayOf(0f, vf * 0.32f, vf * 0.68f, vf, 1f - vf, 1f - vf * 0.68f, 1f - vf * 0.32f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(dest, vMask)
        canvas.restoreToCount(layer)
        return out
    }

    /** Ngày Quốc tế Phụ nữ 8/3 (bỏ logo góc dưới trái, giữ nguyên thiệp hoa anh đào thanh lịch). */
    fun renderWomens83Scene(context: Context): Bitmap? {
        val src = load3DArtBitmap(context, "img_womens_83") ?: return null
        val cropBottom = (src.height * 0.935f).toInt().coerceAtLeast(32)
        return composeFeatheredStageBitmap(
            src = src,
            srcRect = Rect(0, 0, src.width, cropBottom),
            horizontalFade = 0.09f,
            verticalFade = 0.07f
        )
    }

    /**
     * Ngày Phụ nữ Việt Nam 20/10: tự động cập nhật số năm kỷ niệm (năm - 1930) và năm hiện tại (20/10/năm)
     * khớp hoàn toàn phông chữ & màu đỏ son trên bức tranh Áo dài cầm hoa.
     */
    fun renderVnWomen2010Scene(context: Context, year: Int): Bitmap? {
        val src = load3DArtBitmap(context, "img_vn_women_2010") ?: return null
        val fgW = src.width
        val fgH = src.height
        val work = Bitmap.createBitmap(fgW, fgH, Bitmap.Config.ARGB_8888)
        val wCanvas = Canvas(work)
        wCanvas.drawBitmap(src, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        // Nội suy màu nền kem-hồng theo chiều dọc để xóa sạch "96" và "2026" gốc không để lại vệt
        val px = IntArray(fgW * fgH)
        work.getPixels(px, 0, fgW, 0, 0, fgW, fgH)
        fun erasePatchSmooth(x0Frac: Float, x1Frac: Float, y0Frac: Float, y1Frac: Float) {
            val x0 = (fgW * x0Frac).toInt().coerceIn(0, fgW - 1)
            val x1 = (fgW * x1Frac).toInt().coerceIn(x0 + 1, fgW - 1)
            val yTop = (fgH * y0Frac).toInt().coerceIn(2, fgH - 3)
            val yBot = (fgH * y1Frac).toInt().coerceIn(yTop + 1, fgH - 2)
            val span = (yBot - yTop).coerceAtLeast(1)
            for (x in x0..x1) {
                val cTop = px[(yTop - 2) * fgW + x]
                val cBot = px[(yBot + 2) * fgW + x]
                for (y in yTop..yBot) {
                    val t = (y - yTop).toFloat() / span
                    val r = (Color.red(cTop) + (Color.red(cBot) - Color.red(cTop)) * t).toInt()
                    val g = (Color.green(cTop) + (Color.green(cBot) - Color.green(cTop)) * t).toInt()
                    val b = (Color.blue(cTop) + (Color.blue(cBot) - Color.blue(cTop)) * t).toInt()
                    px[y * fgW + x] = Color.argb(255, r, g, b)
                }
            }
        }
        erasePatchSmooth(0.193f, 0.253f, 0.214f, 0.305f)
        erasePatchSmooth(0.467f, 0.538f, 0.338f, 0.386f)
        work.setPixels(px, 0, fgW, 0, 0, fgW, fgH)

        val yrs = (year - 1930).coerceAtLeast(1)
        val yrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            color = Color.rgb(212, 23, 55)
            textSize = fgH * 0.104f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.01f
        }
        wCanvas.drawText("$yrs", fgW * 0.223f, fgH * 0.298f, yrPaint)

        val dateYearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            color = Color.rgb(198, 22, 52)
            textSize = fgH * 0.050f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.02f
        }
        wCanvas.drawText("$year", fgW * 0.502f, fgH * 0.379f, dateYearPaint)

        return composeFeatheredStageBitmap(
            src = work,
            horizontalFade = 0.08f,
            verticalFade = 0.06f
        )
    }

    /**
     * Lớp trong suốt chỉ vẽ số năm kỷ niệm (năm - 1930) và năm hiện tại (20/10/năm),
     * đặt chồng khít lên ViewFlipper vn_women_f0..f7 (600x338) để tóc & vải quần chuyển động mượt phía dưới.
     */
    fun renderVnWomen2010YearOverlay(year: Int): Bitmap {
        val fgW = 600
        val fgH = 338
        val out = Bitmap.createBitmap(fgW, fgH, Bitmap.Config.ARGB_8888)
        val wCanvas = Canvas(out)
        val yrs = (year - 1930).coerceAtLeast(1)
        val yrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            color = Color.rgb(212, 23, 55)
            textSize = fgH * 0.104f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.01f
        }
        wCanvas.drawText("$yrs", fgW * 0.223f, fgH * 0.298f, yrPaint)

        val dateYearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            color = Color.rgb(198, 22, 52)
            textSize = fgH * 0.050f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.02f
        }
        wCanvas.drawText("$year", fgW * 0.502f, fgH * 0.379f, dateYearPaint)
        return out
    }

    /** Ngày Nhà giáo Việt Nam 20/11 (nền bảng xanh, sách mở & hoa hồng). */
    fun renderTeachersDayScene(context: Context): Bitmap? {
        val src = load3DArtBitmap(context, "img_teachers_2011") ?: return null
        return composeFeatheredStageBitmap(
            src = src,
            horizontalFade = 0.20f,
            verticalFade = 0.12f
        )
    }

    /** Ngày của Cha 21/6: thu phóng full cân đối từ dải lịch âm lên tới đầu widget, hòa nền xanh dịu không lộ viền. */
    fun renderFathersDayScene(context: Context): Bitmap? {
        val src = load3DArtBitmap(context, "img_fathers_day") ?: return null
        return composeFeatheredStageBitmap(
            src = src,
            horizontalFade = 0.15f,
            verticalFade = 0.10f
        )
    }

    /** Ngày của Mẹ 9/5: cắt bỏ khoảng trống thừa, hòa mềm 4 cạnh vào nền xanh bầu trời không còn đường cắt dọc. */
    fun renderMothersDayScene(context: Context): Bitmap? {
        val src = load3DArtBitmap(context, "img_mothers_day") ?: return null
        val cropTop = (src.height * 0.04f).toInt().coerceAtLeast(0)
        val cropBottom = (src.height * 0.965f).toInt().coerceAtLeast(cropTop + 32)
        return composeFeatheredStageBitmap(
            src = src,
            srcRect = Rect(0, cropTop, src.width, cropBottom),
            horizontalFade = 0.22f,
            verticalFade = 0.13f
        )
    }

    /**
     * Dải nhà cửa & đường phố thành phố nhỏ phía dưới dải dự báo thời tiết 7 ngày:
     * - Trời tối: đèn cửa sổ & đèn đường phát sáng vàng ấm.
     * - Giờ mặt trời mọc (sunriseMin): quầng nắng bình minh cam-vàng mọc lên từ phía Đông (trái) sau dãy nhà.
     * - Giờ mặt trời lặn (sunsetMin): ráng chiều đỏ-cam-hồng lặn xuống phía Tây (phải) sau dãy nhà.
     * - Trời sáng: cửa sổ & đèn đường tắt, bóng tòa nhà dịu nhẹ.
     */
    fun drawCitySkylineBitmap(
        widthPx: Int,
        heightPx: Int,
        isNight: Boolean,
        isLightTheme: Boolean,
        currentMin: Int = if (isNight) 1320 else 720,
        sunriseMin: Int = 360,
        sunsetMin: Int = 1080,
        weatherEffect: String = "NONE",
        widgetAspectRatio: Float = 1.45f,
        lowQuality: Boolean = false
    ): Bitmap {
        val w = widthPx.coerceAtLeast(360)
        val h = heightPx.coerceAtLeast(80)
        val minBucket = currentMin / 5
        val aspectBucket = (widgetAspectRatio.coerceIn(0.55f, 4.5f) * 10f).toInt()
        val cacheKey = "sky|$w|$h|$isNight|$isLightTheme|$minBucket|$sunriseMin|$sunsetMin|$weatherEffect|$aspectBucket|$lowQuality"
        skylineCache.get(cacheKey)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Cắt bo tròn 2 góc đáy khớp hoàn toàn đường bo viền kính lỏng (radiusRatio = 0.125f, inset = 2f) để dãy nhà không tràn ra ngoài
        val estWidgetH = w / widgetAspectRatio.coerceIn(0.55f, 4.5f)
        val bottomCornerR = (minOf(w.toFloat(), estWidgetH) * 0.125f).coerceIn(28f, h * 0.85f)
        val insetX = (w * 0.006f).coerceAtLeast(2f)
        val insetBottom = (h * 0.015f).coerceAtLeast(2f)
        val clipRect = RectF(insetX, 0f, w - insetX, h - insetBottom)
        val clipPath = Path().apply {
            addRoundRect(
                clipRect,
                floatArrayOf(0f, 0f, 0f, 0f, bottomCornerR, bottomCornerR, bottomCornerR, bottomCornerR),
                Path.Direction.CW
            )
        }
        val mainLayer = canvas.saveLayer(0f, 0f, w.toFloat(), h.toFloat(), null)
        canvas.clipPath(clipPath)

        val isRain = (weatherEffect == "RAIN")

        // Tính pha bình minh / hoàng hôn theo giờ thực so với giờ mặt trời mọc & lặn
        val riseDelta = currentMin - sunriseMin   // -45..+60 là lúc mặt trời mọc
        val setDelta = currentMin - sunsetMin     // -60..+45 là lúc mặt trời lặn
        val isSunrise = riseDelta in -45..60
        val isSunset = setDelta in -60..45

        val sunriseStrength = if (isSunrise) {
            val norm = if (riseDelta < 0) 1f + riseDelta / 45f else 1f - riseDelta / 60f
            norm.coerceIn(0f, 1f)
        } else 0f
        val sunsetStrength = if (isSunset) {
            val norm = if (setDelta < 0) 1f + setDelta / 60f else 1f - setDelta / 45f
            norm.coerceIn(0f, 1f)
        } else 0f

        val twilightStrength = if (isRain) maxOf(sunriseStrength, sunsetStrength) * 0.45f else maxOf(sunriseStrength, sunsetStrength)
        // Đèn nhà & đèn phố bật dần khi hoàng hôn xuống, tắt dần khi trời sáng (bật nhẹ khi trời mưa tối)
        val lightOnLevel = when {
            isRain -> maxOf(0.55f, if (isNight) 1f else 0.45f)
            isSunrise -> ((15f - riseDelta) / 45f).coerceIn(0f, 1f)
            isSunset -> ((setDelta + 25f) / 50f).coerceIn(0f, 1f)
            isNight -> 1f
            else -> 0f
        }

        // Chiều cao phần nhà giữ nhỏ gọn ở đáy (~24dp trong khung ~96dp); phần trên dành cho quầng sáng mờ mượt không cắt ngang viền
        val roadY = h * 0.94f
        val cityH = (h * 0.28f).coerceIn(38f, 56f)

        // 1. Quầng sáng mặt trời mọc/lặn, mặt trời ban ngày, mặt trăng ban đêm & ánh bão: vẽ trên lớp riêng
        val glowLayer = canvas.saveLayer(0f, 0f, w.toFloat(), h.toFloat(), null)
        if (twilightStrength > 0.02f) {
            val isRise = sunriseStrength >= sunsetStrength
            val strength = if (isRise) sunriseStrength else sunsetStrength
            val sunX = if (isRise) {
                val p = ((riseDelta + 45f) / 105f).coerceIn(0f, 1f)
                w * (0.14f + p * 0.16f)
            } else {
                val p = ((setDelta + 60f) / 105f).coerceIn(0f, 1f)
                w * (0.70f + p * 0.16f)
            }
            val sunProgress = if (isRise) {
                ((riseDelta + 45f) / 105f).coerceIn(0f, 1f)
            } else {
                1f - ((setDelta + 60f) / 105f).coerceIn(0f, 1f)
            }
            val sunY = roadY - cityH * (0.34f + sunProgress * 0.95f)

            val skyWash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, h * 0.08f, 0f, roadY,
                    intArrayOf(
                        Color.TRANSPARENT,
                        if (isRise) Color.argb((68 * strength).toInt(), 251, 146, 60)
                        else Color.argb((78 * strength).toInt(), 234, 88, 12),
                        if (isRise) Color.argb((136 * strength).toInt(), 253, 186, 116)
                        else Color.argb((148 * strength).toInt(), 244, 63, 94)
                    ),
                    floatArrayOf(0f, 0.56f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, h * 0.08f, w.toFloat(), roadY, skyWash)

            val glowRadius = minOf(w * (0.24f + 0.06f * strength), h * 0.88f)
            val sunHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    sunX, sunY, glowRadius,
                    if (isRise) {
                        intArrayOf(
                            Color.argb((225 * strength).toInt(), 254, 240, 138),
                            Color.argb((156 * strength).toInt(), 251, 191, 36),
                            Color.argb((78 * strength).toInt(), 251, 146, 60),
                            Color.TRANSPARENT
                        )
                    } else {
                        intArrayOf(
                            Color.argb((232 * strength).toInt(), 254, 215, 170),
                            Color.argb((168 * strength).toInt(), 249, 115, 22),
                            Color.argb((88 * strength).toInt(), 225, 29, 72),
                            Color.TRANSPARENT
                        )
                    },
                    floatArrayOf(0f, 0.24f, 0.58f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(sunX, sunY, glowRadius, sunHalo)

            val orbR = (cityH * 0.42f).coerceAtLeast(10f)
            val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    sunX, sunY, orbR,
                    intArrayOf(
                        Color.argb((240 * strength).toInt(), 255, 251, 235),
                        Color.argb((230 * strength).toInt(), if (isRise) 253 else 251, if (isRise) 224 else 146, if (isRise) 71 else 60),
                        Color.argb(0, 249, 115, 22)
                    ),
                    floatArrayOf(0f, 0.68f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(sunX, sunY, orbR, orbPaint)
        } else {
            // Hiển thị mặt trời (ban ngày) hoặc mặt trăng (ban đêm) chuyển động theo thời gian thực
            val isDaytime = currentMin in sunriseMin..sunsetMin
            val daySpan = (sunsetMin - sunriseMin).coerceAtLeast(60)
            val nightTotal = (1440 - sunriseMin + sunsetMin).coerceAtLeast(60)
            val celestialProgress = if (isDaytime) {
                ((currentMin - sunriseMin).toFloat() / daySpan.toFloat()).coerceIn(0f, 1f)
            } else {
                val elapsed = if (currentMin > sunsetMin) currentMin - sunsetMin else (1440 - sunsetMin + currentMin)
                (elapsed.toFloat() / nightTotal.toFloat()).coerceIn(0f, 1f)
            }
            val celestialX = w * (0.12f + celestialProgress * 0.76f)
            val celestialY = roadY - cityH * (0.35f + sin(celestialProgress * Math.PI.toFloat()).toFloat() * 1.15f)

            if (isDaytime) {
                val sunHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        celestialX, celestialY, w * 0.26f,
                        intArrayOf(
                            Color.argb(160, 254, 240, 138),
                            Color.argb(80, 251, 191, 36),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(celestialX, celestialY, w * 0.26f, sunHalo)

                val sunDisc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        celestialX, celestialY, cityH * 0.36f,
                        intArrayOf(
                            Color.argb(240, 255, 253, 235),
                            Color.argb(210, 251, 191, 36),
                            Color.argb(0, 245, 158, 11)
                        ),
                        floatArrayOf(0f, 0.65f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(celestialX, celestialY, cityH * 0.36f, sunDisc)
            } else {
                val moonHalo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        celestialX, celestialY, w * 0.22f,
                        intArrayOf(
                            Color.argb(130, 226, 232, 240),
                            Color.argb(60, 148, 163, 184),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(celestialX, celestialY, w * 0.22f, moonHalo)

                val moonDisc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        celestialX, celestialY, cityH * 0.32f,
                        intArrayOf(
                            Color.argb(230, 248, 250, 252),
                            Color.argb(190, 203, 213, 225),
                            Color.argb(0, 100, 116, 139)
                        ),
                        floatArrayOf(0f, 0.7f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(celestialX, celestialY, cityH * 0.32f, moonDisc)
            }
        }
        canvas.restoreToCount(glowLayer)

        if (isRain) {
            val stormMist = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, h * 0.14f, 0f, roadY,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb(82, 30, 41, 59),
                        Color.argb(120, 15, 23, 42)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, h * 0.14f, w.toFloat(), roadY, stormMist)
        }

        // Mặt nạ mờ mềm cạnh trên giúp quầng sáng tan dần hoàn toàn vào nền widget (không bao giờ có đường ngang sắc)
        val topFade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = LinearGradient(
                0f, 0f, 0f, h * 0.44f,
                intArrayOf(Color.TRANSPARENT, Color.BLACK),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), topFade)

        val horizonTint = when {
            isRain -> Color.argb(135, 30, 41, 59)
            twilightStrength > 0.2f -> Color.argb((110 * twilightStrength + 55).toInt().coerceAtMost(180), 124, 45, 18)
            lightOnLevel > 0.5f -> Color.argb(120, 15, 23, 42)
            isLightTheme -> Color.argb(55, 148, 163, 184)
            else -> Color.argb(72, 30, 41, 59)
        }
        val bldBackColor = when {
            twilightStrength > 0.25f -> Color.argb(205, 44, 24, 34)
            lightOnLevel > 0.5f -> Color.argb(190, 17, 24, 39)
            isLightTheme -> Color.argb(120, 100, 116, 139)
            else -> Color.argb(145, 51, 65, 85)
        }
        val bldFrontColor = when {
            twilightStrength > 0.25f -> Color.argb(242, 24, 16, 28)
            lightOnLevel > 0.5f -> Color.argb(235, 10, 15, 28)
            isLightTheme -> Color.argb(165, 71, 85, 105)
            else -> Color.argb(190, 30, 41, 59)
        }
        val roofColor = when {
            twilightStrength > 0.25f -> Color.argb(245, 48, 22, 28)
            lightOnLevel > 0.5f -> Color.argb(240, 22, 29, 46)
            isLightTheme -> Color.argb(175, 120, 92, 86)
            else -> Color.argb(200, 58, 66, 82)
        }

        // Bóng thành phố lớp xa
        val backPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bldBackColor }
        val backSpecs = arrayOf(
            floatArrayOf(0.05f, 0.052f, 0.48f),
            floatArrayOf(0.12f, 0.048f, 0.62f),
            floatArrayOf(0.19f, 0.060f, 0.44f),
            floatArrayOf(0.30f, 0.050f, 0.66f),
            floatArrayOf(0.39f, 0.058f, 0.48f),
            floatArrayOf(0.49f, 0.044f, 0.70f),
            floatArrayOf(0.58f, 0.060f, 0.52f),
            floatArrayOf(0.68f, 0.052f, 0.64f),
            floatArrayOf(0.77f, 0.058f, 0.46f),
            floatArrayOf(0.86f, 0.048f, 0.60f),
            floatArrayOf(0.92f, 0.040f, 0.42f)
        )
        for (sp in backSpecs) {
            val bx = w * sp[0]
            val bw = w * sp[1]
            val bh = cityH * sp[2]
            canvas.drawRect(bx, roadY - bh, bx + bw, roadY, backPaint)
        }

        // Dải ánh sáng nền nhẹ sát mặt đường
        val roadMist = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, roadY - cityH * 0.28f, 0f, h.toFloat(),
                intArrayOf(Color.TRANSPARENT, horizonTint),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, roadY - cityH * 0.28f, w.toFloat(), h.toFloat(), roadMist)

        // Các tòa nhà nhỏ & nhà mái ngói xen kẽ lớp gần
        val frontPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bldFrontColor }
        val roofPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = roofColor }
        val rimHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((185 * twilightStrength).toInt(), 253, 186, 116)
            strokeWidth = 1.6f
        }
        val winLitAlpha = (245 * lightOnLevel).toInt()
        val winLitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(winLitAlpha, 254, 240, 138) }
        val winWarmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb((225 * lightOnLevel).toInt(), 251, 191, 36) }
        val winOffPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLightTheme) Color.argb(120, 226, 232, 240) else Color.argb(85, 148, 163, 184)
        }
        val beaconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb((235 * lightOnLevel).toInt(), 248, 113, 113) }

        val rng = Random(20261221L)
        data class Building(val x: Float, val width: Float, val height: Float, val type: Int)
        val buildings = listOf(
            Building(0.032f, 0.048f, 0.34f, 0),
            Building(0.088f, 0.044f, 0.54f, 1),
            Building(0.142f, 0.048f, 0.30f, 0),
            Building(0.200f, 0.036f, 0.72f, 2),
            Building(0.246f, 0.056f, 0.48f, 1),
            Building(0.314f, 0.048f, 0.32f, 0),
            Building(0.372f, 0.042f, 0.62f, 1),
            Building(0.428f, 0.052f, 0.36f, 0),
            Building(0.492f, 0.038f, 0.78f, 2),
            Building(0.544f, 0.056f, 0.46f, 1),
            Building(0.614f, 0.048f, 0.30f, 0),
            Building(0.674f, 0.044f, 0.60f, 1),
            Building(0.730f, 0.050f, 0.34f, 0),
            Building(0.790f, 0.036f, 0.68f, 2),
            Building(0.838f, 0.052f, 0.46f, 1),
            Building(0.900f, 0.042f, 0.32f, 0),
            Building(0.946f, 0.024f, 0.46f, 1)
        )

        for (b in buildings) {
            val bx = w * b.x
            val bw = w * b.width
            val bh = cityH * b.height
            val top = roadY - bh
            canvas.drawRect(bx, top, bx + bw, roadY, frontPaint)

            if (twilightStrength > 0.15f) {
                canvas.drawLine(bx, top, bx + bw, top, rimHighlightPaint)
            }

            when (b.type) {
                0 -> {
                    val roof = Path().apply {
                        moveTo(bx - bw * 0.08f, top)
                        lineTo(bx + bw * 0.5f, top - cityH * 0.15f)
                        lineTo(bx + bw * 1.08f, top)
                        close()
                    }
                    canvas.drawPath(roof, roofPaint)
                    if (twilightStrength > 0.15f) {
                        canvas.drawLine(bx - bw * 0.06f, top, bx + bw * 0.5f, top - cityH * 0.15f, rimHighlightPaint)
                        canvas.drawLine(bx + bw * 0.5f, top - cityH * 0.15f, bx + bw * 1.06f, top, rimHighlightPaint)
                    }
                }
                2 -> {
                    val antennaX = bx + bw * 0.5f
                    val antennaTop = (top - cityH * 0.18f).coerceAtLeast(2f)
                    canvas.drawLine(
                        antennaX, top, antennaX, antennaTop,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bldFrontColor; strokeWidth = 1.6f }
                    )
                    if (lightOnLevel > 0.15f) {
                        canvas.drawCircle(antennaX, antennaTop, 2.2f, beaconPaint)
                    }
                }
            }

            val cols = when (b.type) { 0 -> 2; 1 -> 3; else -> 2 }
            val rows = (bh / (cityH * 0.16f)).toInt().coerceIn(1, 5)
            val padX = bw * 0.18f
            val padY = bh * 0.16f
            val cellW = (bw - padX * 2f) / cols
            val cellH = (bh - padY * 1.5f) / rows
            val winW = (cellW * 0.52f).coerceAtLeast(2f)
            val winH = (cellH * 0.52f).coerceAtLeast(2f)
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val wx = bx + padX + c * cellW + (cellW - winW) * 0.5f
                    val wy = top + padY + r * cellH + (cellH - winH) * 0.5f
                    val roll = rng.nextInt(10)
                    canvas.drawRect(wx, wy, wx + winW, wy + winH, winOffPaint)
                    if (lightOnLevel > 0.08f && roll < 7) {
                        val p = if (roll % 2 == 0) winLitPaint else winWarmPaint
                        canvas.drawRect(wx, wy, wx + winW, wy + winH, p)
                        if (roll < 3 && !lowQuality) {
                            val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.argb((65 * lightOnLevel).toInt(), 253, 224, 71)
                                maskFilter = BlurMaskFilter(3.5f, BlurMaskFilter.Blur.NORMAL)
                            }
                            canvas.drawCircle(wx + winW * 0.5f, wy + winH * 0.5f, winW * 1.4f, halo)
                        }
                    }
                }
            }
        }

        // Mặt đường dưới chân các tòa nhà
        val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when {
                twilightStrength > 0.25f -> Color.argb(245, 18, 12, 22)
                lightOnLevel > 0.5f -> Color.argb(245, 7, 11, 20)
                isLightTheme -> Color.argb(185, 71, 85, 105)
                else -> Color.argb(215, 15, 23, 42)
            }
        }
        canvas.drawRect(0f, roadY, w.toFloat(), h.toFloat(), roadPaint)

        // Hàng đèn đường nhỏ: ban đêm/hoàng hôn sáng ấm, ban ngày tắt đèn
        val polePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (lightOnLevel > 0.5f) Color.argb(210, 71, 85, 105) else Color.argb(175, 100, 116, 139)
            strokeWidth = 1.5f
        }
        val lampSpacing = w / 11f
        for (i in 1..10) {
            val lx = i * lampSpacing
            val lampTop = roadY - cityH * 0.22f
            canvas.drawLine(lx, roadY, lx, lampTop, polePaint)
            if (lightOnLevel > 0.08f) {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        lx, lampTop, cityH * 0.24f,
                        intArrayOf(
                            Color.argb((190 * lightOnLevel).toInt(), 254, 240, 138),
                            Color.argb((72 * lightOnLevel).toInt(), 251, 191, 36),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(lx, lampTop, cityH * 0.24f, glow)
                canvas.drawCircle(lx, lampTop, 2.2f, winLitPaint)
                val pool = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((95 * lightOnLevel).toInt(), 253, 224, 71)
                }
                canvas.drawOval(RectF(lx - 7f, roadY - 1.5f, lx + 7f, roadY + 2.8f), pool)
                if (isRain) {
                    // Phản chiếu đèn phố loang lóng lánh trên mặt đường ướt khi trời mưa
                    val reflect = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            lx, roadY, lx, h.toFloat(),
                            intArrayOf(
                                Color.argb((155 * lightOnLevel).toInt(), 254, 240, 138),
                                Color.argb((42 * lightOnLevel).toInt(), 186, 230, 253),
                                Color.TRANSPARENT
                            ),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(lx - 4.5f, roadY, lx + 4.5f, h.toFloat(), reflect)
                }
            } else {
                canvas.drawCircle(lx, lampTop, 1.8f, winOffPaint)
            }
        }
        if (isRain) {
            val puddlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(105, 125, 211, 252)
                style = Paint.Style.STROKE
                strokeWidth = 1.1f
            }
            for (k in 0..8) {
                val px = w * (0.06f + k * 0.11f)
                val py = roadY + 2.5f + (k % 2) * 2.5f
                canvas.drawOval(RectF(px - 6f, py - 1.2f, px + 6f, py + 1.2f), puddlePaint)
            }
        }

        // Làm mềm 2 rìa trái/phải và mặt đáy trong clipPath đã cắt bo tròn (không cần tạo maskBmp phụ)
        val hFade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            shader = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                intArrayOf(Color.TRANSPARENT, Color.BLACK, Color.BLACK, Color.TRANSPARENT),
                floatArrayOf(0.014f, 0.042f, 0.958f, 0.986f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), hFade)

        canvas.restoreToCount(mainLayer)

        // Cắt bo tròn 2 góc đáy bằng BitmapShader đảm bảo xóa sạch ngoài khung mà giữ nguyên độ sắc nét bên trong
        val outSkyBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val outSkyCanvas = Canvas(outSkyBmp)
        val skyShaderPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        outSkyCanvas.drawPath(clipPath, skyShaderPaint)
        bmp.recycle()

        skylineCache.put(cacheKey, outSkyBmp)
        return outSkyBmp
    }
}
