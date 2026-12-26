package com.tay.taysecurity.android.ui.iplocator

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

/**
 * Mapa de Google con un marcador por punto y, opcionalmente, una línea recta
 * que los une en orden. Encuadra automáticamente todos los puntos.
 */
@Composable
fun RouteMap(
    modifier: Modifier,
    points: List<LatLng>,
    titles: List<String>,
    snippets: List<String>,
    drawLine: Boolean
) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(points.firstOrNull() ?: LatLng(0.0, 0.0), 3f)
    }
    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        onMapLoaded = {
            runCatching {
                if (points.size == 1) {
                    cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(points[0], 12f))
                } else if (points.size > 1) {
                    val bounds = LatLngBounds.builder().apply { points.forEach { include(it) } }.build()
                    cameraPositionState.move(CameraUpdateFactory.newLatLngBounds(bounds, 120))
                }
            }
        }
    ) {
        points.forEachIndexed { i, p ->
            Marker(
                state = MarkerState(position = p),
                title = titles.getOrNull(i) ?: "",
                snippet = snippets.getOrNull(i) ?: ""
            )
        }
        if (drawLine && points.size > 1) {
            Polyline(points = points, color = Color.Magenta, width = 8f)
        }
    }
}

/**
 * Mapa a pantalla completa (fuera del scroll de la pantalla), para poder moverse
 * y hacer zoom libremente sin que el desplazamiento vertical interfiera.
 */
@Composable
fun FullScreenMapDialog(
    points: List<LatLng>,
    titles: List<String>,
    snippets: List<String>,
    drawLine: Boolean,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            RouteMap(
                modifier = Modifier.fillMaxSize(),
                points = points,
                titles = titles,
                snippets = snippets,
                drawLine = drawLine
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .background(Color(0xCC000000), CircleShape)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.White)
            }
        }
    }
}
