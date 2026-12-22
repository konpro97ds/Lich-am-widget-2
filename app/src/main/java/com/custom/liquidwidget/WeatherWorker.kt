package com.custom.liquidwidget

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.util.Locale

class WeatherWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        const val UNIQUE_NAME = "weather_sync_now"
        const val WORK_TAG = "weather_sync"
        const val PREF_SYNCING = "weather_syncing"
        const val PREF_SYNCING_AT = "weather_syncing_at"
        const val PREF_SYNC_ID = "weather_sync_id"
        const val PREF_LOC_RESOLVED_AT = "location_resolved_at"
        const val KEY_FORCE_LOCATION = "force_location"
        const val KEY_SHOW_SPINNER = "show_spinner"
        private const val SYNC_TIMEOUT_MS = 12_000L
        private const val MIN_SPINNER_MS = 900L
        private const val LOCATION_CACHE_MS = 2 * 3600_000L
        private const val GCAL_CACHE_MS = 6 * 3600_000L

        fun isSyncing(prefs: android.content.SharedPreferences): Boolean {
            if (!prefs.getBoolean(PREF_SYNCING, false)) return false
            val startedAt = prefs.getLong(PREF_SYNCING_AT, 0L)
            val elapsed = System.currentTimeMillis() - startedAt
            if (elapsed !in 0L..SYNC_TIMEOUT_MS) {
                prefs.edit().putBoolean(PREF_SYNCING, false).putLong(PREF_SYNCING_AT, 0L).apply()
                return false
            }
            return true
        }

        fun setSyncing(context: Context, syncing: Boolean, workId: String = "") {
            val prefs = context.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putBoolean(PREF_SYNCING, syncing)
                .putLong(PREF_SYNCING_AT, if (syncing) System.currentTimeMillis() else 0L)
                .putString(PREF_SYNC_ID, if (syncing) workId else "")
                .apply()
        }

        fun enqueue(context: Context, forceLocation: Boolean = false, showSpinner: Boolean = true) {
            val data = androidx.work.workDataOf(
                KEY_FORCE_LOCATION to forceLocation,
                KEY_SHOW_SPINNER to showSpinner
            )
            val req = androidx.work.OneTimeWorkRequestBuilder<WeatherWorker>()
                .addTag(WORK_TAG)
                .setInputData(data)
                .build()
            if (showSpinner) {
                setSyncing(context, true, req.id.toString())
                WidgetUpdater.updateAll(context)
            }
            androidx.work.WorkManager.getInstance(context)
                .enqueueUniqueWork(UNIQUE_NAME, androidx.work.ExistingWorkPolicy.REPLACE, req)
        }
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = appContext.getSharedPreferences("widget_prefs", Context.MODE_PRIVATE)
        val forceLocation = inputData.getBoolean(KEY_FORCE_LOCATION, false)
        val showSpinner = inputData.getBoolean(KEY_SHOW_SPINNER, false)
        val myId = id.toString()
        val activeId = prefs.getString(PREF_SYNC_ID, "").orEmpty()
        if (showSpinner && (!prefs.getBoolean(PREF_SYNCING, false) || activeId.isEmpty())) {
            prefs.edit()
                .putBoolean(PREF_SYNCING, true)
                .putLong(PREF_SYNCING_AT, System.currentTimeMillis())
                .putString(PREF_SYNC_ID, myId)
                .apply()
        }
        val startTimeMs = System.currentTimeMillis()
        var dataChanged = false
        try {
            var lat = prefs.getFloat("lat", 10.7769f).toDouble()
            var lon = prefs.getFloat("lon", 106.7009f).toDouble()
            val prevCity = prefs.getString("last_city", "").orEmpty()
            val locResolvedAt = prefs.getLong(PREF_LOC_RESOLVED_AT, 0L)
            val now = System.currentTimeMillis()

            // Vị trí: chỉ cập nhật GPS/Geocoder khi người dùng yêu cầu định vị lại, chưa có tên thành phố, hoặc cache quá 2 giờ
            if (prefs.getString("location_mode", "AUTO") == "MANUAL") {
                lat = prefs.getFloat("manual_lat", lat.toFloat()).toDouble()
                lon = prefs.getFloat("manual_lon", lon.toFloat()).toDouble()
                val manualName = prefs.getString("manual_city_name", "") ?: ""
                if (manualName.isNotBlank()) {
                    val formatted = "🏙️ $manualName"
                    if (formatted != prevCity) {
                        prefs.edit().putString("last_city", formatted).apply()
                        dataChanged = true
                    }
                }
            } else if (prefs.getBoolean("use_gps", true)) {
                val shouldCheckLoc = forceLocation || prevCity.isBlank() || (now - locResolvedAt > LOCATION_CACHE_MS)
                if (shouldCheckLoc) {
                    val loc = getLastKnownLocation(appContext)
                    if (loc != null) {
                        val dist = FloatArray(1)
                        Location.distanceBetween(lat, lon, loc.latitude, loc.longitude, dist)
                        val movedSignificantly = dist[0] > 1000f
                        lat = loc.latitude
                        lon = loc.longitude
                        val ed = prefs.edit()
                            .putFloat("lat", lat.toFloat())
                            .putFloat("lon", lon.toFloat())
                            .putLong(PREF_LOC_RESOLVED_AT, now)
                        if (forceLocation || prevCity.isBlank() || movedSignificantly) {
                            val cityName = resolveCityName(appContext, lat, lon)
                            if (!cityName.isNullOrBlank()) {
                                val formatted = "🏙️ $cityName"
                                if (formatted != prevCity) {
                                    ed.putString("last_city", formatted)
                                    dataChanged = true
                                }
                            }
                        }
                        ed.apply()
                    }
                }
            }

            // 1. Đồng bộ sự kiện & ngày lễ Việt Nam từ Google Calendar công khai (cache 6 giờ)
            val gcalSyncedAt = prefs.getLong("gcal_synced_at", 0L)
            if (forceLocation || prefs.getInt("gcal_count", 0) == 0 || (now - gcalSyncedAt > GCAL_CACHE_MS)) {
                syncVietnameseGoogleCalendarEvents(prefs)
                dataChanged = true
            }

            // 2. Đồng bộ thời tiết theo NGUỒN người dùng chọn (lỗi thì tự lùi về Open-Meteo)
            val wanted = prefs.getString("weather_source", WeatherSources.OPEN_METEO) ?: WeatherSources.OPEN_METEO
            var used = wanted
            var errorMsg = ""
            val data: WeatherSources.Data = try {
                WeatherSources.fetch(wanted, lat, lon, prefs)
            } catch (e: Exception) {
                errorMsg = "${WeatherSources.label(wanted)}: ${e.message ?: e.javaClass.simpleName}"
                if (wanted == WeatherSources.OPEN_METEO) throw e
                used = WeatherSources.OPEN_METEO
                WeatherSources.fetch(WeatherSources.OPEN_METEO, lat, lon, prefs)
            }

            val today = data.daily.firstOrNull()
            val todayMax = today?.max ?: data.temp
            val todayMin = today?.min ?: data.temp
            val newDesc = mapWmoToDesc(data.code)
            val newRange = "↑$todayMax° ↓$todayMin°"
            if (prefs.getInt("last_temp_val", Int.MIN_VALUE) != data.temp ||
                prefs.getString("last_desc", "") != newDesc ||
                prefs.getString("last_range", "") != newRange ||
                prefs.getInt("last_rain", -1) != data.rainProb ||
                prefs.getInt("last_aqi", -1) != data.aqi ||
                prefs.getInt("last_cloud_cover", -1) != data.cloudCover
            ) {
                dataChanged = true
            }

            val fallbackSun = SolarCalc.sunriseSunsetMinutes(lat, lon, java.util.Calendar.getInstance())
            val finalSunrise = if (data.sunriseMin in 0..1439) data.sunriseMin else fallbackSun.first
            val finalSunset = if (data.sunsetMin in 0..1439) data.sunsetMin else fallbackSun.second

            val editor = prefs.edit()
            editor.putInt("last_temp_val", data.temp)
            editor.putInt("last_max_val", todayMax)
            editor.putString("last_temp", "${data.temp}°")
            editor.putString("last_desc", newDesc)
            editor.putString("last_range", newRange)
            editor.putFloat("last_wind_speed", data.windSpeed)
            editor.putFloat("last_wind_dir", data.windDir)
            editor.putInt("last_humidity", data.humidity)
            editor.putInt("last_feels", data.feels)
            editor.putFloat("last_uv", data.uv.toFloat())
            editor.putInt("last_rain", data.rainProb)
            editor.putInt("last_aqi", data.aqi)
            editor.putInt("last_cloud_cover", data.cloudCover)
            editor.putInt("last_sunrise_min", finalSunrise)
            editor.putInt("last_sunset_min", finalSunset)
            editor.putString("weather_source_used", used)
            editor.putString("weather_error", errorMsg)
            editor.putLong("weather_updated_at", System.currentTimeMillis())

            for (i in 0 until 7) {
                val d = data.daily.getOrNull(i)
                val fcVal = if (d != null) "${mapWmoToEmoji(d.code)}\n${d.max}°\n${d.min}°" else "·\n--°\n--°"
                if (prefs.getString("fc_$i", "") != fcVal) dataChanged = true
                editor.putString("fc_$i", fcVal)
            }
            editor.apply()

            Result.success()
        } catch (e: Exception) {
            prefs.edit().putString("weather_error", e.message ?: "Sync error").apply()
            Result.failure()
        } finally {
            var clearedSpinner = false
            val currentId = prefs.getString(PREF_SYNC_ID, "").orEmpty()
            if (showSpinner && (currentId.isEmpty() || currentId == myId)) {
                val elapsed = System.currentTimeMillis() - startTimeMs
                if (elapsed in 0L until MIN_SPINNER_MS) {
                    kotlinx.coroutines.delay(MIN_SPINNER_MS - elapsed)
                }
                prefs.edit()
                    .putBoolean(PREF_SYNCING, false)
                    .putLong(PREF_SYNCING_AT, 0L)
                    .putString(PREF_SYNC_ID, "")
                    .apply()
                clearedSpinner = true
            }
            if (dataChanged || clearedSpinner) {
                WidgetUpdater.updateAll(appContext)
            }
        }
    }

    private fun syncVietnameseGoogleCalendarEvents(prefs: android.content.SharedPreferences) {
        var conn: HttpURLConnection? = null
        try {
            val icsUrl = "https://calendar.google.com/calendar/ical/vi.vietnamese%23holiday%40group.v.calendar.google.com/public/basic.ics"
            conn = (URL(icsUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                prefs.edit().putString("gcal_error", "HTTP $code").apply()
                return
            }
            val text = conn.inputStream.bufferedReader().use { it.readText() }

            val unfolded = text.replace("\r\n ", "").replace("\n ", "")
            val lines = unfolded.lines()

            var curDate = ""
            var curSummary = ""
            val editor = prefs.edit()
            var eventCount = 0

            for (line in lines) {
                when {
                    line.startsWith("BEGIN:VEVENT") -> {
                        curDate = ""
                        curSummary = ""
                    }
                    line.startsWith("DTSTART") -> {
                        val rawDate = line.substringAfter(":").trim().take(8)
                        if (rawDate.length == 8 && rawDate.all { it.isDigit() }) {
                            curDate = rawDate // yyyyMMdd
                        }
                    }
                    line.startsWith("SUMMARY") -> {
                        curSummary = line.substringAfter(":")
                            .replace("\\,", ",")
                            .replace("\\;", ";")
                            .trim()
                    }
                    line.startsWith("END:VEVENT") -> {
                        if (curDate.length == 8 && curSummary.isNotEmpty()) {
                            editor.putString("gcal_vn_$curDate", curSummary)
                            eventCount++
                        }
                    }
                }
            }
            if (eventCount > 0) {
                editor.putLong("gcal_synced_at", System.currentTimeMillis()).putInt("gcal_count", eventCount).putString("gcal_error", "")
            }
            editor.apply()
        } catch (e: Exception) {
            // Giữ dữ liệu đã cache nếu offline
            prefs.edit().putString("gcal_error", e.message ?: e.javaClass.simpleName).apply()
        } finally {
            conn?.disconnect()
        }
    }

    @Suppress("MissingPermission")
    private fun getLastKnownLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        var best: Location? = null
        for (p in providers) {
            try {
                val l = lm.getLastKnownLocation(p)
                if (l != null && (best == null || l.accuracy < best.accuracy)) best = l
            } catch (_: Exception) {}
        }
        return best
    }

    @Suppress("DEPRECATION")
    private fun resolveCityName(context: Context, lat: Double, lon: Double): String? {
        return try {
            val geocoder = Geocoder(context, Locale("vi", "VN"))
            val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull() ?: return null
            formatDetailedAddress(addr).ifBlank {
                normalizeProvinceName(addr.adminArea ?: addr.subAdminArea ?: addr.locality)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun stripAdministrativePrefix(value: String): String {
        return value.trim()
            .replace(Regex("^(thành phố|tp\\.?|tỉnh)\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun normalizeKey(value: String): String {
        val noPrefix = stripAdministrativePrefix(value)
        val normalized = Normalizer.normalize(noPrefix, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return normalized
    }

    private fun isSamePlace(a: String, b: String): Boolean {
        val ka = normalizeKey(a)
        val kb = normalizeKey(b)
        if (ka.isEmpty() || kb.isEmpty()) return false
        return ka == kb || ka.contains(kb) || kb.contains(ka)
    }

    private fun normalizeProvinceName(rawProvince: String?): String {
        val p = rawProvince?.trim().orEmpty()
        if (p.isEmpty()) return ""
        val key = normalizeKey(p)
        return when {
            key == "ho chi minh" || key == "thanh pho ho chi minh" -> "TP. Hồ Chí Minh"
            key == "ha noi" || key == "thanh pho ha noi" -> "Hà Nội"
            key == "da nang" || key == "thanh pho da nang" -> "Đà Nẵng"
            key == "hai phong" || key == "thanh pho hai phong" -> "Hải Phòng"
            key == "can tho" || key == "thanh pho can tho" -> "Cần Thơ"
            else -> p
        }
    }

    private fun formatDetailedAddress(addr: Address): String {
        val provinceRaw = addr.adminArea?.trim().orEmpty()
        val provinceDisplay = normalizeProvinceName(provinceRaw)
        val rawParts = mutableListOf<String>()

        listOfNotNull(
            addr.subLocality?.trim(),
            addr.locality?.trim(),
            addr.subAdminArea?.trim()
        ).forEach { part ->
            if (part.isNotBlank() && !part.matches(Regex("^\\d+$")) && !isSamePlace(part, provinceRaw)) {
                rawParts += part
            }
        }

        // Bóc thêm cấp ấp/thôn/xóm/phường/xã/quận/huyện từ dòng địa chỉ nếu các trường trên thiếu hoặc trùng tỉnh/thành
        if (rawParts.isEmpty()) {
            val line0 = addr.getAddressLine(0)?.trim().orEmpty()
            if (line0.isNotBlank()) {
                val segments = line0.split(",").map { it.trim() }.filter { it.isNotBlank() }
                for (seg in segments) {
                    val segKey = normalizeKey(seg)
                    if (provinceRaw.isNotBlank() && isSamePlace(seg, provinceRaw)) continue
                    if (segKey == "viet nam") continue
                    if (segKey.startsWith("duong ") || segKey.startsWith("so ") || seg.matches(Regex("^\\d+.*"))) continue
                    rawParts += seg
                }
            }
        }

        val uniqueParts = mutableListOf<String>()
        for (p in rawParts) {
            if (uniqueParts.none { existing -> isSamePlace(existing, p) }) {
                uniqueParts += p
            }
        }

        val selected = uniqueParts.take(2).toMutableList()
        if (provinceDisplay.isNotBlank() && selected.none { isSamePlace(it, provinceDisplay) }) {
            selected += provinceDisplay
        }

        return selected.joinToString(", ")
    }

    private fun mapWmoToDesc(code: Int): String = when (code) {
        0 -> "Trời quang"
        1, 2 -> "Ít mây"
        3 -> "Nhiều mây"
        45, 48 -> "Sương mù"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Có mưa"
        95, 96, 99 -> "Giông bão"
        71, 73, 75, 77, 85, 86 -> "Có tuyết"
        else -> "Có mây"
    }

    private fun mapWmoToEmoji(code: Int): String = when (code) {
        0 -> "☀️"
        1, 2 -> "⛅"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "🌧️"
        95, 96, 99 -> "⛈️"
        71, 73, 75, 77, 85, 86 -> "❄️"
        else -> "🌤️"
    }
}
