package com.example.timiniprintservice.ui.history

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timiniprintservice.data.AppDataRepository
import com.example.timiniprintservice.data.PrintHistoryEntry
import com.example.timiniprintservice.data.PrintHistoryRepository
import com.example.timiniprintservice.rendering.DitherMode
import com.example.timiniprintservice.rendering.DocumentRenderer
import com.example.timiniprintservice.transport.PrintExecutionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val repo = remember { AppDataRepository.getInstance(context) }
    val historyRepo = remember { PrintHistoryRepository.getInstance(context) }
    val prefs by repo.preferences.collectAsState()
    val historyList by historyRepo.history.collectAsState()

    var showClearDialog by remember { mutableStateOf(false) }
    var isReprintingId by remember { mutableStateOf<String?>(null) }
    var showRetentionMenu by remember { mutableStateOf(false) }

    // Prune on load according to user's retention preference
    LaunchedEffect(prefs.historyRetentionHours) {
        historyRepo.pruneExpired(prefs.historyRetentionHours)
    }

    val retentionLabels = mapOf(
        0 to "Never (Manual delete)",
        1 to "Auto-delete: 1 Hour",
        24 to "Auto-delete: 24 Hours",
        168 to "Auto-delete: 7 Days",
        720 to "Auto-delete: 30 Days"
    )

    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Printing History",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "History & Copy reprints (KOPJE)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (historyList.isNotEmpty()) {
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear All", fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Retention Policy Selector Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Auto-Removal Retention",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = retentionLabels[prefs.historyRetentionHours] ?: "${prefs.historyRetentionHours} Hours",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Box {
                    TextButton(onClick = { showRetentionMenu = true }) {
                        Text("Change")
                    }
                    DropdownMenu(
                        expanded = showRetentionMenu,
                        onDismissRequest = { showRetentionMenu = false }
                    ) {
                        retentionLabels.forEach { (hours, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    repo.setHistoryRetentionHours(hours)
                                    historyRepo.pruneExpired(hours)
                                    showRetentionMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // History List
        if (historyList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📜", fontSize = 48.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No printing history yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Prints from Print Studio, Share, or other apps will appear here with instant KOPJE reprint options.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(historyList, key = { it.id }) { entry ->
                    HistoryItemCard(
                        entry = entry,
                        dateFormat = dateFormat,
                        isReprinting = isReprintingId == entry.id,
                        onDelete = { historyRepo.deleteEntry(entry.id) },
                        onPrintCopy = {
                            val activeAddress = prefs.selectedPrinterAddress
                            if (activeAddress.isNullOrEmpty()) {
                                Toast.makeText(context, "No printer selected. Choose a printer first.", Toast.LENGTH_SHORT).show()
                                return@HistoryItemCard
                            }

                            isReprintingId = entry.id
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    val cachedPages = historyRepo.loadPageBitmaps(entry)
                                    if (cachedPages.isEmpty()) {
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, "Cached pages not available for reprint", Toast.LENGTH_SHORT).show()
                                        }
                                        return@launch
                                    }

                                    // Apply "KOPJE" watermark/header banner
                                    val copyCount = entry.copyNumber + 1
                                    val watermarkedPages = cachedPages.map { page ->
                                        DocumentRenderer.applyCopyWatermark(
                                            bitmap = page,
                                            isAlbanian = true,
                                            copyNumber = copyCount
                                        )
                                    }

                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, "rudietaPRINT: Printing KOPJE #$copyCount...", Toast.LENGTH_SHORT).show()
                                    }

                                    val ditherMode = try {
                                        DitherMode.valueOf(prefs.ditherMode)
                                    } catch (e: Exception) {
                                        DitherMode.ATKINSON
                                    }

                                    PrintExecutionManager.printBitmaps(
                                        context = context,
                                        deviceAddress = activeAddress,
                                        bitmaps = watermarkedPages,
                                        ditherMode = ditherMode,
                                        darkness = prefs.darkness,
                                        feedLines = prefs.postPrintFeedLines,
                                        contrast = prefs.contrast,
                                        invert = prefs.invertColors
                                    )

                                    // Save as copy in history
                                    historyRepo.saveJob(
                                        title = entry.title,
                                        printerName = entry.printerName,
                                        pages = watermarkedPages,
                                        isCopy = true,
                                        copyNumber = copyCount,
                                        status = "SUCCESS"
                                    )

                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, "rudietaPRINT: KOPJE printed successfully!", Toast.LENGTH_SHORT).show()
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(context, "Reprint failed: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                                } finally {
                                    isReprintingId = null
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    // Confirm Clear All Dialog
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear All Printing History?") },
            text = { Text("This will remove all recorded print history and cached ticket previews.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        historyRepo.clearAll()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun HistoryItemCard(
    entry: PrintHistoryEntry,
    dateFormat: SimpleDateFormat,
    isReprinting: Boolean,
    onDelete: () -> Unit,
    onPrintCopy: () -> Unit
) {
    val context = LocalContext.current
    val historyRepo = remember { PrintHistoryRepository.getInstance(context) }
    var thumbnail by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(entry.id) {
        withContext(Dispatchers.IO) {
            thumbnail = historyRepo.loadThumbnail(entry)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Thumbnail preview
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.LightGray.copy(alpha = 0.3f))
                    .border(1.dp, Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = "Thumbnail",
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("📄", fontSize = 24.sp)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Details Column
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (entry.isCopy) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = if (entry.copyNumber > 0) "KOPJE #${entry.copyNumber}" else "KOPJE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Text(
                    text = dateFormat.format(Date(entry.timestamp)),
                    fontSize = 11.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = entry.printerName,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }

                    Text(
                        text = "${entry.pageCount} page(s)",
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Action Buttons
            Column(horizontalAlignment = Alignment.End) {
                Button(
                    onClick = onPrintCopy,
                    enabled = !isReprinting,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    if (isReprinting) {
                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Text("Print KOPJE", fontSize = 11.sp)
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Text("🗑️", fontSize = 12.sp)
                }
            }
        }
    }
}
