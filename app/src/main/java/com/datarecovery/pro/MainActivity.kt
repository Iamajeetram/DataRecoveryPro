package com.datarecovery.pro

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    secondary = Color(0xFF059669),
    background = Color(0xFFF4F6FA),
    surface = Color.White,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    error = Color(0xFFE11D48)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = LightColorScheme) {
                DataRecoveryProApp(
                    onRequestAllFilesAccess = { requestAllFilesPermission() }
                )
            }
        }
    }

    private fun requestAllFilesPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataRecoveryProApp(onRequestAllFilesAccess: () -> Unit) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var statusMessage by remember { mutableStateOf("Ready to scan internal cache or USB OTG pendrive/SD card.") }
    var scannedItems by remember { mutableStateOf<List<File>>(emptyList()) }

    val tabs = listOf(
        "Recovery" to Icons.Default.Search,
        "OTG Repair" to Icons.Default.Build,
        "Media Fix" to Icons.Default.AutoFixHigh,
        "Pro Plan" to Icons.Default.WorkspacePremium
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("DataRecovery Pro", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Light Mode • Android + USB OTG", fontSize = 11.sp, color = Color(0xFF64748B))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                tabs.forEachIndexed { idx, (label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }
        },
        containerColor = Color(0xFFF4F6FA)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Storage & USB OTG Scanner", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(statusMessage, fontSize = 12.sp, color = Color(0xFF475569))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    onRequestAllFilesAccess()
                                    val scanner = InternalMediaScanner(context)
                                    val found = scanner.scanHiddenCachesAndTrash()
                                    scannedItems = found.map { it.file }
                                    statusMessage = "Found ${found.size} cached/trashed media files."
                                }) {
                                    Text("Scan Phone Cache")
                                }
                                OutlinedButton(onClick = {
                                    val otg = OtgRawBlockReader(context)
                                    val drives = otg.findConnectedUsbDrives()
                                    statusMessage = if (drives.isEmpty()) {
                                        "Connect a Pendrive or SD Card Reader via USB OTG."
                                    } else {
                                        "Detected ${drives.size} USB OTG drive(s) ready for raw sector scan."
                                    }
                                }) {
                                    Text("Detect OTG Drive")
                                }
                            }
                        }
                    }

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(scannedItems) { file ->
                            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                                Row(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(file.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                                        Text("${file.length() / 1024} KB", fontSize = 11.sp, color = Color(0xFF64748B))
                                    }
                                    AssistChip(onClick = {}, label = { Text("Recoverable", fontSize = 10.sp) })
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("USB OTG Corrupt Drive Repair", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Connect a corrupt FAT32 Pendrive or SD Card via OTG to run surface sector diagnostics, clone a raw .img backup, or restore Sector 6 backup boot sector.", fontSize = 12.sp, color = Color(0xFF475569))
                            Button(onClick = { statusMessage = "OTG Drive Diagnostics ready once USB Mass Storage permission is granted." }) {
                                Text("Run OTG Health Check")
                            }
                        }
                    }
                }
                2 -> {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Corrupted Photo & Video Repair", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Repairs missing JPEG SOI/EOI markers (0xFFD8 / 0xFFD9) and truncated PNG IEND chunks directly on device.", fontSize = 12.sp, color = Color(0xFF475569))
                        }
                    }
                }
                else -> {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("DataRecovery Pro & Ultimate", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Connect Google Play Billing in production to unlock unlimited recovery, OTG drive repair, and corrupted photo repair.", fontSize = 12.sp, color = Color(0xFF475569))
                        }
                    }
                }
            }
        }
    }
}
