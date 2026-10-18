package com.tay.taysecurity.android.ui.home.extra.advanced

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
fun AdvancedDetectorsListScreen(
    navController: NavHostController,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopBarBack(
                title = "Detectores Avanzados (Hacking Ético)",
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
                text = "Escáneres de Seguridad de Nivel Avanzado",
                color = Color.Black,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            TayCardItemNext(
                text = "Detector de Falsas Torres Celulares (IMSI Catcher)",
                subText = "Escanea parámetros de celdas celulares para detectar falsas torres y desvíos."
            ) {
                navController.navigate(DestinationsMain.ImsiCatcherDetectorScreen)
            }

            TayCardItemNext(
                text = "Detector de Certificados Raíz y Proxies (MitM)",
                subText = "Detecta certificados CA falsos o proxies de intercepción de tráfico HTTPS."
            ) {
                navController.navigate(DestinationsMain.SslProxyDetectorScreen)
            }

            TayCardItemNext(
                text = "Escáner de Puertos Abiertos (Anti-Backdoor)",
                subText = "Escanea puertos de red en el teléfono para identificar conexiones o troyanos locales."
            ) {
                navController.navigate(DestinationsMain.PortScannerDetectorScreen)
            }

            TayCardItemNext(
                text = "Auditoría de Teclados Activos (Anti-Keylogger)",
                subText = "Verifica si el teclado activo es oficial o un teclado no verificado recopilando datos."
            ) {
                navController.navigate(DestinationsMain.KeyboardDetectorScreen)
            }

            TayCardItemNext(
                text = "Detección de Inyección en Memoria (Frida / Xposed)",
                subText = "Inspecciona la memoria RAM en busca de herramientas de inyección en tiempo real."
            ) {
                navController.navigate(DestinationsMain.FridaDetectorScreen)
            }

            TayCardItemNext(
                text = "Escáner de Apps con Permisos de Alto Riesgo",
                subText = "Identifica aplicaciones instaladas con combinaciones peligrosas de permisos."
            ) {
                navController.navigate(DestinationsMain.RiskAppsDetectorScreen)
            }
        }
    }
}
