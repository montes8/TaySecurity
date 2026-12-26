package com.tay.taysecurity.android.ui.home.extra.config

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.tay.taysecurity.android.component.TayCardItemNext
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.component.navigation.DestinationsMain

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun DetectorsListScreen(
    navController: NavHostController,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopBarBack(
                title = "Configuración de Detectores",
                openClick = onBack
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Detectores de Seguridad Disponibles",
                color = Color.Black,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            TayCardItemNext(
                text = "Detector de Inhibidores y Red",
                subText = "Monitorea en segundo plano la estabilidad de señal e inhibidores de frecuencia."
            ) {
                navController.navigate(DestinationsMain.NetworkDetectorScreen)
            }

            TayCardItemNext(
                text = "Detector de Redes Wi-Fi Inseguras",
                subText = "Monitorea conexiones Wi-Fi abiertas o duplicadas para prevenir ataques Man-in-the-Middle."
            ) {
                navController.navigate(DestinationsMain.WifiDetectorScreen)
            }

            TayCardItemNext(
                text = "Detector de Cámara en Segundo Plano",
                subText = "Notifica si alguna aplicación intenta activar la cámara del dispositivo en segundo plano."
            ) {
                navController.navigate(DestinationsMain.CameraDetectorScreen)
            }

            TayCardItemNext(
                text = "Detector de Cambio / Extracción de SIM",
                subText = "Notifica de inmediato si la tarjeta SIM es extraída o alterada (Protección Anti SIM-Swapping)."
            ) {
                navController.navigate(DestinationsMain.SimDetectorScreen)
            }

            TayCardItemNext(
                text = "Detector de Ubicación Falsa (Fake GPS)",
                subText = "Identifica si existen aplicaciones simulando la ubicación geográfica del teléfono."
            ) {
                navController.navigate(DestinationsMain.FakeGpsDetectorScreen)
            }

            TayCardItemNext(
                text = "Detector de Abuso de Overlays y Accesibilidad",
                subText = "Identifica apps con permisos para sobreponer pantallas falsas sobre aplicaciones bancarias."
            ) {
                navController.navigate(DestinationsMain.OverlayDetectorScreen)
            }

            TayCardItemNext(
                text = "Detector de Rastreadores Bluetooth (AirTags)",
                subText = "Escanea balizas Bluetooth para alertarte si hay dispositivos de rastreo ocultos cercanos."
            ) {
                navController.navigate(DestinationsMain.BleTrackerDetectorScreen)
            }
        }
    }
}
