package com.example.timiniprintservice.ui.printers

import android.Manifest
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timiniprintservice.R
import com.example.timiniprintservice.catalog.DetectedPrinter
import com.example.timiniprintservice.catalog.PrinterCatalog
import com.example.timiniprintservice.catalog.PrinterModel
import com.example.timiniprintservice.data.AppDataRepository
import com.example.timiniprintservice.rendering.DocumentRenderer
import com.example.timiniprintservice.transport.PrintExecutionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("MissingPermission")
@Composable
fun PrintersScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val repo = remember { AppDataRepository.getInstance(context) }
    val prefs by repo.preferences.collectAsState()
    val catalog = remember { PrinterCatalog.getInstance(context) }

    val bluetoothManager = remember { context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager }
    val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    var isScanning by remember { mutableStateOf(false) }
    var activeScanCallback by remember { mutableStateOf<ScanCallback?>(null) }
    var showAllDevices by remember { mutableStateOf(false) }
    val pairedDevices = remember { mutableStateListOf<DetectedPrinter>() }
    val discoveredDevices = remember { mutableStateListOf<DetectedPrinter>() }

    // Dialog state for manual model selection
    var showModelPickerForPrinter by remember { mutableStateOf<DetectedPrinter?>(null) }
    var modelSearchQuery by remember { mutableStateOf("") }

    // Diagnostic test state
    var testingPrinterAddress by remember { mutableStateOf<String?>(null) }
    var testStatusMessage by remember { mutableStateOf<String?>(null) }

    fun stopScanning() {
        if (isScanning) {
            try {
                if (bluetoothAdapter != null && activeScanCallback != null) {
                    bluetoothAdapter.bluetoothLeScanner?.stopScan(activeScanCallback)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            activeScanCallback = null
            isScanning = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopScanning()
        }
    }

    // Refresh paired devices list
    fun loadPairedDevices() {
        pairedDevices.clear()
        if (bluetoothAdapter != null && bluetoothAdapter.isEnabled) {
            try {
                for (d in bluetoothAdapter.bondedDevices) {
                    if (showAllDevices || catalog.isCompatiblePrinter(d.name, d.address)) {
                        val detected = catalog.detect(d.name, d.address)
                        pairedDevices.add(detected)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    LaunchedEffect(showAllDevices) {
        loadPairedDevices()
    }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.all { it }
        if (granted) {
            loadPairedDevices()
        }
    }

    fun requestPermissionsAndScan() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT
                )
            )
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH,
                    Manifest.permission.BLUETOOTH_ADMIN,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }

        if (bluetoothAdapter != null && bluetoothAdapter.isEnabled) {
            val scanner = bluetoothAdapter.bluetoothLeScanner
            if (scanner != null) {
                stopScanning()
                discoveredDevices.clear()
                isScanning = true
                val callback = object : ScanCallback() {
                    override fun onScanResult(callbackType: Int, result: ScanResult) {
                        val device = result.device ?: return
                        val name = result.scanRecord?.deviceName ?: device.name ?: return
                        if (name.isBlank()) return

                        // Filter non-compatible devices unless explicitly requested
                        if (!showAllDevices && !catalog.isCompatiblePrinter(name, device.address)) {
                            return
                        }

                        // Check if already in list
                        val existing = discoveredDevices.any { it.address.equals(device.address, ignoreCase = true) }
                        if (!existing) {
                            val detected = catalog.detect(name, device.address)
                            discoveredDevices.add(detected)
                        }
                    }
                }
                activeScanCallback = callback
                try {
                    scanner.startScan(callback)
                    coroutineScope.launch {
                        kotlinx.coroutines.delay(12000)
                        if (activeScanCallback == callback) {
                            try {
                                scanner.stopScan(callback)
                            } catch (ignored: Exception) {}
                            activeScanCallback = null
                            isScanning = false
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    activeScanCallback = null
                    isScanning = false
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Top Header and Scan Action
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Printers & Bluetooth",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${catalog.getAllModels().size} supported models in catalog",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Button(
                onClick = {
                    if (isScanning) {
                        stopScanning()
                    } else {
                        requestPermissionsAndScan()
                    }
                }
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scanning...")
                } else {
                    Text("Scan Nearby")
                }
            }
        }

        // Filter options row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (showAllDevices) "Showing all Bluetooth devices" else "Showing compatible thermal printers only",
                style = MaterialTheme.typography.bodySmall,
                color = if (showAllDevices) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "All devices",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Switch(
                    checked = showAllDevices,
                    onCheckedChange = { checked ->
                        showAllDevices = checked
                    }
                )
            }
        }

        if (testStatusMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = testStatusMessage ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Paired Printers Section
            item {
                Text(
                    text = "${stringResource(R.string.printers_paired).uppercase()} (${pairedDevices.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (pairedDevices.isEmpty()) {
                item {
                    Text(
                        text = "No paired Bluetooth printers found. Make sure Bluetooth is enabled and devices are paired.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            } else {
                items(pairedDevices) { printer ->
                    PrinterDeviceCard(
                        printer = printer,
                        isSelected = printer.address.equals(prefs.selectedPrinterAddress, ignoreCase = true),
                        isTesting = printer.address == testingPrinterAddress,
                        onSelect = {
                            stopScanning()
                            repo.saveSelectedPrinter(
                                name = printer.name,
                                address = printer.address,
                                modelKey = printer.model.modelKey,
                                profileKey = printer.profile.profileKey
                            )
                        },
                        onTestPrint = {
                            stopScanning()
                            testingPrinterAddress = printer.address
                            testStatusMessage = "Printing test ticket on ${printer.name}..."
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    val testBitmap = DocumentRenderer.generateTestTicket(
                                        printerName = printer.name,
                                        macAddress = printer.address,
                                        protocolFamily = printer.profile.protocolFamily,
                                        dpi = printer.profile.devDpi,
                                        targetWidth = printer.profile.printheadWidthPx
                                    )
                                    PrintExecutionManager.printBitmaps(
                                        context = context,
                                        deviceAddress = printer.address,
                                        bitmaps = listOf(testBitmap),
                                        darkness = prefs.darkness,
                                        feedLines = prefs.postPrintFeedLines
                                    )
                                    testStatusMessage = "Test print sent successfully to ${printer.name}!"
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    testStatusMessage = "Test print failed: ${e.localizedMessage ?: e.message}"
                                } finally {
                                    testingPrinterAddress = null
                                }
                            }
                        },
                        onFeed = {
                            stopScanning()
                            testingPrinterAddress = printer.address
                            testStatusMessage = "Feeding paper on ${printer.name}..."
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    PrintExecutionManager.feedPaper(context, printer.address, 80)
                                    testStatusMessage = "Feed completed on ${printer.name}"
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    testStatusMessage = "Feed failed: ${e.message}"
                                } finally {
                                    testingPrinterAddress = null
                                }
                            }
                        },
                        onRetract = {
                            stopScanning()
                            testingPrinterAddress = printer.address
                            testStatusMessage = "Retracting paper on ${printer.name}..."
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    PrintExecutionManager.retractPaper(context, printer.address, 80)
                                    testStatusMessage = "Retract completed on ${printer.name}"
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    testStatusMessage = "Retract failed: ${e.message}"
                                } finally {
                                    testingPrinterAddress = null
                                }
                            }
                        },
                        onChangeModel = {
                            showModelPickerForPrinter = printer
                        }
                    )
                }
            }

            // Discovered BLE Printers Section
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "${stringResource(R.string.printers_nearby).uppercase()} (${discoveredDevices.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (discoveredDevices.isEmpty()) {
                item {
                    Text(
                        text = if (isScanning) "Searching for nearby Bluetooth Low Energy thermal printers..." else "Tap 'Scan Nearby' to discover BLE printers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            } else {
                items(discoveredDevices) { printer ->
                    PrinterDeviceCard(
                        printer = printer,
                        isSelected = printer.address.equals(prefs.selectedPrinterAddress, ignoreCase = true),
                        isTesting = printer.address == testingPrinterAddress,
                        onSelect = {
                            stopScanning()
                            repo.saveSelectedPrinter(
                                name = printer.name,
                                address = printer.address,
                                modelKey = printer.model.modelKey,
                                profileKey = printer.profile.profileKey
                            )
                        },
                        onTestPrint = {
                            stopScanning()
                            testingPrinterAddress = printer.address
                            testStatusMessage = "Printing test ticket on ${printer.name}..."
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    val testBitmap = DocumentRenderer.generateTestTicket(
                                        printerName = printer.name,
                                        macAddress = printer.address,
                                        protocolFamily = printer.profile.protocolFamily,
                                        dpi = printer.profile.devDpi,
                                        targetWidth = printer.profile.printheadWidthPx
                                    )
                                    PrintExecutionManager.printBitmaps(
                                        context = context,
                                        deviceAddress = printer.address,
                                        bitmaps = listOf(testBitmap),
                                        darkness = prefs.darkness,
                                        feedLines = prefs.postPrintFeedLines
                                    )
                                    testStatusMessage = "Test print sent successfully to ${printer.name}!"
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    testStatusMessage = "Test print failed: ${e.localizedMessage ?: e.message}"
                                } finally {
                                    testingPrinterAddress = null
                                }
                            }
                        },
                        onFeed = {
                            stopScanning()
                            testingPrinterAddress = printer.address
                            testStatusMessage = "Feeding paper on ${printer.name}..."
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    PrintExecutionManager.feedPaper(context, printer.address, 80)
                                    testStatusMessage = "Feed completed on ${printer.name}"
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    testStatusMessage = "Feed failed: ${e.message}"
                                } finally {
                                    testingPrinterAddress = null
                                }
                            }
                        },
                        onRetract = {
                            stopScanning()
                            testingPrinterAddress = printer.address
                            testStatusMessage = "Retracting paper on ${printer.name}..."
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    PrintExecutionManager.retractPaper(context, printer.address, 80)
                                    testStatusMessage = "Retract completed on ${printer.name}"
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                    testStatusMessage = "Retract failed: ${e.message}"
                                } finally {
                                    testingPrinterAddress = null
                                }
                            }
                        },
                        onChangeModel = {
                            showModelPickerForPrinter = printer
                        }
                    )
                }
            }
        }
    }

    // Manual Model Picker Dialog
    if (showModelPickerForPrinter != null) {
        val targetPrinter = showModelPickerForPrinter!!
        val filteredModels = remember(modelSearchQuery) {
            if (modelSearchQuery.isBlank()) {
                catalog.getAllModels().take(50)
            } else {
                catalog.getAllModels().filter {
                    it.displayName.contains(modelSearchQuery, ignoreCase = true) ||
                    it.modelKey.contains(modelSearchQuery, ignoreCase = true)
                }.take(50)
            }
        }

        AlertDialog(
            onDismissRequest = { showModelPickerForPrinter = null },
            title = { Text("Select Model for ${targetPrinter.name}") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().height(350.dp)) {
                    OutlinedTextField(
                        value = modelSearchQuery,
                        onValueChange = { modelSearchQuery = it },
                        label = { Text("Search Model or Brand") },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                    )

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(filteredModels) { model ->
                            val prof = catalog.getProfile(model.profileKey)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        repo.saveSelectedPrinter(
                                            name = targetPrinter.name,
                                            address = targetPrinter.address,
                                            modelKey = model.modelKey,
                                            profileKey = model.profileKey
                                        )
                                        showModelPickerForPrinter = null
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(model.displayName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(
                                        "${prof.protocolFamily.uppercase()} • ${prof.devDpi} DPI • ${if (prof.useSpp) "SPP" else "BLE"}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                                Text("Select", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModelPickerForPrinter = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun PrinterDeviceCard(
    printer: DetectedPrinter,
    isSelected: Boolean,
    isTesting: Boolean,
    onSelect: () -> Unit,
    onTestPrint: () -> Unit,
    onFeed: () -> Unit,
    onRetract: () -> Unit,
    onChangeModel: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = printer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.printers_mac, printer.address),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }

                if (isSelected) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ) {
                        Text(stringResource(R.string.btn_active), modifier = Modifier.padding(horizontal = 4.dp))
                    }
                } else {
                    OutlinedButton(onClick = onSelect) {
                        Text(stringResource(R.string.btn_use_this))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Detected Model, Protocol, and Transport tags
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = printer.model.displayName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = printer.profile.protocolFamily.uppercase(),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = if (printer.profile.useSpp) "SPP" else "BLE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Diagnostic Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onTestPrint,
                    enabled = !isTesting,
                    modifier = Modifier.weight(1.1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    Text(if (isTesting) "..." else stringResource(R.string.btn_test_print), fontSize = 11.sp, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onFeed,
                    enabled = !isTesting,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    Text(stringResource(R.string.btn_feed), fontSize = 11.sp, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onRetract,
                    enabled = !isTesting,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    Text(stringResource(R.string.btn_retract), fontSize = 11.sp, maxLines = 1)
                }

                TextButton(
                    onClick = onChangeModel,
                    modifier = Modifier.weight(1.1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    Text(stringResource(R.string.btn_change_model), fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}
