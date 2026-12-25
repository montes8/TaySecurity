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
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.zip.ZipEntry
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
                description = "Selecciona individualmente cualquier aplicación instalada para auditar su código APK en su vista dedicada (Play Integrity, SSL Pinning, Ofuscación, Debug Logs y Firmas)."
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

/** Resultado del análisis de un APK. En las medidas, `null` significa que no se pudo comprobar. */
internal data class ApkAnalysis(
    val findings: List<Pair<String, RiskLevel>>,
    val accessSummary: List<String>,
    val technology: String?,
    val playIntegrity: Boolean?,
    val sslPinning: Boolean?,
    val obfuscation: Obfuscation?,
    val obfuscationTool: String?,
    val obfuscatedPercent: Int?,
    val reactNativeCode: ReactNativeCode?
)

/** PARTIAL: el APK está ofuscado, pero muchas clases propias de la app conservan su nombre. */
internal enum class Obfuscation { FULL, PARTIAL, NONE }

internal enum class ReactNativeCode { HERMES, PLAIN_JAVASCRIPT }

internal fun inspectApkZipAndSignaturesInternal(
    appInfo: ApplicationInfo,
    pm: PackageManager,
    packageName: String
): List<Pair<String, RiskLevel>> = try {
    analyzeApk(appInfo, pm, packageName).findings
} catch (_: Exception) {
    emptyList()
}

/** Lanza una excepción si el APK no se puede leer, para no confundir un fallo con una app segura. */
internal fun analyzeApk(appInfo: ApplicationInfo, pm: PackageManager, packageName: String): ApkAnalysis {
    val findings = mutableListOf<Pair<String, RiskLevel>>()

    if (isSignedWithDebugKey(pm, packageName)) {
        findings.add(Pair("Firma con Llave de Desarrollo (Android Debug): La APK fue firmada con una llave de prueba en producción.", RiskLevel.HIGH))
    }

    val evidence = ApkEvidence()
    val manifestClasses = getManifestClasses(pm, packageName)
    val ownPrefix = getOwnClassPrefix(packageName)
    // Las apps de Play Store se instalan divididas en varios APK (base + splits).
    val apkPaths = listOf(appInfo.sourceDir) + appInfo.splitSourceDirs.orEmpty()
    for (path in apkPaths) {
        ZipFile(File(path)).use { zip ->
            for (entry in zip.entries()) {
                try {
                    inspectEntry(zip, entry, ownPrefix, manifestClasses, evidence)
                } catch (_: Exception) {
                    evidence.hasUnreadableEntries = true
                }
            }
        }
    }

    if (evidence.hasDatabase) {
        findings.add(Pair("Base de Datos Embebida en la APK (.db/.sqlite): Fuga de datos estáticos en el binario.", RiskLevel.MEDIUM))
    }
    if (evidence.hasPrivateKey) {
        findings.add(Pair("Llave Privada Embebida en la APK (.pem/.key): Exposición de llaves criptográficas.", RiskLevel.HIGH))
    }
    if (evidence.hasKeyStore) {
        findings.add(Pair("Almacén de Llaves Embebido en la APK (.p12/.jks): Podría contener llaves privadas.", RiskLevel.MEDIUM))
    }
    if (evidence.callsDebugLog) {
        findings.add(Pair("Logs de Depuración en la APK (Log.d / Log.v): Hay llamadas a Logcat, de la app o de sus librerías, que podrían exponer datos.", RiskLevel.LOW))
    }

    // Si parte del código no se pudo leer o no está en el DEX, no encontrar algo no prueba que falte.
    val isIncomplete = evidence.hasUnreadableEntries || evidence.dexCount == 0 || evidence.hasExternalCode

    val sslPinning = if (evidence.hasPinning) true else if (isIncomplete) null else false
    if (sslPinning == false) {
        findings.add(Pair("Sin SSL Certificate Pinning detectado: No se encontraron huellas de certificados (sha256/), pin-set en la configuración de red ni librerías de pinning.", RiskLevel.MEDIUM))
    }

    val total = evidence.totalClasses
    val shortRatio = if (total == 0) 0.0 else evidence.shortNamedClasses.toDouble() / total
    val nonAsciiRatio = if (total == 0) 0.0 else evidence.unicodeNamedClasses.toDouble() / total
    // "Ofuscado por nombre" = nombre corto (a, b2) o en otro alfabeto (DexGuard / Allatori).
    val nameObfRatio = if (total == 0) 0.0 else evidence.obfuscatedNameClasses.toDouble() / total
    val maxPkgShare = if (total == 0) 0.0 else evidence.maxPackageClasses.toDouble() / total
    // "Repackaging": casi todas las clases caen en un solo paquete (DexGuard, o R8 -repackageclasses).
    val repackaged = evidence.maxPackageClasses >= 500 && maxPkgShare >= 0.35
    // DexGuard por diccionario: aplana en un paquete y renombra con palabras (getChars, invoke...).
    val dictionaryRenamed = repackaged && shortRatio < 0.3 && nonAsciiRatio < 0.3
    // El código propio conserva nombres legibles: la app no se ofuscó, aunque sus librerías sí.
    // Si está repackaged no vale: sus nombres "legibles" son en realidad renombrados de diccionario.
    val hasReadableOwnCode = !repackaged && evidence.ownReadableClasses >= 10 &&
            evidence.ownReadableClasses >= evidence.ownClasses * 0.5
    val obfuscation = when {
        isIncomplete || total < 20 -> null
        hasReadableOwnCode -> if (nameObfRatio >= 0.2) Obfuscation.PARTIAL else Obfuscation.NONE
        evidence.hasDexGuardRuntime || nonAsciiRatio >= 0.15 || repackaged || nameObfRatio >= 0.3 -> Obfuscation.FULL
        nameObfRatio >= 0.15 -> Obfuscation.PARTIAL
        else -> Obfuscation.NONE
    }
    val obfuscatedPercent = (maxOf(nameObfRatio, if (repackaged) maxPkgShare else 0.0) * 100).toInt()
    if (obfuscation == Obfuscation.PARTIAL) {
        val samples = evidence.ownReadableSamples.joinToString(", ")
        val detail = if (samples.isEmpty()) "Parte del código está ofuscado y parte no."
            else "${evidence.ownReadableClasses} clases propias conservan su nombre ($samples...)."
        findings.add(Pair("Ofuscación Parcial ($obfuscatedPercent% del código ofuscado): $detail Suele deberse a reglas -keep de ProGuard / R8.", RiskLevel.LOW))
    }
    if (obfuscation == Obfuscation.NONE) {
        val samples = evidence.ownReadableSamples.joinToString(", ")
        val detail = if (samples.isEmpty()) "" else " (${evidence.ownReadableClasses} clases propias legibles: $samples...)"
        findings.add(Pair("Código Java/Kotlin Sin Ofuscar: La APK conserva los nombres de sus clases$detail, facilitando la ingeniería inversa.", RiskLevel.MEDIUM))
    }

    val obfuscationTool = when {
        evidence.hasDexGuardRuntime -> "DexGuard"
        nonAsciiRatio >= 0.15 || dictionaryRenamed -> "posible DexGuard"
        evidence.hasR8Marker -> "R8"
        repackaged -> "R8 (repackage)"
        else -> null
    }

    if (evidence.reactNativeCode == ReactNativeCode.PLAIN_JAVASCRIPT) {
        findings.add(Pair("JavaScript de React Native sin compilar: El código del bundle se puede leer directamente dentro de la APK (sin Hermes).", RiskLevel.MEDIUM))
    }

    // "Sí" solo si la propia app integra Play Integrity. Si solo está la librería (la trae otro SDK
    // como Firebase/Facebook), no se puede saber si se usa -> "No se pudo comprobar".
    val playIntegrity = when {
        evidence.hasOwnIntegrityUsage -> true
        evidence.hasPlayIntegrity -> null
        evidence.hasUnreadableEntries || evidence.dexCount == 0 -> null
        else -> false
    }

    val permissions = try {
        analyzePermissions(pm, packageName)
    } catch (_: Exception) {
        PermissionReport(emptyList(), emptyList())
    }
    findings.addAll(permissions.riskyFindings)

    return ApkAnalysis(
        findings, permissions.accessSummary, describeTechnology(evidence), playIntegrity, sslPinning, obfuscation, obfuscationTool, obfuscatedPercent, evidence.reactNativeCode
    )
}

private class ApkEvidence {
    var dexCount = 0
    var hasUnreadableEntries = false
    var hasExternalCode = false
    val crossPlatformFrameworks = sortedSetOf<String>()
    val hybridFrameworks = sortedSetOf<String>()
    var usesCompose = false
    var hasDatabase = false
    var hasPrivateKey = false
    var hasKeyStore = false
    var hasPinning = false
    var hasPlayIntegrity = false
    var hasOwnIntegrityUsage = false
    var callsDebugLog = false
    var hasR8Marker = false
    var hasDexGuardRuntime = false
    var unicodeNamedClasses = 0
    var obfuscatedNameClasses = 0
    var reactNativeCode: ReactNativeCode? = null
    var totalClasses = 0
    var shortNamedClasses = 0
    var ownClasses = 0
    var ownReadableClasses = 0
    val ownReadableSamples = LinkedHashSet<String>()

    // Nº de clases por paquete inmediato; sirve para detectar "repackaging" (todo en un paquete).
    val packageCounts = HashMap<String, Int>()
    val maxPackageClasses: Int get() = packageCounts.values.maxOrNull() ?: 0
}

// Marca que R8 escribe en el DEX final. "backend":"dex" descarta librerías compiladas aparte.
private const val R8_MARKER = "~~R8{\"backend\":\"dex\""

private val DEXGUARD_CLASSES = listOf("Lcom/guardsquare/dexguard/", "Ldexguard/")

private const val REACT_NATIVE_BUNDLE = "assets/index.android.bundle"
private val HERMES_MAGIC = intArrayOf(0xC6, 0x1F, 0xBC, 0x03, 0xC1, 0x03, 0x19, 0x1F)
    .map { it.toByte() }

private const val MAX_TEXT_ENTRY_SIZE = 1024 * 1024L

// Los DEX que Android carga: classes.dex, classes2.dex... Algunas apps añaden otros falsos, como
// classes0.dex, para hacer fallar a los analizadores.
private val LOADED_DEX_REGEX = Regex("""classes([2-9]|[1-9]\d+)?\.dex""")

private val PIN_REGEX = Regex("""sha256/[A-Za-z0-9+/]{43}=|sha1/[A-Za-z0-9+/]{27}=""")

private val PINNING_LIBRARIES = listOf(
    "Lcom/datatheorem/android/trustkit/",
    "Lcom/toyberman/", // react-native-ssl-pinning
    "Ldiefferson/http_certificate_pinning/" // Flutter
)

private val PLAY_INTEGRITY_CLASSES = listOf(
    "Lcom/google/android/play/core/integrity/",
    "Lcom/google/firebase/appcheck/playintegrity/"
)

// Frameworks cuya lógica no está en el DEX.
private val EXTERNAL_CODE_LIBS = mapOf(
    "libflutter.so" to "Flutter",
    "libreactnativejni.so" to "React Native",
    "libreactnative.so" to "React Native",
    "libunity.so" to "Unity",
    "libil2cpp.so" to "Unity",
    "libmonodroid.so" to ".NET / Xamarin"
)

// Frameworks que muestran una web dentro de la app. Ionic funciona sobre uno de estos dos.
private val HYBRID_FILES = mapOf(
    "assets/www/cordova.js" to "Cordova",
    "assets/capacitor.config.json" to "Capacitor"
)


private fun describeTechnology(evidence: ApkEvidence): String? {
    val found = listOfNotNull(
        evidence.hybridFrameworks.takeIf { it.isNotEmpty() }?.joinToString(", ", "Híbrida (", ")"),
        evidence.crossPlatformFrameworks.takeIf { it.isNotEmpty() }?.joinToString(", ", "Multiplataforma (", ")")
    )
    return when {
        found.isNotEmpty() -> found.joinToString(" + ")
        evidence.dexCount == 0 -> null
        evidence.usesCompose -> "Nativa (incluye Jetpack Compose)"
        else -> "Nativa"
    }
}

// Empresas que publican librerías: sus paquetes aparecen en apps de otros y en las suyas propias.
private val LIBRARY_VENDORS = setOf("com.google", "com.android", "com.facebook", "com.microsoft")

private fun getOwnClassPrefix(packageName: String): String {
    val organization = packageName.split(".").take(2).joinToString(".")
    val ownPackage = if (organization in LIBRARY_VENDORS) packageName else organization
    return "L" + ownPackage.replace(".", "/") + "/"
}

internal class PermissionReport(
    val accessSummary: List<String>,
    val riskyFindings: List<Pair<String, RiskLevel>>
)

// Permisos comunes: se muestran como información ("Puede acceder a..."), nunca como alarma.
private val COMMON_PERMISSION_LABELS = linkedMapOf(
    "android.permission.ACCESS_FINE_LOCATION" to "Ubicación",
    "android.permission.ACCESS_COARSE_LOCATION" to "Ubicación",
    "android.permission.ACCESS_BACKGROUND_LOCATION" to "Ubicación en segundo plano",
    "android.permission.CAMERA" to "Cámara",
    "android.permission.RECORD_AUDIO" to "Micrófono",
    "android.permission.READ_CONTACTS" to "Contactos",
    "android.permission.WRITE_CONTACTS" to "Contactos",
    "android.permission.READ_EXTERNAL_STORAGE" to "Archivos",
    "android.permission.WRITE_EXTERNAL_STORAGE" to "Archivos",
    "android.permission.READ_MEDIA_IMAGES" to "Fotos",
    "android.permission.READ_MEDIA_VIDEO" to "Vídeos",
    "android.permission.READ_MEDIA_AUDIO" to "Audio",
    "android.permission.READ_PHONE_STATE" to "Estado del teléfono",
    "android.permission.CALL_PHONE" to "Llamadas",
    "android.permission.READ_CALENDAR" to "Calendario",
    "android.permission.WRITE_CALENDAR" to "Calendario",
    "android.permission.BODY_SENSORS" to "Sensores corporales",
    "android.permission.ACTIVITY_RECOGNITION" to "Actividad física"
)

/**
 * Lee los permisos del manifest. Los comunes se devuelven como resumen informativo; solo los raros
 * o abusables, y la combinación típica de troyano bancario, se devuelven como hallazgos de riesgo.
 */
private fun analyzePermissions(pm: PackageManager, packageName: String): PermissionReport {
    val info = pm.getPackageInfo(
        packageName,
        PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS
    )
    val requested = info.requestedPermissions?.toHashSet() ?: hashSetOf()

    val access = LinkedHashSet<String>()
    for (permission in requested) COMMON_PERMISSION_LABELS[permission]?.let { access.add(it) }

    // Accesibilidad, lectura de notificaciones y admin de dispositivo no son <uses-permission>: se
    // reconocen porque un servicio/receptor exige ese permiso al sistema para enlazarse.
    fun componentRequires(permission: String): Boolean =
        (info.services?.any { it.permission == permission } ?: false) ||
            (info.receivers?.any { it.permission == permission } ?: false)

    val hasAccessibility = componentRequires("android.permission.BIND_ACCESSIBILITY_SERVICE")
    val hasNotificationListener = componentRequires("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE")
    val hasDeviceAdmin = componentRequires("android.permission.BIND_DEVICE_ADMIN")
    val hasOverlay = "android.permission.SYSTEM_ALERT_WINDOW" in requested
    val hasReadSms = "android.permission.READ_SMS" in requested || "android.permission.RECEIVE_SMS" in requested

    val findings = mutableListOf<Pair<String, RiskLevel>>()
    if (hasAccessibility) {
        findings.add("Servicio de Accesibilidad: puede leer y controlar lo que aparece en pantalla. Fuera de apps de accesibilidad reales, es la señal nº1 de malware bancario." to RiskLevel.HIGH)
    }
    if (hasNotificationListener) {
        findings.add("Lee todas las notificaciones (Notification Listener): puede capturar códigos OTP y el contenido de tus mensajes." to RiskLevel.HIGH)
    }
    if (hasReadSms) {
        findings.add("Puede leer tus SMS (READ_SMS / RECEIVE_SMS): acceso a los códigos de verificación que llegan por mensaje." to RiskLevel.MEDIUM)
    }
    if (hasOverlay) {
        findings.add("Puede dibujar sobre otras apps (SYSTEM_ALERT_WINDOW): se usa para mostrar pantallas falsas encima de apps legítimas." to RiskLevel.MEDIUM)
    }
    if (hasDeviceAdmin) {
        findings.add("Administrador del Dispositivo (BIND_DEVICE_ADMIN): puede bloquear o borrar el teléfono y resistir su desinstalación." to RiskLevel.MEDIUM)
    }
    if ("android.permission.REQUEST_INSTALL_PACKAGES" in requested) {
        findings.add("Puede instalar otras aplicaciones (REQUEST_INSTALL_PACKAGES): vía habitual para instalar un segundo componente malicioso." to RiskLevel.MEDIUM)
    }
    if ("android.permission.MANAGE_EXTERNAL_STORAGE" in requested) {
        findings.add("Acceso a TODOS los archivos del dispositivo (MANAGE_EXTERNAL_STORAGE)." to RiskLevel.MEDIUM)
    }
    if ("android.permission.PACKAGE_USAGE_STATS" in requested) {
        findings.add("Puede ver qué aplicaciones usas y cuándo (PACKAGE_USAGE_STATS)." to RiskLevel.LOW)
    }

    // Combinación típica de troyano bancario: controlar la pantalla + interceptar códigos + tapar apps.
    if (hasAccessibility && (hasReadSms || hasNotificationListener) && hasOverlay) {
        findings.add("Combinación de ALTO RIESGO (patrón de troyano bancario): Accesibilidad + lectura de SMS/notificaciones + overlay sobre otras apps." to RiskLevel.HIGH)
    }

    return PermissionReport(access.toList(), findings)
}

private fun isSignedWithDebugKey(pm: PackageManager, packageName: String): Boolean {
    val signers = pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        .signingInfo?.apkContentsSigners ?: return false
    val factory = CertificateFactory.getInstance("X.509")
    return signers.any { signer ->
        val certificate = factory.generateCertificate(signer.toByteArray().inputStream()) as X509Certificate
        certificate.subjectX500Principal.name.contains("CN=Android Debug", ignoreCase = true)
    }
}

/** Clases declaradas en el manifest: R8 conserva su nombre, así que no indican falta de ofuscación. */
private fun getManifestClasses(pm: PackageManager, packageName: String): Set<String> {
    val info = pm.getPackageInfo(
        packageName,
        PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or
                PackageManager.GET_PROVIDERS or PackageManager.MATCH_DISABLED_COMPONENTS
    )
    val classes = HashSet<String>()
    info.activities?.forEach { activity ->
        classes.add(activity.name)
        activity.targetActivity?.let { classes.add(it) }
    }
    info.services?.forEach { classes.add(it.name) }
    info.receivers?.forEach { classes.add(it.name) }
    info.providers?.forEach { classes.add(it.name) }
    info.applicationInfo?.className?.let { classes.add(it) }
    return classes
}

private fun inspectEntry(
    zip: ZipFile,
    entry: ZipEntry,
    ownPrefix: String,
    manifestClasses: Set<String>,
    evidence: ApkEvidence
) {
    val name = entry.name.lowercase()
    fun read() = zip.getInputStream(entry).use { it.readBytes() }

    when {
        LOADED_DEX_REGEX.matches(entry.name) -> {
            DexReader(read()).collect(ownPrefix, manifestClasses, evidence)
            evidence.dexCount++
        }
        // R8 puede renombrar los recursos, por eso se mira el contenido y no el nombre del archivo.
        name.startsWith("res/") && name.endsWith(".xml") && entry.size <= MAX_TEXT_ENTRY_SIZE -> {
            val bytes = read()
            if (bytes.containsText("network-security-config") && bytes.containsText("pin-set")) {
                evidence.hasPinning = true
            }
        }
        name in HYBRID_FILES -> evidence.hybridFrameworks.add(HYBRID_FILES.getValue(name))
        name == REACT_NATIVE_BUNDLE -> {
            // El código real de React Native vive en el bundle JS, no en el DEX.
            evidence.hasExternalCode = true
            evidence.crossPlatformFrameworks.add("React Native")
            val header = zip.getInputStream(entry).use { stream -> List(HERMES_MAGIC.size) { stream.read().toByte() } }
            evidence.reactNativeCode =
                if (header == HERMES_MAGIC) ReactNativeCode.HERMES else ReactNativeCode.PLAIN_JAVASCRIPT
        }
        name.endsWith(".so") ->
            EXTERNAL_CODE_LIBS[name.substringAfterLast("/")]?.let { framework ->
                evidence.hasExternalCode = true
                evidence.crossPlatformFrameworks.add(framework)
            }
        // Un .pem suele ser un certificado público: solo es un riesgo si contiene la llave privada.
        (name.endsWith(".pem") || name.endsWith(".key")) && entry.size <= MAX_TEXT_ENTRY_SIZE ->
            if (read().containsText("PRIVATE KEY-----")) evidence.hasPrivateKey = true
        name.endsWith(".p12") || name.endsWith(".jks") -> evidence.hasKeyStore = true
        name.endsWith(".db") || name.endsWith(".sqlite") -> evidence.hasDatabase = true
    }
}

/** Busca un texto ASCII en UTF-8 o UTF-16LE, las dos codificaciones del XML binario de Android. */
private fun ByteArray.containsText(text: String): Boolean =
    containsBytes(text.toByteArray(Charsets.UTF_8)) || containsBytes(text.toByteArray(Charsets.UTF_16LE))

private fun ByteArray.containsBytes(needle: ByteArray): Boolean {
    for (start in 0..size - needle.size) {
        var i = 0
        while (i < needle.size && this[start + i] == needle[i]) i++
        if (i == needle.size) return true
    }
    return false
}

/** Lee las tablas de cadenas, clases y métodos de un archivo DEX. */
private class DexReader(private val data: ByteArray) {
    init {
        require(data.size >= 0x70 && String(data, 0, 4, Charsets.ISO_8859_1) == "dex\n") { "DEX no válido" }
    }

    private fun byte(offset: Int) = data[offset].toInt() and 0xFF
    private fun short(offset: Int) = byte(offset) or (byte(offset + 1) shl 8)
    private fun int(offset: Int) = short(offset) or (short(offset + 2) shl 16)

    private val stringIds = int(0x3C)
    private val typeIds = int(0x44)
    private val protoIds = int(0x4C)

    // Tipos de los parámetros de un método; sirve para reconocer funciones @Composable.
    private fun protoParamTypes(protoIdx: Int): IntArray {
        val off = int(protoIds + protoIdx * 12 + 8)
        if (off == 0) return IntArray(0)
        val count = int(off)
        return IntArray(count) { short(off + 4 + it * 2) }
    }

    private fun stringStart(index: Int): Int {
        var start = int(stringIds + index * 4)
        while (byte(start) and 0x80 != 0) start++ // longitud en ULEB128
        return start + 1
    }

    /** Descarta sin crear un String las cadenas que no interesan, que son casi todas. */
    private fun isRelevantString(index: Int): Boolean {
        var i = stringStart(index)
        if (data[i] == '~'.code.toByte() || (data[i] == 'c'.code.toByte() && data[i + 1] == 'o'.code.toByte())) return true
        while (data[i] != 0.toByte()) {
            // "sha256/" y "sha1/"
            if (data[i] == 's'.code.toByte() && data[i + 1] == 'h'.code.toByte() && data[i + 2] == 'a'.code.toByte()) return true
            i++
        }
        return false
    }

    private fun string(index: Int): String {
        val start = stringStart(index)
        var end = start
        while (data[end] != 0.toByte()) end++
        return String(data, start, end - start, Charsets.ISO_8859_1)
    }

    private fun type(index: Int) = string(int(typeIds + index * 4))

    fun collect(ownPrefix: String, manifestClasses: Set<String>, evidence: ApkEvidence) {
        val ownDotted = ownPrefix.removePrefix("L").removeSuffix("/").replace("/", ".")
        for (i in 0 until int(0x38)) if (isRelevantString(i)) collectString(string(i), ownDotted, evidence)

        val classDefs = int(0x64)
        for (i in 0 until int(0x60)) {
            collectClass(type(int(classDefs + i * 32)), ownPrefix, manifestClasses, evidence)
        }

        // Un solo barrido de la tabla de tipos: Log (debug), Composer (@Composable) y clases propias.
        val typeCount = int(0x40)
        var logType = -1
        var composerType = -1
        val isOwnType = BooleanArray(typeCount)
        for (i in 0 until typeCount) {
            val t = type(i)
            when (t) {
                "Landroid/util/Log;" -> logType = i
                "Landroidx/compose/runtime/Composer;" -> composerType = i
            }
            if (t.startsWith(ownPrefix)) isOwnType[i] = true
        }

        val methodIds = int(0x5C)
        for (i in 0 until int(0x58)) {
            val offset = methodIds + i * 8
            val classType = short(offset)
            if (logType >= 0 && classType == logType) {
                val method = string(int(offset + 4))
                if (method == "d" || method == "v") evidence.callsDebugLog = true
            }
            // Compose solo si el código PROPIO tiene una función @Composable (parámetro Composer),
            // no si solo hay clases de Compose traídas por una librería.
            if (composerType >= 0 && !evidence.usesCompose && isOwnType[classType] &&
                protoParamTypes(short(offset + 2)).any { it == composerType }
            ) {
                evidence.usesCompose = true
            }
        }
    }

    private fun collectString(value: String, ownDotted: String, evidence: ApkEvidence) {
        if ((value.contains("sha256/") || value.contains("sha1/")) && PIN_REGEX.containsMatchIn(value)) {
            evidence.hasPinning = true
        }
        if (value.startsWith(R8_MARKER)) evidence.hasR8Marker = true
        // Acción con la que la librería se conecta a Google Play. Al ser una cadena, R8 no la renombra.
        if (value.startsWith("com.google.android.play.core.") && value.endsWith("INTEGRITY_SERVICE")) {
            evidence.hasPlayIntegrity = true
        }
        // Integración propia: un texto bajo el paquete de la app que nombra Play Integrity. El nombre
        // de clase se minifica con R8, pero su ruta completa suele sobrevivir como cadena.
        if (value.length < 200 && value.startsWith(ownDotted) && value.contains("ntegrity") &&
            value.lowercase().let { it.contains("playintegrity") || it.contains("play.core.integrity") }
        ) {
            evidence.hasOwnIntegrityUsage = true
        }
    }

    private fun collectClass(
        descriptor: String,
        ownPrefix: String,
        manifestClasses: Set<String>,
        evidence: ApkEvidence
    ) {
        if (PINNING_LIBRARIES.any { descriptor.startsWith(it) }) evidence.hasPinning = true
        if (PLAY_INTEGRITY_CLASSES.any { descriptor.startsWith(it) }) evidence.hasPlayIntegrity = true
        // Integración propia: una clase BAJO el paquete de la app que nombra Play Integrity.
        if (descriptor.startsWith(ownPrefix) && descriptor.contains("Integrity") &&
            (descriptor.contains("PlayIntegrity") || descriptor.contains("play/core/integrity"))
        ) {
            evidence.hasOwnIntegrityUsage = true
        }

        if (DEXGUARD_CLASSES.any { descriptor.startsWith(it) }) evidence.hasDexGuardRuntime = true

        val path = descriptor.removePrefix("L").removeSuffix(";")
        val className = path.substringAfterLast("/")
        val baseClassName = className.substringBefore("$")
        if (isGeneratedOrFrameworkClass(className, baseClassName) ||
            path.substringBefore("$").replace("/", ".") in manifestClasses
        ) return

        val isShort = baseClassName.length <= 3
        // Nombre en otro alfabeto: señal de ofuscación (DexGuard), no de un nombre legible.
        val hasNonAscii = baseClassName.any { it.code > 0x7F }
        evidence.totalClasses++
        if (isShort) evidence.shortNamedClasses++
        if (hasNonAscii) evidence.unicodeNamedClasses++
        if (isShort || hasNonAscii) evidence.obfuscatedNameClasses++
        val pkg = path.substringBeforeLast("/", "")
        evidence.packageCounts[pkg] = (evidence.packageCounts[pkg] ?: 0) + 1
        if (descriptor.startsWith(ownPrefix)) {
            evidence.ownClasses++
            if (!isShort && !hasNonAscii) {
                evidence.ownReadableClasses++
                if (evidence.ownReadableSamples.size < 5) evidence.ownReadableSamples.add(baseClassName)
            }
        }
    }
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
