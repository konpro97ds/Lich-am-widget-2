package com.custom.liquidwidget

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.ScrollView
import kotlin.math.abs

/**
 * ScrollView chống kích hoạt nhầm nút/radio/thẻ khi đang vuốt cuộn,
 * kính cường lực dày, tay ẩm hoặc chạm dừng cuộn quán tính.
 */
class FluidScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.scrollViewStyle
) : ScrollView(context, attrs, defStyleAttr) {

    private val density = context.resources.displayMetrics.density
    private val cancelSlop = maxOf(ViewConfiguration.get(context).scaledTouchSlop.toFloat(), 8f * density)
    private val maxCumulativeDrift = maxOf(cancelSlop * 1.6f, 14f * density)

    private var downX = 0f
    private var downY = 0f
    private var prevX = 0f
    private var prevY = 0f
    private var cumulativeMove = 0f
    private var clearedForDrag = false
    @Volatile
    var suppressScrollCooldown: Boolean = false

    override fun shouldDelayChildPressedState(): Boolean = true

    override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
        super.onScrollChanged(l, t, oldl, oldt)
        if (!suppressScrollCooldown && (abs(t - oldt) > 1 || abs(l - oldl) > 1)) {
            ColorOsMotion.markScrollActive()
        }
    }

    override fun fling(velocityY: Int) {
        super.fling(velocityY)
        if (!suppressScrollCooldown && abs(velocityY) > 0) {
            ColorOsMotion.markScrollActive()
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                prevX = ev.x
                prevY = ev.y
                cumulativeMove = 0f
                clearedForDrag = false
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                clearedForDrag = true
                ColorOsMotion.markScrollActive(ev.eventTime)
                clearPressedRecursive(this)
            }
            MotionEvent.ACTION_MOVE -> {
                cumulativeMove += abs(ev.x - prevX) + abs(ev.y - prevY)
                prevX = ev.x
                prevY = ev.y
                val dy = abs(ev.y - downY)
                val dx = abs(ev.x - downX)
                val isVerticalDrag = dy > cancelSlop && dy >= dx * 0.85f
                val isDriftDrag = cumulativeMove > maxCumulativeDrift && dy >= dx * 0.9f
                if (!clearedForDrag && (isVerticalDrag || isDriftDrag)) {
                    clearedForDrag = true
                    ColorOsMotion.markScrollActive(ev.eventTime)
                    clearPressedRecursive(this)
                    super.onInterceptTouchEvent(ev)
                    return true
                } else if (clearedForDrag && dy >= dx * 0.85f) {
                    return true
                }
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_UP -> {
                if (clearedForDrag) ColorOsMotion.markScrollActive(ev.eventTime)
                clearedForDrag = false
                cumulativeMove = 0f
            }
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                cumulativeMove += abs(ev.x - prevX) + abs(ev.y - prevY)
                prevX = ev.x
                prevY = ev.y
                if (!clearedForDrag && (
                        abs(ev.y - downY) > cancelSlop ||
                            cumulativeMove > maxCumulativeDrift
                        )
                ) {
                    clearedForDrag = true
                    ColorOsMotion.markScrollActive(ev.eventTime)
                    clearPressedRecursive(this)
                } else if (clearedForDrag) {
                    ColorOsMotion.markScrollActive(ev.eventTime)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (clearedForDrag) ColorOsMotion.markScrollActive(ev.eventTime)
                clearedForDrag = false
                cumulativeMove = 0f
            }
        }
        return super.onTouchEvent(ev)
    }

    private fun clearPressedRecursive(view: View) {
        if (view.isPressed) {
            view.isPressed = false
            view.refreshDrawableState()
        }
        view.background?.jumpToCurrentState()
        if (view.scaleX != 1f || view.scaleY != 1f) {
            view.animate().cancel()
            view.scaleX = 1f
            view.scaleY = 1f
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                clearPressedRecursive(view.getChildAt(i))
            }
        }
    }
}
