package com.tay.taysecurity.android.ui.sms

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.pm.PackageManager
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.Scaffold
import androidx.compose.material.Tab
import androidx.compose.material.TabRow
import androidx.compose.material.TabRowDefaults
import androidx.compose.material.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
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
import com.tay.taysecurity.android.model.SmsThreadModel
import com.tay.taysecurity.android.utils.tayToast
import com.tay.taysecurity.android.utils.validateSmsPredeterminate
import java.util.Date

@SuppressLint("UnusedMaterialScaffoldPaddingParameter")
@Composable
fun SmsScreen(
    onBack: () -> Unit,
    viewModel: SmsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var mainTabState by remember { mutableIntStateOf(0) }

    val trustedThreads by viewModel.trustedThreads.collectAsState()
    val spamThreads by viewModel.spamThreads.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val threadMessages by viewModel.selectedThreadMessages.collectAsState()

    var isDefaultSmsApp by remember { mutableStateOf(context.validateSmsPredeterminate()) }
    var showNewSmsDialog by remember { mutableStateOf(false) }
    var activeChatThread by remember { mutableStateOf<SmsThreadModel?>(null) }
    var threadToDelete by remember { mutableStateOf<SmsThreadModel?>(null) }

    var hasSmsPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasSmsPermission = permissions[Manifest.permission.READ_SMS] == true
        if (hasSmsPermission) {
            viewModel.refreshSms()
        }
    }

    val smsRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        isDefaultSmsApp = context.validateSmsPredeterminate()
    }

    fun requestDefaultSmsApp(onGranted: () -> Unit = {}) {
        if (context.validateSmsPredeterminate()) {
            isDefaultSmsApp = true
            onGranted()
        } else {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_SMS) && !roleManager.isRoleHeld(RoleManager.ROLE_SMS)) {
                try {
                    smsRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS))
                } catch (_: Exception) {
                    onGranted()
                }
            } else {
                onGranted()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasSmsPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_SMS,
                    Manifest.permission.RECEIVE_SMS,
                    Manifest.permission.SEND_SMS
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

    Scaffold(
        topBar = {
            TopBarBack(
                title = "Mensajería SMS",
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
                    onClick = {
                        mainTabState = 0
                        viewModel.selectTab(SmsTab.TRUSTED)
                    },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (mainTabState == 0) Color.Magenta else Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Confiables (${trustedThreads.size})",
                                color = if (mainTabState == 0) Color.Magenta else Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                )
                Tab(
                    selected = mainTabState == 1,
                    onClick = {
                        mainTabState = 1
                        viewModel.selectTab(SmsTab.SPAM)
                    },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = if (mainTabState == 1) Color.Magenta else Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Spam / Desconocidos (${spamThreads.size})",
                                color = if (mainTabState == 1) Color.Magenta else Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                )
            }

            if (!isDefaultSmsApp) {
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
                                text = "App de SMS no predeterminada",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Establece TaySecurity como app predeterminada para eliminar, filtrar y enviar SMS.",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = { requestDefaultSmsApp() },
                            colors = ButtonDefaults.buttonColors(backgroundColor = Color.Magenta),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Definir", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (!hasSmsPermission) {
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
                                text = "Permisos de SMS requeridos",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Se requiere acceso para leer y enviar mensajes de texto.",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_SMS,
                                        Manifest.permission.RECEIVE_SMS,
                                        Manifest.permission.SEND_SMS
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
                    Text(
                        text = if (selectedTab == SmsTab.TRUSTED) "Mensajes de Contactos" else "Buzón Filtro Spam / Desconocidos",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(
                        onClick = {
                            if (!hasSmsPermission) {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_SMS,
                                        Manifest.permission.RECEIVE_SMS,
                                        Manifest.permission.SEND_SMS
                                    )
                                )
                            } else {
                                showNewSmsDialog = true
                            }
                        },
                        modifier = Modifier
                            .background(Color.Magenta, CircleShape)
                            .size(38.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Nuevo SMS", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.Magenta)
                    }
                } else {
                    val currentThreads = if (selectedTab == SmsTab.TRUSTED) trustedThreads else spamThreads

                    if (currentThreads.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (selectedTab == SmsTab.SPAM)
                                    "No hay mensajes filtrados como Spam o Desconocidos."
                                else
                                    "No hay mensajes de contactos guardados.",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(currentThreads) { thread ->
                                SmsThreadCard(
                                    thread = thread,
                                    onClick = {
                                        activeChatThread = thread
                                        viewModel.loadMessagesForThread(thread.threadId)
                                    },
                                    onDeleteClick = {
                                        threadToDelete = thread
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewSmsDialog) {
        NewSmsDialog(
            onDismiss = { showNewSmsDialog = false },
            onSend = { number, message ->
                showNewSmsDialog = false
                viewModel.sendSms(number, message)
            }
        )
    }

    if (activeChatThread != null) {
        val thread = activeChatThread!!
        SmsChatDialog(
            thread = thread,
            messages = threadMessages,
            onDismiss = { activeChatThread = null },
            onSend = { text ->
                viewModel.sendSms(thread.address, text, thread.threadId)
            },
            onDeleteMessage = { msgId ->
                viewModel.deleteMessage(msgId, thread.threadId)
            }
        )
    }

    if (threadToDelete != null) {
        val targetThread = threadToDelete!!
        AlertDialog(
            onDismissRequest = { threadToDelete = null },
            backgroundColor = Color.Black,
            shape = RoundedCornerShape(12.dp),
            title = {
                Text("Eliminar Conversación", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Text(
                    "¿Está seguro de eliminar toda la conversación con '${targetThread.contactName}'?",
                    color = Color.White,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDel = threadToDelete
                        threadToDelete = null
                        if (toDel != null) {
                            viewModel.deleteThread(toDel.threadId)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(backgroundColor = Color.Magenta)
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                Button(
                    onClick = { threadToDelete = null },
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
fun SmsThreadCard(
    thread: SmsThreadModel,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val dateStr = remember(thread.date) {
        if (thread.date > 0) {
            DateFormat.format("dd/MM/yyyy HH:mm", Date(thread.date)).toString()
        } else ""
    }

    Card(
        backgroundColor = Color.Black,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color.Magenta),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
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
                        .size(42.dp)
                        .background(Color.Magenta, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (thread.isContact) Icons.Default.Person else Icons.Default.Security,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = thread.contactName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = thread.lastMessage,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = dateStr,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 10.sp,
                    modifier = Modifier.padding(end = 4.dp)
                )

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar Conversación",
                        tint = Color.Magenta,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SmsChatDialog(
    thread: SmsThreadModel,
    messages: List<com.tay.taysecurity.android.model.SmsMessageModel>,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit,
    onDeleteMessage: (String) -> Unit
) {
    var replyText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        backgroundColor = Color.Black,
        shape = RoundedCornerShape(12.dp),
        title = {
            Column {
                Text(thread.contactName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (thread.contactName != thread.address && thread.address.isNotBlank()) {
                    Text(thread.address, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages) { msg ->
                        val isOutgoing = msg.type == 2
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isOutgoing) Arrangement.End else Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isOutgoing) Color.Magenta else Color(0xFF222225),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .padding(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = msg.body,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    IconButton(
                                        onClick = { onDeleteMessage(msg.id) },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Borrar mensaje",
                                            tint = Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Escribir mensaje...", color = Color.Gray) },
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            textColor = Color.White,
                            focusedBorderColor = Color.Magenta,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = {
                            if (replyText.isNotBlank()) {
                                onSend(replyText)
                                replyText = ""
                            }
                        },
                        modifier = Modifier
                            .background(Color.Magenta, CircleShape)
                            .size(42.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(backgroundColor = Color.Black),
                border = BorderStroke(1.dp, Color.White)
            ) {
                Text("Cerrar", color = Color.White)
            }
        }
    )
}

@Composable
fun NewSmsDialog(
    onDismiss: () -> Unit,
    onSend: (number: String, message: String) -> Unit
) {
    var number by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        backgroundColor = Color.Black,
        shape = RoundedCornerShape(12.dp),
        title = {
            Text("Nuevo Mensaje SMS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it },
                    label = { Text("Número Destinatario") },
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

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Mensaje") },
                    colors = TextFieldDefaults.outlinedTextFieldColors(
                        textColor = Color.White,
                        focusedBorderColor = Color.Magenta,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                        focusedLabelColor = Color.Magenta,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(number, message) },
                colors = ButtonDefaults.buttonColors(backgroundColor = Color.Magenta)
            ) {
                Text("Enviar", color = Color.White)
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
