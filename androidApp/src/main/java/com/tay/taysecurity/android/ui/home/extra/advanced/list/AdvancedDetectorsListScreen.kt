package com.tay.taysecurity.android.ui.home.extra.advanced.list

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
                title = "Detectores Avanzados(HÉ)",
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Escáneres de Seguridad de Nivel Avanzado",
                color = Color.Black,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            TayCardItemNext(
                text = "Detector de Falsas Torres Celulares (IMSI Catcher)"
            ) {
                navController.navigate(DestinationsMain.ImsiCatcherDetectorScreen)
            }

            TayCardItemNext(
                text = "Detector de Certificados Raíz y Proxies (MitM)"
            ) {
                navController.navigate(DestinationsMain.SslProxyDetectorScreen)
            }

            TayCardItemNext(
                text = "Escáner de Puertos Abiertos (Anti-Backdoor)"
            ) {
                navController.navigate(DestinationsMain.PortScannerDetectorScreen)
            }

            TayCardItemNext(
                text = "Localizador de IP (Geolocalización)"
            ) {
                navController.navigate(DestinationsMain.IpLocatorScreen)
            }

            TayCardItemNext(
                text = "Triangulación de IPs (Mapa con líneas)"
            ) {
                navController.navigate(DestinationsMain.MultiIpScreen)
            }

            TayCardItemNext(
                text = "Auditoría de Teclados Activos (Anti-Keylogger)"
            ) {
                navController.navigate(DestinationsMain.KeyboardDetectorScreen)
            }

            TayCardItemNext(
                text = "Detección de Inyección en Memoria (Frida / Xposed)"
            ) {
                navController.navigate(DestinationsMain.FridaDetectorScreen)
            }

            TayCardItemNext(
                text = "Escáner de Apps con Permisos de Alto Riesgo"
            ) {
                navController.navigate(DestinationsMain.RiskAppsDetectorScreen)
            }

            TayCardItemNext(
                text = "Auditoría de Vulnerabilidades de Apps (OWASP - Lote)"
            ) {
                navController.navigate(DestinationsMain.AppVulnerabilityScannerScreen)
            }

            TayCardItemNext(
                text = "Analizador Personalizado de Apps (Auditoría Individual)"
            ) {
                navController.navigate(DestinationsMain.CustomAppAnalyzerScreen)
            }
        }
    }
}
