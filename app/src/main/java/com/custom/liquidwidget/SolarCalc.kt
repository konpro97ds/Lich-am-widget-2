package com.custom.liquidwidget

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Tính giờ mặt trời mọc & lặn theo vị trí (vĩ độ, kinh độ) và ngày trong năm
 * (dùng làm dữ liệu dự phòng chính xác khi nguồn thời tiết không trả về sunrise/sunset hoặc khi ngoại tuyến).
 */
object SolarCalc {

    /**
     * Trả về cặp (sunriseMin, sunsetMin) tính theo số phút từ 00:00 giờ địa phương.
     */
    fun sunriseSunsetMinutes(lat: Double, lon: Double, cal: Calendar): Pair<Int, Int> {
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val tzHours = cal.timeZone.getOffset(cal.timeInMillis) / 3_600_000.0
        val rise = calcUtcMinutes(lat, lon, dayOfYear, isSunrise = true)
        val set = calcUtcMinutes(lat, lon, dayOfYear, isSunrise = false)
        if (rise == null || set == null) return 360 to 1080
        val riseLocal = normalizeMin((rise + tzHours * 60.0).toInt())
        val setLocal = normalizeMin((set + tzHours * 60.0).toInt())
        return riseLocal to setLocal
    }

    /** Parse chuỗi ISO "2026-12-21T06:04" hoặc "06:04 AM" thành số phút từ 00:00. */
    fun parseMinutesFromTimeString(raw: String?): Int {
        if (raw.isNullOrBlank()) return -1
        val s = raw.trim()
        // ISO dạng yyyy-MM-ddTHH:mm
        if (s.contains("T")) {
            val part = s.substringAfter("T").take(5)
            val hm = part.split(":")
            if (hm.size == 2) {
                val h = hm[0].toIntOrNull()
                val m = hm[1].toIntOrNull()
                if (h != null && m != null && h in 0..23 && m in 0..59) return h * 60 + m
            }
        }
        // Dạng "06:04 AM" / "06:04 PM"
        val upper = s.uppercase()
        val isPm = upper.contains("PM")
        val isAm = upper.contains("AM")
        val clean = upper.replace("AM", "").replace("PM", "").trim()
        val hm = clean.split(":")
        if (hm.size >= 2) {
            var h = hm[0].trim().toIntOrNull() ?: return -1
            val m = hm[1].trim().take(2).toIntOrNull() ?: return -1
            if (isPm && h < 12) h += 12
            if (isAm && h == 12) h = 0
            if (h in 0..23 && m in 0..59) return h * 60 + m
        }
        return -1
    }

    private fun normalizeMin(m: Int): Int {
        val mod = m % 1440
        return if (mod < 0) mod + 1440 else mod
    }

    /** Thuật toán NOAA/zenith 90.833° trả về phút UTC trong ngày. */
    private fun calcUtcMinutes(lat: Double, lon: Double, dayOfYear: Int, isSunrise: Boolean): Double? {
        val zenith = 90.833
        val lngHour = lon / 15.0
        val t = dayOfYear + ((if (isSunrise) 6.0 else 18.0) - lngHour) / 24.0
        val meanAnomaly = (0.9856 * t) - 3.289
        var trueLong = meanAnomaly +
            1.916 * sin(Math.toRadians(meanAnomaly)) +
            0.020 * sin(Math.toRadians(2.0 * meanAnomaly)) + 282.634
        trueLong = ((trueLong % 360.0) + 360.0) % 360.0

        var rightAsc = Math.toDegrees(kotlin.math.atan(0.91764 * tan(Math.toRadians(trueLong))))
        rightAsc = ((rightAsc % 360.0) + 360.0) % 360.0
        val lQuad = floor(trueLong / 90.0) * 90.0
        val raQuad = floor(rightAsc / 90.0) * 90.0
        rightAsc = (rightAsc + (lQuad - raQuad)) / 15.0

        val sinDec = 0.39782 * sin(Math.toRadians(trueLong))
        val cosDec = cos(kotlin.math.asin(sinDec))
        val cosH = (cos(Math.toRadians(zenith)) - (sinDec * sin(Math.toRadians(lat)))) /
            (cosDec * cos(Math.toRadians(lat)))
        if (cosH > 1.0 || cosH < -1.0) return null

        val hDeg = if (isSunrise) {
            360.0 - Math.toDegrees(acos(cosH))
        } else {
            Math.toDegrees(acos(cosH))
        }
        val hHours = hDeg / 15.0
        val localMeanTime = hHours + rightAsc - (0.06571 * t) - 6.622
        var utcHours = localMeanTime - lngHour
        utcHours = ((utcHours % 24.0) + 24.0) % 24.0
        return utcHours * 60.0
    }
}
