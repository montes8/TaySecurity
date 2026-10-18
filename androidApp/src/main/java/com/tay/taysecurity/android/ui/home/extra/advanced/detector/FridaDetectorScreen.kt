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
import androidx.compose.material.icons.filled.BugReport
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun FridaDetectorScreen(
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var isScanning by remember { mutableStateOf(false) }
    var scanResultTitle by remember { mutableStateOf("Escáner de Memoria Frida listo") }
    var scanResultDetails by remember { mutableStateOf("Presiona 'Escanear Memoria' para buscar herramientas de inyección dinámica (Frida / Xposed).") }
    var isSafe by remember { mutableStateOf(true) }

    fun runScanner() {
        scope.launch {
            isScanning = true
            scanResultTitle = "Inspeccionando procesos y memoria RAM..."
            scanResultDetails = "Probando puerto 27042 e inspeccionando librerías dinámicas..."
            delay(1500)

            var isFridaPortOpen = false
            withContext(Dispatchers.IO) {
                try {
                    val socket = Socket()
                    socket.connect(InetSocketAddress("127.0.0.1", 27042), 200)
                    socket.close()
                    isFridaPortOpen = true
                } catch (_: Exception) {}
            }

            var isFridaLibraryLoaded = false
            try {
                val mapsFile = File("/proc/self/maps")
                if (mapsFile.exists()) {
                    val content = mapsFile.readText()
                    if (content.contains("frida", ignoreCase = true) || content.contains("xposed", ignoreCase = true)) {
                        isFridaLibraryLoaded = true
                    }
                }
            } catch (_: Exception) {}

            if (isFridaPortOpen || isFridaLibraryLoaded) {
                isSafe = false
                scanResultTitle = "¡INYECCIÓN EN MEMORIA DETECTADA!"
                scanResultDetails = "Se detectaron módulos de inyección de código en tiempo real (Frida/Xposed). Tu entorno no es seguro."
            } else {
                isSafe = true
                scanResultTitle = "Memoria Integración Segura"
                scanResultDetails = "No se detectaron servidores de inyección de código ni librerías de Frida/Xposed activas en la RAM."
            }
            isScanning = false
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Inyección en Memoria (Frida / Xposed)",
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
                description = "Inspecciona la memoria RAM en busca de servidores o módulos de inyección de código dinámico en tiempo real (Frida / Xposed)."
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
                    text = if (isScanning) "Inspeccionando Memoria..." else "Escanear Memoria (Frida)",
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
                statusText = if (isScanning) "Inspeccionando..." else if (isSafe) "Integridad OK" else "¡Inyección!",
                isGood = isSafe,
                description = scanResultDetails,
                icon = Icons.Default.BugReport
            )
        }
    }
}
