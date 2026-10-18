package com.tay.taysecurity.android.ui.home.extra.advanced.custom

import android.annotation.SuppressLint
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.ui.home.extra.advanced.detector.HeaderDescriptionCard
import com.tay.taysecurity.android.ui.home.extra.advanced.custom.app.RiskLevel
import java.io.File
import java.io.InputStream
import java.util.zip.ZipFile

data class TargetAppItem(
    val appName: String,
    val packageName: String,
    val appInfo: ApplicationInfo
)

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun CustomAppAnalyzerScreen(
    onBack: () -> Unit,
    onAppSelected: (String) -> Unit,
    viewModel: CustomAppAnalyzerViewModel = hiltViewModel()
) {
    val installedAppsList by viewModel.installedApps.collectAsState()
    val isLoadingApps by viewModel.isLoading.collectAsState()

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Analizador Personalizado",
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
                title = "¿Cómo funciona?",
                description = "Selecciona individualmente cualquier aplicación instalada para auditar su código APK en su vista dedicada (SSL Pinning, Ofuscación, Debug Logs, Firmas y Permisos)."
            )

            Text(
                text = if (isLoadingApps) "Cargando aplicaciones..." else "Aplicaciones Instaladas (${installedAppsList.size})",
                color = Color(0xFF1E88E5),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (isLoadingApps) {
                Text(
                    text = "Obteniendo lista de aplicaciones...",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else if (installedAppsList.isEmpty()) {
                Text(
                    text = "No se encontraron aplicaciones instaladas.",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                installedAppsList.forEach { appItem ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF222225), RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = appItem.appName,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = appItem.packageName,
                                color = Color.Gray,
                                fontSize = 10.sp
                            )
                        }

                        Button(
                            onClick = { onAppSelected(appItem.packageName) },
                            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF1E88E5)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(
                                text = "Analizar",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun inspectApkZipAndSignaturesInternal(
    appInfo: ApplicationInfo,
    pm: PackageManager,
    packageName: String
): List<Pair<String, RiskLevel>> {
    val findings = mutableListOf<Pair<String, RiskLevel>>()

    try {
        @Suppress("DEPRECATION")
        val pkgInfo = pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
        val signatures = pkgInfo.signatures
        if (signatures != null) {
            for (sig in signatures) {
                if (sig.toCharsString().contains("Android Debug", ignoreCase = true)) {
                    findings.add(Pair("Firma con Llave de Desarrollo (Android Debug): La APK fue firmada con una llave de prueba en producción.", RiskLevel.HIGH))
                    break
                }
            }
        }
    } catch (_: Exception) {}

    try {
        val apkFile = File(appInfo.sourceDir)
        if (apkFile.exists()) {
            ZipFile(apkFile).use { zip ->
                var hasDb = false
                var hasKeys = false

                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val name = entry.name.lowercase()

                    if (name.endsWith(".db") || name.endsWith(".sqlite")) {
                        hasDb = true
                    }
                    if (name.endsWith(".pem") || name.endsWith(".key") || name.endsWith(".p12") || name.endsWith(".jks")) {
                        hasKeys = true
                    }
                }

                if (hasDb) {
                    findings.add(Pair("Base de Datos Embebida en la APK (.db/.sqlite): Fuga de datos estáticos en el binario.", RiskLevel.MEDIUM))
                }
                if (hasKeys) {
                    findings.add(Pair("Llaves Privadas / Certificados Embebidos en la APK (.pem/.key/.jks): Exposición de llaves criptográficas.", RiskLevel.HIGH))
                }

                val hasSslPinning = detectSslPinningInZipInternal(zip)
                if (!hasSslPinning) {
                    findings.add(Pair("Sin SSL Certificate Pinning Programático: La app no tiene configurado ni activo un pinning de certificados SSL en su cliente de red (OkHttp CertificatePinner con huellas sha256/, TrustKit, X509TrustManager o NDK).", RiskLevel.MEDIUM))
                }

                val hasActiveDebugLogs = detectActiveDebugLogsInZipInternal(zip)
                if (hasActiveDebugLogs) {
                    findings.add(Pair("Logs de Depuración Activos en Producción (Log.d / Log.v): La APK mantiene activas llamadas a Logcat que pueden exponer datos sensibles de la app.", RiskLevel.LOW))
                }

                val obfuscationFinding = detectLackOfObfuscationInZipInternal(zip, pm, packageName)
                if (obfuscationFinding != null) {
                    findings.add(Pair(obfuscationFinding, RiskLevel.MEDIUM))
                }
            }
        }
    } catch (_: Exception) {}

    return findings
}

private const val CHUNK_SIZE_INTERNAL = 262144 // 256 KB
private const val OVERLAP_SIZE_INTERNAL = 1024

private fun readFullyInternal(stream: InputStream, buffer: ByteArray, offset: Int, length: Int): Int {
    var totalRead = 0
    while (totalRead < length) {
        val read = stream.read(buffer, offset + totalRead, length - totalRead)
        if (read <= 0) break
        totalRead += read
    }
    return totalRead
}

private fun detectSslPinningInZipInternal(zip: ZipFile): Boolean {
    val buffer = ByteArray(CHUNK_SIZE_INTERNAL)
    val sha256PinRegex = Regex("""sha256/[A-Za-z0-9+/=]{20,}""")
    val sha1PinRegex = Regex("""sha1/[A-Za-z0-9+/=]{20,}""")

    try {
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            val name = entry.name.lowercase()

            if (name.endsWith(".xml")) {
                if (name.contains("network_security_config") || name.contains("res/xml")) {
                    try {
                        zip.getInputStream(entry).use { stream ->
                            val read = readFullyInternal(stream, buffer, 0, buffer.size)
                            if (read > 0) {
                                val content = String(buffer, 0, read, Charsets.ISO_8859_1)
                                if ((content.contains("pin-set") || content.contains("pin digest")) &&
                                    (content.contains("SHA-256") || content.contains("sha256") || content.contains("digest"))
                                ) {
                                    return true
                                }
                            }
                        }
                    } catch (_: Exception) {}
                }
            }

            if (name.endsWith(".dex")) {
                try {
                    zip.getInputStream(entry).use { stream ->
                        var overlapBytes = 0
                        while (true) {
                            val readOffset = overlapBytes
                            val maxToRead = CHUNK_SIZE_INTERNAL - readOffset
                            val bytesRead = readFullyInternal(stream, buffer, readOffset, maxToRead)
                            if (bytesRead <= 0 && readOffset == 0) break

                            val totalBytes = readOffset + maxOf(0, bytesRead)
                            if (totalBytes == 0) break

                            val content = String(buffer, 0, totalBytes, Charsets.ISO_8859_1)

                            val hasHardcodedPinHash = sha256PinRegex.containsMatchIn(content) || sha1PinRegex.containsMatchIn(content)

                            val hasOkHttpPinner = (content.contains("okhttp3/CertificatePinner") || content.contains("CertificatePinner")) &&
                                    hasHardcodedPinHash

                            val hasCustomTrustManagerPinning = (content.contains("X509TrustManager") || content.contains("checkServerTrusted")) &&
                                    (content.contains("getPublicKey") || content.contains("getEncoded")) &&
                                    hasHardcodedPinHash

                            val hasTrustKit = content.contains("com/datatheorem/android/trustkit") || content.contains("TrustKit")
                            val hasFlutterPinning = content.contains("http_certificate_pinning") || content.contains("FlutterSslPinning") || content.contains("ssl_pinning_plugin")
                            val hasReactNativePinning = content.contains("react-native-ssl-pinning") || content.contains("PinningTrustManager")

                            if (hasOkHttpPinner || hasCustomTrustManagerPinning || hasTrustKit || hasFlutterPinning || hasReactNativePinning) {
                                return true
                            }

                            if (bytesRead < maxToRead) break
                            overlapBytes = minOf(totalBytes, OVERLAP_SIZE_INTERNAL)
                            System.arraycopy(buffer, totalBytes - overlapBytes, buffer, 0, overlapBytes)
                        }
                    }
                } catch (_: Exception) {}
            }

            if (name.endsWith(".so")) {
                if (name.contains("ssl_pinning") || name.contains("trustkit") || name.contains("cert_pinning")) {
                    return true
                }
            }
        }
    } catch (_: Exception) {}
    return false
}

private fun detectActiveDebugLogsInZipInternal(zip: ZipFile): Boolean {
    val buffer = ByteArray(CHUNK_SIZE_INTERNAL)
    try {
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            val name = entry.name.lowercase()

            if (name.endsWith(".dex")) {
                try {
                    zip.getInputStream(entry).use { stream ->
                        var overlapBytes = 0
                        while (true) {
                            val readOffset = overlapBytes
                            val maxToRead = CHUNK_SIZE_INTERNAL - readOffset
                            val bytesRead = readFullyInternal(stream, buffer, readOffset, maxToRead)
                            if (bytesRead <= 0 && readOffset == 0) break

                            val totalBytes = readOffset + maxOf(0, bytesRead)
                            if (totalBytes == 0) break

                            val content = String(buffer, 0, totalBytes, Charsets.ISO_8859_1)

                            if (content.contains("Landroid/util/Log;->d") ||
                                content.contains("Landroid/util/Log;->v") ||
                                content.contains("android/util/Log;->d") ||
                                content.contains("android/util/Log;->v")
                            ) {
                                return true
                            }

                            if (bytesRead < maxToRead) break
                            overlapBytes = minOf(totalBytes, OVERLAP_SIZE_INTERNAL)
                            System.arraycopy(buffer, totalBytes - overlapBytes, buffer, 0, overlapBytes)
                        }
                    }
                } catch (_: Exception) {}
            }
        }
    } catch (_: Exception) {}
    return false
}

private fun isGeneratedOrFrameworkClass(className: String, baseClassName: String): Boolean {
    if (baseClassName == "R" || baseClassName.startsWith("R$") || baseClassName == "BuildConfig" || baseClassName.startsWith("BuildConfig$")) {
        return true
    }
    if (className.contains("_HiltComponents") ||
        className.contains("_HiltModules") ||
        className.contains("_Hilt_") ||
        className.startsWith("Hilt_") ||
        className.startsWith("HiltWrapper_") ||
        className.endsWith("_Factory") ||
        className.endsWith("_MembersInjector") ||
        className.endsWith("_ProvideFactory") ||
        className.endsWith("_GeneratedInjector") ||
        className.startsWith("Dagger")
    ) {
        return true
    }
    if (className.endsWith("_Impl") || className.endsWith("Binding") || className.endsWith("BindingImpl")) {
        return true
    }
    return false
}

private fun detectLackOfObfuscationInZipInternal(zip: ZipFile, pm: PackageManager, packageName: String): String? {
    val buffer = ByteArray(CHUNK_SIZE_INTERNAL)
    val manifestClassNames = HashSet<String>()
    try {
        @Suppress("DEPRECATION")
        val pkgInfo = pm.getPackageInfo(
            packageName,
            PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS or PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.GET_DISABLED_COMPONENTS
        )
        pkgInfo.activities?.forEach { act ->
            manifestClassNames.add(act.name.substringAfterLast("."))
            if (act.targetActivity != null) {
                manifestClassNames.add(act.targetActivity.substringAfterLast("."))
            }
        }
        pkgInfo.services?.forEach { manifestClassNames.add(it.name.substringAfterLast(".")) }
        pkgInfo.receivers?.forEach { manifestClassNames.add(it.name.substringAfterLast(".")) }
        pkgInfo.providers?.forEach { manifestClassNames.add(it.name.substringAfterLast(".")) }
        val appClassName = pkgInfo.applicationInfo?.className
        if (appClassName != null) {
            manifestClassNames.add(appClassName.substringAfterLast("."))
        }
    } catch (_: Exception) {}

    val candidatePrefixes = HashSet<String>()
    val cleanPackageName = packageName
        .removeSuffix(".debug")
        .removeSuffix(".dev")
        .removeSuffix(".test")
        .removeSuffix(".staging")
        .removeSuffix(".beta")

    candidatePrefixes.add("L" + packageName.replace(".", "/") + "/")
    candidatePrefixes.add("L" + cleanPackageName.replace(".", "/") + "/")

    try {
        val entries = zip.entries()
        val totalClasses = HashSet<String>()
        val shortClasses = HashSet<String>()
        val longClasses = HashSet<String>()

        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            val name = entry.name.lowercase()

            if (name.endsWith(".dex")) {
                try {
                    zip.getInputStream(entry).use { stream ->
                        var overlapBytes = 0
                        var isFirstChunk = true

                        while (true) {
                            val readOffset = overlapBytes
                            val maxToRead = CHUNK_SIZE_INTERNAL - readOffset
                            val bytesRead = readFullyInternal(stream, buffer, readOffset, maxToRead)
                            if (bytesRead <= 0 && readOffset == 0) break

                            val totalBytes = readOffset + maxOf(0, bytesRead)
                            if (totalBytes == 0) break

                            val content = String(buffer, 0, totalBytes, Charsets.ISO_8859_1)

                            for (prefix in candidatePrefixes) {
                                val minStartIndex = if (isFirstChunk) 0 else (OVERLAP_SIZE_INTERNAL - 150)
                                var index = 0
                                while (true) {
                                    index = content.indexOf(prefix, index)
                                    if (index == -1) break

                                    if (index >= minStartIndex) {
                                        val endIndex = content.indexOf(";", index)
                                        if (endIndex != -1 && endIndex - index < 150) {
                                            val classPath = content.substring(index, endIndex)
                                            val className = classPath.substringAfterLast("/")
                                            val baseClassName = className.substringBefore("$")
                                            val isSkippedClass = isGeneratedOrFrameworkClass(className, baseClassName) ||
                                                    manifestClassNames.contains(className) ||
                                                    manifestClassNames.contains(baseClassName)

                                            if (!isSkippedClass) {
                                                totalClasses.add(classPath)
                                                if (baseClassName.length <= 2) {
                                                    shortClasses.add(classPath)
                                                } else {
                                                    longClasses.add(classPath)
                                                }
                                            }
                                        }
                                    }
                                    index += prefix.length
                                }
                            }

                            if (bytesRead < maxToRead) break
                            isFirstChunk = false
                            overlapBytes = minOf(totalBytes, OVERLAP_SIZE_INTERNAL)
                            System.arraycopy(buffer, totalBytes - overlapBytes, buffer, 0, overlapBytes)
                        }
                    }
                } catch (_: Exception) {}
            }
        }

        val total = totalClasses.size
        if (total >= 3) {
            val longCount = longClasses.size
            val ratio = longCount.toDouble() / total
            if (longCount >= 3 && ratio >= 0.5) {
                val sampleNames = longClasses.take(5).joinToString(", ") { it.substringAfterLast("/") }
                return "Código Sin Ofuscar (Ausencia de ProGuard / R8): La APK conserva los nombres de sus clases y componentes en texto plano (${longCount} clases identificadas: $sampleNames...), facilitando la ingeniería inversa."
            }
        }
    } catch (_: Exception) {}
    return null
}
