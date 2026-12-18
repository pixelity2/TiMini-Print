package com.example.timiniprintservice.ui.studio

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timiniprintservice.R
import com.example.timiniprintservice.SharedContent
import com.example.timiniprintservice.SharedContentHolder
import com.example.timiniprintservice.data.AppDataRepository
import com.example.timiniprintservice.data.PrintHistoryRepository
import com.example.timiniprintservice.rendering.BitmapDitherer
import com.example.timiniprintservice.rendering.DitherMode
import com.example.timiniprintservice.rendering.DocumentRenderer
import com.example.timiniprintservice.transport.PrintExecutionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrintStudioScreen(
    onNavigateToPrinters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val repo = remember { AppDataRepository.getInstance(context) }
    val historyRepo = remember { PrintHistoryRepository.getInstance(context) }
    val prefs by repo.preferences.collectAsState()

    // Initialize StudioStateManager to restore documents, images, and text notes
    LaunchedEffect(Unit) {
        StudioStateManager.initIfNeeded(context, repo)
    }

    val inputMode by StudioStateManager.inputMode.collectAsState()
    val photoBitmaps by StudioStateManager.photoBitmaps.collectAsState()
    val pdfBitmaps by StudioStateManager.pdfBitmaps.collectAsState()
    val noteText by StudioStateManager.noteText.collectAsState()
    val noteBitmaps by StudioStateManager.noteBitmaps.collectAsState()
    val currentBitmapIndex by StudioStateManager.currentBitmapIndex.collectAsState()
    val isPrinting by StudioStateManager.isPrinting.collectAsState()
    val printStatusMessage by StudioStateManager.printStatusMessage.collectAsState()
    val printSuccess by StudioStateManager.printSuccess.collectAsState()

    val rawBitmaps = when (inputMode) {
        StudioInputMode.IMAGE -> photoBitmaps
        StudioInputMode.PDF -> pdfBitmaps
        StudioInputMode.TEXT -> noteBitmaps
    }

    // Observe incoming shared content from other apps
    val sharedContent by SharedContentHolder.content.collectAsState()
    LaunchedEffect(sharedContent) {
        if (sharedContent !is SharedContent.None) {
            StudioStateManager.handleSharedContent(context, sharedContent, repo)
        }
    }

    // Launchers for picking media
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            StudioStateManager.loadPhotoUri(context, uri)
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            StudioStateManager.loadPdfUri(context, uri)
        }
    }

    // Compute live dithered preview with options applied
    val activeRawBitmap = rawBitmaps.getOrNull(currentBitmapIndex)
    val processedPreviewBitmap = remember(
        activeRawBitmap,
        prefs.rotate90,
        prefs.autoRotatePhotos,
        prefs.trimSideMargins,
        prefs.trimVerticalMargins,
        inputMode
    ) {
        if (activeRawBitmap == null) return@remember null
        var bmp = activeRawBitmap
        if (prefs.autoRotatePhotos && inputMode == StudioInputMode.IMAGE) {
            bmp = DocumentRenderer.autoRotateForSize(bmp)
        }
        if (prefs.rotate90) {
            bmp = DocumentRenderer.rotate(bmp, 90f)
        }
        if (prefs.trimSideMargins && inputMode != StudioInputMode.PDF) {
            bmp = DocumentRenderer.trimSideMargins(bmp)
        }
        if (prefs.trimVerticalMargins && inputMode != StudioInputMode.PDF) {
            bmp = DocumentRenderer.trimVerticalMargins(bmp)
        }
        bmp
    }

    val selectedDitherMode = try {
        DitherMode.valueOf(prefs.ditherMode)
    } catch (e: Exception) {
        DitherMode.ATKINSON
    }

    val ditheredPreview by produceState<Bitmap?>(
        initialValue = null,
        processedPreviewBitmap,
        selectedDitherMode,
        prefs.darkness,
        prefs.contrast,
        prefs.invertColors
    ) {
        if (processedPreviewBitmap != null) {
            value = withContext(Dispatchers.Default) {
                BitmapDitherer.dither(
                    input = processedPreviewBitmap,
                    targetWidth = 384,
                    mode = selectedDitherMode,
                    brightness = -((prefs.darkness - 3) * 15),
                    contrast = prefs.contrast,
                    invert = prefs.invertColors
                ).bitmap
            }
        } else {
            value = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Mode Selector Tab Row
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = inputMode == StudioInputMode.IMAGE,
                onClick = { StudioStateManager.setInputMode(StudioInputMode.IMAGE, repo) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3)
            ) {
                Text("Photo")
            }
            SegmentedButton(
                selected = inputMode == StudioInputMode.PDF,
                onClick = { StudioStateManager.setInputMode(StudioInputMode.PDF, repo) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3)
            ) {
                Text("PDF")
            }
            SegmentedButton(
                selected = inputMode == StudioInputMode.TEXT,
                onClick = { StudioStateManager.setInputMode(StudioInputMode.TEXT, repo) },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3)
            ) {
                Text("Note")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Input Actions based on mode
        when (inputMode) {
            StudioInputMode.IMAGE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(
                        onClick = { imagePicker.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (photoBitmaps.isNotEmpty()) "Change Image" else "Select Image")
                    }
                }
            }
            StudioInputMode.PDF -> {
                Button(
                    onClick = { pdfPicker.launch("application/pdf") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (pdfBitmaps.isNotEmpty()) "Change PDF Document" else "Select PDF File")
                }
            }
            StudioInputMode.TEXT -> {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { StudioStateManager.updateNoteText(context, it, repo) },
                    label = { Text("Note / Label Text") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp, max = 150.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live Thermal Preview Canvas Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "LIVE THERMAL PREVIEW",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (rawBitmaps.size > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        TextButton(
                            onClick = { if (currentBitmapIndex > 0) StudioStateManager.setCurrentBitmapIndex(currentBitmapIndex - 1) },
                            enabled = currentBitmapIndex > 0
                        ) {
                            Text("◀ Prev")
                        }
                        Text(
                            text = "Page ${currentBitmapIndex + 1} of ${rawBitmaps.size}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        TextButton(
                            onClick = { if (currentBitmapIndex < rawBitmaps.size - 1) StudioStateManager.setCurrentBitmapIndex(currentBitmapIndex + 1) },
                            enabled = currentBitmapIndex < rawBitmaps.size - 1
                        ) {
                            Text("Next ▶")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Simulated Thermal Paper Container (white/paper background with black dots)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 340.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFAFAFA))
                        .border(1.dp, Color(0xFFDCDCDC), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (ditheredPreview != null) {
                        Image(
                            bitmap = ditheredPreview!!.asImageBitmap(),
                            contentDescription = "Thermal preview",
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "No Document Loaded",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )
                            Text(
                                text = "Select an image, PDF, or write a note above to see preview",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.LightGray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Options Card (matching rudietaPRINT options)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = stringResource(R.string.studio_print_options),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Print Method Selection (Graphical vs ASCII)
                Text(
                    text = stringResource(R.string.studio_print_method),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !prefs.firmwareTextMode,
                        onClick = { repo.setFirmwareTextMode(false) },
                        label = { Text(stringResource(R.string.method_graphical_chip), fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = prefs.firmwareTextMode,
                        onClick = { repo.setFirmwareTextMode(true) },
                        label = { Text(stringResource(R.string.method_ascii_chip), fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { repo.setRotate90(!prefs.rotate90) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = prefs.rotate90,
                        onCheckedChange = { repo.setRotate90(it) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.studio_rotate_90), style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { repo.setAutoRotatePhotos(!prefs.autoRotatePhotos) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = prefs.autoRotatePhotos,
                        onCheckedChange = { repo.setAutoRotatePhotos(it) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.studio_auto_rotate), style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { repo.setTrimSideMargins(!prefs.trimSideMargins) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = prefs.trimSideMargins,
                        onCheckedChange = { repo.setTrimSideMargins(it) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.studio_trim_margins), style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { repo.setTrimVerticalMargins(!prefs.trimVerticalMargins) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = prefs.trimVerticalMargins,
                        onCheckedChange = { repo.setTrimVerticalMargins(it) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.studio_trim_vertical), style = MaterialTheme.typography.bodyMedium)
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${stringResource(R.string.studio_darkness)}:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Slider(
                        value = prefs.darkness.toFloat(),
                        onValueChange = { repo.setDarkness(it.toInt()) },
                        valueRange = 1f..5f,
                        steps = 3,
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                    )
                    Text(
                        text = "${prefs.darkness}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(20.dp),
                        textAlign = TextAlign.End
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Dithering & Appearance Controls
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = stringResource(R.string.studio_dither_mode),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedDitherMode == DitherMode.FLOYD_STEINBERG,
                        onClick = { repo.setDitherMode(DitherMode.FLOYD_STEINBERG.name) },
                        label = { Text("Floyd-Steinberg", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = selectedDitherMode == DitherMode.ATKINSON,
                        onClick = { repo.setDitherMode(DitherMode.ATKINSON.name) },
                        label = { Text("Atkinson", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = selectedDitherMode == DitherMode.THRESHOLD,
                        onClick = { repo.setDitherMode(DitherMode.THRESHOLD.name) },
                        label = { Text("Threshold", fontSize = 11.sp) }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedDitherMode == DitherMode.BAYER_4,
                        onClick = { repo.setDitherMode(DitherMode.BAYER_4.name) },
                        label = { Text("Halftone 4x4", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = selectedDitherMode == DitherMode.BAYER_8,
                        onClick = { repo.setDitherMode(DitherMode.BAYER_8.name) },
                        label = { Text("Halftone 8x8", fontSize = 11.sp) }
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                // Contrast Slider (Saved directly to repo preferences)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.studio_contrast, "${if (prefs.contrast > 0) "+" else ""}${prefs.contrast}"),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = prefs.contrast.toFloat(),
                        onValueChange = { repo.setContrast(it.toInt()) },
                        valueRange = -50f..50f,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                    if (prefs.contrast != 0) {
                        TextButton(
                            onClick = { repo.setContrast(0) },
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text(stringResource(R.string.btn_reset), fontSize = 11.sp)
                        }
                    }
                }

                // Invert Colors Switch (Saved directly to repo preferences)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.studio_invert), style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = prefs.invertColors,
                        onCheckedChange = { repo.setInvertColors(it) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Target Printer Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (prefs.selectedPrinterAddress != null)
                    MaterialTheme.colorScheme.primaryContainer
                else
                    MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (prefs.selectedPrinterAddress != null)
                            stringResource(R.string.studio_target_printer, prefs.selectedPrinterName ?: "Printer")
                        else
                            stringResource(R.string.studio_no_printer),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = prefs.selectedPrinterAddress ?: stringResource(R.string.studio_tap_to_connect),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedButton(onClick = onNavigateToPrinters) {
                    Text(stringResource(if (prefs.selectedPrinterAddress != null) R.string.btn_change else R.string.btn_select))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Print Status / Progress
        if (printStatusMessage != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when (printSuccess) {
                        true -> MaterialTheme.colorScheme.tertiaryContainer
                        false -> MaterialTheme.colorScheme.errorContainer
                        null -> MaterialTheme.colorScheme.surfaceVariant
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isPrinting) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(24.dp)
                                .padding(end = 8.dp),
                            strokeWidth = 2.5.dp
                        )
                    }
                    Text(
                        text = printStatusMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // BIG PRINT BUTTON
        Button(
            onClick = {
                val address = prefs.selectedPrinterAddress
                if (address.isNullOrEmpty()) {
                    onNavigateToPrinters()
                    return@Button
                }
                if (rawBitmaps.isEmpty()) {
                    StudioStateManager.setPrintingState(false, "Please select an image, PDF, or text note first", false)
                    return@Button
                }

                StudioStateManager.setPrintingState(true, "Starting print job...", null)

                coroutineScope.launch(Dispatchers.IO) {
                    try {
                        // Apply transformation pipeline to all pages
                        val processedBitmaps = rawBitmaps.map { raw ->
                            var bmp = raw
                            if (prefs.autoRotatePhotos && inputMode == StudioInputMode.IMAGE) {
                                bmp = DocumentRenderer.autoRotateForSize(bmp)
                            }
                            if (prefs.rotate90) {
                                bmp = DocumentRenderer.rotate(bmp, 90f)
                            }
                            if (prefs.trimSideMargins && inputMode != StudioInputMode.PDF) {
                                bmp = DocumentRenderer.trimSideMargins(bmp)
                            }
                            if (prefs.trimVerticalMargins && inputMode != StudioInputMode.PDF) {
                                bmp = DocumentRenderer.trimVerticalMargins(bmp)
                            }
                            bmp
                        }

                        PrintExecutionManager.printBitmaps(
                            context = context,
                            deviceAddress = address,
                            bitmaps = processedBitmaps,
                            ditherMode = selectedDitherMode,
                            darkness = prefs.darkness,
                            feedLines = prefs.postPrintFeedLines,
                            contrast = prefs.contrast,
                            invert = prefs.invertColors
                        ) { _, _, message ->
                            StudioStateManager.setPrintingState(true, message, null)
                        }
                        StudioStateManager.setPrintingState(false, "Print finished successfully!", true)

                        try {
                            val title = when (inputMode) {
                                StudioInputMode.IMAGE -> "Photo Print"
                                StudioInputMode.PDF -> "PDF Document (${processedBitmaps.size} pages)"
                                StudioInputMode.TEXT -> noteText.lines().firstOrNull()?.take(30) ?: "Note Print"
                            }
                            historyRepo.saveJob(
                                title = title,
                                printerName = prefs.selectedPrinterName ?: "Printer",
                                pages = processedBitmaps
                            )
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        StudioStateManager.setPrintingState(false, "Print error: ${e.localizedMessage ?: e.message}", false)
                    }
                }
            },
            enabled = !isPrinting && rawBitmaps.isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = if (isPrinting) "Printing..." else stringResource(R.string.btn_print),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Feed & Retract Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val address = prefs.selectedPrinterAddress ?: return@OutlinedButton
                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            StudioStateManager.setPrintingState(true, "Feeding paper...", null)
                            PrintExecutionManager.feedPaper(context, address, 80)
                            StudioStateManager.setPrintingState(false, "Paper feed completed", true)
                        } catch (e: Exception) {
                            e.printStackTrace()
                            StudioStateManager.setPrintingState(false, "Feed failed: ${e.message}", false)
                        }
                    }
                },
                enabled = !isPrinting && !prefs.selectedPrinterAddress.isNullOrEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.btn_feed))
            }

            OutlinedButton(
                onClick = {
                    val address = prefs.selectedPrinterAddress ?: return@OutlinedButton
                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            StudioStateManager.setPrintingState(true, "Retracting paper...", null)
                            PrintExecutionManager.retractPaper(context, address, 80)
                            StudioStateManager.setPrintingState(false, "Paper retract completed", true)
                        } catch (e: Exception) {
                            e.printStackTrace()
                            StudioStateManager.setPrintingState(false, "Retract failed: ${e.message}", false)
                        }
                    }
                },
                enabled = !isPrinting && !prefs.selectedPrinterAddress.isNullOrEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.btn_retract))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
