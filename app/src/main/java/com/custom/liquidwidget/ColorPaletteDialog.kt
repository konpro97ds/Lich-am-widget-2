package com.custom.liquidwidget

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat

/**
 * Bảng chọn màu trực quan dùng chung cho chữ lịch, đồng hồ, dải lịch âm, kính viền nền và đổ bóng chữ.
 */
object ColorPaletteDialog {

    data class Swatch(val label: String, val hex: String)

    private val SWATCHES = listOf(
        Swatch("Trắng tinh", "#FFFFFF"),
        Swatch("Bạc sương", "#E2E8F0"),
        Swatch("Xám khói", "#94A3B8"),
        Swatch("Than đá", "#334155"),
        Swatch("Đêm sâu", "#0F172A"),
        Swatch("Đen tuyền", "#000000"),

        Swatch("Vàng nắng", "#FFD54F"),
        Swatch("Vàng chanh", "#FDE047"),
        Swatch("Cam ấm", "#FB923C"),
        Swatch("Đỏ son", "#EF4444"),
        Swatch("Hồng đào", "#FDA4AF"),
        Swatch("Hồng cánh sen", "#F472B6"),

        Swatch("Xanh băng", "#7DD3FC"),
        Swatch("Xanh trời", "#38BDF8"),
        Swatch("Xanh dương", "#3B82F6"),
        Swatch("Tím mộng", "#A78BFA"),
        Swatch("Xanh ngọc", "#6EE7B7"),
        Swatch("Lục bảo", "#10B981")
    )

    fun show(
        context: Context,
        title: String,
        currentHex: String,
        allowAuto: Boolean = true,
        allowAlpha: Boolean = false,
        defaultFallbackHex: String = "#FFFFFF",
        onPicked: (String) -> Unit
    ) {
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val d = context.resources.displayMetrics.density
        val textPrimary = ContextCompat.getColor(context, R.color.text_primary)
        val textSecondary = ContextCompat.getColor(context, R.color.text_secondary)
        val accent = ContextCompat.getColor(context, R.color.section_title)

        val initColor = if (currentHex.equals("AUTO", true) || !currentHex.startsWith("#")) {
            WidgetTheme.parseColorSafe(defaultFallbackHex, Color.WHITE)
        } else {
            WidgetTheme.parseColorSafe(currentHex, Color.WHITE)
        }

        val hsv = FloatArray(3)
        Color.colorToHSV(initColor, hsv)
        var alphaVal = if (allowAlpha) Color.alpha(initColor) else 255
        var isCustomEdit = false

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_glass_card)
            setPadding((16 * d).toInt(), (16 * d).toInt(), (16 * d).toInt(), (14 * d).toInt())
        }

        val tvTitle = TextView(context).apply {
            text = title
            textSize = 15f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(accent)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = (10 * d).toInt()
            }
        }
        root.addView(tvTitle)

        // Xem trước màu đang chọn + mã Hex
        val previewRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_glass_pill)
            setPadding((10 * d).toInt(), (8 * d).toInt(), (10 * d).toInt(), (8 * d).toInt())
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = (10 * d).toInt()
            }
        }
        val vSwatchBig = View(context).apply {
            layoutParams = LinearLayout.LayoutParams((36 * d).toInt(), (36 * d).toInt()).apply {
                marginEnd = (10 * d).toInt()
            }
        }
        val tvSample = TextView(context).apply {
            text = "Mẫu chữ · 12:34"
            textSize = 13.5f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val etHex = EditText(context).apply {
            setBackgroundResource(R.drawable.bg_field)
            setPadding((10 * d).toInt(), (6 * d).toInt(), (10 * d).toInt(), (6 * d).toInt())
            textSize = 12.5f
            setTextColor(textPrimary)
            setSingleLine(true)
            contentDescription = "Mã màu Hex"
            layoutParams = LinearLayout.LayoutParams((108 * d).toInt(), (48 * d).toInt())
        }
        previewRow.addView(vSwatchBig)
        previewRow.addView(tvSample)
        previewRow.addView(etHex)
        root.addView(previewRow)

        fun composedColor(): Int {
            val rgb = Color.HSVToColor(hsv)
            return Color.argb(if (allowAlpha) alphaVal else 255, Color.red(rgb), Color.green(rgb), Color.blue(rgb))
        }

        fun composedHex(): String = WidgetTheme.formatHex(composedColor(), includeAlpha = allowAlpha)

        fun syncPreview(updateHexField: Boolean = true) {
            val col = composedColor()
            vSwatchBig.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(col)
                setStroke((1.5f * d).toInt(), textPrimary)
            }
            tvSample.setTextColor(Color.argb(255, Color.red(col), Color.green(col), Color.blue(col)))
            tvSample.setShadowLayer(4f, 1f, 1.5f, if (allowAlpha) col else Color.argb(175, 0, 0, 0))
            if (updateHexField) {
                isCustomEdit = true
                etHex.setText(composedHex())
                etHex.setSelection(etHex.text.length)
                isCustomEdit = false
            }
        }

        // Lưới bảng màu nhanh 6x3 với vùng chạm >= 48dp
        val swatchViews = mutableListOf<Pair<String, View>>()
        fun highlightSelectedSwatch() {
            val cur = composedHex().uppercase()
            for ((hex, ring) in swatchViews) {
                val active = cur.endsWith(hex.removePrefix("#"))
                ring.background = if (active) GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.TRANSPARENT)
                    setStroke((2.2f * d).toInt(), accent)
                } else null
            }
        }

        val rows = SWATCHES.chunked(6)
        val sbHue = SeekBar(context).apply { max = 360; progress = hsv[0].toInt() }
        val sbSat = SeekBar(context).apply { max = 100; progress = (hsv[1] * 100).toInt() }
        val sbVal = SeekBar(context).apply { max = 100; progress = (hsv[2] * 100).toInt() }
        val sbAlpha = if (allowAlpha) SeekBar(context).apply { max = 255; progress = alphaVal } else null

        for (rowSwatches in rows) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = (4 * d).toInt()
                }
            }
            for (sw in rowSwatches) {
                val holder = FrameLayout(context).apply {
                    minimumWidth = (48 * d).toInt()
                    minimumHeight = (48 * d).toInt()
                    layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f)
                    isClickable = true
                    isFocusable = true
                    contentDescription = "Chọn màu ${sw.label}"
                }
                val ring = View(context).apply {
                    layoutParams = FrameLayout.LayoutParams((36 * d).toInt(), (36 * d).toInt(), Gravity.CENTER)
                }
                val dot = View(context).apply {
                    val col = Color.parseColor(sw.hex)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(col)
                        setStroke((1.2f * d).toInt(), Color.argb(140, 148, 163, 184))
                    }
                    layoutParams = FrameLayout.LayoutParams((28 * d).toInt(), (28 * d).toInt(), Gravity.CENTER)
                }
                holder.addView(ring)
                holder.addView(dot)
                swatchViews += sw.hex to ring
                holder.setOnClickListener {
                    val c = Color.parseColor(sw.hex)
                    Color.colorToHSV(c, hsv)
                    sbHue.progress = hsv[0].toInt()
                    sbSat.progress = (hsv[1] * 100).toInt()
                    sbVal.progress = (hsv[2] * 100).toInt()
                    syncPreview()
                    highlightSelectedSwatch()
                }
                row.addView(holder)
            }
            root.addView(row)
        }

        fun addSlider(label: String, bar: SeekBar) {
            root.addView(TextView(context).apply {
                text = label
                textSize = 11.5f
                setTextColor(textSecondary)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = (4 * d).toInt()
                }
            })
            bar.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            root.addView(bar)
        }
        addSlider("Sắc độ (Hue)", sbHue)
        addSlider("Độ rực (Saturation)", sbSat)
        addSlider("Độ sáng (Brightness)", sbVal)
        if (sbAlpha != null) addSlider("Độ đậm đổ bóng (Opacity)", sbAlpha)

        val sliderListener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                when (seekBar) {
                    sbHue -> hsv[0] = progress.toFloat()
                    sbSat -> hsv[1] = progress / 100f
                    sbVal -> hsv[2] = progress / 100f
                    sbAlpha -> alphaVal = progress.coerceIn(45, 255)
                }
                syncPreview()
                highlightSelectedSwatch()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        sbHue.setOnSeekBarChangeListener(sliderListener)
        sbSat.setOnSeekBarChangeListener(sliderListener)
        sbVal.setOnSeekBarChangeListener(sliderListener)
        sbAlpha?.setOnSeekBarChangeListener(sliderListener)

        etHex.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                if (isCustomEdit) return
                val raw = s?.toString()?.trim().orEmpty()
                if (raw.matches(Regex("^#[0-9a-fA-F]{6}$")) || (allowAlpha && raw.matches(Regex("^#[0-9a-fA-F]{8}$")))) {
                    val parsed = WidgetTheme.parseColorSafe(raw, -1)
                    if (parsed != -1) {
                        Color.colorToHSV(parsed, hsv)
                        if (allowAlpha) alphaVal = Color.alpha(parsed).coerceIn(45, 255)
                        sbHue.progress = hsv[0].toInt()
                        sbSat.progress = (hsv[1] * 100).toInt()
                        sbVal.progress = (hsv[2] * 100).toInt()
                        sbAlpha?.progress = alphaVal
                        syncPreview(updateHexField = false)
                        highlightSelectedSwatch()
                    }
                }
            }
        })

        // Hàng nút hành động (tối thiểu 48dp)
        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = (12 * d).toInt()
            }
        }
        if (allowAuto) {
            val btnAuto = Button(context).apply {
                text = "Tự động"
                isAllCaps = false
                setBackgroundResource(R.drawable.bg_btn_glass)
                setTextColor(ContextCompat.getColor(context, R.color.btn_glass_text))
                textSize = 12f
                minHeight = (48 * d).toInt()
                layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1f).apply { marginEnd = (6 * d).toInt() }
                setOnClickListener {
                    dialog.dismiss()
                    onPicked("AUTO")
                }
            }
            btnRow.addView(btnAuto)
        }
        val btnCancel = Button(context).apply {
            text = "Hủy"
            isAllCaps = false
            setBackgroundResource(R.drawable.bg_btn_glass)
            setTextColor(ContextCompat.getColor(context, R.color.btn_glass_text))
            textSize = 12f
            minHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 0.9f).apply { marginEnd = (6 * d).toInt() }
            setOnClickListener { dialog.dismiss() }
        }
        val btnOk = Button(context).apply {
            text = "Chọn màu"
            isAllCaps = false
            setBackgroundResource(R.drawable.bg_btn_primary)
            setTextColor(Color.WHITE)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            textSize = 12.5f
            minHeight = (48 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(0, (48 * d).toInt(), 1.2f)
            setOnClickListener {
                val raw = etHex.text.toString().trim()
                val outHex = if (raw.matches(Regex("^#[0-9a-fA-F]{6}$")) || (allowAlpha && raw.matches(Regex("^#[0-9a-fA-F]{8}$")))) {
                    raw.uppercase()
                } else {
                    composedHex()
                }
                if (!outHex.startsWith("#")) {
                    Toast.makeText(context, "Mã màu chưa hợp lệ.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                dialog.dismiss()
                onPicked(outHex)
            }
        }
        btnRow.addView(btnCancel)
        btnRow.addView(btnOk)
        root.addView(btnRow)

        syncPreview()
        highlightSelectedSwatch()

        dialog.setContentView(root)
        val w = (context.resources.displayMetrics.widthPixels * 0.92f).toInt()
        dialog.window?.setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT)
        dialog.show()
    }
}
