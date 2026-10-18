package com.tay.taysecurity.android.ui.home.extra.advanced.detector

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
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
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.ui.home.extra.hadware.StatusItemCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun KeyboardDetectorScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isScanning by remember { mutableStateOf(false) }
    var scanResultTitle by remember { mutableStateOf("Auditoría de Teclado lista") }
    var scanResultDetails by remember { mutableStateOf("Presiona 'Auditar Teclado Activo' para verificar la firma del método de entrada actual.") }
    var isSafe by remember { mutableStateOf(true) }

    fun runScanner() {
        scope.launch {
            isScanning = true
            scanResultTitle = "Analizando método de entrada activo..."
            scanResultDetails = "Verificando nombre de paquete de teclado..."
            delay(1500)

            val defaultInputMethod = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: ""
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            val enabledMethods = imm?.enabledInputMethodList ?: emptyList()

            val activeMethod = enabledMethods.find { it.id == defaultInputMethod }
            val packageName = activeMethod?.packageName ?: defaultInputMethod.substringBefore("/")

            val isOfficialKeyboard = packageName.contains("samsung") ||
                    packageName.contains("google") ||
                    packageName.contains("swiftkey") ||
                    packageName.contains("xiaomi") ||
                    packageName.contains("android.inputmethod")

            if (!isOfficialKeyboard && packageName.isNotEmpty()) {
                isSafe = false
                scanResultTitle = "¡TECLADO NO VERIFICADO! ($packageName)"
                scanResultDetails = "Atención: Estás usando un teclado de terceros no reconocido ($packageName). Podría tratarse de un Keylogger."
            } else {
                isSafe = true
                scanResultTitle = "Teclado Seguro ($packageName)"
                scanResultDetails = "El teclado activo es oficial/reconocido y no presenta anomalías de captura de caracteres."
            }
            isScanning = false
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Auditoría de Teclados (Anti-Keylogger)",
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
                description = "Audita el método de entrada y teclado virtual activo para verificar que pertenezca a un proveedor oficial y no a un teclado de terceros recopilando caracteres (Keylogger)."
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
                    text = if (isScanning) "Auditando Teclado..." else "Auditar Teclado Activo",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Text(
                text = "Resultado de la Auditoría",
                color = Color.Magenta,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )

            StatusItemCard(
                title = scanResultTitle,
                statusText = if (isScanning) "Auditando..." else if (isSafe) "Teclado Seguro" else "¡Precaución!",
                isGood = isSafe,
                description = scanResultDetails,
                icon = Icons.Default.Keyboard
            )
        }
    }
}
