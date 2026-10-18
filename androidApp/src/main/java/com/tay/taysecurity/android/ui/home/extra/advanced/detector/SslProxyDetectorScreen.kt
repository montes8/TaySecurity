package com.tay.taysecurity.android.ui.home.extra.advanced.detector

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.ui.home.extra.hadware.StatusItemCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.security.KeyStore

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun SslProxyDetectorScreen(
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var isScanning by remember { mutableStateOf(false) }
    var scanResultTitle by remember { mutableStateOf("Escáner de Certificados y Proxy listo") }
    var scanResultDetails by remember { mutableStateOf("Presiona 'Ejecutar Escáner' para analizar certificados CA de usuario y servidores proxy de intercepción.") }
    var isSafe by remember { mutableStateOf(true) }

    fun runScanner() {
        scope.launch {
            isScanning = true
            scanResultTitle = "Analizando almacén de certificados..."
            scanResultDetails = "Comprobando certificados de usuario y proxy activo..."
            delay(2000)

            val proxyHost = System.getProperty("http.proxyHost")
            var userCertCount = 0

            try {
                val ks = KeyStore.getInstance("AndroidCAStore")
                ks.load(null, null)
                val aliases = ks.aliases()
                while (aliases.hasMoreElements()) {
                    val alias = aliases.nextElement()
                    if (alias.startsWith("user:")) {
                        userCertCount++
                    }
                }
            } catch (_: Exception) {}

            if (!proxyHost.isNull_or_Empty() || userCertCount > 0) {
                isSafe = false
                scanResultTitle = "¡INTERCEPCIÓN / PROXY DETECTADO!"
                scanResultDetails = "Se encontraron $userCertCount certificados de usuario no oficiales o un Proxy configurado ($proxyHost). Tu tráfico HTTPS podría estar siendo interceptado (Ataque MitM)."
            } else {
                isSafe = true
                scanResultTitle = "Cifrado HTTPS Seguro"
                scanResultDetails = "Sin certificados CA de usuario sospechosos ni servidores proxy de captura configurados."
            }
            isScanning = false
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Certificados SSL y Proxies (MitM)",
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
                title = "¿Qué hace este detector?",
                description = "Detecta si existen certificados CA de usuario sospechosos instalados o servidores Proxy de captura configurados para interceptar tu tráfico HTTPS (Ataques MitM / Burp Suite)."
            )

            Button(
                onClick = { runScanner() },
                enabled = !isScanning,
                colors = ButtonDefaults.buttonColors(backgroundColor = Color.Magenta),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (isScanning) "Analizando Cifrado..." else "Ejecutar Escáner SSL / Proxy",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Text(
                text = "Resultado del Análisis",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )

            StatusItemCard(
                title = scanResultTitle,
                statusText = if (isScanning) "Analizando..." else if (isSafe) "HTTPS Seguro" else "¡Intercepción!",
                isGood = isSafe,
                description = scanResultDetails,
                icon = Icons.Default.Lock
            )
        }
    }
}

private fun String?.isNull_or_Empty(): Boolean = this == null || this.isEmpty()
