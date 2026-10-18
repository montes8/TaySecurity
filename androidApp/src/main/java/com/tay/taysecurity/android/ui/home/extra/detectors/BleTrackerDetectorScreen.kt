package com.tay.taysecurity.android.ui.home.extra.detectors

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.Context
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
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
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
fun BleTrackerDetectorScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(SecurityDetectorService.PREFS_NAME, Context.MODE_PRIVATE) }
    var isBleDetectorEnabled by remember {
        mutableStateOf(prefs.getBoolean(SecurityDetectorService.KEY_BLE_ENABLED, false))
    }

    var isBluetoothActive by remember { mutableStateOf(false) }

    fun onDetectorToggle(enabled: Boolean) {
        isBleDetectorEnabled = enabled
        prefs.edit().putBoolean(SecurityDetectorService.KEY_BLE_ENABLED, enabled).apply()
        updateSecurityDetectorService(context)
    }

    LaunchedEffect(Unit) {
        while (true) {
            @Suppress("DEPRECATION")
            val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
            isBluetoothActive = bluetoothAdapter?.isEnabled == true
            delay(2000)
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Detector de Rastreadores Bluetooth (AirTags)",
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
                title = "Escaneo de Rastreadores BLE en Segundo Plano",
                description = "Escanea balizas Bluetooth cercanas para alertarte si hay un dispositivo de rastreo no identificado (ej. AirTag) moviéndose contigo.",
                isChecked = isBleDetectorEnabled,
                onCheckedChange = { onDetectorToggle(it) },
                icon = Icons.Default.Bluetooth
            )

            Text(
                text = "Estado del Adaptador Bluetooth BLE",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            StatusItemCard(
                title = "Escáner Bluetooth LE",
                statusText = if (isBluetoothActive) "Escáner Listo (Seguro)" else "Bluetooth Apagado",
                isGood = isBluetoothActive,
                description = if (isBluetoothActive)
                    "Adaptador Bluetooth activo permitiendo escaneo de balizas BLE de rastreo ocultas."
                else
                    "Enciende el Bluetooth para permitir el escaneo de rastreadores BLE desconocidos.",
                icon = Icons.Default.Security
            )

            Text(
                text = "Información sobre Rastreadores Ocultos",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            InfoGuideCard(
                title = "¿Qué es un rastreador BLE oculto?",
                description = "Dispositivos pequeños (AirTags, SmartTags) colocados en pertenencias o vehículos para rastrear la posición geográfica de una persona sin su consentimiento.",
                icon = Icons.Default.Info
            )
        }
    }
}
