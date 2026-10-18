@file:Suppress("DEPRECATION")

package com.tay.taysecurity.android.utils

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.app.role.RoleManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.ContentValues
import android.content.Context
import android.content.Context.TELECOM_SERVICE
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.provider.Telephony
import android.telecom.Call
import android.telecom.TelecomManager
import android.telephony.SmsManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.core.content.ContextCompat
import com.tay.taysecurity.android.model.SmsMessageModel
import com.tay.taysecurity.android.model.SmsThreadModel
import com.tay.taysecurity.android.utils.manager.TaySureCall
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.tay.taysecurity.android.model.UITayMetaDataImage
import com.tay.taysecurity.model.ContactShared
import com.tay.taysecurity.utils.SECURITY_EMPTY
import java.io.File
import java.io.IOException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember


fun Context.tayToast(message : String){
    Toast.makeText(this,message,Toast.LENGTH_SHORT).show()
}

fun Context.uiTayViewCallButton(){
    val contactsIntent = Intent(Intent.ACTION_VIEW).apply {
        data = ContactsContract.Contacts.CONTENT_URI
    }
    this.startActivity(contactsIntent)
}
fun Context.uiTayViewCallNumberButton() {
    val dialIntent = Intent(Intent.ACTION_VIEW, Uri.parse("tel:123"))

    try {
        startActivity(dialIntent)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

fun Context.uiTayViewCall() {
    try {
        val intent = Intent(this, com.tay.taysecurity.android.ui.contacts.InCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        }
        this.startActivity(intent)
    } catch (e: Exception) {
        Log.e("ERROR_CALL", e.message.toString())
    }
}

fun String.goCallNumber(context: Context){
    val callIntent = Intent(Intent.ACTION_CALL)
    callIntent.data = ("tel:$this").toUri()
    context.startActivity(callIntent)
}

fun Application.loadContactUser(): List<ContactShared> {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
        Log.w("loadContactUser", "READ_CONTACTS permission not granted")
        return emptyList()
    }
    val contacts: ArrayList<ContactShared> = ArrayList()
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER,
    )

    try {
        val cursor = this.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )

        if (cursor?.moveToFirst() == true) {
            do {
                val name = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)).trim()
                val phone = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)).trim()

                if (phone.isNotEmpty()) {
                    contacts.add(
                        ContactShared(name = name, phoneNumber = phone)
                    )
                }
            } while (cursor.moveToNext())
        }
        cursor?.close()
    } catch (e: Exception) {
        Log.e("loadContactUser", "Error loading contacts", e)
    }
    return contacts
}


fun validNumberBlocking(list: List<ContactShared>, numberCall: String): Boolean {
    val cleanIncoming = numberCall.filter { it.isDigit() }.trim()
    if (cleanIncoming.isEmpty()) return false

    for (contact in list) {
        val cleanContact = contact.phoneNumber.filter { it.isDigit() }.trim()
        if (cleanContact.isEmpty()) continue

        if (cleanIncoming == cleanContact) {
            return false
        }

        if (cleanIncoming.endsWith(cleanContact) || cleanContact.endsWith(cleanIncoming)) {
            return false
        }

        if (cleanIncoming.length >= 7 && cleanContact.length >= 7) {
            val incomingLast7 = cleanIncoming.takeLast(7)
            val contactLast7 = cleanContact.takeLast(7)
            if (incomingLast7 == contactLast7) {
                return false
            }
        }
    }

    return true
}

fun Application.uiTayDeleteSMS(all: Boolean = false, utNumber: String = SECURITY_EMPTY) {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
        Log.w("uiTayDeleteSMS", "READ_SMS permission not granted")
        return
    }
    try {
        this.contentResolver.query(
            "content://sms/".toUri(),
            arrayOf("_id", "thread_id", "address", "person", "date", "body"),
            null,
            null,
            null
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getInt(0)
                val address = c.getString(2)
                if (all) {
                    this.contentResolver.delete(
                        "content://sms/$id".toUri(), null, null
                    )
                } else if (address == utNumber) {
                    this.contentResolver.delete(
                        "content://sms/$id".toUri(), null, null
                    )
                }
            }
        }
    } catch (e: Exception) {
        Log.e("uiTayDeleteSMS", "Error deleting SMS", e)
    }
}

inline fun <reified T> parseFromObjet( value: String): T {
    val jsonData = Gson()
    return jsonData.fromJson(Uri.decode(value), object : TypeToken<T>() {}.type)
}

inline fun <reified T> parseFromString( value: T): String {
    val jsonData = Gson()
    return Uri.encode(jsonData.toJson(value))
}


fun Uri.uiTayMetaDataImage(context: Context): UITayMetaDataImage {
    val uriToOpen = runCatching {
        if (scheme == "content") MediaStore.setRequireOriginal(this) else this
    }.getOrDefault(this)

    val inputStream = runCatching {
        context.contentResolver.openInputStream(uriToOpen)
    }.getOrNull() ?: runCatching {
        context.contentResolver.openInputStream(this)
    }.getOrNull()

    return inputStream?.use { stream ->
        val exif = ExifInterface(stream)
        val gps = FloatArray(2).also { exif.getLatLong(it) }

        UITayMetaDataImage(
            length = exif.getAttribute(ExifInterface.TAG_IMAGE_LENGTH) ?: exif.getAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION) ?: UI_TAY_EMPTY,
            width = exif.getAttribute(ExifInterface.TAG_IMAGE_WIDTH) ?: exif.getAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION) ?: UI_TAY_EMPTY,
            dateTime = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: exif.getAttribute(ExifInterface.TAG_DATETIME) ?: UI_TAY_EMPTY,
            take = exif.getAttribute(ExifInterface.TAG_MAKE) ?: UI_TAY_EMPTY,
            model = exif.getAttribute(ExifInterface.TAG_MODEL) ?: UI_TAY_EMPTY,
            orientation = exif.getAttribute(ExifInterface.TAG_ORIENTATION) ?: UI_TAY_EMPTY,
            whiteBalance = exif.getAttribute(ExifInterface.TAG_WHITE_BALANCE) ?: UI_TAY_EMPTY,
            focalLength = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH) ?: UI_TAY_EMPTY,
            flash = exif.getAttribute(ExifInterface.TAG_FLASH) ?: UI_TAY_EMPTY,
            gpsDatesTamp = exif.getAttribute(ExifInterface.TAG_GPS_DATESTAMP) ?: UI_TAY_EMPTY,
            gpsTimesTamp = exif.getAttribute(ExifInterface.TAG_GPS_TIMESTAMP) ?: UI_TAY_EMPTY,
            gpsLatitude = gps[0].takeIf { it != 0f }?.toString() ?: (exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE) ?: UI_TAY_EMPTY),
            gpsLatitudeReferential = exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF) ?: UI_TAY_EMPTY,
            gpsLongitude = gps[1].takeIf { it != 0f }?.toString() ?: (exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE) ?: UI_TAY_EMPTY),
            gpsLongitudeReferential = exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF) ?: UI_TAY_EMPTY,
            gpsProcessingMethod = exif.getAttribute(ExifInterface.TAG_GPS_PROCESSING_METHOD) ?: UI_TAY_EMPTY
        )
    } ?: UITayMetaDataImage()
}

fun Context.modeDeveloperAndMockLocation(): Boolean{
    return Settings.Secure.getInt(this.contentResolver,
                Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) != 0

}

fun Context.validateCallPredeterminate(): Boolean{
        val telecomManager = getSystemService(TELECOM_SERVICE) as TelecomManager
        return this.packageName == telecomManager.defaultDialerPackage
}

@SuppressLint("ObsoleteSdkInt")
fun  Context.validateSmsPredeterminate(): Boolean{
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = getSystemService(RoleManager::class.java)
        roleManager.isRoleHeld(RoleManager.ROLE_SMS)
    } else {
        Telephony.Sms.getDefaultSmsPackage(this) == this.packageName
    }
}

@Composable
fun uiTayBackAction(): () -> Unit {
    val onBackPressedDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    return remember(onBackPressedDispatcher) {
        { onBackPressedDispatcher?.onBackPressed() }
    }
}

fun Context.isSimCardAvailable(): Boolean {
    val tm = getSystemService(Context.TELEPHONY_SERVICE) as? android.telephony.TelephonyManager
    return tm?.simState == android.telephony.TelephonyManager.SIM_STATE_READY
}

@SuppressLint("MissingPermission")
private fun Context.getSimUris(): List<String> {
    val uris = mutableListOf("content://icc/adn", "content://sim/adn")
    try {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            val sm = getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? android.telephony.SubscriptionManager
            sm?.activeSubscriptionInfoList?.forEach { subInfo ->
                val subId = subInfo.subscriptionId
                uris.add("content://icc/adn/subId/$subId")
                uris.add("content://sim/adn/subId/$subId")
            }
        }
    } catch (_: SecurityException) {
    } catch (_: Exception) {}
    for (i in 1..4) {
        val subUri1 = "content://icc/adn/subId/$i"
        val subUri2 = "content://sim/adn/subId/$i"
        if (!uris.contains(subUri1)) uris.add(subUri1)
        if (!uris.contains(subUri2)) uris.add(subUri2)
    }
    return uris
}

fun Application.loadSimContacts(): List<ContactShared> {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
        Log.w("loadSimContacts", "READ_CONTACTS permission not granted")
        return emptyList()
    }
    val simContacts = ArrayList<ContactShared>()
    val simUris = getSimUris()

    for (uriStr in simUris) {
        try {
            val cursor = contentResolver.query(
                Uri.parse(uriStr),
                null,
                null,
                null,
                null
            )
            if (cursor != null && cursor.moveToFirst()) {
                val nameIdx = when {
                    cursor.getColumnIndex("name") != -1 -> cursor.getColumnIndex("name")
                    cursor.getColumnIndex("tag") != -1 -> cursor.getColumnIndex("tag")
                    cursor.getColumnIndex("display_name") != -1 -> cursor.getColumnIndex("display_name")
                    else -> -1
                }
                val numberIdx = when {
                    cursor.getColumnIndex("number") != -1 -> cursor.getColumnIndex("number")
                    cursor.getColumnIndex("phone") != -1 -> cursor.getColumnIndex("phone")
                    else -> -1
                }

                do {
                    val rawName = if (nameIdx != -1) cursor.getString(nameIdx) else null
                    val rawNumber = if (numberIdx != -1) cursor.getString(numberIdx) else null
                    val name = rawName?.trim()?.ifBlank { "Contacto SIM" } ?: "Contacto SIM"
                    val number = rawNumber?.trim() ?: ""

                    if (number.isNotBlank()) {
                        val contact = ContactShared(name = name, phoneNumber = number)
                        if (simContacts.none { it.phoneNumber == contact.phoneNumber }) {
                            simContacts.add(contact)
                        }
                    }
                } while (cursor.moveToNext())
                cursor.close()
            }
        } catch (e: Exception) {
            Log.e("loadSimContacts", "Error reading SIM contacts from $uriStr", e)
        }
    }
    return simContacts
}

fun Application.getAllContactsMerged(): List<ContactShared> {
    val deviceContacts = loadContactUser()
    val simContacts = if (isSimCardAvailable()) loadSimContacts() else emptyList()
    return (deviceContacts + simContacts).distinctBy { contact ->
        contact.phoneNumber.filter { it.isDigit() }
    }
}

fun Context.saveContactToDevice(name: String, phone: String): Boolean {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
        Log.w("saveContactToDevice", "WRITE_CONTACTS permission not granted")
        return false
    }
    return try {
        val ops = ArrayList<android.content.ContentProviderOperation>()
        val rawContactInsertIndex = ops.size

        ops.add(
            android.content.ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build()
        )

        ops.add(
            android.content.ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactInsertIndex)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name)
                .build()
        )

        ops.add(
            android.content.ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactInsertIndex)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone)
                .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                .build()
        )

        contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
        true
    } catch (e: Exception) {
        Log.e("saveContactToDevice", "Error saving contact to device", e)
        false
    }
}

fun Context.saveContactToSim(name: String, phone: String): Boolean {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
        Log.w("saveContactToSim", "WRITE_CONTACTS permission not granted")
        return false
    }
    val simUris = getSimUris()
    for (uriStr in simUris) {
        try {
            val values = ContentValues().apply {
                put("tag", name)
                put("number", phone)
            }
            val newUri = contentResolver.insert(Uri.parse(uriStr), values)
            if (newUri != null) return true
        } catch (e: Exception) {
            Log.e("saveContactToSim", "Error saving contact to SIM ($uriStr)", e)
        }
    }
    return false
}

fun Context.deleteContactFromDevice(name: String, phoneNumber: String): Boolean {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
        Log.w("deleteContactFromDevice", "WRITE_CONTACTS permission not granted")
        return false
    }
    return try {
        val cleanPhone = phoneNumber.filter { it.isDigit() }
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.RAW_CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
        )
        val cursor = contentResolver.query(uri, projection, null, null, null)
        var deletedCount = 0

        if (cursor?.moveToFirst() == true) {
            val contactIdIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val rawIdIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.RAW_CONTACT_ID)
            val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)

            do {
                val contactId = if (contactIdIdx != -1) cursor.getString(contactIdIdx) else null
                val rawContactId = if (rawIdIdx != -1) cursor.getString(rawIdIdx) else null
                val phone = if (numberIdx != -1) cursor.getString(numberIdx)?.filter { it.isDigit() } ?: "" else ""
                val dispName = if (nameIdx != -1) cursor.getString(nameIdx) ?: "" else ""

                val matchesNumber = cleanPhone.isNotEmpty() && phone.isNotEmpty() && (cleanPhone.endsWith(phone) || phone.endsWith(cleanPhone))
                val matchesName = name.isNotBlank() && dispName.equals(name, ignoreCase = true)

                if (matchesNumber || matchesName) {
                    if (!contactId.isNullOrBlank()) {
                        val deleteUri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contactId)
                        val count = contentResolver.delete(deleteUri, null, null)
                        if (count > 0) deletedCount += count
                    }
                    if (!rawContactId.isNullOrBlank()) {
                        contentResolver.delete(
                            ContactsContract.RawContacts.CONTENT_URI,
                            "${ContactsContract.RawContacts._ID} = ?",
                            arrayOf(rawContactId)
                        )
                        deletedCount++
                    }
                }
            } while (cursor.moveToNext())
            cursor.close()
        }
        deletedCount > 0
    } catch (e: Exception) {
        Log.e("deleteContactFromDevice", "Error deleting contact from device", e)
        false
    }
}

fun Context.deleteContactFromSim(name: String, phoneNumber: String): Boolean {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
        Log.w("deleteContactFromSim", "WRITE_CONTACTS permission not granted")
        return false
    }
    val cleanTargetPhone = phoneNumber.filter { it.isDigit() }
    val simUris = getSimUris()
    var deleted = false

    for (uriStr in simUris) {
        try {
            val uri = Uri.parse(uriStr)
            val cursor = contentResolver.query(uri, null, null, null, null)
            if (cursor != null && cursor.moveToFirst()) {
                val nameIdx = when {
                    cursor.getColumnIndex("name") != -1 -> cursor.getColumnIndex("name")
                    cursor.getColumnIndex("tag") != -1 -> cursor.getColumnIndex("tag")
                    cursor.getColumnIndex("display_name") != -1 -> cursor.getColumnIndex("display_name")
                    else -> -1
                }
                val numberIdx = when {
                    cursor.getColumnIndex("number") != -1 -> cursor.getColumnIndex("number")
                    cursor.getColumnIndex("phone") != -1 -> cursor.getColumnIndex("phone")
                    else -> -1
                }
                val idIdx = when {
                    cursor.getColumnIndex("_id") != -1 -> cursor.getColumnIndex("_id")
                    cursor.getColumnIndex("index") != -1 -> cursor.getColumnIndex("index")
                    else -> -1
                }

                do {
                    val simTag = if (nameIdx != -1) cursor.getString(nameIdx) ?: "" else ""
                    val simNum = if (numberIdx != -1) cursor.getString(numberIdx) ?: "" else ""
                    val cleanSimNum = simNum.filter { it.isDigit() }

                    val matchesNum = cleanTargetPhone.isNotEmpty() && cleanSimNum.isNotEmpty() &&
                            (cleanTargetPhone.endsWith(cleanSimNum) || cleanSimNum.endsWith(cleanTargetPhone))
                    val matchesTag = name.isNotBlank() && name != "Contacto SIM" && simTag.contains(name, ignoreCase = true)

                    if (matchesNum || matchesTag) {
                        var count = 0

                        try {
                            val where = "tag='${simTag.replace("'", "''")}' AND number='${simNum.replace("'", "''")}'"
                            count = contentResolver.delete(uri, where, null)
                        } catch (_: Exception) {}

                        if (count <= 0) {
                            try {
                                val where = "tag = '${simTag.replace("'", "''")}' AND number = '${simNum.replace("'", "''")}'"
                                count = contentResolver.delete(uri, where, null)
                            } catch (_: Exception) {}
                        }

                        if (count <= 0 && simNum.isNotBlank()) {
                            try {
                                count = contentResolver.delete(uri, "number='${simNum.replace("'", "''")}'", null)
                            } catch (_: Exception) {}
                        }

                        if (count <= 0 && simTag.isNotBlank()) {
                            try {
                                count = contentResolver.delete(uri, "tag='${simTag.replace("'", "''")}'", null)
                            } catch (_: Exception) {}
                        }

                        if (count <= 0 && phoneNumber.isNotBlank()) {
                            try {
                                count = contentResolver.delete(uri, "number='${phoneNumber.replace("'", "''")}'", null)
                            } catch (_: Exception) {}
                        }

                        if (count <= 0 && cleanTargetPhone.isNotBlank()) {
                            try {
                                count = contentResolver.delete(uri, "number='$cleanTargetPhone'", null)
                            } catch (_: Exception) {}
                        }

                        if (count <= 0) {
                            try {
                                count = contentResolver.delete(uri, "tag=? AND number=?", arrayOf(simTag, simNum))
                            } catch (_: Exception) {}
                        }

                        if (count <= 0 && idIdx != -1) {
                            val recordId = cursor.getString(idIdx)
                            if (!recordId.isNullOrBlank()) {
                                try {
                                    count = contentResolver.delete(Uri.withAppendedPath(uri, recordId), null, null)
                                } catch (_: Exception) {}
                                if (count <= 0) {
                                    try {
                                        count = contentResolver.delete(uri, "_id=?", arrayOf(recordId))
                                    } catch (_: Exception) {}
                                }
                            }
                        }

                        if (count > 0) {
                            deleted = true
                            break
                        }
                    }
                } while (cursor.moveToNext())
                cursor.close()
            }
            if (deleted) break
        } catch (e: Exception) {
            Log.e("deleteContactFromSim", "Error deleting SIM contact from $uriStr", e)
        }
    }

    val devDeleted = deleteContactFromDevice(name, phoneNumber)

    return deleted || devDeleted
}

fun Context.loadSmsThreads(): List<SmsThreadModel> {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
        return emptyList()
    }
    val threads = mutableListOf<SmsThreadModel>()
    val savedContacts = TaySureCall.listContact

    val uri = Uri.parse("content://sms")
    val projection = arrayOf("_id", "thread_id", "address", "body", "date", "type", "read")
    val sortOrder = "date DESC"

    try {
        val cursor = contentResolver.query(uri, projection, null, null, sortOrder)
        val threadMap = LinkedHashMap<String, SmsMessageModel>()

        if (cursor?.moveToFirst() == true) {
            val threadIdIdx = cursor.getColumnIndex("thread_id")
            val addressIdx = cursor.getColumnIndex("address")
            val bodyIdx = cursor.getColumnIndex("body")
            val dateIdx = cursor.getColumnIndex("date")
            val typeIdx = cursor.getColumnIndex("type")
            val readIdx = cursor.getColumnIndex("read")
            val idIdx = cursor.getColumnIndex("_id")

            do {
                val threadId = cursor.getString(threadIdIdx) ?: continue
                if (!threadMap.containsKey(threadId)) {
                    val address = cursor.getString(addressIdx) ?: ""
                    val body = cursor.getString(bodyIdx) ?: ""
                    val date = cursor.getLong(dateIdx)
                    val type = cursor.getInt(typeIdx)
                    val read = cursor.getInt(readIdx) == 1
                    val id = cursor.getString(idIdx) ?: ""

                    threadMap[threadId] = SmsMessageModel(
                        id = id,
                        threadId = threadId,
                        address = address,
                        body = body,
                        date = date,
                        isRead = read,
                        type = type
                    )
                }
            } while (cursor.moveToNext())
            cursor.close()
        }

        for ((threadId, msg) in threadMap) {
            val cleanAddr = msg.address.filter { it.isDigit() }
            val matchingContact = savedContacts.firstOrNull { c ->
                val cleanContact = c.phoneNumber.filter { it.isDigit() }
                cleanContact.isNotEmpty() && cleanAddr.isNotEmpty() &&
                        (cleanContact.endsWith(cleanAddr) || cleanAddr.endsWith(cleanContact))
            }
            val isContact = matchingContact != null
            val contactName = matchingContact?.name ?: msg.address.ifBlank { "Desconocido" }

            threads.add(
                SmsThreadModel(
                    threadId = threadId,
                    address = msg.address,
                    contactName = contactName,
                    lastMessage = msg.body,
                    date = msg.date,
                    unreadCount = if (!msg.isRead) 1 else 0,
                    isContact = isContact
                )
            )
        }
    } catch (e: Exception) {
        Log.e("loadSmsThreads", "Error reading SMS", e)
    }
    return threads
}

fun Context.loadSmsMessagesForThread(threadId: String): List<SmsMessageModel> {
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
        return emptyList()
    }
    val messages = mutableListOf<SmsMessageModel>()
    val uri = Uri.parse("content://sms")
    val projection = arrayOf("_id", "thread_id", "address", "body", "date", "type", "read")
    val selection = "thread_id = ?"
    val selectionArgs = arrayOf(threadId)
    val sortOrder = "date ASC"

    try {
        val cursor = contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)
        if (cursor?.moveToFirst() == true) {
            val idIdx = cursor.getColumnIndex("_id")
            val addressIdx = cursor.getColumnIndex("address")
            val bodyIdx = cursor.getColumnIndex("body")
            val dateIdx = cursor.getColumnIndex("date")
            val typeIdx = cursor.getColumnIndex("type")
            val readIdx = cursor.getColumnIndex("read")

            do {
                val id = cursor.getString(idIdx) ?: ""
                val address = cursor.getString(addressIdx) ?: ""
                val body = cursor.getString(bodyIdx) ?: ""
                val date = cursor.getLong(dateIdx)
                val type = cursor.getInt(typeIdx)
                val read = cursor.getInt(readIdx) == 1

                messages.add(
                    SmsMessageModel(
                        id = id,
                        threadId = threadId,
                        address = address,
                        body = body,
                        date = date,
                        isRead = read,
                        type = type
                    )
                )
            } while (cursor.moveToNext())
            cursor.close()
        }
    } catch (e: Exception) {
        Log.e("loadSmsMessagesForThread", "Error reading thread SMS", e)
    }
    return messages
}

fun Context.sendSmsMessage(destinationAddress: String, text: String): Boolean {
    if (destinationAddress.isBlank() || text.isBlank()) return false
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
        return false
    }
    return try {
        val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            this.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }
        smsManager.sendTextMessage(destinationAddress, null, text, null, null)

        try {
            val values = ContentValues().apply {
                put("address", destinationAddress)
                put("body", text)
                put("date", System.currentTimeMillis())
                put("type", 2)
                put("read", 1)
            }
            contentResolver.insert(Uri.parse("content://sms/sent"), values)
        } catch (_: Exception) {}

        true
    } catch (e: Exception) {
        Log.e("sendSmsMessage", "Error sending SMS", e)
        false
    }
}

fun Context.deleteSmsThread(threadId: String): Boolean {
    if (threadId.isBlank()) return false
    return try {
        val uri = Uri.parse("content://sms")
        val count = contentResolver.delete(uri, "thread_id = ?", arrayOf(threadId))
        count > 0
    } catch (e: Exception) {
        Log.e("deleteSmsThread", "Error deleting SMS thread", e)
        false
    }
}

fun Context.deleteSmsMessage(messageId: String): Boolean {
    if (messageId.isBlank()) return false
    return try {
        val uri = Uri.parse("content://sms/$messageId")
        val count = contentResolver.delete(uri, null, null)
        count > 0
    } catch (e: Exception) {
        Log.e("deleteSmsMessage", "Error deleting SMS message", e)
        false
    }
}

fun Context.isBluetoothAdapterEnabled(): Boolean {
    return try {
        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
        }

        if (!hasPermission) return false

        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val bluetoothAdapter = bluetoothManager?.adapter ?: BluetoothAdapter.getDefaultAdapter()
        bluetoothAdapter?.isEnabled == true
    } catch (_: SecurityException) {
        false
    } catch (_: Exception) {
        false
    }
}
