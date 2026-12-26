package com.tay.taysecurity.android.ui.iplocator

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Place
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.tay.taysecurity.android.component.TopBarBack

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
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
                text = "Se ubicarán todas y se unirán con líneas en el mapa, de un punto al siguiente.",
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
                val context = LocalContext.current

                val points = remember(state.located) {
                    state.located.map { LatLng(it.latitude, it.longitude) }
                }
                val cameraPositionState = rememberCameraPositionState {
                    position = CameraPosition.fromLatLngZoom(points.firstOrNull() ?: LatLng(0.0, 0.0), 3f)
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = Color(0xFF181818),
                    border = BorderStroke(1.dp, Color.Magenta),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GoogleMap(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
                        cameraPositionState = cameraPositionState,
                        onMapLoaded = {
                            runCatching {
                                if (points.size == 1) {
                                    cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(points[0], 11f))
                                } else if (points.size > 1) {
                                    val bounds = LatLngBounds.builder().apply { points.forEach { include(it) } }.build()
                                    cameraPositionState.move(CameraUpdateFactory.newLatLngBounds(bounds, 120))
                                }
                            }
                        }
                    ) {
                        state.located.forEachIndexed { i, loc ->
                            Marker(
                                state = MarkerState(position = points[i]),
                                title = "${i + 1}. ${loc.ip}",
                                snippet = loc.label
                            )
                        }
                        if (points.size > 1) {
                            Polyline(points = points, color = Color.Magenta, width = 8f)
                        }
                    }
                }

                Text(
                    text = "Mapa interactivo: pellizca para acercar y ver calles. Los puntos van unidos por líneas rectas.",
                    color = Color.Gray,
                    fontSize = 11.sp
                )

                Button(
                    onClick = {
                        val url = buildGoogleMapsRouteUrl(state.located)
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(backgroundColor = Color.Magenta),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ver recorrido en Google Maps", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Text(
                    text = "Se abrirá Google Maps con los ${state.located.size} puntos unidos por una ruta (de un punto al siguiente).",
                    color = Color.Gray,
                    fontSize = 11.sp
                )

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

/**
 * Enlace de Google Maps que une todos los puntos con una ruta (de uno al siguiente).
 * Con un solo punto, abre el mapa centrado en esa ubicación.
 */
private fun buildGoogleMapsRouteUrl(points: List<LocatedIp>): String {
    return if (points.size == 1) {
        val p = points[0]
        "https://www.google.com/maps/search/?api=1&query=${p.latitude},${p.longitude}"
    } else {
        val path = points.joinToString("/") { "${it.latitude},${it.longitude}" }
        "https://www.google.com/maps/dir/$path"
    }
}
