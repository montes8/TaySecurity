package com.tay.taysecurity.android.ui.home.extra.advanced.detector

import android.annotation.SuppressLint
import android.content.pm.ApplicationInfo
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
import androidx.compose.material.icons.filled.Warning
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

data class SuspiciousAppInfo(
    val appName: String,
    val packageName: String,
    val reason: String,
    val isSystemApp: Boolean
)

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
    var detectedAppsList by remember { mutableStateOf<List<SuspiciousAppInfo>>(emptyList()) }

    fun runScanner() {
        scope.launch {
            isScanning = true
            detectedAppsList = emptyList()
            scanResultTitle = "Analizando aplicaciones instaladas..."
            scanResultDetails = "Comprobando combinaciones de permisos peligrosos (SMS + Internet + Overlay)..."
            delay(2000)

            val pm = context.packageManager
            @Suppress("DEPRECATION")
            val packages = pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
            val suspiciousApps = mutableListOf<SuspiciousAppInfo>()

            for (pkg in packages) {
                val requestedPermissions = pkg.requestedPermissions ?: continue
                val hasSms = requestedPermissions.any { it.contains("SMS", ignoreCase = true) }
                val hasOverlay = requestedPermissions.any { it.contains("SYSTEM_ALERT_WINDOW", ignoreCase = true) }
                val hasAccessibility = requestedPermissions.any { it.contains("BIND_ACCESSIBILITY_SERVICE", ignoreCase = true) }

                if ((hasSms && hasOverlay) || (hasAccessibility && hasOverlay)) {
                    val appLabel = pkg.applicationInfo?.loadLabel(pm)?.toString() ?: pkg.packageName
                    val reason = if (hasSms) {
                        "Permisos: Lectura de SMS + Pantalla Sobrepuesta (Overlay)"
                    } else {
                        "Permisos: Servicio de Accesibilidad + Pantalla Sobrepuesta"
                    }
                    val flags = pkg.applicationInfo?.flags ?: 0
                    val isSystem = (flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0

                    suspiciousApps.add(SuspiciousAppInfo(appLabel, pkg.packageName, reason, isSystem))
                }
            }

            detectedAppsList = suspiciousApps

            if (suspiciousApps.isNotEmpty()) {
                isSafe = false
                scanResultTitle = "¡${suspiciousApps.size} APPS SOSPECHOSAS ENCONTRADAS!"
                scanResultDetails = "Se encontraron ${suspiciousApps.size} aplicaciones combinando permisos de alto riesgo (SMS/Accesibilidad + Overlay). Revisa el listado a continuación."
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
            HeaderDescriptionCard(
                title = "¿Qué hace este detector?",
                description = "Analiza las aplicaciones instaladas evaluando combinaciones peligrosas de permisos (SMS, Accesibilidad, Overlays) utilizadas por troyanos bancarios."
            )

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
                modifier = Modifier.padding(top = 4.dp)
            )

            StatusItemCard(
                title = scanResultTitle,
                statusText = if (isScanning) "Analizando..." else if (isSafe) "Sin Riesgos" else "¡Atención!",
                isGood = isSafe,
                description = scanResultDetails,
                icon = Icons.Default.Apps
            )

            if (detectedAppsList.isNotEmpty()) {
                Text(
                    text = "Aplicaciones Sospechosas Detectadas (${detectedAppsList.size})",
                    color = Color.Magenta,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )

                detectedAppsList.forEach { app ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        backgroundColor = Color(0xFF1E1212),
                        border = BorderStroke(1.dp, Color(0xFFC62828)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = Color(0xFFFF5252),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = app.appName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }

                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    backgroundColor = if (app.isSystemApp) Color(0xFF0288D1) else Color(0xFFE65100)
                                ) {
                                    Text(
                                        text = if (app.isSystemApp) "Sistema" else "Usuario",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Paquete: ${app.packageName}",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = app.reason,
                                color = Color(0xFFFF8A80),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
