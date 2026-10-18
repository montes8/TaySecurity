package com.tay.taysecurity.android.ui.sms

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tay.taysecurity.android.model.SmsMessageModel
import com.tay.taysecurity.android.model.SmsThreadModel
import com.tay.taysecurity.android.utils.deleteSmsMessage
import com.tay.taysecurity.android.utils.deleteSmsThread
import com.tay.taysecurity.android.utils.loadSmsMessagesForThread
import com.tay.taysecurity.android.utils.loadSmsThreads
import com.tay.taysecurity.android.utils.sendSmsMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SmsTab {
    TRUSTED, SPAM
}

@HiltViewModel
class SmsViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val application = context as Application

    private val _trustedThreads = MutableStateFlow<List<SmsThreadModel>>(emptyList())
    val trustedThreads: StateFlow<List<SmsThreadModel>> = _trustedThreads.asStateFlow()

    private val _spamThreads = MutableStateFlow<List<SmsThreadModel>>(emptyList())
    val spamThreads: StateFlow<List<SmsThreadModel>> = _spamThreads.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedTab = MutableStateFlow(SmsTab.TRUSTED)
    val selectedTab: StateFlow<SmsTab> = _selectedTab.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _selectedThreadMessages = MutableStateFlow<List<SmsMessageModel>>(emptyList())
    val selectedThreadMessages: StateFlow<List<SmsMessageModel>> = _selectedThreadMessages.asStateFlow()

    init {
        refreshSms()
    }

    fun selectTab(tab: SmsTab) {
        _selectedTab.value = tab
    }

    fun refreshSms() {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            val allThreads = application.loadSmsThreads()
            _trustedThreads.value = allThreads.filter { it.isContact }
            _spamThreads.value = allThreads.filter { !it.isContact }
            _isLoading.value = false
        }
    }

    fun loadMessagesForThread(threadId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = application.loadSmsMessagesForThread(threadId)
            _selectedThreadMessages.value = list
        }
    }

    fun sendSms(address: String, message: String, threadId: String? = null) {
        if (address.isBlank() || message.isBlank()) {
            _statusMessage.value = "Por favor ingrese destinatario y mensaje válido."
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val success = application.sendSmsMessage(address, message)
            if (success) {
                _statusMessage.value = "Mensaje enviado."
                if (threadId != null) {
                    loadMessagesForThread(threadId)
                }
                refreshSms()
            } else {
                _statusMessage.value = "No se pudo enviar el mensaje. Verifique los permisos o si la app es predeterminada."
            }
        }
    }

    fun deleteThread(threadId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = application.deleteSmsThread(threadId)
            if (success) {
                _statusMessage.value = "Conversación eliminada."
                refreshSms()
            } else {
                _statusMessage.value = "No se pudo eliminar la conversación. Asegúrese de que TaySecurity sea la app de SMS predeterminada."
            }
        }
    }

    fun deleteMessage(messageId: String, threadId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = application.deleteSmsMessage(messageId)
            if (success) {
                _statusMessage.value = "Mensaje eliminado."
                loadMessagesForThread(threadId)
                refreshSms()
            } else {
                _statusMessage.value = "No se pudo eliminar el mensaje. Verifique si la app es predeterminada."
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
