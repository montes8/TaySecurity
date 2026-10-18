package com.tay.taysecurity.android.ui.home.extra.detectors

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.camera2.CameraManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.ui.home.extra.hadware.DetectorControlCard
import com.tay.taysecurity.android.ui.home.extra.hadware.StatusItemCard
import com.tay.taysecurity.android.ui.home.service.SecurityDetectorService
import com.tay.taysecurity.android.ui.home.service.updateSecurityDetectorService

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun CameraDetectorScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(SecurityDetectorService.PREFS_NAME, Context.MODE_PRIVATE) }
    var isCameraDetectorEnabled by remember {
        mutableStateOf(prefs.getBoolean(SecurityDetectorService.KEY_CAMERA_ENABLED, false))
    }

    var isCameraInUse by remember { mutableStateOf(false) }

    fun onDetectorToggle(enabled: Boolean) {
        isCameraDetectorEnabled = enabled
        prefs.edit().putBoolean(SecurityDetectorService.KEY_CAMERA_ENABLED, enabled).apply()
        updateSecurityDetectorService(context)
    }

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

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Detector de Cámara en Segundo Plano",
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
            Text(
                text = "Control del Detector en Segundo Plano",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            DetectorControlCard(
                title = "Monitoreo de Cámara en Segundo Plano",
                description = "Mantiene un observador activo para notificarte si alguna app en segundo plano o troyano intenta abrir la cámara sin permiso.",
                isChecked = isCameraDetectorEnabled,
                onCheckedChange = { onDetectorToggle(it) },
                icon = Icons.Default.CameraAlt
            )

            Text(
                text = "Estado del Sensor de Cámara en Tiempo Real",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            StatusItemCard(
                title = "Sensor Físico de Cámara",
                statusText = if (isCameraInUse) "¡Cámara Activa!" else "Inactiva (Seguro)",
                isGood = !isCameraInUse,
                description = if (isCameraInUse)
                    "Atención: El sensor de cámara está abierto y capturando video en este momento."
                else
                    "El sensor de cámara está libre y sin uso de aplicaciones en segundo plano.",
                icon = Icons.Default.Security
            )

            Text(
                text = "Información sobre Espionaje de Cámara",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            InfoGuideCard(
                title = "¿Cómo protege esta función?",
                description = "Ciertos tipos de spyware intentan activar la cámara en segundo plano. Este detector te notificará inmediatamente ante cualquier uso del hardware.",
                icon = Icons.Default.Info
            )
        }
    }
}
