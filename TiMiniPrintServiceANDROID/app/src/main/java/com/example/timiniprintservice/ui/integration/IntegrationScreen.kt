package com.example.timiniprintservice.ui.integration

import android.content.Context
import android.content.Intent
import android.os.Build
import android.print.PrintManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun IntegrationScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val printManager = remember { context.getSystemService(Context.PRINT_SERVICE) as? PrintManager }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    fun checkServiceEnabled(): Boolean {
        return try {
            val enabledServices = Settings.Secure.getString(context.contentResolver, "enabled_print_services")
            enabledServices?.contains(context.packageName) == true
        } catch (e: Exception) {
            false
        }
    }

    var isServiceEnabled by remember { mutableStateOf(checkServiceEnabled()) }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                isServiceEnabled = checkServiceEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Android App Integration",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Print directly from any app on your phone",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        // System Print Service Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isServiceEnabled)
                    MaterialTheme.colorScheme.primaryContainer
                else
                    MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "System Print Service",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isServiceEnabled) "Status: Enabled & Ready" else "Status: Not Enabled in Settings",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isServiceEnabled) MaterialTheme.colorScheme.primary else Color.Red
                        )
                    }

                    Button(
                        onClick = {
                            val intent = Intent(Settings.ACTION_PRINT_SETTINGS)
                            context.startActivity(intent)
                        }
                    ) {
                        Text("Open Settings")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Enabling the rudietaPRINT Service in Android Settings allows any Android app (Chrome, Google Docs, Gallery, Acrobat, etc.) to detect your thermal printer via the standard System Print menu.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // How to Print from Other Apps (Print Spooler)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "How to print from any app using 'Print'",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                InstructionStep(
                    number = "1",
                    title = "Open any application",
                    description = "Open Chrome, Gmail, Google Photos, Files, or any document reader."
                )
                InstructionStep(
                    number = "2",
                    title = "Tap 'Print' or 'Share → Print'",
                    description = "Look for the Print option in the app's menu (⋮ or Share menu)."
                )
                InstructionStep(
                    number = "3",
                    title = "Select 'rudietaPRINT'",
                    description = "In the printer dropdown at the top, choose your Bluetooth thermal printer."
                )
                InstructionStep(
                    number = "4",
                    title = "Tap the Print button",
                    description = "The Android Spooler will automatically send the job to rudietaPRINT, which renders, dithers, and prints to your thermal paper!"
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // How to Print via Share Sheet
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "How to print using the Share Sheet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                InstructionStep(
                    number = "1",
                    title = "Select a photo, document, or text",
                    description = "In WhatsApp, Instagram, Telegram, Gallery, or Browser, highlight text or select a photo."
                )
                InstructionStep(
                    number = "2",
                    title = "Tap 'Share'",
                    description = "Open the standard Android Share menu."
                )
                InstructionStep(
                    number = "3",
                    title = "Select 'rudietaPRINT'",
                    description = "rudietaPRINT will open directly with your photo, document, or note loaded in the Studio with instant thermal dithering preview."
                )
                InstructionStep(
                    number = "4",
                    title = "Tap 'Print Now'",
                    description = "Verify the preview and hit print!"
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun InstructionStep(
    number: String,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = number,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }
    }
}
