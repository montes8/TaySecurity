package com.tay.taysecurity.android.ui.home.extra.detectors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.telephony.ServiceState
import android.telephony.TelephonyManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Security
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.ui.home.extra.hadware.DetectorControlCard
import com.tay.taysecurity.android.ui.home.extra.hadware.StatusItemCard
import com.tay.taysecurity.android.ui.home.service.SecurityDetectorService
import com.tay.taysecurity.android.ui.home.service.updateSecurityDetectorService
import kotlinx.coroutines.delay

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun NetworkDetectorScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(SecurityDetectorService.PREFS_NAME, Context.MODE_PRIVATE) }
    var isBackgroundDetectorEnabled by remember {
        mutableStateOf(prefs.getBoolean(SecurityDetectorService.KEY_JAMMING_ENABLED, false))
    }

    var isSignalAnomalous by remember { mutableStateOf(false) }

    fun onDetectorToggle(enabled: Boolean) {
        isBackgroundDetectorEnabled = enabled
        prefs.edit().putBoolean(SecurityDetectorService.KEY_JAMMING_ENABLED, enabled).apply()
        updateSecurityDetectorService(context)
    }

    LaunchedEffect(Unit) {
        while (true) {
            val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val isNoCellService = try {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                    @Suppress("MissingPermission")
                    val serviceState = telephonyManager?.serviceState?.state
                    (serviceState == ServiceState.STATE_OUT_OF_SERVICE) || (serviceState == ServiceState.STATE_EMERGENCY_ONLY)
                } else {
                    false
                }
            } catch (_: Exception) {
                false
            }

            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNet = connectivityManager?.activeNetwork
            val caps = activeNet?.let { connectivityManager.getNetworkCapabilities(it) }

            val hasAnyNetwork = caps != null && (
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            )

            isSignalAnomalous = isNoCellService && !hasAnyNetwork

            delay(1500)
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Detector de Inhibidores y Red",
                openClick = onBack
            )
        }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Control del Detector en Segundo Plano",
                    color = Color.Magenta,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            item {
                DetectorControlCard(
                    title = "Monitoreo en Segundo Plano",
                    description = "Mantiene un servicio continuo observando la estabilidad de las señales. Envía una alerta si detecta caídas bruscas o bloqueo de red aun con la app cerrada.",
                    isChecked = isBackgroundDetectorEnabled,
                    onCheckedChange = { onDetectorToggle(it) },
                    icon = Icons.Default.CellTower
                )
            }

            item {
                Text(
                    text = "Estado de Red e Inhibición en Tiempo Real",
                    color = Color.Magenta,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            item {
                StatusItemCard(
                    title = "Diagnóstico de Inhibición (Jamming)",
                    statusText = if (isSignalAnomalous) "¡Anomalía / Sin Señal!" else "Señal Estable (Seguro)",
                    isGood = !isSignalAnomalous,
                    description = if (isSignalAnomalous)
                        "Se ha detectado una pérdida total y simultánea de red. Podría tratarse de un inhibidor de frecuencia o zona sin cobertura."
                    else
                        "Las señales celulares y de red operan con normalidad sin interferencias inusuales detectadas.",
                    icon = Icons.Default.NetworkCheck
                )
            }

            item {
                Text(
                    text = "Información sobre Inhibidores de Señal",
                    color = Color.Magenta,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            item {
                InfoGuideCard(
                    title = "¿Cómo funciona un inhibidor?",
                    description = "Un inhibidor (Jammer) emite ruido de alta potencia en las frecuencias de radio (4G, 5G, Wi-Fi, GPS) para bloquear la comunicación entre el celular y la antena.",
                    icon = Icons.Default.Info
                )
            }

            item {
                InfoGuideCard(
                    title = "¿Cómo te protege esta aplicación?",
                    description = "El detector analiza patrones de desconexión simultánea e instantánea. Al confirmarlo, el servicio en segundo plano emite una alerta sonora e intensiva de seguridad.",
                    icon = Icons.Default.Security
                )
            }
        }
    }
}

@Composable
fun InfoGuideCard(
    title: String,
    description: String,
    icon: ImageVector
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        backgroundColor = Color(0xFF181818),
        border = BorderStroke(1.dp, Color(0xFF333333)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.Magenta,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = description,
                color = Color.LightGray,
                fontSize = 12.sp
            )
        }
    }
}
