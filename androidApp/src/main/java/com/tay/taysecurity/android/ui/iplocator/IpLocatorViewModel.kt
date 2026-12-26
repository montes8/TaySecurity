package com.tay.taysecurity.android.ui.iplocator

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tay.taysecurity.android.ui.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.InetAddress
import javax.inject.Inject
import javax.net.ssl.HttpsURLConnection

data class IpLocationResult(
    val ip: String,
    val city: String,
    val region: String,
    val country: String,
    val countryCode: String,
    val flagEmoji: String,
    val isp: String,
    val org: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String
)

data class IpLocatorUiState(
    val query: String = "200.48.225.130", // IP pública de Lima, Perú (muestra)
    val isLoading: Boolean = false,
    val result: IpLocationResult? = null,
    val errorMessage: String? = null
)

/**
 * Geolocaliza una IP pública o un dominio usando una API gratuita (ipwho.is, HTTPS, sin clave).
 * Solo funciona con IPs públicas: las privadas/locales no tienen ubicación en el mundo.
 * La ubicación es aproximada (nivel ciudad/ISP), nunca una dirección exacta.
 */
@HiltViewModel
class IpLocatorViewModel @Inject constructor(
    private val context: Application
) : BaseViewModel() {

    var uiState by mutableStateOf(IpLocatorUiState())
        private set

    fun onQueryChange(value: String) {
        uiState = uiState.copy(query = value)
    }

    fun locate() {
        val raw = uiState.query.trim()
        if (raw.isBlank()) {
            uiState = uiState.copy(errorMessage = "Escribe una IP pública o un dominio.")
            return
        }

        execute {
            withContext(Dispatchers.Main) {
                uiState = uiState.copy(isLoading = true, errorMessage = null, result = null)
            }

            // Si es un dominio, lo resolvemos a IP primero.
            val resolvedIp = try {
                InetAddress.getByName(raw).hostAddress ?: raw
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = "No se pudo resolver \"$raw\". Revisa la IP o el dominio."
                    )
                }
                return@execute
            }

            if (isPrivateOrLocal(resolvedIp)) {
                withContext(Dispatchers.Main) {
                    uiState = uiState.copy(
                        isLoading = false,
                        errorMessage = "$resolvedIp es una IP privada/local: no tiene ubicación geográfica en el mundo."
                    )
                }
                return@execute
            }

            val result = fetchLocation(resolvedIp)
            withContext(Dispatchers.Main) {
                uiState = if (result != null) {
                    uiState.copy(isLoading = false, result = result, errorMessage = null)
                } else {
                    uiState.copy(
                        isLoading = false,
                        errorMessage = "No se pudo obtener la ubicación. Revisa tu conexión e inténtalo de nuevo."
                    )
                }
            }
        }
    }

    private fun fetchLocation(ip: String): IpLocationResult? {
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

    private fun isPrivateOrLocal(ip: String): Boolean {
        return try {
            val addr = InetAddress.getByName(ip)
            addr.isSiteLocalAddress || addr.isLoopbackAddress ||
                addr.isLinkLocalAddress || addr.isAnyLocalAddress
        } catch (_: Exception) {
            false
        }
    }
}
