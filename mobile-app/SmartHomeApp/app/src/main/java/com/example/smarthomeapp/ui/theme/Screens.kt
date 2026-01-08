package com.example.smarthomeapp.ui.theme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.smarthomeapp.model.Device
import com.example.smarthomeapp.model.Room
import com.example.smarthomeapp.viewmodel.HomeViewModel
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import kotlinx.coroutines.launch

// --- EKRAN 1: ANA SAYFA (ODALAR) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController, viewModel: HomeViewModel) {
    var showAddDialog by remember { mutableStateOf(false) }
    var newRoomName by remember { mutableStateOf("") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Evim - Odalar") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, "Oda Ekle")
            }
        }
    ) { p ->
        Column(modifier = Modifier.padding(p)) {
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                items(viewModel.rooms) { room ->
                    RoomCard(
                        room = room,
                        onClick = { navController.navigate("room/${room.id}") },
                        onDelete = { viewModel.deleteRoom(room.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Yeni Oda Ekle") },
            text = { OutlinedTextField(value = newRoomName, onValueChange = { newRoomName = it }, label = { Text("Oda Adı") }) },
            confirmButton = {
                Button(onClick = {
                    if (newRoomName.isNotEmpty()) {
                        viewModel.addRoom(newRoomName)
                        newRoomName = ""
                        showAddDialog = false
                    }
                }) { Text("Ekle") }
            }
        )
    }
}

// --- EKRAN 2: ODA DETAYI (CİHAZLAR) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomDetailScreen(navController: NavController, viewModel: HomeViewModel, roomId: String) {
    // 1. Odayı Bul
    val room = viewModel.rooms.find { it.id == roomId }

    // 2. Odaya ait cihazları filtrele (AllDevices listesinden bu odada olanları seç)
    val roomDevices = viewModel.allDevices.filter { it.id in (room?.deviceIds ?: emptyList()) }

    // UI Durumları
    var showAddDeviceDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(room?.name ?: "Oda Detayı") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, "Geri")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDeviceDialog = true }) {
                Icon(Icons.Default.Add, "Cihaz Ekle")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {

            // Eğer oda null ise veya cihaz yoksa boş ekran göster
            if (room == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Oda bulunamadı.")
                }
            } else if (roomDevices.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Bu odada henüz cihaz yok.")
                }
            } else {
                // Cihaz Listesi
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(roomDevices) { device ->
                        DeviceCard(
                            device = device,
                            onToggle = { viewModel.toggleDevice(device) },
                            onDelete = { viewModel.deleteDevice(device.id) },
                            onTempChange = { isIncrease ->
                                // Termostat sıcaklık değişimi
                                viewModel.changeTemperature(device, isIncrease)
                            }
                        )
                    }
                }
            }
        }
    }

    // Cihaz Ekleme Dialog'u
    if (showAddDeviceDialog) {
        AddDeviceDialog(
            onDismiss = { showAddDeviceDialog = false },
            onAdd = { name, type ->
                viewModel.addDeviceToRoom(
                    roomId = roomId,
                    deviceName = name,
                    type = type,
                    onSuccess = {
                        showAddDeviceDialog = false
                    },
                    onError = { errorMessage ->
                        // Hata olursa Snackbar göster
                        scope.launch {
                            snackbarHostState.showSnackbar(errorMessage)
                        }
                    }
                )
            }
        )
    }
}

// --- BİLEŞENLER (CARDS) ---

@Composable
fun RoomCard(room: Room, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable { onClick() },
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(room.name, style = MaterialTheme.typography.titleMedium)
                Text("${room.deviceIds.size} Cihaz", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, "Sil", tint = Color.Red)
            }
        }
    }
}

@Composable
fun DeviceCard(
    device: Device,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onTempChange: (Boolean) -> Unit = {} // Termostat için yeni callback
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (device.on || device.recording) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Başlık ve Silme Butonu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when(device.type) {
                            "light" -> Icons.Default.Lightbulb
                            "lock" -> if(device.locked) Icons.Default.Lock else Icons.Default.LockOpen
                            "thermostat" -> Icons.Default.Thermostat
                            "camera" -> Icons.Default.Videocam
                            else -> Icons.Default.DeviceUnknown
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(device.name, style = MaterialTheme.typography.titleMedium)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Close, "Sil", tint = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Cihaz Tipine Özel Kontroller
            when (device.type) {
                "light" -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = device.on, onCheckedChange = { onToggle() })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (device.on) "AÇIK" else "KAPALI")
                    }
                }
                "lock" -> {
                    Button(
                        onClick = onToggle,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if(device.locked) Color.Red else Color.Green
                        )
                    ) {
                        Text(if (device.locked) "KİLİDİ AÇ" else "KİLİTLE")
                    }
                }
                "camera" -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (device.recording) {
                            Text("🔴 Kayıt Yapılıyor", color = Color.Red)
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = onToggle) { Text("Durdur") }
                        } else {
                            Text("Hazır")
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = onToggle) { Text("Kaydı Başlat") }
                        }
                    }
                }
                "thermostat" -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Hedef: ${device.targetTemperature ?: 22.0}°C", style = MaterialTheme.typography.bodyLarge)

                        Row {
                            FilledTonalIconButton(onClick = { onTempChange(false) }) { // Azalt
                                Icon(Icons.Default.Remove, "-")
                            }
                            FilledTonalIconButton(onClick = { onTempChange(true) }) { // Artır
                                Icon(Icons.Default.Add, "+")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddDeviceDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("light") }

    // GÜNCELLEME: Listeye "camera" seçeneği eklendi
    val types = listOf(
        "light" to "Işık",
        "lock" to "Kilit",
        "thermostat" to "Termostat",
        "camera" to "Kamera" // <-- Yeni Eklendi
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Cihaz Ekle") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Cihaz Adı") },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Cihaz Tipi:", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(8.dp))

                // Radyo Butonları Listesi
                types.forEach { (type, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedType = type }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = (selectedType == type),
                            onClick = { selectedType = type }
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotEmpty()) {
                        onAdd(name, selectedType)
                    }
                }
            ) {
                Text("Ekle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        }
    )
}