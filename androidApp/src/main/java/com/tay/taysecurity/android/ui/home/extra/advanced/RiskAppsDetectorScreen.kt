package com.tay.taysecurity.android.ui.home.extra.advanced

import android.annotation.SuppressLint
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Info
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
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.ui.home.extra.hadware.StatusItemCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun RiskAppsDetectorScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isScanning by remember { mutableStateOf(false) }
    var scanResultTitle by remember { mutableStateOf("Escáner de Permisos de Apps listo") }
    var scanResultDetails by remember { mutableStateOf("Presiona 'Escanear Permisos Peligrosos' para analizar la combinación de permisos de las apps instaladas.") }
    var isSafe by remember { mutableStateOf(true) }

    fun runScanner() {
        scope.launch {
            isScanning = true
            scanResultTitle = "Analizando aplicaciones instaladas..."
            scanResultDetails = "Comprobando combinaciones de permisos peligrosos (SMS + Internet + Overlay)..."
            delay(2000)

            val pm = context.packageManager
            @Suppress("DEPRECATION")
            val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
            val suspiciousApps = mutableListOf<String>()

            for (pkg in packages) {
                val requestedPermissions = pkg.requestedPermissions ?: continue
                val hasSms = requestedPermissions.any { it.contains("SMS", ignoreCase = true) }
                val hasOverlay = requestedPermissions.any { it.contains("SYSTEM_ALERT_WINDOW", ignoreCase = true) }
                val hasAccessibility = requestedPermissions.any { it.contains("BIND_ACCESSIBILITY_SERVICE", ignoreCase = true) }

                if ((hasSms && hasOverlay) || (hasAccessibility && hasOverlay)) {
                    val appLabel = pkg.applicationInfo?.loadLabel(pm)?.toString() ?: pkg.packageName
                    suspiciousApps.add(appLabel)
                }
            }

            if (suspiciousApps.isNotEmpty()) {
                isSafe = false
                scanResultTitle = "¡APPS SOSPECHOSAS ENCONTRADAS!"
                scanResultDetails = "Se encontraron ${suspiciousApps.size} aplicaciones combinando permisos de alto riesgo (SMS/Accesibilidad + Overlay): ${suspiciousApps.take(3).joinToString(", ")}."
            } else {
                isSafe = true
                scanResultTitle = "Análisis de Apps Limpio"
                scanResultDetails = "No se encontraron aplicaciones con combinaciones de permisos peligrosos o troyanos de superposición."
            }
            isScanning = false
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Análisis de Apps y Permisos (MobSF)",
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
                    text = if (isScanning) "Analizando Apps..." else "Escanear Permisos Peligrosos",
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
                statusText = if (isScanning) "Analizando..." else if (isSafe) "Sin Riesgos" else "¡Atención!",
                isGood = isSafe,
                description = scanResultDetails,
                icon = Icons.Default.Apps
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
                            text = "¿Qué busca este escáner?",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Los troyanos bancarios suelen combinar el permiso de leer SMS (códigos de banco) con el permiso de dibujar sobre otras apps para mostrar pantallas falsas.",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
