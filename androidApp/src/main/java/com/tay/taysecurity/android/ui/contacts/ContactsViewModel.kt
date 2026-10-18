package com.tay.taysecurity.android.ui.contacts

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tay.taysecurity.android.utils.deleteContactFromDevice
import com.tay.taysecurity.android.utils.deleteContactFromSim
import com.tay.taysecurity.android.utils.isSimCardAvailable
import com.tay.taysecurity.android.utils.loadContactUser
import com.tay.taysecurity.android.utils.loadSimContacts
import com.tay.taysecurity.android.utils.saveContactToDevice
import com.tay.taysecurity.android.utils.saveContactToSim
import com.tay.taysecurity.model.ContactShared
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ContactSourceTab {
    DEVICE, SIM
}

enum class ContactLocationTarget {
    DEVICE, SIM, BOTH
}

@HiltViewModel
class ContactsViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val application = context as Application

    private val _deviceContacts = MutableStateFlow<List<ContactShared>>(emptyList())
    val deviceContacts: StateFlow<List<ContactShared>> = _deviceContacts.asStateFlow()

    private val _simContacts = MutableStateFlow<List<ContactShared>>(emptyList())
    val simContacts: StateFlow<List<ContactShared>> = _simContacts.asStateFlow()

    private val _isSimAvailable = MutableStateFlow(false)
    val isSimAvailable: StateFlow<Boolean> = _isSimAvailable.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _selectedTab = MutableStateFlow(ContactSourceTab.DEVICE)
    val selectedTab: StateFlow<ContactSourceTab> = _selectedTab.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        refreshAll()
    }

    fun selectTab(tab: ContactSourceTab) {
        _selectedTab.value = tab
    }

    fun refreshAll() {
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            val simAvailable = context.isSimCardAvailable()
            _isSimAvailable.value = simAvailable

            val devList = application.loadContactUser()
            _deviceContacts.value = devList

            if (simAvailable) {
                val simList = application.loadSimContacts()
                _simContacts.value = simList
            } else {
                _simContacts.value = emptyList()
            }
            _isLoading.value = false
        }
    }

    fun addContact(name: String, phone: String, target: ContactLocationTarget) {
        if (name.isBlank() || phone.isBlank()) {
            _statusMessage.value = "Por favor ingrese un nombre y número válido."
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            when (target) {
                ContactLocationTarget.DEVICE -> {
                    val success = context.saveContactToDevice(name, phone)
                    _statusMessage.value = if (success) "Contacto guardado en el Teléfono." else "No se pudo guardar en el Teléfono. Verifique permisos."
                }
                ContactLocationTarget.SIM -> {
                    val success = context.saveContactToSim(name, phone)
                    _statusMessage.value = if (success) "Contacto guardado en la Tarjeta SIM." else "No se pudo guardar en la SIM. Verifique la tarjeta SIM."
                }
                ContactLocationTarget.BOTH -> {
                    val devSuccess = context.saveContactToDevice(name, phone)
                    val simSuccess = if (context.isSimCardAvailable()) context.saveContactToSim(name, phone) else false
                    _statusMessage.value = if (devSuccess || simSuccess) {
                        "Contacto guardado en ${if (devSuccess && simSuccess) "Teléfono y Tarjeta SIM" else if (devSuccess) "Teléfono" else "Tarjeta SIM"}."
                    } else {
                        "No se pudo guardar el contacto en las ubicaciones seleccionadas."
                    }
                }
            }
            refreshAll()
        }
    }

    fun deleteContact(contact: ContactShared, isSim: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = if (isSim) {
                context.deleteContactFromSim(contact.name, contact.phoneNumber)
            } else {
                context.deleteContactFromDevice(contact.name, contact.phoneNumber)
            }

            if (success) {
                _statusMessage.value = "Contacto '${contact.name}' eliminado exitosamente."
                refreshAll()
            } else {
                _statusMessage.value = "No se pudo eliminar el contacto. Verifique permisos o la ubicación del contacto."
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun initiateCall(number: String) {
        val cleanNumber = number.trim()
        if (cleanNumber.isEmpty()) return
        val uri = Uri.parse("tel:$cleanNumber")

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            if (telecomManager != null) {
                try {
                    val extras = Bundle()
                    telecomManager.placeCall(uri, extras)
                    return
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        try {
            val callIntent = Intent(Intent.ACTION_CALL, uri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(callIntent)
        } catch (_: SecurityException) {
            val viewIntent = Intent(Intent.ACTION_DIAL, uri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(viewIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
