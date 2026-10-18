package com.tay.taysecurity.android.ui.home.extra

import android.annotation.SuppressLint
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.tay.taysecurity.android.R
import com.tay.taysecurity.android.component.TayCardItemNext
import com.tay.taysecurity.android.component.navigation.DestinationsMain

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun ExtraScreen(navController: NavHostController) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(start = 8.dp, end = 8.dp, bottom = 140.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            AndroidLogo(
                backgroundColor = Color.White,
                contentColor = Color.Black,
                padding = 15.dp
            )
        }

        Text(
            text = stringResource(R.string.title_helps_view),
            color = Color.Magenta,
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
            fontFamily = FontFamily(Font(R.font.gabi_regular)),
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        TayCardItemNext(
            text = "Guía de Protecciones y Bloqueos",
            subText = "Consulta las explicaciones sobre llamadas, SMS, GPS y más."
        ) {
            navController.navigate(DestinationsMain.SecurityHelpListScreen)
        }

        Spacer(modifier = Modifier.height(16.dp))

        TayCardItemNext(
            text = "Monitor de Hardware y Privacidad",
            subText = "Monitorea el uso de micrófono, GPS, bloqueo PIN y biometría."
        ) {
            navController.navigate(DestinationsMain.PrivacyStatusScreen)
        }

        Spacer(modifier = Modifier.height(16.dp))

        TayCardItemNext(
            text = "Configuración de Detectores",
            subText = "Gestiona y configura los detectores de seguridad y red en segundo plano."
        ) {
            navController.navigate(DestinationsMain.DetectorsListScreen)
        }

        Spacer(modifier = Modifier.height(16.dp))

        TayCardItemNext(
            text = "Detectores Avanzados (Hacking Ético)",
            subText = "Escáneres avanzados: IMSI Catchers, Certificados SSL, Puertos locales y Teclados."
        ) {
            navController.navigate(DestinationsMain.AdvancedDetectorsListScreen)
        }
    }
}

@Composable
fun AndroidLogo(
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    contentColor: Color,
    padding: Dp = 0.dp
) {
    val eyesOffset = remember { mutableFloatStateOf(0.0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "eyeAnimation")
    val animatedEyeOffset by infiniteTransition.animateFloat(
        initialValue = -22f,
        targetValue = 22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eyeOffset"
    )

    Canvas(
        modifier = modifier
            .width(150.dp).height(150.dp)
            .padding(padding)
            .background(backgroundColor)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        eyesOffset.floatValue += dragAmount.x * 0.50f
                    },
                    onDragEnd = {
                        eyesOffset.floatValue = 0f
                    }
                )
            }
    ) {
        val totalOffset = animatedEyeOffset + eyesOffset.floatValue

        drawArc(
            startAngle = -180f,
            sweepAngle = 180f,
            useCenter = false,
            color = contentColor,
            size = Size(size.minDimension, size.minDimension),
            topLeft = Offset(0f, size.minDimension * 0.5f)
        )

        drawCircle(
            color = Color.Magenta,
            center = Offset(size.minDimension * 0.3f + totalOffset, size.minDimension * 0.8f),
            radius = size.minDimension * 0.040f
        )

        drawCircle(
            color = Color.Magenta,
            center = Offset(size.minDimension * 0.7f + totalOffset, size.minDimension * 0.8f),
            radius = size.minDimension * 0.040f
        )

        rotate(
            degrees = 340f,
            pivot = Offset(size.minDimension * 0.2f, size.minDimension * 0.4f)
        ) {
            drawRoundRect(
                color = contentColor,
                size = Size(size.minDimension * 0.035f, size.minDimension * 0.22f),
                cornerRadius = CornerRadius(size.minDimension * 0.02f),
                topLeft = Offset(size.minDimension * 0.2f + (eyesOffset.floatValue * 0.3f), size.minDimension * 0.4f)
            )
        }

        rotate(
            degrees = 20f,
            pivot = Offset(size.minDimension * 0.8f, size.minDimension * 0.4f)
        ) {
            drawRoundRect(
                color = contentColor,
                size = Size(size.minDimension * 0.035f, size.minDimension * 0.22f),
                cornerRadius = CornerRadius(size.minDimension * 0.02f),
                topLeft = Offset(size.minDimension * 0.8f + (eyesOffset.floatValue * 0.3f), size.minDimension * 0.4f)
            )
        }
    }
}
