package com.custom.liquidwidget

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/** Lưu trữ sự kiện tùy chỉnh của người dùng theo Lịch âm hoặc Lịch dương trong widget_prefs. */
object CustomEventStore {

    private const val PREF_KEY = "custom_events_json"

    data class CustomEvent(
        val id: String = UUID.randomUUID().toString(),
        val title: String,
        val isLunar: Boolean,
        val day: Int,
        val month: Int,
        val year: Int = 0, // 0 = lặp lại hằng năm; >0 = chỉ năm cụ thể
        val isLeapMonth: Boolean = false,
        val note: String = ""
    )

    fun load(prefs: SharedPreferences): List<CustomEvent> {
        val raw = prefs.getString(PREF_KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<CustomEvent>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                if (title.isEmpty()) continue
                val isLunar = obj.optBoolean("isLunar", true)
                val maxDay = if (isLunar) 30 else 31
                list.add(
                    CustomEvent(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        title = title,
                        isLunar = isLunar,
                        day = obj.optInt("day", 1).coerceIn(1, maxDay),
                        month = obj.optInt("month", 1).coerceIn(1, 12),
                        year = obj.optInt("year", 0).coerceAtLeast(0),
                        isLeapMonth = isLunar && obj.optBoolean("isLeapMonth", false),
                        note = obj.optString("note", "").trim()
                    )
                )
            }
            list.sortedWith(compareBy({ !it.isLunar }, { it.month }, { it.day }, { it.title.lowercase(Locale("vi")) }))
        }.getOrDefault(emptyList())
    }

    fun save(prefs: SharedPreferences, events: List<CustomEvent>) {
        val arr = JSONArray()
        for (ev in events) {
            val obj = JSONObject()
                .put("id", ev.id)
                .put("title", ev.title.trim())
                .put("isLunar", ev.isLunar)
                .put("day", ev.day)
                .put("month", ev.month)
                .put("year", ev.year)
                .put("isLeapMonth", ev.isLunar && ev.isLeapMonth)
                .put("note", ev.note.trim())
            arr.put(obj)
        }
        prefs.edit().putString(PREF_KEY, arr.toString()).apply()
    }

    fun upsert(prefs: SharedPreferences, event: CustomEvent) {
        val list = load(prefs).toMutableList()
        val idx = list.indexOfFirst { it.id == event.id }
        if (idx >= 0) list[idx] = event else list.add(event)
        save(prefs, list)
    }

    fun delete(prefs: SharedPreferences, id: String) {
        val list = load(prefs).filterNot { it.id == id }
        save(prefs, list)
    }

    fun matchesDate(event: CustomEvent, dd: Int, mm: Int, yy: Int): Boolean {
        return if (!event.isLunar) {
            dd == event.day && mm == event.month && (event.year == 0 || event.year == yy)
        } else {
            val l = LunarCalendar.convertSolar2Lunar(dd, mm, yy, 7.0)
            val lDay = l[0]
            val lMonth = l[1]
            val lYear = l[2]
            val lLeap = l[3] == 1
            if (lMonth != event.month || lLeap != event.isLeapMonth) return false
            if (event.year != 0 && lYear != event.year) return false
            if (lDay == event.day) return true
            // Nếu hẹn ngày 30 ÂL nhưng tháng thiếu (29 ngày), tự khớp vào ngày cuối tháng (29 ÂL)
            if (event.day == 30 && lDay == 29) {
                val tmr = Calendar.getInstance().apply {
                    set(yy, mm - 1, dd)
                    add(Calendar.DAY_OF_MONTH, 1)
                }
                val tmrLunar = LunarCalendar.convertSolar2Lunar(
                    tmr.get(Calendar.DAY_OF_MONTH),
                    tmr.get(Calendar.MONTH) + 1,
                    tmr.get(Calendar.YEAR),
                    7.0
                )
                return tmrLunar[0] == 1
            }
            false
        }
    }

    fun eventsOn(prefs: SharedPreferences, dd: Int, mm: Int, yy: Int): List<CustomEvent> =
        load(prefs).filter { matchesDate(it, dd, mm, yy) }

    fun eventsOn(events: List<CustomEvent>, dd: Int, mm: Int, yy: Int): List<CustomEvent> =
        events.filter { matchesDate(it, dd, mm, yy) }

    fun eventSummaryOn(prefs: SharedPreferences, dd: Int, mm: Int, yy: Int): String {
        val list = eventsOn(prefs, dd, mm, yy)
        return list.joinToString(" · ") { it.title }
    }

    fun nextOccurrenceDays(event: CustomEvent, fromDd: Int, fromMm: Int, fromYy: Int, maxDays: Int = 400): Int? {
        if (matchesDate(event, fromDd, fromMm, fromYy)) return 0
        val cal = Calendar.getInstance().apply { set(fromYy, fromMm - 1, fromDd) }
        for (offset in 1..maxDays) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
            if (matchesDate(event, cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR))) {
                return offset
            }
        }
        return null
    }

    fun formatDateBadge(event: CustomEvent): String {
        val dateStr = String.format(Locale.US, "%02d/%02d", event.day, event.month)
        val calStr = if (event.isLunar) {
            if (event.isLeapMonth) "$dateStr ÂL (nhuận)" else "$dateStr ÂL"
        } else {
            "$dateStr DL"
        }
        val yearStr = if (event.year == 0) "Hằng năm" else "${event.year}"
        return "$calStr · $yearStr"
    }

    fun formatEquivalent(event: CustomEvent, refYear: Int): String {
        val y = if (event.year > 0) event.year else refYear
        return if (event.isLunar) {
            val s = LunarCalendar.convertLunar2Solar(event.day, event.month, y, if (event.isLeapMonth) 1 else 0, 7.0)
            if (s[0] == 0) "Năm $y không có tháng nhuận ${event.month} ÂL"
            else String.format(Locale.US, "Tương ứng năm %d: %02d/%02d/%d DL", y, s[0], s[1], s[2])
        } else {
            val l = LunarCalendar.convertSolar2Lunar(event.day, event.month, y, 7.0)
            val leap = if (l[3] == 1) " nhuận" else ""
            String.format(Locale.US, "Tương ứng: %02d/%02d%s ÂL (%d)", l[0], l[1], leap, l[2])
        }
    }
}
