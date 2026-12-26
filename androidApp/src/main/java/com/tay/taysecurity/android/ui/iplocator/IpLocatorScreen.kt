package com.tay.taysecurity.android.ui.iplocator

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.tay.taysecurity.android.component.TopBarBack

@SuppressLint("UnusedMaterialScaffoldPaddingParameter", "SetJavaScriptEnabled")
@Composable
fun IpLocatorScreen(
    viewModel: IpLocatorViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state = viewModel.uiState
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopBarBack(title = "Localizador de IP", openClick = onBack)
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
                text = "Escribe una IP pública o un dominio (ej. 8.8.8.8 o google.com) para ver su ubicación aproximada y su proveedor.",
                color = Color.LightGray,
                fontSize = 12.sp
            )

            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                label = { Text("IP o dominio", color = Color.Gray) },
                placeholder = { Text("Ej: 200.48.225.130 o google.com", color = Color(0xFF666666)) },
                singleLine = true,
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar", tint = Color.Gray)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    textColor = Color.White,
                    cursorColor = Color.Magenta,
                    focusedBorderColor = Color.Magenta,
                    unfocusedBorderColor = Color(0xFF444444)
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { viewModel.locate() },
                enabled = !state.isLoading,
                colors = ButtonDefaults.buttonColors(backgroundColor = Color.Magenta),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Localizar", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            state.errorMessage?.let { msg ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    backgroundColor = Color(0xFF221515),
                    border = BorderStroke(1.dp, Color.Red),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        color = Color(0xFFFF8A80),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            state.result?.let { r ->
                val mapHtml = remember(r.latitude, r.longitude) { buildSingleMapHtml(r) }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = Color(0xFF181818),
                    border = BorderStroke(1.dp, Color.Magenta),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = r.flagEmoji.ifBlank { "🌍" }, fontSize = 24.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = listOf(r.city, r.region).filter { it.isNotBlank() }.joinToString(", ").ifBlank { r.country },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                                Text(
                                    text = r.country + (if (r.countryCode.isNotBlank()) " (${r.countryCode})" else ""),
                                    color = Color.LightGray,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    webViewClient = WebViewClient()
                                }
                            },
                            update = { wv ->
                                if (wv.tag != mapHtml) {
                                    wv.tag = mapHtml
                                    wv.loadDataWithBaseURL("https://www.openstreetmap.org", mapHtml, "text/html", "UTF-8", null)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        InfoRow("IP", r.ip)
                        InfoRow("Proveedor (ISP)", r.isp.ifBlank { "No disponible" })
                        if (r.org.isNotBlank() && r.org != r.isp) InfoRow("Organización", r.org)
                        InfoRow("Coordenadas", "${r.latitude}, ${r.longitude}")
                        if (r.timezone.isNotBlank()) InfoRow("Zona horaria", r.timezone)

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                val uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${r.latitude},${r.longitude}")
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            },
                            colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF2E2E2E)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null, tint = Color.Magenta, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ver en el mapa completo", color = Color.White, fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "⚠️ Ubicación aproximada (nivel ciudad/proveedor). No corresponde a una dirección exacta ni identifica a una persona.",
                            color = Color.Gray,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            if (state.result == null && state.errorMessage == null && !state.isLoading) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Icon(Icons.Default.Public, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Solo funciona con IPs públicas. Las IPs locales (192.168.x.x) no tienen ubicación.",
                        color = Color.Gray,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

/** Mapa Leaflet (OpenStreetMap) con un marcador en la ubicación de la IP. */
private fun buildSingleMapHtml(r: IpLocationResult): String {
    val safeLabel = "${r.city}, ${r.country} (${r.ip})".replace("\\", " ").replace("\"", " ")
    return """
        <!DOCTYPE html><html><head>
        <meta name='viewport' content='width=device-width, initial-scale=1.0'>
        <link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>
        <script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>
        <style>html,body,#map{height:100%;margin:0;padding:0;background:#111}</style>
        </head><body><div id='map'></div>
        <script>
          var map=L.map('map',{attributionControl:false}).setView([${r.latitude},${r.longitude}],11);
          L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19}).addTo(map);
          L.marker([${r.latitude},${r.longitude}]).addTo(map).bindPopup("$safeLabel");
        </script></body></html>
    """.trimIndent()
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.Gray, fontSize = 12.sp)
        Text(
            text = value,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}
