package com.tay.taysecurity.android.ui.home.extra.advanced.custom.app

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.ui.home.extra.advanced.custom.ApkAnalysis
import com.tay.taysecurity.android.ui.home.extra.advanced.custom.Obfuscation
import com.tay.taysecurity.android.ui.home.extra.advanced.custom.ReactNativeCode
import com.tay.taysecurity.android.ui.home.extra.advanced.custom.analyzeApk
import com.tay.taysecurity.android.ui.home.extra.advanced.detector.HeaderDescriptionCard
import com.tay.taysecurity.android.ui.home.extra.hadware.StatusItemCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun SingleAppAnalyzerDetailScreen(
    packageName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var isAnalyzing by remember { mutableStateOf(true) }
    var scanProgress by remember { mutableStateOf(0.10f) }
    var scanResultTitle by remember { mutableStateOf("Iniciando análisis...") }
    var scanResultDetails by remember { mutableStateOf("Obteniendo información del paquete y permisos...") }
    var resultInfo by remember { mutableStateOf<AppVulnerabilityInfo?>(null) }
    var apkAnalysis by remember { mutableStateOf<ApkAnalysis?>(null) }

    LaunchedEffect(packageName) {
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            try {
                withContext(Dispatchers.Main) {
                    scanProgress = 0.15f
                    scanResultTitle = "Cargando metadatos..."
                    scanResultDetails = "Obteniendo información del paquete y permisos de $packageName..."
                }
                delay(300)

                @Suppress("DEPRECATION")
                val pkg = pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS or PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or PackageManager.GET_META_DATA)
                val appInfo = pkg.applicationInfo
                if (appInfo != null) {
                    val appLabel = appInfo.loadLabel(pm).toString()

                    withContext(Dispatchers.Main) {
                        scanProgress = 0.35f
                        scanResultTitle = "Inspeccionando firmas..."
                        scanResultDetails = "Verificando firmas digitales y llaves de desarrollo de $appLabel..."
                    }
                    delay(300)

                    val vulnerabilities = mutableListOf<String>()
                    var highestRisk = RiskLevel.LOW

                    withContext(Dispatchers.Main) {
                        scanProgress = 0.60f
                        scanResultTitle = "Analizando código APK..."
                        scanResultDetails = "Inspeccionando Play Integrity, SSL Pinning, ofuscación R8, debug logs y bases de datos..."
                    }

                    val analysis = analyzeApk(appInfo, pm, packageName)
                    for (finding in analysis.findings) {
                        vulnerabilities.add(finding.first)
                        if (finding.second == RiskLevel.HIGH) {
                            highestRisk = RiskLevel.HIGH
                        } else if (finding.second == RiskLevel.MEDIUM && highestRisk != RiskLevel.HIGH) {
                            highestRisk = RiskLevel.MEDIUM
                        }
                    }

                    withContext(Dispatchers.Main) {
                        scanProgress = 0.85f
                        scanResultTitle = "Comprobando configuraciones..."
                        scanResultDetails = "Verificando FLAG_DEBUGGABLE y tráfico HTTP sin cifrar..."
                    }
                    delay(300)

                    if ((appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                        vulnerabilities.add("Modo Depuración Activo (FLAG_DEBUGGABLE): Permite conectar depuradores e inspeccionar memoria RAM.")
                        highestRisk = RiskLevel.HIGH
                    }

                    if ((appInfo.flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC) != 0) {
                        vulnerabilities.add("Tráfico HTTP sin Cifrar Permitido (Cleartext Traffic): Permite enviar datos web sin HTTPS.")
                        if (highestRisk != RiskLevel.HIGH) highestRisk = RiskLevel.MEDIUM
                    }

                    if (appInfo.targetSdkVersion < 29) {
                        vulnerabilities.add("Target SDK Desactualizado (API ${appInfo.targetSdkVersion}): No cuenta con las protecciones de aislamiento moderno de Android.")
                        if (highestRisk != RiskLevel.HIGH) highestRisk = RiskLevel.MEDIUM
                    }

                    if ((appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0 && appInfo.targetSdkVersion < 31) {
                        vulnerabilities.add("Copia de Seguridad ADB Permitida (FLAG_ALLOW_BACKUP): Configuración estándar de Android para respaldos.")
                    }

                    val info = AppVulnerabilityInfo(
                        appName = appLabel,
                        packageName = packageName,
                        riskLevel = if (vulnerabilities.isEmpty()) RiskLevel.LOW else highestRisk,
                        vulnerabilities = if (vulnerabilities.isEmpty()) listOf("Sin vulnerabilidades detectadas en esta aplicación.") else vulnerabilities,
                        isSystemApp = false
                    )

                    withContext(Dispatchers.Main) {
                        scanProgress = 1.0f
                        resultInfo = info
                        apkAnalysis = analysis
                        if (info.riskLevel != RiskLevel.LOW) {
                            scanResultTitle = "¡Vulnerabilidades Detectadas!"
                            scanResultDetails = "Se encontraron fallos de seguridad o malas configuraciones en $appLabel."
                        } else {
                            scanResultTitle = "Sin Fallos Importantes"
                            scanResultDetails = "No se encontraron fallos de riesgo medio o alto en el análisis del APK de $appLabel."
                        }
                        isAnalyzing = false
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        scanResultTitle = "Error"
                        scanResultDetails = "No se pudo obtener información de la aplicación."
                        isAnalyzing = false
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    scanResultTitle = "Error al analizar"
                    scanResultDetails = "Ocurrió un problema durante el escaneo: ${e.message}"
                    isAnalyzing = false
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Análisis Individual de App",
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
                title = "Auditoría en Progreso / Resultado",
                description = "Análisis profundo en tiempo real de la APK seleccionada (Play Integrity, SSL Pinning, Ofuscación, Firmas y Cifrado)."
            )

            StatusItemCard(
                title = scanResultTitle,
                statusText = if (isAnalyzing) "Analizando..." else resultInfo?.riskLevel?.label() ?: "No analizada",
                isGood = isAnalyzing || resultInfo?.riskLevel == RiskLevel.LOW,
                description = scanResultDetails,
                icon = Icons.Default.BugReport
            )

            if (isAnalyzing) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    backgroundColor = Color(0xFF161618),
                    border = BorderStroke(1.dp, Color(0xFF1E88E5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Analizando archivo APK...",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "${(scanProgress * 100).toInt()}%",
                                color = Color(0xFF1E88E5),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        LinearProgressIndicator(
                            progress = scanProgress,
                            color = Color(0xFF1E88E5),
                            backgroundColor = Color(0xFF222225),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }
            } else if (resultInfo != null) {
                val app = resultInfo!!
                val cardBg = when (app.riskLevel) {
                    RiskLevel.HIGH -> Color(0xFF231212)
                    RiskLevel.MEDIUM -> Color(0xFF231B12)
                    RiskLevel.LOW -> Color(0xFF1B2312)
                }
                val borderColor = when (app.riskLevel) {
                    RiskLevel.HIGH -> Color(0xFFC62828)
                    RiskLevel.MEDIUM -> Color(0xFFEF6C00)
                    RiskLevel.LOW -> Color(0xFF2E7D32)
                }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    backgroundColor = cardBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = app.appName,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                backgroundColor = borderColor
                            ) {
                                Text(
                                    text = app.riskLevel.label(),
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
                        apkAnalysis?.let { analysis ->
                            Text(
                                text = "Tecnología: ${analysis.technology ?: "No se pudo comprobar"}",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Medidas de Seguridad:",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            SecurityMeasureRow("Play Integrity", analysis.playIntegrity)
                            SecurityMeasureRow("SSL Pinning", analysis.sslPinning)
                            SecurityMeasureRow(
                                name = "Ofuscación",
                                detected = analysis.obfuscation?.let { it == Obfuscation.FULL },
                                label = analysis.obfuscationLabel()
                            )
                            analysis.reactNativeCode?.let { code ->
                                val isHermes = code == ReactNativeCode.HERMES
                                SecurityMeasureRow(
                                    name = "Código React Native",
                                    detected = isHermes,
                                    label = if (isHermes) "Compilado con Hermes" else "JavaScript legible"
                                )
                            }
                            if (analysis.accessSummary.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Puede acceder a:",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = analysis.accessSummary.joinToString(", "),
                                    color = Color.Gray,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Informe de Seguridad:",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        app.vulnerabilities.forEach { vuln ->
                            Text(
                                text = "• $vuln",
                                color = Color.LightGray,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun RiskLevel.label(): String = when (this) {
    RiskLevel.HIGH -> "Riesgo Alto"
    RiskLevel.MEDIUM -> "Riesgo Medio"
    RiskLevel.LOW -> "Riesgo Bajo"
}

private fun ApkAnalysis.obfuscationLabel(): String? {
    val pct = obfuscatedPercent?.let { "$it%" }
    return when (obfuscation) {
        Obfuscation.FULL -> listOfNotNull("Detectado", obfuscationTool, pct).joinToString(" · ")
        Obfuscation.PARTIAL -> listOfNotNull("Parcial", obfuscationTool, pct).joinToString(" · ")
        Obfuscation.NONE -> obfuscationTool?.let { "$it activo, nombres legibles" }
        null -> null
    }
}

@Composable
private fun SecurityMeasureRow(name: String, detected: Boolean?, label: String? = null) {
    val (defaultText, color) = when (detected) {
        true -> "Detectado" to Color(0xFF66BB6A)
        false -> "No detectado" to Color(0xFFFFA726)
        null -> "No se pudo comprobar" to Color.Gray
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = name, color = Color.LightGray, fontSize = 12.sp)
        Text(text = label ?: defaultText, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
