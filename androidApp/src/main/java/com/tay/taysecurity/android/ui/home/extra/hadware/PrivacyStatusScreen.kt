package com.tay.taysecurity.android.ui.home.extra.hadware

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import android.telephony.ServiceState
import android.telephony.TelephonyManager
import android.view.Display
import android.view.WindowManager
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.core.content.ContextCompat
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.Scaffold
import androidx.compose.material.Switch
import androidx.compose.material.SwitchDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ScreenShare
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.ui.home.service.NetworkSecurityService
import kotlinx.coroutines.delay
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun PrivacyStatusScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var isPinSecure by remember { mutableStateOf(false) }
    var hasBiometricHardware by remember { mutableStateOf(false) }
    var isMicActive by remember { mutableStateOf(false) }
    var isCameraInUse by remember { mutableStateOf(false) }
    var isScreenMirroredOrRecorded by remember { mutableStateOf(false) }
    var isSignalAnomalous by remember { mutableStateOf(false) }
    var isWifiInsecure by remember { mutableStateOf(false) }
    var currentSsid by remember { mutableStateOf("Desconocido") }
    var isSimAbsent by remember { mutableStateOf(false) }
    var isMockLocationActive by remember { mutableStateOf(false) }
    var canDrawOverlays by remember { mutableStateOf(false) }
    var isGpsEnabled by remember { mutableStateOf(false) }
    var isAdbEnabled by remember { mutableStateOf(false) }
    var isVpnActive by remember { mutableStateOf(false) }
    var isBluetoothEnabled by remember { mutableStateOf(false) }
    var isUnknownSourcesEnabled by remember { mutableStateOf(false) }
    var isRooted by remember { mutableStateOf(false) }
    var isSafeMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        val callback = object : CameraManager.AvailabilityCallback() {
            override fun onCameraUnavailable(cameraId: String) {
                isCameraInUse = true
            }
            override fun onCameraAvailable(cameraId: String) {
                isCameraInUse = false
            }
        }
        cameraManager?.registerAvailabilityCallback(callback, null)
        onDispose {
            cameraManager?.unregisterAvailabilityCallback(callback)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            isPinSecure = keyguardManager?.isDeviceSecure == true

            hasBiometricHardware = context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT) ||
                    context.packageManager.hasSystemFeature(PackageManager.FEATURE_FACE)

            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            isMicActive = audioManager?.activeRecordingConfigurations?.isNotEmpty() == true

            val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val displays = displayManager?.displays ?: emptyArray()
            val hasSecondaryDisplay = displays.any { it.displayId != Display.DEFAULT_DISPLAY }

            val isRecordingApi35 = if (Build.VERSION.SDK_INT >= 35) {
                try {
                    val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                    wm?.let {
                        val method = it.javaClass.getMethod("isScreenRecording")
                        method.invoke(it) as? Boolean
                    } == true
                } catch (_: Exception) {
                    false
                }
            } else false

            isScreenMirroredOrRecorded = hasSecondaryDisplay || isRecordingApi35

            val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val isNoCellService = try {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                    @Suppress("MissingPermission")
                    val serviceState = telephonyManager?.serviceState?.state
                    serviceState == ServiceState.STATE_OUT_OF_SERVICE || serviceState == ServiceState.STATE_EMERGENCY_ONLY
                } else {
                    false
                }
            } catch (_: Exception) {
                false
            }

            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNet = connectivityManager?.activeNetwork
            val caps = activeNet?.let { connectivityManager.getNetworkCapabilities(it) }
            isVpnActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true

            val hasAnyNetwork = caps != null && (
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            )

            isSignalAnomalous = isNoCellService && !hasAnyNetwork

            if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                @Suppress("DEPRECATION")
                val wifiInfo = wifiManager?.connectionInfo
                val ssid = wifiInfo?.ssid?.replace("\"", "") ?: "Conectado"
                currentSsid = ssid
                isWifiInsecure = (wifiInfo != null && (wifiInfo.networkId == -1 || currentSsid.contains("Open", ignoreCase = true)))
            } else {
                currentSsid = "Sin Wi-Fi"
                isWifiInsecure = false
            }

            val simState = telephonyManager?.simState
            isSimAbsent = (simState == TelephonyManager.SIM_STATE_ABSENT)

            @Suppress("DEPRECATION")
            isMockLocationActive = Settings.Secure.getInt(context.contentResolver, Settings.Secure.ALLOW_MOCK_LOCATION, 0) != 0

            canDrawOverlays = Settings.canDrawOverlays(context)

            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            isGpsEnabled = locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true

            isAdbEnabled = Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1

            val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
            isBluetoothEnabled = bluetoothAdapter?.isEnabled == true

            isUnknownSourcesEnabled = try {
                context.packageManager.canRequestPackageInstalls()
            } catch (_: Exception) {
                false
            }

            isRooted = checkIsRooted()
            isSafeMode = context.packageManager.isSafeMode

            delay(1500)
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Monitor de Hardware y Privacidad",
                openClick = onBack
            )
        }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Estado de Sensores y Seguridad en Tiempo Real",
                    color = Color.Magenta,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            item {
                StatusItemCard(
                    title = "Micrófono (Audio)",
                    statusText = if (isMicActive) "¡En Uso!" else "Inactivo (Seguro)",
                    isGood = !isMicActive,
                    description = "Detecta si alguna aplicación está grabando audio en este momento.",
                    icon = Icons.Default.Mic
                )
            }

            item {
                StatusItemCard(
                    title = "Sensor de Cámara",
                    statusText = if (isCameraInUse) "¡Cámara en Uso!" else "Inactiva (Segura)",
                    isGood = !isCameraInUse,
                    description = "Verifica si alguna aplicación en segundo plano o troyano está usando el sensor de cámara física.",
                    icon = Icons.Default.CameraAlt
                )
            }

            item {
                StatusItemCard(
                    title = "Pantalla Espejo / Transmisión / Grabación",
                    statusText = if (isScreenMirroredOrRecorded) "¡Pantalla Transmitida!" else "Inactivo (Seguro)",
                    isGood = !isScreenMirroredOrRecorded,
                    description = "Detecta si la pantalla está siendo grabada, transmitida o duplicada a un dispositivo externo (Pantalla Espejo / Chromecast).",
                    icon = Icons.AutoMirrored.Filled.ScreenShare
                )
            }

            item {
                StatusItemCard(
                    title = "Anomalía de Red e Inhibición (Jamming)",
                    statusText = if (isSignalAnomalous) "¡Anomalía / Sin Señal!" else "Señal Estable (Seguro)",
                    isGood = !isSignalAnomalous,
                    description = "Monitorea la estabilidad de las señales celulares y de red para alertar caídas bruscas o interferencias inusuales de señal.",
                    icon = Icons.Default.CellTower
                )
            }

            item {
                StatusItemCard(
                    title = "Red Wi-Fi ($currentSsid)",
                    statusText = if (isWifiInsecure) "¡Red Insegura!" else "Cifrada (Segura)",
                    isGood = !isWifiInsecure,
                    description = "Verifica si la red Wi-Fi actual está protegida o si es una red abierta sin cifrado.",
                    icon = Icons.Default.Wifi
                )
            }

            item {
                StatusItemCard(
                    title = "Tarjeta SIM",
                    statusText = if (isSimAbsent) "¡SIM Extraída!" else "Presente (Segura)",
                    isGood = !isSimAbsent,
                    description = "Verifica si la tarjeta SIM está conectada y activa en la bandeja del dispositivo.",
                    icon = Icons.Default.SdCard
                )
            }

            item {
                StatusItemCard(
                    title = "Simulación GPS (Fake GPS)",
                    statusText = if (isMockLocationActive) "¡GPS Simulado!" else "GPS Real (Seguro)",
                    isGood = !isMockLocationActive,
                    description = "Identifica si hay aplicaciones alterando o simulando la ubicación geográfica del teléfono.",
                    icon = Icons.Default.GpsFixed
                )
            }

            item {
                StatusItemCard(
                    title = "Pantallas Sobrepuestas (Overlay)",
                    statusText = if (canDrawOverlays) "¡Permiso Activo!" else "Sin Permiso (Seguro)",
                    isGood = !canDrawOverlays,
                    description = "Verifica si existen aplicaciones con permiso para dibujar sobre otras apps (prevención de Tapjacking).",
                    icon = Icons.Default.Layers
                )
            }

            item {
                StatusItemCard(
                    title = "Acceso Root (Superusuario)",
                    statusText = if (isRooted) "¡Detectado!" else "No Detectado (Seguro)",
                    isGood = !isRooted,
                    description = "Verifica si el dispositivo cuenta con privilegios de root (Superusuario) modificados.",
                    icon = Icons.Default.AdminPanelSettings
                )
            }

            item {
                StatusItemCard(
                    title = "Modo Seguro (Safe Mode)",
                    statusText = if (isSafeMode) "¡Activo!" else "Modo Normal (Seguro)",
                    isGood = !isSafeMode,
                    description = "Detecta si el sistema operativo inició en Modo Seguro (deshabilitando apps de terceros).",
                    icon = Icons.Default.Warning
                )
            }

            item {
                StatusItemCard(
                    title = "Instalación de Apps Desconocidas",
                    statusText = if (isUnknownSourcesEnabled) "¡Permitido (Riesgo)!" else "Bloqueado (Seguro)",
                    isGood = !isUnknownSourcesEnabled,
                    description = "Verifica si el sistema permite instalar aplicaciones de fuentes externas o APKs no verificadas.",
                    icon = Icons.Default.Security
                )
            }

            item {
                StatusItemCard(
                    title = "Conexión VPN",
                    statusText = if (isVpnActive) "VPN Conectada" else "Sin VPN",
                    isGood = isVpnActive,
                    description = "Indica si el tráfico de internet está siendo enrutado a través de una red VPN.",
                    icon = Icons.Default.VpnKey
                )
            }

            item {
                StatusItemCard(
                    title = "Depuración USB (ADB)",
                    statusText = if (isAdbEnabled) "¡Activado (Atención)!" else "Desactivado (Seguro)",
                    isGood = !isAdbEnabled,
                    description = "Detecta si el modo desarrollador con depuración USB está habilitado en el sistema.",
                    icon = Icons.Default.Usb
                )
            }

            item {
                StatusItemCard(
                    title = "Ubicación GPS",
                    statusText = if (isGpsEnabled) "GPS Activado" else "Desactivado (Seguro)",
                    isGood = !isGpsEnabled,
                    description = "Indica si los servicios de geolocalización están habilitados en el dispositivo.",
                    icon = Icons.Default.GpsFixed
                )
            }

            item {
                StatusItemCard(
                    title = "Bluetooth",
                    statusText = if (isBluetoothEnabled) "Bluetooth Encendido" else "Apagado (Seguro)",
                    isGood = !isBluetoothEnabled,
                    description = "Estado actual del adaptador Bluetooth (puede ser usado para balizas de rastreo).",
                    icon = Icons.Default.Bluetooth
                )
            }

            item {
                StatusItemCard(
                    title = "Bloqueo de Pantalla (PIN / Patrón)",
                    statusText = if (isPinSecure) "Protegido con Bloqueo" else "Sin Bloqueo (Riesgo)",
                    isGood = isPinSecure,
                    description = "Verifica si el teléfono cuenta con PIN, patrón o contraseña de desbloqueo activo.",
                    icon = Icons.Default.Lock
                )
            }

            item {
                StatusItemCard(
                    title = "Sensor Biométrico (Huella / Rostro)",
                    statusText = if (hasBiometricHardware) "Soportado por Hardware" else "No Disponible",
                    isGood = hasBiometricHardware,
                    description = "Verifica si el dispositivo cuenta con lector de huella dactilar o reconocimiento facial.",
                    icon = Icons.Default.Fingerprint
                )
            }
        }
    }
}

private fun checkIsRooted(): Boolean {
    val paths = arrayOf(
        "/system/app/Superuser.apk",
        "/sbin/su",
        "/system/bin/su",
        "/system/xbin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/su",
        "/su/bin/su"
    )
    for (path in paths) {
        if (File(path).exists()) return true
    }
    try {
        val process = Runtime.getRuntime().exec(arrayOf("/system/xbin/which", "su"))
        val reader = BufferedReader(InputStreamReader(process.inputStream))
        if (reader.readLine() != null) return true
    } catch (_: Exception) {}
    return false
}

@Composable
fun StatusItemCard(
    title: String,
    statusText: String,
    isGood: Boolean,
    description: String,
    icon: ImageVector
) {
    val borderColor = if (isGood) Color(0xFF2E7D32) else Color(0xFFC62828)
    val badgeBg = if (isGood) Color(0xFF2E7D32) else Color(0xFFC62828)

    Card(
        shape = RoundedCornerShape(14.dp),
        backgroundColor = Color(0xFF181818),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.Magenta,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = badgeBg
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (isGood) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = statusText,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = description,
                color = Color.LightGray,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun DetectorControlCard(
    title: String,
    description: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector
) {
    val borderColor = if (isChecked) Color(0xFF2E7D32) else Color(0xFF333333)

    Card(
        shape = RoundedCornerShape(14.dp),
        backgroundColor = Color(0xFF181818),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.Magenta,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Switch(
                    checked = isChecked,
                    onCheckedChange = onCheckedChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF4CAF50),
                        checkedTrackColor = Color(0xFF2E7D32),
                        uncheckedThumbColor = Color.Gray,
                        uncheckedTrackColor = Color.DarkGray
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = description,
                color = Color.LightGray,
                fontSize = 12.sp
            )
        }
    }
}
