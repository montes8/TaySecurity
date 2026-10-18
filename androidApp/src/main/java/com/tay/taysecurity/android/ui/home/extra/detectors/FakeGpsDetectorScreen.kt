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
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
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
fun FakeGpsDetectorScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(SecurityDetectorService.PREFS_NAME, Context.MODE_PRIVATE) }
    var isFakeGpsDetectorEnabled by remember {
        mutableStateOf(prefs.getBoolean(SecurityDetectorService.KEY_FAKE_GPS_ENABLED, false))
    }

    var isMockLocationActive by remember { mutableStateOf(false) }

    fun onDetectorToggle(enabled: Boolean) {
        isFakeGpsDetectorEnabled = enabled
        prefs.edit().putBoolean(SecurityDetectorService.KEY_FAKE_GPS_ENABLED, enabled).apply()
        updateSecurityDetectorService(context)
    }

    LaunchedEffect(Unit) {
        while (true) {
            @Suppress("DEPRECATION")
            isMockLocationActive = Settings.Secure.getInt(context.contentResolver, Settings.Secure.ALLOW_MOCK_LOCATION, 0) != 0
            delay(2000)
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Detector de Ubicación Falsa (Fake GPS)",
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
                title = "Monitoreo de Fake GPS en Segundo Plano",
                description = "Monitorea continuamente si existen aplicaciones alterando la ubicación GPS real del dispositivo.",
                isChecked = isFakeGpsDetectorEnabled,
                onCheckedChange = { onDetectorToggle(it) },
                icon = Icons.Default.GpsFixed
            )

            Text(
                text = "Estado de Ubicación GPS en Tiempo Real",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            StatusItemCard(
                title = "Proveedor de Ubicación GPS",
                statusText = if (isMockLocationActive) "¡Ubicación Simulada!" else "Ubicación Real (Seguro)",
                isGood = !isMockLocationActive,
                description = if (isMockLocationActive)
                    "Atención: Se detectó una aplicación simulando o falseando la ubicación del teléfono."
                else
                    "Ubicación por satélites reales sin fuentes simuladas.",
                icon = Icons.Default.Security
            )

            Text(
                text = "Información sobre Fake GPS",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            InfoGuideCard(
                title = "¿Por qué es importante detectar Fake GPS?",
                description = "Ciertas herramientas o aplicaciones maliciosas intentan suplantar la ubicación geográfica real para engañar servicios de seguridad o geolocalización.",
                icon = Icons.Default.Info
            )
        }
    }
}
