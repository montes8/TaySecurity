package com.tay.taysecurity.android.ui.contacts

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.RadioButton
import androidx.compose.material.RadioButtonDefaults
import androidx.compose.material.Scaffold
import androidx.compose.material.Tab
import androidx.compose.material.TabRow
import androidx.compose.material.TabRowDefaults
import androidx.compose.material.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.tay.taysecurity.android.component.TopBarBack
import com.tay.taysecurity.android.utils.tayToast
import com.tay.taysecurity.android.utils.validateCallPredeterminate
import com.tay.taysecurity.model.ContactShared

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun ContactsScreen(
    onBack: () -> Unit,
    initialTab: Int = 0,
    viewModel: ContactsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var mainTabState by remember { mutableIntStateOf(initialTab) }
    val deviceContacts by viewModel.deviceContacts.collectAsState()
    val simContacts by viewModel.simContacts.collectAsState()
    val isSimAvailable by viewModel.isSimAvailable.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    var isDefaultDialer by remember { mutableStateOf(context.validateCallPredeterminate()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var contactToDelete by remember { mutableStateOf<ContactShared?>(null) }

    var hasContactsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasContactsPermission = permissions[Manifest.permission.READ_CONTACTS] == true
        if (hasContactsPermission) {
            viewModel.refreshAll()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasContactsPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_CONTACTS,
                    Manifest.permission.WRITE_CONTACTS,
                    Manifest.permission.CALL_PHONE
                )
            )
        }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            context.tayToast(msg)
            viewModel.clearStatusMessage()
        }
    }

    var pendingCallAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val callRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        isDefaultDialer = context.validateCallPredeterminate()
        pendingCallAction?.invoke()
        pendingCallAction = null
    }

    fun requestDefaultDialer(onGranted: () -> Unit) {
        if (context.validateCallPredeterminate()) {
            isDefaultDialer = true
            onGranted()
        } else {
            pendingCallAction = onGranted
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) && !roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
                try {
                    callRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
                } catch (_: Exception) {
                    onGranted()
                    pendingCallAction = null
                }
            } else {
                onGranted()
                pendingCallAction = null
            }
        }
    }

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Contactos y Marcador",
                openClick = onBack
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            TabRow(
                selectedTabIndex = mainTabState,
                backgroundColor = Color.Black,
                contentColor = Color.Magenta,
                indicator = { tabPositions ->
                    TabRowDefaults.Indicator(
                        Modifier.tabIndicatorOffset(tabPositions[mainTabState]),
                        color = Color.Magenta,
                        height = 3.dp
                    )
                }
            ) {
                Tab(
                    selected = mainTabState == 0,
                    onClick = { mainTabState = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = if (mainTabState == 0) Color.Magenta else Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Contactos",
                                color = if (mainTabState == 0) Color.Magenta else Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                )
                Tab(
                    selected = mainTabState == 1,
                    onClick = { mainTabState = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = null,
                                tint = if (mainTabState == 1) Color.Magenta else Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Marcador",
                                color = if (mainTabState == 1) Color.Magenta else Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                )
            }

            if (!isDefaultDialer) {
                Card(
                    backgroundColor = Color.Black,
                    border = BorderStroke(1.dp, Color.Magenta),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "App de teléfono no predeterminada",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Establece TaySecurity como predeterminada para realizar y bloquear llamadas.",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = { requestDefaultDialer {} },
                            colors = ButtonDefaults.buttonColors(backgroundColor = Color.Magenta),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Definir", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (!hasContactsPermission) {
                Card(
                    backgroundColor = Color.Black,
                    border = BorderStroke(1.dp, Color.Magenta),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Permiso de contactos requerido",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Se requiere acceso a contactos para ver y guardar sus contactos.",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CONTACTS,
                                        Manifest.permission.WRITE_CONTACTS,
                                        Manifest.permission.CALL_PHONE
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(backgroundColor = Color.Magenta),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Permitir", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (mainTabState == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (!hasContactsPermission) {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.READ_CONTACTS,
                                                Manifest.permission.WRITE_CONTACTS,
                                                Manifest.permission.CALL_PHONE
                                            )
                                        )
                                    }
                                    viewModel.selectTab(ContactSourceTab.DEVICE)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    backgroundColor = if (selectedTab == ContactSourceTab.DEVICE) Color.Magenta else Color.Black
                                ),
                                border = if (selectedTab == ContactSourceTab.DEVICE) null else BorderStroke(1.dp, Color.Magenta),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Teléfono (${deviceContacts.size})", color = Color.White, fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    if (!hasContactsPermission) {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.READ_CONTACTS,
                                                Manifest.permission.WRITE_CONTACTS,
                                                Manifest.permission.CALL_PHONE
                                            )
                                        )
                                    }
                                    viewModel.selectTab(ContactSourceTab.SIM)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    backgroundColor = if (selectedTab == ContactSourceTab.SIM) Color.Magenta else Color.Black
                                ),
                                border = if (selectedTab == ContactSourceTab.SIM) null else BorderStroke(1.dp, Color.Magenta),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Icon(Icons.Default.SimCard, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (isSimAvailable) "SIM / Chip (${simContacts.size})" else "SIM (No disponible)",
                                    color = Color.White,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (!hasContactsPermission) {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CONTACTS,
                                            Manifest.permission.WRITE_CONTACTS,
                                            Manifest.permission.CALL_PHONE
                                        )
                                    )
                                } else {
                                    showAddDialog = true
                                }
                            },
                            modifier = Modifier
                                .background(Color.Magenta, CircleShape)
                                .size(38.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Agregar", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isLoading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = Color.Magenta)
                        }
                    } else {
                        val currentList = if (selectedTab == ContactSourceTab.DEVICE) deviceContacts else simContacts

                        if (currentList.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (selectedTab == ContactSourceTab.SIM && !isSimAvailable)
                                        "No se detectó tarjeta SIM activa en el dispositivo."
                                    else if (!hasContactsPermission)
                                        "Se requieren permisos para acceder a los contactos."
                                    else
                                        "No hay contactos guardados en esta ubicación.",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(currentList) { contact ->
                                    ContactItemCard(
                                        contact = contact,
                                        isSim = selectedTab == ContactSourceTab.SIM,
                                        onCallClick = {
                                            requestDefaultDialer {
                                                viewModel.initiateCall(contact.phoneNumber)
                                            }
                                        },
                                        onDeleteClick = {
                                            contactToDelete = contact
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                DialerSection(onCallNumber = { number ->
                    requestDefaultDialer {
                        viewModel.initiateCall(number)
                    }
                })
            }
        }
    }

    if (showAddDialog) {
        AddContactDialog(
            isSimAvailable = isSimAvailable,
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, target ->
                showAddDialog = false
                if (!hasContactsPermission) {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.READ_CONTACTS,
                            Manifest.permission.WRITE_CONTACTS,
                            Manifest.permission.CALL_PHONE
                        )
                    )
                } else {
                    viewModel.addContact(name, phone, target)
                }
            }
        )
    }

    if (contactToDelete != null) {
        val contact = contactToDelete!!
        val isSim = selectedTab == ContactSourceTab.SIM
        AlertDialog(
            onDismissRequest = { contactToDelete = null },
            backgroundColor = Color.Black,
            shape = RoundedCornerShape(12.dp),
            title = {
                Text("Eliminar Contacto", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Text(
                    "¿Está seguro de eliminar a '${contact.name}' de ${if (isSim) "la Tarjeta SIM" else "la Memoria del Teléfono"}?",
                    color = Color.White,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDel = contactToDelete
                        contactToDelete = null
                        if (toDel != null) {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CONTACTS,
                                        Manifest.permission.WRITE_CONTACTS,
                                        Manifest.permission.CALL_PHONE
                                    )
                                )
                            } else {
                                viewModel.deleteContact(toDel, isSim)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(backgroundColor = Color.Magenta)
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                Button(
                    onClick = { contactToDelete = null },
                    colors = ButtonDefaults.buttonColors(backgroundColor = Color.Black),
                    border = BorderStroke(1.dp, Color.White)
                ) {
                    Text("Cancelar", color = Color.White)
                }
            }
        )
    }
}

@Composable
fun ContactItemCard(
    contact: ContactShared,
    isSim: Boolean,
    onCallClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        backgroundColor = Color.Black,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color.Magenta),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.Magenta, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSim) Icons.Default.SimCard else Icons.Default.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = contact.name.ifBlank { "Sin nombre" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = contact.phoneNumber,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar",
                        tint = Color.Magenta,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onCallClick,
                    modifier = Modifier
                        .background(Color.Magenta, CircleShape)
                        .size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Llamar",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DialerSection(onCallNumber: (String) -> Unit) {
    var dialNumber by remember { mutableStateOf("") }
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Card(
            backgroundColor = Color.Black,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color.Magenta),
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = dialNumber.ifEmpty { "Ingrese número..." },
                    color = if (dialNumber.isEmpty()) Color.White.copy(alpha = 0.5f) else Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(keys) { key ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(68.dp)
                        .background(Color.Black, CircleShape)
                        .border(1.dp, Color.Magenta, CircleShape)
                        .clickable { dialNumber += key }
                ) {
                    Text(
                        text = key,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.size(56.dp))

            IconButton(
                onClick = { if (dialNumber.isNotEmpty()) onCallNumber(dialNumber) },
                modifier = Modifier
                    .size(64.dp)
                    .background(Color.Magenta, CircleShape)
            ) {
                Icon(Icons.Default.Call, contentDescription = "Llamar", tint = Color.White, modifier = Modifier.size(32.dp))
            }

            IconButton(
                onClick = { if (dialNumber.isNotEmpty()) dialNumber = dialNumber.dropLast(1) },
                modifier = Modifier.size(56.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Borrar", tint = Color.Magenta, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
fun AddContactDialog(
    isSimAvailable: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, target: ContactLocationTarget) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedTarget by remember { mutableStateOf(ContactLocationTarget.DEVICE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        backgroundColor = Color.Black,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text("Nuevo Contacto", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    colors = TextFieldDefaults.outlinedTextFieldColors(
                        textColor = Color.White,
                        focusedBorderColor = Color.Magenta,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                        focusedLabelColor = Color.Magenta,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Teléfono") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = TextFieldDefaults.outlinedTextFieldColors(
                        textColor = Color.White,
                        focusedBorderColor = Color.Magenta,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                        focusedLabelColor = Color.Magenta,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Ubicación de guardado:", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedTarget == ContactLocationTarget.DEVICE,
                        onClick = { selectedTarget = ContactLocationTarget.DEVICE },
                        colors = RadioButtonDefaults.colors(selectedColor = Color.Magenta, unselectedColor = Color.White)
                    )
                    Text("Memoria del Teléfono", color = Color.White, fontSize = 13.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedTarget == ContactLocationTarget.SIM,
                        onClick = { if (isSimAvailable) selectedTarget = ContactLocationTarget.SIM },
                        enabled = isSimAvailable,
                        colors = RadioButtonDefaults.colors(selectedColor = Color.Magenta, unselectedColor = Color.White)
                    )
                    Text(
                        if (isSimAvailable) "Tarjeta SIM / Chip" else "Tarjeta SIM (No disponible)",
                        color = if (isSimAvailable) Color.White else Color.White.copy(alpha = 0.5f),
                        fontSize = 13.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedTarget == ContactLocationTarget.BOTH,
                        onClick = { if (isSimAvailable) selectedTarget = ContactLocationTarget.BOTH },
                        enabled = isSimAvailable,
                        colors = RadioButtonDefaults.colors(selectedColor = Color.Magenta, unselectedColor = Color.White)
                    )
                    Text(
                        if (isSimAvailable) "En ambos (Teléfono y SIM)" else "En ambos (No disponible)",
                        color = if (isSimAvailable) Color.White else Color.White.copy(alpha = 0.5f),
                        fontSize = 13.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, selectedTarget) },
                colors = ButtonDefaults.buttonColors(backgroundColor = Color.Magenta)
            ) {
                Text("Guardar", color = Color.White)
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(backgroundColor = Color.Black),
                border = BorderStroke(1.dp, Color.White)
            ) {
                Text("Cancelar", color = Color.White)
            }
        }
    )
}
