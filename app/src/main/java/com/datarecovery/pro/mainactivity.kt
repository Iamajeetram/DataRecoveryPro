package com.datarecovery.pro

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.util.LruCache
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

// In-memory LRU cache so scrolling through thousands of thumbnails stays fast & memory-safe
private object ThumbnailCache {
    private val cache = LruCache<String, ImageBitmap>(120)
    fun get(path: String): ImageBitmap? = cache.get(path)
    fun put(path: String, bmp: ImageBitmap) {
        cache.put(path, bmp)
    }
}

private fun decodeSampledImage(path: String, reqSize: Int = 140): ImageBitmap? {
    return try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null

        var sample = 1
        while (opts.outWidth / sample > reqSize * 2 || opts.outHeight / sample > reqSize * 2) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(path, decodeOpts)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private fun decodeVideoThumbnail(path: String): ImageBitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(path)
        val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.frameAtTime
        frame?.let {
            val scaled = Bitmap.createScaledBitmap(it, 140, 140, true)
            if (scaled != it) it.recycle()
            scaled.asImageBitmap()
        }
    } catch (_: Exception) {
        null
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = LightColorScheme) {
                var showSplash by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    delay(1700L)
                    showSplash = false
                }

                if (showSplash) {
                    XtremeSplashScreen()
                } else {
                    DataRecoveryProApp(
                        onRequestAllFilesAccess = { requestAllFilesPermission() }
                    )
                }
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

@Composable
private fun XtremeSplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9))
                )
            )
            .padding(28.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF2563EB), Color(0xFF0EA5E9))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Storage,
                    contentDescription = "DataRecovery Pro Logo",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "DataRecovery Pro",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )
            Text(
                text = "Photo, Video, Document & USB OTG Recovery",
                fontSize = 12.sp,
                color = Color(0xFF64748B)
            )

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                modifier = Modifier
                    .width(180.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = Color(0xFF2563EB),
                trackColor = Color(0xFFE2E8F0)
            )
            Text(
                text = "Initializing recovery engine...",
                fontSize = 11.sp,
                color = Color(0xFF94A3B8)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "POWERED BY",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.4.sp,
                color = Color(0xFF94A3B8)
            )
            Text(
                text = "Xtreme AG Apps",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2563EB)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataRecoveryProApp(onRequestAllFilesAccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scanner = remember { InternalMediaScanner(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var statusMessage by remember { mutableStateOf("Ready to scan Photos, Videos, Documents & USB OTG drives.") }
    var isScanning by remember { mutableStateOf(false) }
    var scannedItems by remember { mutableStateOf<List<RecoverableMediaItem>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf<MediaCategory?>(null) } // null = All

    val filteredItems = remember(scannedItems, selectedCategory) {
        if (selectedCategory == null) scannedItems
        else scannedItems.filter { it.category == selectedCategory }
    }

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
                        Text("by Xtreme AG Apps • Android & USB OTG", fontSize = 11.sp, color = Color(0xFF64748B))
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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Storage & USB OTG Scanner", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(statusMessage, fontSize = 12.sp, color = Color(0xFF475569))
                            if (isScanning) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    enabled = !isScanning,
                                    onClick = {
                                        onRequestAllFilesAccess()
                                        isScanning = true
                                        statusMessage = "Scanning photos, videos, documents & audio..."
                                        scope.launch {
                                            val found = withContext(Dispatchers.IO) {
                                                scanner.scanAllRecoverableFiles()
                                            }
                                            scannedItems = found
                                            isScanning = false
                                            statusMessage = "Found ${found.size} recoverable files."
                                        }
                                    }
                                ) {
                                    Text("Scan All Files")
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
                                    Text("Detect OTG")
                                }
                            }
                        }
                    }

                    if (scannedItems.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All (${scannedItems.size})", fontSize = 12.sp) }
                            )
                            MediaCategory.entries.forEach { cat ->
                                val count = scannedItems.count { it.category == cat }
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text("${cat.label} ($count)", fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredItems, key = { it.file.absolutePath }) { item ->
                            RecoverableFileRow(
                                item = item,
                                onRecoverClick = {
                                    scope.launch {
                                        val saved = withContext(Dispatchers.IO) {
                                            scanner.recoverItemToDownloads(item)
                                        }
                                        statusMessage = if (saved != null) {
                                            "Recovered to Downloads/DataRecoveryPro_Recovered/${item.category.label}/${saved.name}"
                                        } else {
                                            "Could not recover ${item.file.name}. Check storage permission."
                                        }
                                    }
                                }
                            )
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
                            Text("DataRecovery Pro • Xtreme AG Apps", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Connect Google Play Billing in production to unlock unlimited recovery, OTG drive repair, and corrupted photo repair.", fontSize = 12.sp, color = Color(0xFF475569))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecoverableFileRow(
    item: RecoverableMediaItem,
    onRecoverClick: () -> Unit
) {
    val thumb by produceState<ImageBitmap?>(initialValue = ThumbnailCache.get(item.file.absolutePath), key1 = item.file.absolutePath) {
        if (value == null && (item.category == MediaCategory.PHOTO || item.category == MediaCategory.VIDEO)) {
            val loaded = withContext(Dispatchers.IO) {
                if (item.category == MediaCategory.PHOTO) decodeSampledImage(item.file.absolutePath)
                else decodeVideoThumbnail(item.file.absolutePath)
            }
            if (loaded != null) {
                ThumbnailCache.put(item.file.absolutePath, loaded)
                value = loaded
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        when (item.category) {
                            MediaCategory.PHOTO -> Color(0xFFEFF6FF)
                            MediaCategory.VIDEO -> Color(0xFFF5F3FF)
                            MediaCategory.DOCUMENT -> Color(0xFFFFF1F2)
                            MediaCategory.AUDIO -> Color(0xFFECFDF5)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (thumb != null) {
                    Image(
                        bitmap = thumb!!,
                        contentDescription = item.file.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (item.category == MediaCategory.VIDEO) {
                        Icon(
                            imageVector = Icons.Default.PlayCircleFilled,
                            contentDescription = "Video",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    val (icon, tint) = when (item.category) {
                        MediaCategory.PHOTO -> Icons.Default.Image to Color(0xFF2563EB)
                        MediaCategory.VIDEO -> Icons.Default.Movie to Color(0xFF7C3AED)
                        MediaCategory.DOCUMENT -> Icons.Default.Description to Color(0xFFE11D48)
                        MediaCategory.AUDIO -> Icons.Default.AudioFile to Color(0xFF059669)
                    }
                    Icon(imageVector = icon, contentDescription = item.category.label, tint = tint, modifier = Modifier.size(28.dp))
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.file.name,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sizeLabel = if (item.sizeBytes >= 1024 * 1024) {
                    String.format("%.1f MB", item.sizeBytes / (1024.0 * 1024.0))
                } else {
                    "${item.sizeBytes / 1024} KB"
                }
                Text(
                    text = "$sizeLabel • ${item.sourceBucket}",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = onRecoverClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Recover", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}