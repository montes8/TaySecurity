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
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.telephony.ServiceState
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tay.taysecurity.android.ui.home.HomeActivity

class NetworkSecurityService : Service() {

    companion object {
        private const val CHANNEL_ID = "tay_network_security_channel"
        private const val ALERT_CHANNEL_ID = "tay_network_alert_channel"
        private const val NOTIFICATION_ID = 1002
        private const val ALERT_NOTIFICATION_ID = 1003
        const val PREFS_NAME = "tay_security_prefs"
        const val KEY_DETECTOR_ENABLED = "network_detector_enabled"
        private const val EVALUATION_WINDOW_MS = 30000L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var isAlertActive = false
    private var isElevatorMotionDetected = false
    private var signalLostTimestamp = 0L

    private lateinit var elevatorSensorDetector: ElevatorSensorDetector

    private val checkRunnable = object : Runnable {
        override fun run() {
            checkNetworkStatus()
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
        val notification = buildForegroundNotification("Monitoreando estabilidad de señal celular y Wi-Fi...")
        startForeground(NOTIFICATION_ID, notification)
        handler.post(checkRunnable)
    }

    private fun checkNetworkStatus() {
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

            if (elapsedMs >= EVALUATION_WINDOW_MS) {
                if (!isElevatorMotionDetected) {
                    if (!isAlertActive) {
                        isAlertActive = true
                        sendJammingAlertNotification()
                    }
                } else {
                    if (isAlertActive) {
                        isAlertActive = false
                        clearJammingAlertNotification()
                    }
                }
            }
        } else {
            if (signalLostTimestamp != 0L) {
                signalLostTimestamp = 0L
                isElevatorMotionDetected = false
                elevatorSensorDetector.stopListening()
                if (isAlertActive) {
                    isAlertActive = false
                    clearJammingAlertNotification()
                }
                updateForegroundNotificationText("Monitoreando estabilidad de señal celular y Wi-Fi...")
            }
        }
    }

    private fun createNotificationChannels() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Detector de Inhibidores e Redes",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Servicio activo monitoreando señales de red en segundo plano"
        }
        notificationManager.createNotificationChannel(channel)

        val alertChannel = NotificationChannel(
            ALERT_CHANNEL_ID,
            "Alertas de Seguridad de Red",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alertas sobre pérdida anómala de red e inhibición de señal"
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
            .setContentTitle("Detector de Inhibidores Activo")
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

    private fun sendJammingAlertNotification() {
        val intent = Intent(this, HomeActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val alertNotification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setContentTitle("¡ALERTA DE SEGURIDAD!")
            .setContentText("Se detectó una caída anómala de señal (Posible Inhibidor / Jamming)")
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

    private fun clearJammingAlertNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(ALERT_NOTIFICATION_ID)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        elevatorSensorDetector.stopListening()
        clearJammingAlertNotification()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }
}
