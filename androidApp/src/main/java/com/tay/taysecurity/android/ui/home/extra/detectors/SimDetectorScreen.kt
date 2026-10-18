package com.tay.taysecurity.android.ui.home.extra.detectors

import android.annotation.SuppressLint
import android.content.Context
import android.telephony.TelephonyManager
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
import androidx.compose.material.icons.filled.SdCard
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
fun SimDetectorScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(SecurityDetectorService.PREFS_NAME, Context.MODE_PRIVATE) }
    var isSimDetectorEnabled by remember {
        mutableStateOf(prefs.getBoolean(SecurityDetectorService.KEY_SIM_ENABLED, false))
    }

    var isSimAbsent by remember { mutableStateOf(false) }
    var simOperatorName by remember { mutableStateOf("Desconocido") }

    fun onDetectorToggle(enabled: Boolean) {
        isSimDetectorEnabled = enabled
        prefs.edit().putBoolean(SecurityDetectorService.KEY_SIM_ENABLED, enabled).apply()
        updateSecurityDetectorService(context)
    }

    LaunchedEffect(Unit) {
        while (true) {
            val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val simState = telephonyManager?.simState
            isSimAbsent = (simState == TelephonyManager.SIM_STATE_ABSENT)
            simOperatorName = telephonyManager?.simOperatorName?.ifEmpty { "Detectado" } ?: "Sin SIM"
            delay(2000)
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Detector de Cambio / Extracción de SIM",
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
                title = "Monitoreo de Tarjeta SIM en Segundo Plano",
                description = "Notifica inmediatamente si la tarjeta SIM es extraída, modificada o cambiada sin autorización (Protección Anti SIM-Swapping).",
                isChecked = isSimDetectorEnabled,
                onCheckedChange = { onDetectorToggle(it) },
                icon = Icons.Default.SdCard
            )

            Text(
                text = "Estado de la Tarjeta SIM en Tiempo Real",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            StatusItemCard(
                title = "Operador SIM: $simOperatorName",
                statusText = if (isSimAbsent) "¡SIM Extraída / Ausente!" else "SIM Presente (Seguro)",
                isGood = !isSimAbsent,
                description = if (isSimAbsent)
                    "Atención: La tarjeta SIM no está presente en la bandeja o fue retirada."
                else
                    "Tarjeta SIM detectada correctamente en el dispositivo.",
                icon = Icons.Default.Security
            )

            Text(
                text = "Información sobre Ataques SIM Swapping",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            InfoGuideCard(
                title = "¿Qué es el SIM Swapping?",
                description = "Es una técnica de robo donde delincuentes duplican o retiran tu tarjeta SIM para interceptar tus códigos SMS de verificación bancaria y redes sociales.",
                icon = Icons.Default.Info
            )
        }
    }
}
