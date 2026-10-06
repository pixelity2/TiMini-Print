package com.example.timiniprintservice.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timiniprintservice.catalog.PrinterCatalog
import com.example.timiniprintservice.data.AppDataRepository
import com.example.timiniprintservice.rendering.DitherMode

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val repo = remember { AppDataRepository.getInstance(context) }
    val prefs by repo.preferences.collectAsState()
    val catalog = remember { PrinterCatalog.getInstance(context) }

    var darkness by remember(prefs.darkness) { mutableFloatStateOf(prefs.darkness.toFloat()) }
    var contrast by remember(prefs.contrast) { mutableFloatStateOf(prefs.contrast.toFloat()) }
    var feedLines by remember(prefs.postPrintFeedLines) { mutableFloatStateOf(prefs.postPrintFeedLines.toFloat()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Settings & Preferences",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Global printer, print dialog, and dithering defaults",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Default Darkness
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Default Print Darkness",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Controls heating energy and blackening density level (Level ${darkness.toInt()} of 5).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = darkness,
                    onValueChange = {
                        darkness = it
                        repo.setDarkness(it.toInt())
                    },
                    valueRange = 1f..5f,
                    steps = 3,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Default Print Contrast (for System Print Dialog & Studio)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Default Print Contrast",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${if (contrast.toInt() > 0) "+" else ""}${contrast.toInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "Adjusts text and image contrast curve for Android Print Dialog and document printing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = contrast,
                    onValueChange = {
                        contrast = it
                        repo.setContrast(it.toInt())
                    },
                    valueRange = -50f..50f,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("-50 (Softer)", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                    TextButton(onClick = {
                        contrast = 0f
                        repo.setContrast(0)
                    }) {
                        Text("Reset to 0 (Balanced)", fontSize = 11.sp)
                    }
                    Text("+50 (High Contrast)", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Post-Print Feed Lines
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Post-Print Feed Lines",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Number of blank lines to feed after completing a print job so paper can be torn cleanly (${feedLines.toInt()} lines).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = feedLines,
                    onValueChange = {
                        feedLines = it
                        repo.setPostPrintFeedLines(it.toInt())
                    },
                    valueRange = 1f..8f,
                    steps = 6,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Default Dithering Mode
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Default Dithering Algorithm",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Algorithm applied when printing documents and system print jobs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                DitherMode.values().forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = prefs.ditherMode == mode.name,
                            onClick = { repo.setDitherMode(mode.name) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = when (mode) {
                                    DitherMode.FLOYD_STEINBERG -> "Floyd-Steinberg (Best for photos & illustrations)"
                                    DitherMode.ATKINSON -> "Atkinson (High contrast, distinct detail)"
                                    DitherMode.THRESHOLD -> "Adaptive Threshold (Sharpest for pure text/receipts)"
                                    DitherMode.BAYER_4 -> "Halftone Bayer 4x4 (Classic dotted look)"
                                    DitherMode.BAYER_8 -> "Halftone Bayer 8x8 (Fine ordered pattern)"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (prefs.ditherMode == mode.name) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Document Formatting & Margins
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Document Formatting & Margins",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Settings applied to document rendering and Android Print Dialog.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = prefs.trimSideMargins,
                        onCheckedChange = { repo.setTrimSideMargins(it) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Trim side margins (Fit full roll width)", style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = prefs.trimVerticalMargins,
                        onCheckedChange = { repo.setTrimVerticalMargins(it) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Trim vertical margins", style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = prefs.autoRotatePhotos,
                        onCheckedChange = { repo.setAutoRotatePhotos(it) }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Auto-rotate landscape photos for size", style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Invert Black & White", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = prefs.invertColors,
                        onCheckedChange = { repo.setInvertColors(it) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // About & Catalog Information
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "rudietaPRINT Mobile",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Universal Bluetooth Thermal Printer Tool",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• Supported printer models: ${catalog.getAllModels().size}\n" +
                           "• Supported protocols: V5G, V5X, V5C, Tiny Print, Funny LX, Phomemo, Luck Normal, Niimbot, TSPL, ESC/POS\n" +
                           "• Transports: BLE GATT & Bluetooth Classic (RFCOMM SPP)\n" +
                           "• Integrations: Android System Print Spooler & Android Share Target",
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
