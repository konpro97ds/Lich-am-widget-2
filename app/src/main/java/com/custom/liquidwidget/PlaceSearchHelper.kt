package com.custom.liquidwidget

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** Tìm kiếm tỉnh, huyện, quận, thị xã, phường, xã tại Việt Nam để lấy tọa độ thời tiết chính xác. */
object PlaceSearchHelper {

    data class PlaceResult(
        val displayName: String,
        val detail: String,
        val lat: Double,
        val lon: Double
    )

    fun searchVietnam(rawQuery: String): List<PlaceResult> {
        val q = rawQuery.trim()
        if (q.length < 2) return emptyList()
        val fromNominatim = runCatching { searchNominatim(q) }.getOrDefault(emptyList())
        if (fromNominatim.isNotEmpty()) return fromNominatim
        return runCatching { searchOpenMeteo(q) }.getOrDefault(emptyList())
    }

    private fun httpGet(url: String, headers: Map<String, String> = emptyMap()): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 8000
            conn.readTimeout = 10000
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            return conn.inputStream.bufferedReader().readText()
        } finally {
            conn.disconnect()
        }
    }

    private fun searchNominatim(query: String): List<PlaceResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://nominatim.openstreetmap.org/search?q=$encoded&countrycodes=vn&format=json&addressdetails=1&accept-language=vi&limit=10"
        val body = httpGet(url, mapOf("User-Agent" to "LichAmWidget/1.0 (https://github.com/konpro97ds/Lich-Am-Widget)"))
        val arr = JSONArray(body)
        val out = ArrayList<PlaceResult>()
        val seen = HashSet<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val lat = obj.optString("lat").toDoubleOrNull() ?: continue
            val lon = obj.optString("lon").toDoubleOrNull() ?: continue
            val addr = obj.optJSONObject("address")
            val primary = pickFirst(
                addr?.optString("village"),
                addr?.optString("hamlet"),
                addr?.optString("suburb"),
                addr?.optString("quarter"),
                addr?.optString("town"),
                addr?.optString("city_district"),
                addr?.optString("county"),
                addr?.optString("city"),
                obj.optString("name"),
                obj.optString("display_name")?.substringBefore(",")
            )
            if (primary.isEmpty()) continue
            val parentParts = mutableListOf<String>()
            listOf(
                addr?.optString("city_district"),
                addr?.optString("county"),
                addr?.optString("town"),
                addr?.optString("city"),
                addr?.optString("state"),
                addr?.optString("province")
            ).forEach { raw ->
                val v = raw?.trim().orEmpty()
                if (v.isNotEmpty() && !v.equals(primary, true) && parentParts.none { it.equals(v, true) }) {
                    parentParts.add(v)
                }
            }
            val display = if (parentParts.isNotEmpty()) {
                "$primary, ${parentParts.first()}"
            } else {
                primary
            }
            val key = "${display.lowercase(Locale.ROOT)}_${"%.2f".format(Locale.US, lat)}_${"%.2f".format(Locale.US, lon)}"
            if (!seen.add(key)) continue
            val detail = (listOf(primary) + parentParts).joinToString(", ")
            out.add(PlaceResult(displayName = display, detail = detail, lat = lat, lon = lon))
        }
        return out
    }

    private fun searchOpenMeteo(query: String): List<PlaceResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=10&language=vi&format=json&countryCode=VN"
        val json = JSONObject(httpGet(url))
        val arr = json.optJSONArray("results") ?: return emptyList()
        val out = ArrayList<PlaceResult>()
        val seen = HashSet<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            if (name.isEmpty()) continue
            val lat = obj.optDouble("latitude", Double.NaN)
            val lon = obj.optDouble("longitude", Double.NaN)
            if (lat.isNaN() || lon.isNaN()) continue
            val admin2 = obj.optString("admin2").trim()
            val admin1 = obj.optString("admin1").trim()
            val parents = listOf(admin2, admin1).filter { it.isNotEmpty() && !it.equals(name, true) }.distinct()
            val display = if (parents.isNotEmpty()) "$name, ${parents.first()}" else name
            val key = display.lowercase(Locale.ROOT)
            if (!seen.add(key)) continue
            val detail = (listOf(name) + parents).joinToString(", ")
            out.add(PlaceResult(displayName = display, detail = detail, lat = lat, lon = lon))
        }
        return out
    }

    private fun pickFirst(vararg values: String?): String {
        for (v in values) {
            val t = v?.trim().orEmpty()
            if (t.isNotEmpty()) return t
        }
        return ""
    }
}
