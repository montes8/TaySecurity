package com.tay.taysecurity.android.ui.iplocator

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Place
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.tay.taysecurity.android.component.TopBarBack

@SuppressLint("UnusedMaterialScaffoldPaddingParameter", "SetJavaScriptEnabled")
@Composable
fun MultiIpScreen(
    viewModel: MultiIpViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state = viewModel.uiState

    Scaffold(
        topBar = {
            TopBarBack(title = "Triangulación de IPs", openClick = onBack)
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
                text = "Separa cada IP o dominio con una COMA (,).\nEjemplo:  200.48.225.130, 8.8.8.8, 1.1.1.1\n(También vale un espacio o un salto de línea entre ellas; NO uses guion.)",
                color = Color.LightGray,
                fontSize = 12.sp
            )
            Text(
                text = "Se ubicarán todas y se unirán con líneas en el mapa. ¿Solo quieres ver cómo se ve un recorrido? Usa el botón \"Recorrido de ejemplo por Lima\".",
                color = Color.Gray,
                fontSize = 11.sp
            )

            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                label = { Text("IPs o dominios", color = Color.Gray) },
                placeholder = { Text("200.48.225.130, 8.8.8.8, 1.1.1.1", color = Color(0xFF666666)) },
                maxLines = 4,
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar", tint = Color.Gray)
                        }
                    }
                },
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
                    Icon(Icons.Default.Hub, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Localizar y trazar", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = { viewModel.loadLimaDemo() },
                colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF2A2A2A)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Icon(Icons.Default.Place, contentDescription = null, tint = Color.Magenta, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Recorrido de ejemplo por Lima", color = Color.White)
            }

            state.errorMessage?.let { msg ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    backgroundColor = Color(0xFF221515),
                    border = BorderStroke(1.dp, Color.Red),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = msg, color = Color(0xFFFF8A80), fontSize = 13.sp, modifier = Modifier.padding(14.dp))
                }
            }

            if (state.located.isNotEmpty()) {
                val html = remember(state.located) { buildMapHtml(state.located) }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = Color(0xFF181818),
                    border = BorderStroke(1.dp, Color.Magenta),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                webViewClient = WebViewClient()
                            }
                        },
                        update = { wv ->
                            if (wv.tag != html) {
                                wv.tag = html
                                wv.loadDataWithBaseURL("https://www.openstreetmap.org", html, "text/html", "UTF-8", null)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                // Lista de ubicaciones encontradas
                state.located.forEachIndexed { index, loc ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        backgroundColor = Color(0xFF1A1A1A),
                        border = BorderStroke(1.dp, Color(0xFF333333)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(Icons.Default.Place, contentDescription = null, tint = Color.Magenta, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${index + 1}. ${loc.ip}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(loc.label, color = Color.LightGray, fontSize = 12.sp)
                                if (loc.isp.isNotBlank()) {
                                    Text(loc.isp, color = Color.Gray, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (state.failed.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    backgroundColor = Color(0xFF1A1A1A),
                    border = BorderStroke(1.dp, Color(0xFF553300)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("No se pudieron ubicar (privadas o inválidas):", color = Color(0xFFFFB74D), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(state.failed.joinToString(", "), color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }

            Text(
                text = "⚠️ Las ubicaciones son aproximadas (nivel ciudad/proveedor). Las líneas solo unen esas posiciones; no representan la ruta real del tráfico.",
                color = Color.Gray,
                fontSize = 10.sp
            )
        }
    }
}

/** Construye un mapa Leaflet (OpenStreetMap) con un marcador por IP y una línea que las une. */
private fun buildMapHtml(points: List<LocatedIp>): String {
    val pts = points.joinToString(",") { p ->
        val safeLabel = "${p.label} (${p.ip})".replace("\\", " ").replace("\"", " ")
        "[${p.latitude},${p.longitude},\"$safeLabel\"]"
    }
    return """
        <!DOCTYPE html><html><head>
        <meta name='viewport' content='width=device-width, initial-scale=1.0'>
        <link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>
        <script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>
        <style>html,body,#map{height:100%;margin:0;padding:0;background:#111}</style>
        </head><body><div id='map'></div>
        <script>
          var pts=[$pts];
          var map=L.map('map',{attributionControl:false});
          L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19}).addTo(map);
          var ll=[];
          pts.forEach(function(p,i){var m=L.marker([p[0],p[1]]).addTo(map);m.bindPopup((i+1)+'. '+p[2]);ll.push([p[0],p[1]]);});
          if(ll.length>1){L.polyline(ll,{color:'#ff00ff',weight:3}).addTo(map);}
          if(ll.length==1){map.setView(ll[0],12);}
          else if(ll.length>1){map.fitBounds(ll,{padding:[30,30]});}
        </script></body></html>
    """.trimIndent()
}
