package com.custom.liquidwidget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TetScheduleWindowTest {

    private fun cal(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Calendar =
        Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, hour, minute, 0)
        }

    @Test
    fun `tet 2026 boundary window matches 18h eve through end of mung 5`() {
        // Mùng 1 Tết 2026 là 17/02/2026
        assertFalse(TetScheduleWindow.isTetActive(cal(2026, 2, 16, 17, 59)))
        assertTrue(TetScheduleWindow.isTetActive(cal(2026, 2, 16, 18, 0)))
        assertTrue(TetScheduleWindow.isTetActive(cal(2026, 2, 17, 0, 0)))
        assertTrue(TetScheduleWindow.isTetActive(cal(2026, 2, 21, 23, 59)))
        assertFalse(TetScheduleWindow.isTetActive(cal(2026, 2, 22, 0, 0)))
    }

    @Test
    fun `lunar calendar returns valid vietnamese lunar date and observance`() {
        val info = LunarCalendar.getLunarInfo(17, 2, 2026)
        assertTrue("Expected Mùng 1 tháng 1 âm lịch on 17/02/2026, got $info", info.first == 1 && info.second == 1)
        val formatted = LunarCalendar.formatLunarDisplay(
            baseLunarStr = info.third,
            holidayName = "Tết Nguyên Đán",
            gcalEvent = "",
            folkBuddhistEvent = "",
            countdownStr = ""
        )
        assertTrue("Expected formatted display to contain lunar date", formatted.contains(info.third))
        assertFalse("Expected formatted display to omit duplicate holiday name", formatted.contains("Tết Nguyên Đán"))
    }

    @Test
    fun `lotus water lily activates only on lunar days 14 15 28 29 30 and 1`() {
        // 2026-02-17 is 1/1 lunar (Mùng 1)
        assertTrue(LunarCalendar.isLotusWaterLilyDay(17, 2, 2026))
        // 2026-02-16 is 29/12 lunar (eve of Mùng 1)
        assertTrue(LunarCalendar.isLotusWaterLilyDay(16, 2, 2026))
        // 2026-02-15 is 28/12 lunar
        assertTrue(LunarCalendar.isLotusWaterLilyDay(15, 2, 2026))
        // 2026-03-02 is 14/1 lunar
        assertTrue(LunarCalendar.isLotusWaterLilyDay(2, 3, 2026))
        // 2026-03-03 is 15/1 lunar
        assertTrue(LunarCalendar.isLotusWaterLilyDay(3, 3, 2026))
        // Regular days should stay hidden
        assertFalse(LunarCalendar.isLotusWaterLilyDay(21, 2, 2026)) // 5/1 lunar
        assertFalse(LunarCalendar.isLotusWaterLilyDay(26, 2, 2026)) // 10/1 lunar
        assertFalse(LunarCalendar.isLotusWaterLilyDay(8, 3, 2026))  // 20/1 lunar
    }

    @Test
    fun `bronze drum and kitchen gods holidays map to expected themes`() {
        // 26/04/2026 is 10/3 lunar (Giỗ Tổ Hùng Vương)
        val hungKings = LunarCalendar.getLunarInfo(26, 4, 2026)
        assertEquals(10, hungKings.first)
        assertEquals(3, hungKings.second)
        assertEquals("BRONZE_DRUM", LunarCalendar.getVietnameseHoliday(26, 4, 2026).themeType)

        // 25/11 solar (Ngày Văn Hóa Việt Nam)
        assertEquals("BRONZE_DRUM", LunarCalendar.getVietnameseHoliday(25, 11, 2026).themeType)

        // 10/02/2026 is 23/12 lunar (Ông Công Ông Táo)
        val kitchen = LunarCalendar.getLunarInfo(10, 2, 2026)
        assertEquals(23, kitchen.first)
        assertEquals(12, kitchen.second)
        assertEquals("KITCHEN_GODS", LunarCalendar.getVietnameseHoliday(10, 2, 2026).themeType)
    }
}
