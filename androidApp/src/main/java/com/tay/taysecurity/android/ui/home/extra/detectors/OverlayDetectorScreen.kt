package com.tay.taysecurity.android.ui.home.extra.detectors

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Security
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.delay

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun OverlayDetectorScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(SecurityDetectorService.PREFS_NAME, Context.MODE_PRIVATE) }
    var isOverlayDetectorEnabled by remember {
        mutableStateOf(prefs.getBoolean(SecurityDetectorService.KEY_OVERLAY_ENABLED, false))
    }

    var canDrawOverlays by remember { mutableStateOf(false) }

    fun onDetectorToggle(enabled: Boolean) {
        isOverlayDetectorEnabled = enabled
        prefs.edit().putBoolean(SecurityDetectorService.KEY_OVERLAY_ENABLED, enabled).apply()
        updateSecurityDetectorService(context)
    }

    LaunchedEffect(Unit) {
        while (true) {
            canDrawOverlays = Settings.canDrawOverlays(context)
            delay(2000)
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Detector de Overlays y Accesibilidad",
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
                title = "Monitoreo de Overlays y Pantallas Sobrepuestas",
                description = "Notifica si aplicaciones de terceros tienen o usan permisos para dibujar pantallas sobrepuestas (Tapjacking / Falsas pantallas bancarias).",
                isChecked = isOverlayDetectorEnabled,
                onCheckedChange = { onDetectorToggle(it) },
                icon = Icons.Default.Layers
            )

            Text(
                text = "Estado de Permisos de Pantalla Sobrepuesta",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            StatusItemCard(
                title = "Permiso de Pantallas Sobrepuestas",
                statusText = if (canDrawOverlays) "¡Permiso Habilitado!" else "Sin Permisos (Seguro)",
                isGood = !canDrawOverlays,
                description = if (canDrawOverlays)
                    "Atención: Hay permiso concedido para dibujar sobre otras aplicaciones. Revisa qué apps tienen este permiso activo."
                else
                    "Ninguna app no autorizada está sobreponiendo pantallas.",
                icon = Icons.Default.Security
            )

            Text(
                text = "Información sobre Ataques Overlay (Tapjacking)",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            InfoGuideCard(
                title = "¿Qué es un ataque Overlay / Tapjacking?",
                description = "Una aplicación troyana muestra una pantalla falsa sobre una aplicación bancaria o de pagos legítima para capturar tus credenciales sin que te des cuenta.",
                icon = Icons.Default.Info
            )
        }
    }
}
