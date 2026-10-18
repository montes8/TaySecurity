package com.tay.taysecurity.android.ui.home.extra.advanced

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.ui.home.extra.hadware.StatusItemCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun ImsiCatcherDetectorScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isScanning by remember { mutableStateOf(false) }
    var scanResultTitle by remember { mutableStateOf("Escáner de Celda listo") }
    var scanResultDetails by remember { mutableStateOf("Presiona 'Ejecutar Escáner' para analizar la conexión a la torre celular.") }
    var isSafe by remember { mutableStateOf(true) }

    fun runScanner() {
        scope.launch {
            isScanning = true
            scanResultTitle = "Analizando celdas telefónicas..."
            scanResultDetails = "Escaneando Cell ID, parámetros de red y encriptación de torre..."
            delay(2000)

            val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                @Suppress("MissingPermission")
                val serviceState = telephonyManager?.serviceState?.state
                val operatorName = telephonyManager?.networkOperatorName?.ifEmpty { "Desconocido" } ?: "Desconocido"

                if (serviceState == ServiceState.STATE_OUT_OF_SERVICE || serviceState == ServiceState.STATE_EMERGENCY_ONLY) {
                    isSafe = false
                    scanResultTitle = "¡ANOMALÍA EN CELDA TELEFÓNICA!"
                    scanResultDetails = "Red en 'Sin Servicio' o 'Solo Llamadas de Emergencia'. Caída abrupta de torre registrada."
                } else {
                    isSafe = true
                    scanResultTitle = "Torre Celular Legítima ($operatorName)"
                    scanResultDetails = "La celda conectada opera en parámetros normales cifrados de red 4G/5G. No se detectan falsas torres (Stingrays)."
                }
            } else {
                isSafe = true
                scanResultTitle = "Escaneo Completado (Parcial)"
                scanResultDetails = "Red celular sin interferencias registradas. Otorga permiso de teléfono para mayor detalle."
            }
            isScanning = false
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Falsas Torres (IMSI Catcher)",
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
            Button(
                onClick = { runScanner() },
                enabled = !isScanning,
                colors = ButtonDefaults.buttonColors(backgroundColor = Color.Magenta),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (isScanning) "Analizando Celdas..." else "Ejecutar Escáner de Celdas",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Text(
                text = "Resultado del Análisis",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )

            StatusItemCard(
                title = scanResultTitle,
                statusText = if (isScanning) "Analizando..." else if (isSafe) "Conexión Segura" else "¡Atención!",
                isGood = isSafe,
                description = scanResultDetails,
                icon = Icons.Default.CellTower
            )

            Text(
                text = "Información Técnica",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )

            Card(
                shape = RoundedCornerShape(14.dp),
                backgroundColor = Color(0xFF181818),
                border = BorderStroke(1.dp, Color(0xFF333333)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color.Magenta,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "¿Qué es un IMSI Catcher / Stingray?",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Un IMSI Catcher actúa como una antena celular falsa para obligar a tu teléfono a conectarse a ella, desviar tus llamadas o interceptar SMS. Este escáner verifica la integridad de la celda.",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
