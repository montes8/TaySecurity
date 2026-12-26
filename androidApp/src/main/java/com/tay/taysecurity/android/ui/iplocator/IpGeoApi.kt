package com.tay.taysecurity.android.ui.iplocator

import org.json.JSONObject
import java.net.InetAddress
import javax.net.ssl.HttpsURLConnection

/**
 * Lógica compartida de geolocalización de IP (API gratuita ipwho.is, HTTPS, sin clave).
 * La usan tanto el Localizador de IP como la Triangulación multi-IP.
 * Todas las funciones hacen red: deben llamarse desde un hilo de fondo.
 */
object IpGeoApi {

    /** Resuelve un dominio a IP, o devuelve la misma IP. null si no se puede resolver. */
    fun resolveToIp(raw: String): String? = try {
        InetAddress.getByName(raw).hostAddress
    } catch (_: Exception) {
        null
    }

    /** true si la IP es privada/local (no tiene ubicación en el mundo). */
    fun isPrivateOrLocal(ip: String): Boolean = try {
        val a = InetAddress.getByName(ip)
        a.isSiteLocalAddress || a.isLoopbackAddress || a.isLinkLocalAddress || a.isAnyLocalAddress
    } catch (_: Exception) {
        false
    }

    fun fetchLocation(ip: String): IpLocationResult? {
        return try {
            val url = java.net.URL("https://ipwho.is/$ip")
            val conn = url.openConnection() as HttpsURLConnection
            conn.connectTimeout = 6000
            conn.readTimeout = 6000
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", "TaySecurity")
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(text)
            if (!json.optBoolean("success", false)) return null

            val connection = json.optJSONObject("connection")
            val flag = json.optJSONObject("flag")

            IpLocationResult(
                ip = json.optString("ip", ip),
                city = json.optString("city", ""),
                region = json.optString("region", ""),
                country = json.optString("country", ""),
                countryCode = json.optString("country_code", ""),
                flagEmoji = flag?.optString("emoji", "") ?: "",
                isp = connection?.optString("isp", "") ?: "",
                org = connection?.optString("org", "") ?: "",
                latitude = json.optDouble("latitude", 0.0),
                longitude = json.optDouble("longitude", 0.0),
                timezone = json.optJSONObject("timezone")?.optString("id", "") ?: ""
            )
        } catch (_: Exception) {
            null
        }
    }
}
