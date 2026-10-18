package com.tay.taysecurity.android.ui.home.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.telephony.ServiceState
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tay.taysecurity.android.ui.home.HomeActivity

fun updateSecurityDetectorService(context: Context) {
    val prefs = context.getSharedPreferences(SecurityDetectorService.PREFS_NAME, Context.MODE_PRIVATE)
    val isAnyEnabled = prefs.getBoolean(SecurityDetectorService.KEY_JAMMING_ENABLED, false) ||
            prefs.getBoolean(SecurityDetectorService.KEY_WIFI_ENABLED, false) ||
            prefs.getBoolean(SecurityDetectorService.KEY_CAMERA_ENABLED, false) ||
            prefs.getBoolean(SecurityDetectorService.KEY_SIM_ENABLED, false) ||
            prefs.getBoolean(SecurityDetectorService.KEY_FAKE_GPS_ENABLED, false) ||
            prefs.getBoolean(SecurityDetectorService.KEY_OVERLAY_ENABLED, false) ||
            prefs.getBoolean(SecurityDetectorService.KEY_BLE_ENABLED, false)

    val intent = Intent(context, SecurityDetectorService::class.java)
    if (isAnyEnabled) {
        ContextCompat.startForegroundService(context, intent)
    } else {
        context.stopService(intent)
    }
}

class SecurityDetectorService : Service() {

    companion object {
        private const val CHANNEL_ID = "tay_security_detector_channel"
        private const val ALERT_CHANNEL_ID = "tay_security_alert_channel"
        private const val NOTIFICATION_ID = 2001
        private const val ALERT_NOTIFICATION_ID = 2002

        const val PREFS_NAME = "tay_security_prefs"
        const val KEY_JAMMING_ENABLED = "detector_jamming_enabled"
        const val KEY_WIFI_ENABLED = "detector_wifi_enabled"
        const val KEY_CAMERA_ENABLED = "detector_camera_enabled"
        const val KEY_SIM_ENABLED = "detector_sim_enabled"
        const val KEY_FAKE_GPS_ENABLED = "detector_fake_gps_enabled"
        const val KEY_OVERLAY_ENABLED = "detector_overlay_enabled"
        const val KEY_BLE_ENABLED = "detector_ble_enabled"

        private const val EVALUATION_WINDOW_MS = 30000L // 30 seconds
        private const val MAX_ELEVATOR_TIMEOUT_MS = 20 * 60 * 1000L // 20 minutes maximum
    }

    private val handler = Handler(Looper.getMainLooper())
    private var isAlertActive = false
    private var isElevatorMotionDetected = false
    private var signalLostTimestamp = 0L

    private lateinit var elevatorSensorDetector: ElevatorSensorDetector
    private var cameraCallback: CameraManager.AvailabilityCallback? = null

    private val checkRunnable = object : Runnable {
        override fun run() {
            if (!areAnyDetectorsEnabled()) {
                stopSelf()
                return
            }
            runSecurityChecks()
            handler.postDelayed(this, 3000)
        }
    }

    @SuppressLint("ForegroundServiceType")
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()

        elevatorSensorDetector = ElevatorSensorDetector(this) {
            if (!isElevatorMotionDetected) {
                isElevatorMotionDetected = true
                updateForegroundNotificationText("Modo Ascensor Detectado (Alerta Silenciosa)")
            }
        }

        setupCameraMonitoring()
        val notification = buildForegroundNotification(getActiveDetectorsSummary())
        startForeground(NOTIFICATION_ID, notification)
        handler.post(checkRunnable)
    }

    private fun areAnyDetectorsEnabled(): Boolean {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_JAMMING_ENABLED, false) ||
                prefs.getBoolean(KEY_WIFI_ENABLED, false) ||
                prefs.getBoolean(KEY_CAMERA_ENABLED, false) ||
                prefs.getBoolean(KEY_SIM_ENABLED, false) ||
                prefs.getBoolean(KEY_FAKE_GPS_ENABLED, false) ||
                prefs.getBoolean(KEY_OVERLAY_ENABLED, false) ||
                prefs.getBoolean(KEY_BLE_ENABLED, false)
    }

    private fun getActiveDetectorsSummary(): String {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val activeNames = mutableListOf<String>()

        if (prefs.getBoolean(KEY_JAMMING_ENABLED, false)) activeNames.add("Inhibidores")
        if (prefs.getBoolean(KEY_WIFI_ENABLED, false)) activeNames.add("Wi-Fi")
        if (prefs.getBoolean(KEY_CAMERA_ENABLED, false)) activeNames.add("Cámara")
        if (prefs.getBoolean(KEY_SIM_ENABLED, false)) activeNames.add("SIM")
        if (prefs.getBoolean(KEY_FAKE_GPS_ENABLED, false)) activeNames.add("Fake GPS")
        if (prefs.getBoolean(KEY_OVERLAY_ENABLED, false)) activeNames.add("Overlays")
        if (prefs.getBoolean(KEY_BLE_ENABLED, false)) activeNames.add("BLE Trackers")

        return if (activeNames.isEmpty()) {
            "Sin detectores activos"
        } else {
            "Activos: ${activeNames.joinToString(", ")}"
        }
    }

    private fun runSecurityChecks() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val jammingEnabled = prefs.getBoolean(KEY_JAMMING_ENABLED, false)
        val wifiEnabled = prefs.getBoolean(KEY_WIFI_ENABLED, false)
        val simEnabled = prefs.getBoolean(KEY_SIM_ENABLED, false)
        val fakeGpsEnabled = prefs.getBoolean(KEY_FAKE_GPS_ENABLED, false)

        var alertTitle: String? = null
        var alertMessage: String? = null

        // 1. Check Jamming Signal
        if (jammingEnabled) {
            val jammingAlert = checkJammingStatus()
            if (jammingAlert != null) {
                alertTitle = "¡ALERTA DE SEGURIDAD: INHIBICIÓN!"
                alertMessage = jammingAlert
            }
        }

        // 2. Check Unsecured Wi-Fi
        if (wifiEnabled && alertTitle == null) {
            val wifiAlert = checkWifiSecurityStatus()
            if (wifiAlert != null) {
                alertTitle = "¡ALERTA: WI-FI INSEGURO!"
                alertMessage = wifiAlert
            }
        }

        // 3. Check SIM State / Swapping
        if (simEnabled && alertTitle == null) {
            val simAlert = checkSimStatus()
            if (simAlert != null) {
                alertTitle = "¡ALERTA: CAMBIO DE SIM!"
                alertMessage = simAlert
            }
        }

        // 4. Check Fake GPS
        if (fakeGpsEnabled && alertTitle == null) {
            val fakeGpsAlert = checkFakeGpsStatus()
            if (fakeGpsAlert != null) {
                alertTitle = "¡ALERTA: UBICACIÓN FALSA!"
                alertMessage = fakeGpsAlert
            }
        }

        if (alertTitle != null && alertMessage != null) {
            if (!isAlertActive) {
                isAlertActive = true
                sendSecurityAlertNotification(alertTitle, alertMessage)
            }
        } else {
            if (isAlertActive) {
                isAlertActive = false
                clearSecurityAlertNotification()
            }
            if (signalLostTimestamp == 0L) {
                updateForegroundNotificationText(getActiveDetectorsSummary())
            }
        }
    }

    private fun checkJammingStatus(): String? {
        val isAirplaneMode = Settings.Global.getInt(contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0

        val telephonyManager = getSystemService(TELEPHONY_SERVICE) as? TelephonyManager
        val isNoCellService = try {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
                @Suppress("MissingPermission")
                val serviceState = telephonyManager?.serviceState?.state
                (serviceState == ServiceState.STATE_OUT_OF_SERVICE) ||
                (serviceState == ServiceState.STATE_EMERGENCY_ONLY) ||
                (serviceState == ServiceState.STATE_POWER_OFF)
            } else {
                true
            }
        } catch (_: Exception) {
            true
        }

        val connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNet = connectivityManager?.activeNetwork
        val caps = activeNet?.let { connectivityManager.getNetworkCapabilities(it) }
        val hasAnyNetwork = caps != null && (
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        )

        val isAnomalous = (isAirplaneMode || isNoCellService) && !hasAnyNetwork

        if (isAnomalous) {
            if (signalLostTimestamp == 0L) {
                signalLostTimestamp = System.currentTimeMillis()
                isElevatorMotionDetected = false
                elevatorSensorDetector.startListening()
                updateForegroundNotificationText("Verificando señal (Evaluando movimiento de ascensor)...")
            }

            val elapsedMs = System.currentTimeMillis() - signalLostTimestamp

            if (elapsedMs >= MAX_ELEVATOR_TIMEOUT_MS) {
                return "Se han superado los 20 minutos sin señal. Pérdida prolongada de red (Posible Inhibidor / Zona Crítica)."
            }

            if (elapsedMs >= EVALUATION_WINDOW_MS && !isElevatorMotionDetected) {
                return "Se detectó una caída anómala y total de señal (Posible Inhibidor / Jamming)."
            }
        } else {
            if (signalLostTimestamp != 0L) {
                signalLostTimestamp = 0L
                isElevatorMotionDetected = false
                elevatorSensorDetector.stopListening()
                updateForegroundNotificationText(getActiveDetectorsSummary())
            }
        }

        return null
    }

    private fun checkWifiSecurityStatus(): String? {
        val connectivityManager = getSystemService(CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNet = connectivityManager?.activeNetwork
        val caps = activeNet?.let { connectivityManager.getNetworkCapabilities(it) }

        if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            val wifiInfo = wifiManager?.connectionInfo
            val ssid = wifiInfo?.ssid ?: ""

            if (wifiInfo != null && (wifiInfo.networkId == -1 || ssid.contains("Open", ignoreCase = true))) {
                return "Conectado a una red Wi-Fi insegura o abierta: $ssid"
            }
        }
        return null
    }

    private fun setupCameraMonitoring() {
        try {
            val cameraManager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            cameraCallback = object : CameraManager.AvailabilityCallback() {
                override fun onCameraUnavailable(cameraId: String) {
                    val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    val cameraEnabled = prefs.getBoolean(KEY_CAMERA_ENABLED, false)
                    if (cameraEnabled) {
                        sendSecurityAlertNotification(
                            "¡ALERTA: CÁMARA EN USO!",
                            "Se ha abierto la cámara del dispositivo en segundo plano."
                        )
                    }
                }
            }
            cameraCallback?.let {
                cameraManager?.registerAvailabilityCallback(it, handler)
            }
        } catch (_: Exception) {}
    }

    private fun checkSimStatus(): String? {
        val telephonyManager = getSystemService(TELEPHONY_SERVICE) as? TelephonyManager ?: return null
        val simState = telephonyManager.simState

        if (simState == TelephonyManager.SIM_STATE_ABSENT) {
            return "La tarjeta SIM ha sido extraída o no es detectada en el dispositivo."
        }
        return null
    }

    private fun checkFakeGpsStatus(): String? {
        @Suppress("DEPRECATION")
        val isMockLocationEnabled = Settings.Secure.getInt(contentResolver, Settings.Secure.ALLOW_MOCK_LOCATION, 0) != 0
        if (isMockLocationEnabled) {
            return "Se ha detectado una aplicación simulando la ubicación GPS (Fake GPS)."
        }
        return null
    }

    private fun createNotificationChannels() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Detectores de Seguridad Integrados",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Servicio unificado corriendo detectores de seguridad en segundo plano"
        }
        notificationManager.createNotificationChannel(channel)

        val alertChannel = NotificationChannel(
            ALERT_CHANNEL_ID,
            "Alertas de Seguridad Unificadas",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alertas de seguridad instantáneas en segundo plano"
            enableVibration(true)
        }
        notificationManager.createNotificationChannel(alertChannel)
    }

    private fun buildForegroundNotification(contentText: String): Notification {
        val intent = Intent(this, HomeActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Detectores de Seguridad Activos")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateForegroundNotificationText(text: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, buildForegroundNotification(text))
    }

    private fun sendSecurityAlertNotification(title: String, message: String) {
        val intent = Intent(this, HomeActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val alertNotification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(Notification.DEFAULT_ALL)
            .setAutoCancel(false)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(ALERT_NOTIFICATION_ID, alertNotification)
    }

    private fun clearSecurityAlertNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(ALERT_NOTIFICATION_ID)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        elevatorSensorDetector.stopListening()
        cameraCallback?.let {
            val cameraManager = getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            cameraManager?.unregisterAvailabilityCallback(it)
        }
        clearSecurityAlertNotification()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }
}
