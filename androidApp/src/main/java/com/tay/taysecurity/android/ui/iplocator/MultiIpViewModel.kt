package com.tay.taysecurity.android.ui.iplocator

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tay.taysecurity.android.ui.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.util.Collections
import javax.inject.Inject

data class LocatedIp(
    val query: String,
    val ip: String,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val isp: String
)

data class MultiIpUiState(
    // IPs de muestra verificadas en Perú, en ciudades distintas (Lima, Mala, Andahuaylas)
    val query: String = "200.48.225.130, 190.116.0.1, 200.37.108.1",
    val isLoading: Boolean = false,
    val located: List<LocatedIp> = emptyList(),
    val failed: List<String> = emptyList(),
    val errorMessage: String? = null
)

/**
 * Geolocaliza varias IPs/dominios (separados por coma, espacio, salto de línea o ;)
 * y entrega sus posiciones para dibujarlas y unirlas con líneas en el mapa.
 */
@HiltViewModel
class MultiIpViewModel @Inject constructor(
    private val context: Application
) : BaseViewModel() {

    var uiState by mutableStateOf(MultiIpUiState())
        private set

    fun onQueryChange(value: String) {
        uiState = uiState.copy(query = value)
    }

    /**
     * Carga un recorrido de ejemplo por Lima (5 distritos reales) para mostrar
     * cómo se vería el trayecto de una persona moviéndose, unido con líneas.
     * No usa la API: son coordenadas fijas de distritos de Lima.
     */
    fun loadLimaDemo() {
        val ruta = listOf(
            LocatedIp("demo", "Callao", "Lima, Perú", -12.0566, -77.1181, "Recorrido de ejemplo"),
            LocatedIp("demo", "Cercado de Lima", "Lima, Perú", -12.0463, -77.0428, "Recorrido de ejemplo"),
            LocatedIp("demo", "San Isidro", "Lima, Perú", -12.0970, -77.0365, "Recorrido de ejemplo"),
            LocatedIp("demo", "Miraflores", "Lima, Perú", -12.1211, -77.0297, "Recorrido de ejemplo"),
            LocatedIp("demo", "Barranco", "Lima, Perú", -12.1494, -77.0206, "Recorrido de ejemplo")
        )
        uiState = uiState.copy(isLoading = false, located = ruta, failed = emptyList(), errorMessage = null)
    }

    fun locate() {
        val entries = uiState.query
            .split(Regex("[,;\\s]+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        if (entries.isEmpty()) {
            uiState = uiState.copy(errorMessage = "Escribe al menos una IP o dominio.")
            return
        }

        execute {
            withContext(Dispatchers.Main) {
                uiState = uiState.copy(isLoading = true, errorMessage = null, located = emptyList(), failed = emptyList())
            }

            val located = Collections.synchronizedList(mutableListOf<LocatedIp>())
            val failed = Collections.synchronizedList(mutableListOf<String>())

            coroutineScope {
                entries.map { entry ->
                    async(Dispatchers.IO) {
                        val ip = IpGeoApi.resolveToIp(entry)
                        if (ip == null || IpGeoApi.isPrivateOrLocal(ip)) {
                            failed.add(entry)
                            return@async
                        }
                        val r = IpGeoApi.fetchLocation(ip)
                        if (r == null || (r.latitude == 0.0 && r.longitude == 0.0)) {
                            failed.add(entry)
                        } else {
                            val label = listOf(r.city, r.country).filter { it.isNotBlank() }.joinToString(", ")
                            located.add(
                                LocatedIp(
                                    query = entry,
                                    ip = r.ip,
                                    label = label.ifBlank { r.ip },
                                    latitude = r.latitude,
                                    longitude = r.longitude,
                                    isp = r.isp
                                )
                            )
                        }
                    }
                }.awaitAll()
            }

            // Mantener el orden en que el usuario las escribió (para trazar la línea igual).
            val ordered = entries.mapNotNull { e -> located.firstOrNull { it.query == e } }

            withContext(Dispatchers.Main) {
                uiState = uiState.copy(
                    isLoading = false,
                    located = ordered,
                    failed = failed.toList(),
                    errorMessage = if (ordered.isEmpty()) "No se pudo ubicar ninguna de las IPs introducidas." else null
                )
            }
        }
    }
}
