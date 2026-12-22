package com.custom.liquidwidget

import java.util.Calendar

object TetScheduleWindow {

    /**
     * Danh sách ngày Mùng 1 Tết Nguyên Đán (Dương lịch: năm, tháng 1..12, ngày).
     * Bạn có thể bổ sung thêm các năm tiếp theo bất cứ lúc nào.
     */
    private val tetNewYearDates: List<Triple<Int, Int, Int>> = listOf(
        Triple(2025, 1, 29), // Ất Tỵ
        Triple(2026, 2, 17), // Bính Ngọ
        Triple(2027, 2, 6),  // Đinh Mùi
        Triple(2028, 1, 26), // Mậu Thân
        Triple(2029, 2, 13), // Kỷ Dậu
        Triple(2030, 2, 3)   // Canh Tuất
    )

    /**
     * Trả về true nếu thời điểm hiện tại nằm trong khoảng:
     * [18:00 ngày trước Mùng 1 Tết] -> [hết ngày Mùng 5 Tết (< 00:00 ngày Mùng 6)]
     * Dùng java.util.Calendar để tương thích hoàn toàn Android 7.0+ (minSdk 24).
     */
    fun isTetActive(now: Calendar = Calendar.getInstance()): Boolean {
        val nowMs = now.timeInMillis
        val tz = now.timeZone
        for ((y, m, d) in tetNewYearDates) {
            val startCal = Calendar.getInstance(tz).apply {
                clear()
                set(y, m - 1, d, 18, 0, 0)
                add(Calendar.DAY_OF_MONTH, -1)
            }
            val endExclusiveCal = Calendar.getInstance(tz).apply {
                clear()
                set(y, m - 1, d, 0, 0, 0)
                add(Calendar.DAY_OF_MONTH, 5)
            }
            if (nowMs >= startCal.timeInMillis && nowMs < endExclusiveCal.timeInMillis) {
                return true
            }
        }
        return false
    }

    /**
     * Dùng khi bạn muốn cho phép người dùng ép bật/tắt thủ công nếu cần,
     * mặc định autoMode = true sẽ theo lịch tự động.
     */
    fun shouldShowTetTheme(
        autoBySchedule: Boolean = true,
        manualOverride: Boolean? = null,
        now: Calendar = Calendar.getInstance()
    ): Boolean {
        if (manualOverride != null) return manualOverride
        return if (autoBySchedule) isTetActive(now) else false
    }
}
