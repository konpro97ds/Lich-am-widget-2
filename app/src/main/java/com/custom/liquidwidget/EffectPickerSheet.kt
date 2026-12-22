package com.custom.liquidwidget

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Hộp thoại chọn hiệu ứng Kính Lỏng tách hẳn sự kiện CUỘN khỏi sự kiện CHỌN:
 *  - Không dùng ListView/RadioGroup mặc định (vốn dễ bắt nhầm tap khi vuốt/nhả tay).
 *  - Dùng FluidScrollView + bộ lọc ngưỡng dịch chuyển riêng (drag/scroll threshold 14dp,
 *    tổng quãng đường rung 18dp, khóa sau cuộn 260ms, lọc vận tốc thả tay & đa điểm ảo).
 */
object EffectPickerSheet {

    private const val DRAG_THRESHOLD_DP = 8f
    private const val MAX_CUMULATIVE_DRIFT_DP = 14f
    private const val SCROLL_COOLDOWN_MS = 220L

    @SuppressLint("ClickableViewAccessibility")
    fun show(
        context: Context,
        title: String,
        labels: List<String>,
        selectedIndex: Int,
        onSelected: (Int) -> Unit
    ): Dialog {
        val d = context.resources.displayMetrics.density
        val sysSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
        val dragSlop = maxOf(sysSlop, DRAG_THRESHOLD_DP * d)
        val maxCumDrift = maxOf(dragSlop * 1.6f, MAX_CUMULATIVE_DRIFT_DP * d)

        val dialog = Dialog(context).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((16 * d).toInt(), (16 * d).toInt(), (16 * d).toInt(), (14 * d).toInt())
            background = ContextCompat.getDrawable(context, R.drawable.bg_glass_menu_sheet)
        }

        val tvTitle = TextView(context).apply {
            text = title
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
        }
        val tvHint = TextView(context).apply {
            text = "Vuốt để xem danh sách · Chạm tại chỗ để chọn"
            textSize = 11.5f
            setTextColor(ContextCompat.getColor(context, R.color.text_tertiary))
            setPadding(0, (3 * d).toInt(), 0, (10 * d).toInt())
        }
        root.addView(tvTitle)
        root.addView(tvHint)

        val scrollView = FluidScrollView(context).apply {
            isVerticalScrollBarEnabled = true
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (context.resources.displayMetrics.heightPixels * 0.56f).toInt().coerceIn((280 * d).toInt(), (480 * d).toInt())
            )
        }

        var lastListScrollMs = -1L
        var isProgrammaticScroll = false
        scrollView.setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
            if (!isProgrammaticScroll && abs(scrollY - oldScrollY) > 1) {
                lastListScrollMs = android.os.SystemClock.uptimeMillis()
                ColorOsMotion.markScrollActive(lastListScrollMs)
            }
        }

        val listContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, (2 * d).toInt(), (4 * d).toInt(), (6 * d).toInt())
        }

        val textPrimary = ContextCompat.getColor(context, R.color.text_primary)
        val textAccent = ContextCompat.getColor(context, R.color.event_solar_fg)
        var selectedRowView: View? = null
        var hasPicked = false

        labels.forEachIndexed { idx, label ->
            val isCurrent = idx == selectedIndex
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = (48 * d).toInt()
                isClickable = true
                isFocusable = true
                setPadding((14 * d).toInt(), (11 * d).toInt(), (12 * d).toInt(), (11 * d).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = (6 * d).toInt() }
                background = makeRowDrawable(context, d, isCurrent, highlighted = false)
                contentDescription = label
            }
            if (isCurrent) selectedRowView = row

            val tvLabel = TextView(context).apply {
                text = label
                textSize = 13.5f
                setTypeface(null, if (isCurrent) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (isCurrent) textAccent else textPrimary)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvCheck = TextView(context).apply {
                text = if (isCurrent) "✓" else ""
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(textAccent)
                setPadding((8 * d).toInt(), 0, 0, 0)
            }
            row.addView(tvLabel)
            row.addView(tvCheck)

            row.setOnClickListener { v ->
                if (hasPicked) return@setOnClickListener
                hasPicked = true
                v.background = makeRowDrawable(context, d, isCurrent, highlighted = true)
                onSelected(idx)
                v.animate()
                    .scaleX(0.97f).scaleY(0.97f).setDuration(60L)
                    .setInterpolator(ColorOsMotion.FLUID_INTERPOLATOR)
                    .withEndAction {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(90L)
                            .setInterpolator(ColorOsMotion.SPRING_INTERPOLATOR)
                            .start()
                    }
                    .start()
                v.postDelayed({
                    if (dialog.isShowing) dialog.dismiss()
                }, 110L)
            }

            // Luôn trả về true xuyên suốt DOWN/MOVE/UP/CANCEL để vừa nhận đủ ACTION_UP khi chạm chọn,
            // vừa để FluidScrollView.onInterceptTouchEvent cắt ngang sạch sẽ bằng ACTION_CANCEL khi vuốt cuộn
            // (không bao giờ gây lỗi ScrollView: Invalid pointerId=-1).
            var downX = 0f
            var downY = 0f
            var prevX = 0f
            var prevY = 0f
            var cumMove = 0f
            var cancelled = false
            var cooledDown = false

            row.setOnTouchListener { v, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = ev.rawX
                        downY = ev.rawY
                        prevX = ev.rawX
                        prevY = ev.rawY
                        cumMove = 0f
                        cancelled = false
                        val listCooldown = lastListScrollMs >= 0L && (ev.downTime - lastListScrollMs) in 0L..SCROLL_COOLDOWN_MS
                        cooledDown = listCooldown || ColorOsMotion.isScrollCooldownActive(ev.downTime)
                        true
                    }
                    MotionEvent.ACTION_POINTER_DOWN -> {
                        cancelled = true
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        cumMove += abs(ev.rawX - prevX) + abs(ev.rawY - prevY)
                        prevX = ev.rawX
                        prevY = ev.rawY
                        val dist = hypot(ev.rawX - downX, ev.rawY - downY)
                        if (dist > dragSlop || cumMove > maxCumDrift) {
                            cancelled = true
                            lastListScrollMs = ev.eventTime
                            ColorOsMotion.markScrollActive(ev.eventTime)
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        cancelled = true
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        val dist = hypot(ev.rawX - downX, ev.rawY - downY)
                        val inside = ev.x >= 0f && ev.x <= v.width && ev.y >= 0f && ev.y <= v.height
                        if (!cancelled && !cooledDown && inside && dist <= dragSlop && cumMove <= maxCumDrift) {
                            v.performClick()
                        }
                        true
                    }
                    else -> true
                }
            }
            listContainer.addView(row)
        }

        scrollView.addView(listContainer)
        root.addView(scrollView)

        val btnCancel = TextView(context).apply {
            text = "Đóng"
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(textPrimary)
            minimumHeight = (48 * d).toInt()
            background = ContextCompat.getDrawable(context, R.drawable.bg_btn_glass)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (48 * d).toInt()
            ).apply { topMargin = (10 * d).toInt() }
            setOnClickListener { dialog.dismiss() }
        }
        ColorOsMotion.bindTapGlow(btnCancel, scaleDown = 0.96f, delayForScroll = false)
        root.addView(btnCancel)

        dialog.setContentView(root)
        dialog.window?.let { win ->
            val maxW = (context.resources.displayMetrics.widthPixels * 0.92f).toInt()
            win.setLayout(maxW, ViewGroup.LayoutParams.WRAP_CONTENT)
            win.setGravity(Gravity.CENTER)
        }
        dialog.show()

        // Cuộn nhẹ tới mục đang chọn mà không kích hoạt scroll cool-down
        selectedRowView?.let { target ->
            scrollView.post {
                val targetTop = (target.top - (80 * d).toInt()).coerceAtLeast(0)
                isProgrammaticScroll = true
                scrollView.suppressScrollCooldown = true
                scrollView.scrollTo(0, targetTop)
                scrollView.suppressScrollCooldown = false
                isProgrammaticScroll = false
            }
        }
        return dialog
    }

    private fun makeRowDrawable(
        context: Context,
        density: Float,
        selected: Boolean,
        highlighted: Boolean
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 14f * density
        val accent = ContextCompat.getColor(context, R.color.event_solar_fg)
        val itemBg = ContextCompat.getColor(context, R.color.menu_item_bg)
        val itemStroke = ContextCompat.getColor(context, R.color.menu_item_stroke)
        val fill = when {
            highlighted -> Color.argb(92, Color.red(accent), Color.green(accent), Color.blue(accent))
            selected -> Color.argb(46, Color.red(accent), Color.green(accent), Color.blue(accent))
            else -> itemBg
        }
        val stroke = when {
            highlighted || selected -> Color.argb(175, Color.red(accent), Color.green(accent), Color.blue(accent))
            else -> itemStroke
        }
        setColor(fill)
        setStroke((1.1f * density).toInt().coerceAtLeast(1), stroke)
    }
}
