package com.tay.taysecurity.android.utils.services

import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.util.Log
import com.tay.taysecurity.android.utils.getAllContactsMerged
import com.tay.taysecurity.android.utils.manager.TaySureCall
import com.tay.taysecurity.android.utils.uiTayViewCall
import com.tay.taysecurity.android.utils.validNumberBlocking
import com.tay.taysecurity.usecases.BlockingUseCase
import com.tay.taysecurity.usecases.TaySureUseCase
import com.tay.taysecurity.utils.SECURITY_TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TaySureCallService : InCallService() {
    private val blockingUseCase: BlockingUseCase = BlockingUseCase()
    private var taySureUseCase: TaySureUseCase? = null
    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + job)

    companion object {
        var instance: TaySureCallService? = null
            private set

        fun toggleSpeaker(isSpeaker: Boolean) {
            instance?.let { service ->
                val route = if (isSpeaker) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
                service.setAudioRoute(route)
            }
        }

        fun toggleMute(isMuted: Boolean) {
            instance?.let { service ->
                service.setMuted(isMuted)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        taySureUseCase = TaySureUseCase(application)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance == this) {
            instance = null
        }
    }

    override fun onCallAdded(call: Call?) {
        super.onCallAdded(call)
        if (call == null) return
        TaySureCall.taySureCall = call

        val handle = call.details?.handle?.schemeSpecificPart
        if (!handle.isNullOrBlank()) {
            TaySureCall.taySureNumber = handle
        }

        scope.launch {
            val dataShared = taySureUseCase?.getDataSecurity()
            val contactsFromDb = blockingUseCase.getContactAll()
            val mergedContacts = application.getAllContactsMerged()

            val listContact = (TaySureCall.listContact + contactsFromDb + mergedContacts).distinctBy { contact ->
                contact.phoneNumber.filter { it.isDigit() }
            }
            val number = TaySureCall.taySureNumber
            val validNumber = validNumberBlocking(listContact, number)

            Log.d(SECURITY_TAG, "Call added: $number, isUnknown=$validNumber, contactsCount=${listContact.size}")

            if (dataShared?.blockingCallFull == true || (dataShared?.blockingCall == true && validNumber)) {
                call.disconnect()
            } else {
                Handler(Looper.getMainLooper()).post {
                    this@TaySureCallService.uiTayViewCall()
                }
            }
        }
    }

    override fun onCallRemoved(call: Call?) {
        super.onCallRemoved(call)
        if (TaySureCall.taySureCall == call) {
            TaySureCall.taySureCall = null
        }
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        Log.d(SECURITY_TAG, "AudioState changed: route=${audioState?.route}, isMuted=${audioState?.isMuted}")
    }
}
