package com.custom.liquidwidget

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.Spinner
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Hệ chuyển động và phản hồi chạm ánh sáng mượt kiểu ColorOS 17.
 * Tích hợp bộ lọc phân biệt cuộn / chạm chuẩn xác:
 *  - Ngưỡng dịch chuyển (drag threshold) khớp với FluidScrollView để không mở nhầm menu khi vuốt.
 *  - Khóa nhẹ sau cuộn (scroll cool-down 220ms) tránh chạm dừng quán tính mở nhầm tùy chọn.
 *  - Không bao giờ đổi return true -> false giữa chuỗi sự kiện để tránh lỗi ScrollView Invalid pointerId=-1.
 */
object ColorOsMotion {

    val FLUID_INTERPOLATOR: PathInterpolator by lazy {
        PathInterpolator(0.22f, 1f, 0.36f, 1f)
    }

    val SPRING_INTERPOLATOR: PathInterpolator by lazy {
        PathInterpolator(0.34f, 1.38f, 0.64f, 1f)
    }

    val EXIT_INTERPOLATOR: PathInterpolator by lazy {
        PathInterpolator(0.4f, 0f, 1f, 1f)
    }

    const val TAB_DURATION_MS = 280L
    const val ACCORDION_DURATION_MS = 270L

    private const val CANCEL_SLOP_DP = 14f
    private const val PICKER_DRAG_SLOP_DP = 8f
    private const val PICKER_MAX_DRIFT_DP = 14f
    private const val POST_SCROLL_GUARD_MS = 220L

    @Volatile
    private var lastScrollEventMs: Long = -1L

    fun markScrollActive(nowMs: Long = SystemClock.uptimeMillis()) {
        lastScrollEventMs = nowMs
    }

    fun isScrollCooldownActive(touchDownMs: Long = SystemClock.uptimeMillis()): Boolean {
        if (lastScrollEventMs < 0L) return false
        val elapsed = touchDownMs - lastScrollEventMs
        return elapsed in 0L..POST_SCROLL_GUARD_MS
    }

    /**
     * Gắn phản hồi nhún nhẹ khi nhấn nút mà KHÔNG chặn sự kiện chạm/cuộn chuẩn của Android.
     * Nhờ đó nút bấm, menu, thẻ và công tắc phản hồi nhạy và ổn định như các Switch Hiệu ứng & Pin.
     */
    @SuppressLint("ClickableViewAccessibility")
    fun bindTapGlow(
        view: View,
        scaleDown: Float = 0.965f,
        delayForScroll: Boolean = true
    ) {
        val density = view.resources.displayMetrics.density
        val sysSlop = ViewConfiguration.get(view.context).scaledTouchSlop
        val cancelSlop = maxOf(sysSlop.toFloat() * 1.4f, CANCEL_SLOP_DP * density)

        var downX = 0f
        var downY = 0f
        var cancelled = false

        fun resetPress(spring: Boolean) {
            if (view.scaleX != 1f || view.scaleY != 1f) {
                view.animate().cancel()
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(if (spring) 180L else 90L)
                    .setInterpolator(if (spring) SPRING_INTERPOLATOR else FLUID_INTERPOLATOR)
                    .start()
            }
        }

        view.setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX
                    downY = ev.rawY
                    cancelled = false
                    v.animate().cancel()
                    v.animate()
                        .scaleX(scaleDown)
                        .scaleY(scaleDown)
                        .setDuration(80L)
                        .setInterpolator(FLUID_INTERPOLATOR)
                        .start()
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!cancelled && (abs(ev.rawX - downX) > cancelSlop || abs(ev.rawY - downY) > cancelSlop)) {
                        cancelled = true
                        resetPress(spring = false)
                    }
                }
                MotionEvent.ACTION_UP -> {
                    resetPress(spring = !cancelled)
                }
                MotionEvent.ACTION_CANCEL -> {
                    cancelled = true
                    resetPress(spring = false)
                }
            }
            // Luôn trả về false để View.onTouchEvent & ScrollView xử lý chạm/cuộn chuẩn Android
            false
        }
    }

    /**
     * Chặn popup Spinner mặc định (vốn dễ bật nhầm khi vuốt cuộn trong ScrollView)
     * và mở EffectPickerSheet sau một cú chạm sạch tại chỗ.
     * Luôn trả về true xuyên suốt chuỗi sự kiện (DOWN / MOVE / UP / CANCEL) để FluidScrollView
     * nhận ACTION_DOWN ở onInterceptTouchEvent và tự cắt ngang bằng ACTION_CANCEL khi người dùng cuộn dọc
     * — không bao giờ phát sinh lỗi ScrollView: Invalid pointerId=-1.
     */
    @SuppressLint("ClickableViewAccessibility")
    fun installSafePicker(
        spinner: Spinner,
        title: String,
        onPicked: ((Int) -> Unit)? = null
    ) {
        val density = spinner.resources.displayMetrics.density
        val sysSlop = ViewConfiguration.get(spinner.context).scaledTouchSlop.toFloat()
        val dragSlop = maxOf(sysSlop, PICKER_DRAG_SLOP_DP * density)
        val maxDrift = maxOf(dragSlop * 1.6f, PICKER_MAX_DRIFT_DP * density)

        spinner.isClickable = true
        spinner.isFocusable = true
        spinner.contentDescription = title

        var downX = 0f
        var downY = 0f
        var prevX = 0f
        var prevY = 0f
        var cumMove = 0f
        var cancelled = false
        var cooledDown = false

        spinner.setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX
                    downY = ev.rawY
                    prevX = ev.rawX
                    prevY = ev.rawY
                    cumMove = 0f
                    cancelled = false
                    cooledDown = isScrollCooldownActive(ev.downTime)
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
                    if (dist > dragSlop || cumMove > maxDrift) {
                        cancelled = true
                        markScrollActive(ev.eventTime)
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
                    if (!cancelled && !cooledDown && inside && dist <= dragSlop && cumMove <= maxDrift) {
                        val adapter = spinner.adapter
                        val count = adapter?.count ?: 0
                        if (count > 0) {
                            val labels = List(count) { idx -> adapter.getItem(idx)?.toString() ?: "" }
                            val currentIdx = spinner.selectedItemPosition.coerceIn(0, count - 1)
                            v.animate().cancel()
                            v.animate()
                                .scaleX(0.975f).scaleY(0.975f).setDuration(60L)
                                .setInterpolator(FLUID_INTERPOLATOR)
                                .withEndAction {
                                    v.animate().scaleX(1f).scaleY(1f).setDuration(140L)
                                        .setInterpolator(SPRING_INTERPOLATOR).start()
                                }.start()
                            EffectPickerSheet.show(
                                context = spinner.context,
                                title = title,
                                labels = labels,
                                selectedIndex = currentIdx
                            ) { pickedIdx ->
                                if (onPicked != null) {
                                    onPicked(pickedIdx)
                                } else {
                                    spinner.setSelection(pickedIdx)
                                }
                            }
                        }
                    }
                    true
                }
                else -> true
            }
        }
    }

    /**
     * Điều khiển khay tab Kính Lỏng phía dưới:
     * - Chạm nhanh hay giữ nhẹ đều chọn tab ngay lập tức (không giới hạn thời gian tối thiểu/tối đa).
     * - Vuốt/kéo ngang trên khay tab kéo viên thuốc phát sáng theo ngón tay và chuyển ngay khi thả tay.
     */
    class TabDockController(
        private val dockContainer: FrameLayout,
        private val indicator: View,
        private val dragGlow: View,
        private val tabs: List<TextView>,
        private val onTabSelected: (Int) -> Unit
    ) {
        private val density = dockContainer.resources.displayMetrics.density
        private val dragSlop = maxOf(
            ViewConfiguration.get(dockContainer.context).scaledTouchSlop.toFloat() * 0.85f,
            8f * density
        )
        private val verticalCancelSlop = maxOf(
            ViewConfiguration.get(dockContainer.context).scaledTouchSlop.toFloat() * 2.5f,
            32f * density
        )
        private var currentIndex = 0
        private var downX = 0f
        private var downY = 0f
        private var dragging = false
        private var hoveredIndex = -1
        private var installedGlow = false

        init {
            ensureDragGlowDrawable()
            installDockTouch()
            dockContainer.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                if (!dragging) snapIndicatorTo(currentIndex, animate = false)
            }
        }

        private fun ensureDragGlowDrawable() {
            if (installedGlow) return
            installedGlow = true
            dragGlow.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                gradientType = GradientDrawable.RADIAL_GRADIENT
                gradientRadius = 46f * density
                colors = intArrayOf(
                    Color.argb(145, 186, 230, 253),
                    Color.argb(60, 96, 165, 250),
                    Color.TRANSPARENT
                )
            }
            dragGlow.alpha = 0f
        }

        fun setActive(index: Int, animate: Boolean) {
            currentIndex = index.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
            dockContainer.post { snapIndicatorTo(currentIndex, animate) }
        }

        private fun snapIndicatorTo(index: Int, animate: Boolean) {
            if (tabs.isEmpty()) return
            val target = tabs[index.coerceIn(0, tabs.lastIndex)]
            val w = target.width
            if (w <= 0) return
            val targetX = target.left.toFloat()
            val lp = indicator.layoutParams
            if (lp.width != w || lp.height != target.height) {
                lp.width = w
                lp.height = target.height
                indicator.layoutParams = lp
            }
            indicator.visibility = View.VISIBLE
            indicator.animate().cancel()
            if (animate) {
                indicator.animate()
                    .translationX(targetX)
                    .scaleX(1.03f)
                    .scaleY(0.95f)
                    .setDuration(140L)
                    .setInterpolator(FLUID_INTERPOLATOR)
                    .withEndAction {
                        indicator.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(190L)
                            .setInterpolator(SPRING_INTERPOLATOR)
                            .start()
                    }
                    .start()
            } else {
                indicator.translationX = targetX
                indicator.scaleX = 1f
                indicator.scaleY = 1f
            }
        }

        private fun indexAtX(localX: Float): Int {
            for (i in tabs.indices) {
                val t = tabs[i]
                if (localX >= t.left && localX <= t.right) return i
            }
            return if (localX < (tabs.firstOrNull()?.left ?: 0)) 0 else tabs.lastIndex.coerceAtLeast(0)
        }

        private fun updateDragGlow(localX: Float, show: Boolean) {
            val half = dragGlow.width / 2f
            dragGlow.translationX = localX - half
            dragGlow.animate().cancel()
            dragGlow.animate()
                .alpha(if (show) 0.92f else 0f)
                .scaleX(if (show) 1.08f else 0.72f)
                .scaleY(if (show) 1.08f else 0.72f)
                .setDuration(if (show) 80L else 190L)
                .setInterpolator(FLUID_INTERPOLATOR)
                .start()
        }

        private fun moveIndicatorToFinger(localX: Float) {
            if (tabs.isEmpty()) return
            val first = tabs.first()
            val last = tabs.last()
            val w = indicator.width.takeIf { it > 0 } ?: first.width
            if (w <= 0) return
            val minX = first.left.toFloat()
            val maxX = (last.right - w).toFloat().coerceAtLeast(minX)
            val clampedX = (localX - w / 2f).coerceIn(minX, maxX)
            indicator.animate().cancel()
            indicator.translationX = clampedX
            indicator.scaleX = 1.04f
            indicator.scaleY = 0.94f
            val newHover = indexAtX(localX)
            if (newHover != hoveredIndex) {
                hoveredIndex = newHover
                tabs.forEachIndexed { idx, tv ->
                    val hot = idx == newHover
                    tv.animate().cancel()
                    tv.animate()
                        .scaleX(if (hot) 1.06f else 1f)
                        .scaleY(if (hot) 1.06f else 1f)
                        .setDuration(120L)
                        .setInterpolator(FLUID_INTERPOLATOR)
                        .start()
                }
            }
        }

        @SuppressLint("ClickableViewAccessibility")
        private fun installDockTouch() {
            val interceptHelper = object : View.OnTouchListener {
                override fun onTouch(v: View, ev: MotionEvent): Boolean {
                    val parentLoc = IntArray(2)
                    dockContainer.getLocationInWindow(parentLoc)
                    val localX = ev.rawX - parentLoc[0] - dockContainer.paddingLeft
                    when (ev.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            downX = ev.rawX
                            downY = ev.rawY
                            dragging = false
                            hoveredIndex = indexAtX(localX)
                            dockContainer.parent?.requestDisallowInterceptTouchEvent(true)
                            tabs.getOrNull(hoveredIndex)?.let { tab ->
                                tab.animate().cancel()
                                tab.animate().scaleX(0.95f).scaleY(0.95f).setDuration(70L).start()
                            }
                            return true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            val dx = ev.rawX - downX
                            val dy = ev.rawY - downY
                            if (!dragging && abs(dx) > dragSlop) {
                                dragging = true
                                tabs.forEach {
                                    it.isPressed = false
                                    it.background?.jumpToCurrentState()
                                }
                            }
                            if (dragging) {
                                updateDragGlow(localX, show = true)
                                moveIndicatorToFinger(localX)
                            } else if (abs(dy) > verticalCancelSlop) {
                                dockContainer.parent?.requestDisallowInterceptTouchEvent(false)
                            }
                            return true
                        }
                        MotionEvent.ACTION_UP -> {
                            updateDragGlow(localX, show = false)
                            tabs.forEach {
                                it.animate().cancel()
                                it.animate().scaleX(1f).scaleY(1f).setDuration(170L)
                                    .setInterpolator(SPRING_INTERPOLATOR).start()
                            }
                            val targetIdx = if (dragging) {
                                indexAtX(localX)
                            } else {
                                val tabIdx = tabs.indexOf(v)
                                if (tabIdx >= 0) tabIdx else indexAtX(localX)
                            }
                            val dy = abs(ev.rawY - downY)
                            val wasDrag = dragging
                            dragging = false
                            hoveredIndex = -1
                            if (wasDrag || dy <= verticalCancelSlop) {
                                currentIndex = targetIdx.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
                                snapIndicatorTo(currentIndex, animate = true)
                                if (v !== dockContainer && !wasDrag) {
                                    v.performClick()
                                } else {
                                    onTabSelected(currentIndex)
                                }
                            } else {
                                snapIndicatorTo(currentIndex, animate = true)
                            }
                            return true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            dragging = false
                            hoveredIndex = -1
                            updateDragGlow(localX, show = false)
                            tabs.forEach {
                                it.animate().cancel()
                                it.animate().scaleX(1f).scaleY(1f).setDuration(150L)
                                    .setInterpolator(FLUID_INTERPOLATOR).start()
                            }
                            snapIndicatorTo(currentIndex, animate = true)
                            return true
                        }
                    }
                    return false
                }
            }
            dockContainer.setOnTouchListener(interceptHelper)
            tabs.forEach { tab -> tab.setOnTouchListener(interceptHelper) }
        }
    }
}
