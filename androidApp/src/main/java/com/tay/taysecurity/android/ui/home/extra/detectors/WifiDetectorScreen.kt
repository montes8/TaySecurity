package com.tay.taysecurity.android.ui.home.extra.detectors

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.ui.home.extra.hadware.DetectorControlCard
import com.tay.taysecurity.android.ui.home.extra.hadware.StatusItemCard
import com.tay.taysecurity.android.ui.home.service.SecurityDetectorService
import com.tay.taysecurity.android.ui.home.service.updateSecurityDetectorService
import kotlinx.coroutines.delay

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun WifiDetectorScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(SecurityDetectorService.PREFS_NAME, Context.MODE_PRIVATE) }
    var isWifiDetectorEnabled by remember {
        mutableStateOf(prefs.getBoolean(SecurityDetectorService.KEY_WIFI_ENABLED, false))
    }

    var isWifiInsecure by remember { mutableStateOf(false) }
    var currentSsid by remember { mutableStateOf("No conectado") }

    fun onDetectorToggle(enabled: Boolean) {
        isWifiDetectorEnabled = enabled
        prefs.edit().putBoolean(SecurityDetectorService.KEY_WIFI_ENABLED, enabled).apply()
        updateSecurityDetectorService(context)
    }

    LaunchedEffect(Unit) {
        while (true) {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNet = connectivityManager?.activeNetwork
            val caps = activeNet?.let { connectivityManager.getNetworkCapabilities(it) }

            if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                @Suppress("DEPRECATION")
                val wifiInfo = wifiManager?.connectionInfo
                currentSsid = wifiInfo?.ssid?.replace("\"", "") ?: "Conectado"
                isWifiInsecure = (wifiInfo != null && (wifiInfo.networkId == -1 || currentSsid.contains("Open", ignoreCase = true)))
            } else {
                currentSsid = "Sin conexión Wi-Fi"
                isWifiInsecure = false
            }
            delay(2000)
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Detector de Wi-Fi Inseguro",
                openClick = onBack
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Control del Detector en Segundo Plano",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            DetectorControlCard(
                title = "Monitoreo de Wi-Fi en Segundo Plano",
                description = "Monitorea continuamente la red Wi-Fi a la que te conectas para prevenir intercepción de datos (Man-in-the-Middle).",
                isChecked = isWifiDetectorEnabled,
                onCheckedChange = { onDetectorToggle(it) },
                icon = Icons.Default.Wifi
            )

            Text(
                text = "Estado de Wi-Fi en Tiempo Real",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            StatusItemCard(
                title = "Red Actual: $currentSsid",
                statusText = if (isWifiInsecure) "¡Red Insegura!" else "Red Cifrada (Segura)",
                isGood = !isWifiInsecure,
                description = if (isWifiInsecure)
                    "Atención: Estás conectado a una red abierta o sin cifrado. Tus datos pueden ser interceptados."
                else
                    "Conexión Wi-Fi protegida con cifrado de seguridad.",
                icon = Icons.Default.Security
            )

            Text(
                text = "Información de Seguridad Wi-Fi",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            InfoGuideCard(
                title = "¿Qué es una red Wi-Fi trampa (Evil Twin)?",
                description = "Un atacante crea una red Wi-Fi sin contraseña imitando un lugar público para capturar todo el tráfico de datos, usuarios y claves.",
                icon = Icons.Default.Info
            )
        }
    }
}
