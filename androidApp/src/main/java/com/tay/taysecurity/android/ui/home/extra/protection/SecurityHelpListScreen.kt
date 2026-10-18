package com.tay.taysecurity.android.ui.home.extra.protection

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.component.TayCardItemNext
import com.tay.taysecurity.android.component.navigation.DestinationsMain
import com.tay.taysecurity.android.model.InfoModel
import com.tay.taysecurity.android.utils.infoBlockingCall
import com.tay.taysecurity.android.utils.messageBlockingCall
import com.tay.taysecurity.android.utils.messageBlockingGps
import com.tay.taysecurity.android.utils.messageBlockingImage
import com.tay.taysecurity.android.utils.messageBlockingSms
import com.tay.taysecurity.android.utils.parseFromString
import com.tay.taysecurity.android.utils.titleBlockingCall
import com.tay.taysecurity.android.utils.titleBlockingGps
import com.tay.taysecurity.android.utils.titleBlockingImage
import com.tay.taysecurity.android.utils.titleBlockingSms

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun SecurityHelpListScreen(
    navController: NavHostController,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopBarBack(
                title = "Guía de Ayuda y Bloqueos",
                openClick = onBack
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            TayCardItemNext(
                text = titleBlockingCall,
                subText = infoBlockingCall
            ) {
                navController.navigate(
                    DestinationsMain.InfoScreen(
                        parseFromString(InfoModel(title = titleBlockingCall, message = messageBlockingCall))
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            TayCardItemNext(
                text = titleBlockingSms,
                subText = infoBlockingCall
            ) {
                navController.navigate(
                    DestinationsMain.InfoScreen(
                        parseFromString(InfoModel(title = titleBlockingSms, message = messageBlockingSms))
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            TayCardItemNext(
                text = titleBlockingGps,
                subText = infoBlockingCall
            ) {
                navController.navigate(
                    DestinationsMain.InfoScreen(
                        parseFromString(InfoModel(title = titleBlockingGps, message = messageBlockingGps))
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            TayCardItemNext(
                text = titleBlockingImage,
                subText = infoBlockingCall
            ) {
                navController.navigate(
                    DestinationsMain.InfoScreen(
                        parseFromString(InfoModel(title = titleBlockingImage, message = messageBlockingImage))
                    )
                )
            }
        }
    }
}
