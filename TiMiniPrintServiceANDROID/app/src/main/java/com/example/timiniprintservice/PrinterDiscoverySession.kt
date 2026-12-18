package com.example.timiniprintservice

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.print.PrintAttributes
import android.print.PrinterCapabilitiesInfo
import android.print.PrinterId
import android.print.PrinterInfo
import android.printservice.PrintService
import android.printservice.PrinterDiscoverySession
import android.util.Log
import com.example.timiniprintservice.catalog.DetectedPrinter
import com.example.timiniprintservice.catalog.PrinterCatalog
import com.example.timiniprintservice.catalog.PrinterModel
import com.example.timiniprintservice.data.AppDataRepository

@SuppressLint("MissingPermission")
class TiMiniPrinterDiscoverySession(private val printService: PrintService) : PrinterDiscoverySession() {

    private val TAG = "rudietaPrintDiscovery"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val catalog = PrinterCatalog.getInstance(printService)
    private val repo = AppDataRepository.getInstance(printService)
    private val discoveredAddresses = mutableSetOf<String>()
    private var bleScanCallback: ScanCallback? = null
    private var isScanning = false

    override fun onStartPrinterDiscovery(priorityList: MutableList<PrinterId>) {
        Log.d(TAG, "onStartPrinterDiscovery called")
        discoveredAddresses.clear()
        val bluetoothManager = printService.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            Log.w(TAG, "Bluetooth is disabled or unavailable")
            return
        }

        // 1. Immediately announce the currently selected / active printer from app preferences
        val prefs = repo.preferences.value
        val activeAddress = prefs.selectedPrinterAddress
        if (!activeAddress.isNullOrEmpty()) {
            val activeName = prefs.selectedPrinterName ?: "Thermal Printer"
            val detected = if (!prefs.selectedProfileKey.isNullOrEmpty()) {
                val model = catalog.getModel(prefs.selectedModelKey ?: "")
                    ?: PrinterModel("active", prefs.selectedProfileKey, activeName, null, emptyList())
                val prof = catalog.getProfile(prefs.selectedProfileKey)
                DetectedPrinter(activeName, activeAddress, model, prof, !prof.useSpp)
            } else {
                catalog.detect(activeName, activeAddress)
            }

            try {
                val device = bluetoothAdapter.getRemoteDevice(activeAddress)
                if (discoveredAddresses.add(activeAddress)) {
                    Log.i(TAG, "Announcing active printer immediately: $activeName ($activeAddress)")
                    val info = buildPrinterInfo(device, detected)
                    addPrinters(listOf(info))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error announcing active printer", e)
            }
        }

        // 2. Report paired Bluetooth devices that are recognized printers
        try {
            val paired = bluetoothAdapter.bondedDevices
            val printerInfos = mutableListOf<PrinterInfo>()
            for (device in paired) {
                val detected = if (prefs.selectedPrinterAddress.equals(device.address, ignoreCase = true) && !prefs.selectedProfileKey.isNullOrEmpty()) {
                    val model = catalog.getModel(prefs.selectedModelKey ?: "")
                        ?: PrinterModel("active", prefs.selectedProfileKey, device.name ?: "Thermal Printer", null, emptyList())
                    val prof = catalog.getProfile(prefs.selectedProfileKey)
                    DetectedPrinter(device.name ?: "Thermal Printer", device.address, model, prof, !prof.useSpp)
                } else {
                    catalog.detectStrict(device.name, device.address)
                }

                if (detected != null && discoveredAddresses.add(device.address)) {
                    Log.i(TAG, "Found paired thermal printer: ${device.name} (${device.address})")
                    val info = buildPrinterInfo(device, detected)
                    printerInfos.add(info)
                }
            }
            if (printerInfos.isNotEmpty()) {
                addPrinters(printerInfos)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading bonded devices", e)
        }

        // 3. Start BLE discovery for nearby compatible printers
        val leScanner = bluetoothAdapter.bluetoothLeScanner
        if (leScanner != null) {
            isScanning = true
            bleScanCallback = object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    val device = result.device ?: return
                    val name = result.scanRecord?.deviceName ?: device.name
                    if (name.isNullOrEmpty()) return

                    // Only report compatible printers to Android Print Service
                    val detected = catalog.detectStrict(name, device.address) ?: return

                    if (discoveredAddresses.add(device.address)) {
                        try {
                            Log.i(TAG, "Discovered nearby BLE printer: $name (${device.address})")
                            val info = buildPrinterInfo(device, detected)
                            mainHandler.post {
                                try {
                                    addPrinters(listOf(info))
                                } catch (e: Throwable) {
                                    Log.e(TAG, "Error adding discovered printer on main thread", e)
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error building discovered printer info", e)
                        }
                    }
                }
            }
            try {
                leScanner.startScan(bleScanCallback)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start BLE scan", e)
            }
        }
    }

    private fun buildPrinterInfo(device: BluetoothDevice, detected: DetectedPrinter): PrinterInfo {
        val printerId = printService.generatePrinterId(device.address)
        val displayName = "${detected.model.displayName} (${detected.profile.protocolFamily.uppercase()})"

        val dpi = detected.profile.devDpi
        val isA4 = detected.profile.printheadWidthPx >= 800
        val widthMils = if (isA4) 8270 else 2280 // A4 or 58mm
        val heightMils = 6000 // 6 inch continuous roll default

        val rollMedia = PrintAttributes.MediaSize(
            "THERMAL_ROLL",
            if (isA4) "A4 Roll" else "58mm Continuous Roll",
            widthMils,
            heightMils
        )

        val capabilities = PrinterCapabilitiesInfo.Builder(printerId)
            .addMediaSize(rollMedia, true)
            .addMediaSize(PrintAttributes.MediaSize.ISO_A4, false)
            .addMediaSize(PrintAttributes.MediaSize.NA_LETTER, false)
            .addResolution(PrintAttributes.Resolution("dpi_$dpi", "$dpi DPI", dpi, dpi), true)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .setColorModes(
                PrintAttributes.COLOR_MODE_MONOCHROME or PrintAttributes.COLOR_MODE_COLOR,
                PrintAttributes.COLOR_MODE_MONOCHROME
            )
            .build()

        return PrinterInfo.Builder(printerId, displayName, PrinterInfo.STATUS_IDLE)
            .setDescription("rudietaPRINT • ${detected.model.displayName}")
            .setCapabilities(capabilities)
            .build()
    }

    override fun onStopPrinterDiscovery() {
        Log.d(TAG, "onStopPrinterDiscovery called")
        if (isScanning && bleScanCallback != null) {
            try {
                val bluetoothManager = printService.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                bluetoothManager?.adapter?.bluetoothLeScanner?.stopScan(bleScanCallback)
            } catch (ignored: Exception) {}
            isScanning = false
            bleScanCallback = null
        }
    }

    override fun onValidatePrinters(printerIds: MutableList<PrinterId>) {
        Log.d(TAG, "onValidatePrinters called for ${printerIds.size} printers")
        val bluetoothManager = printService.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val bluetoothAdapter = bluetoothManager?.adapter ?: return
        val prefs = repo.preferences.value

        val validPrinters = mutableListOf<PrinterInfo>()
        for (id in printerIds) {
            val address = id.localId
            val device = try { bluetoothAdapter.getRemoteDevice(address) } catch (e: Exception) { null } ?: continue
            val name = if (prefs.selectedPrinterAddress.equals(address, ignoreCase = true)) {
                prefs.selectedPrinterName ?: device.name
            } else {
                device.name
            }
            val detected = if (!prefs.selectedProfileKey.isNullOrEmpty() && prefs.selectedPrinterAddress.equals(address, ignoreCase = true)) {
                val model = catalog.getModel(prefs.selectedModelKey ?: "")
                    ?: PrinterModel("active", prefs.selectedProfileKey, name ?: "Thermal Printer", null, emptyList())
                val prof = catalog.getProfile(prefs.selectedProfileKey)
                DetectedPrinter(name ?: "Thermal Printer", address, model, prof, !prof.useSpp)
            } else {
                catalog.detect(name, address)
            }
            val info = buildPrinterInfo(device, detected)
            validPrinters.add(info)
        }
        if (validPrinters.isNotEmpty()) {
            addPrinters(validPrinters)
        }
    }

    override fun onStartPrinterStateTracking(printerId: PrinterId) {
        Log.d(TAG, "onStartPrinterStateTracking: $printerId")
        val bluetoothManager = printService.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val bluetoothAdapter = bluetoothManager?.adapter ?: return
        val address = printerId.localId
        val device = try { bluetoothAdapter.getRemoteDevice(address) } catch (e: Exception) { null } ?: return
        val prefs = repo.preferences.value
        val name = if (prefs.selectedPrinterAddress.equals(address, ignoreCase = true)) {
            prefs.selectedPrinterName ?: device.name
        } else {
            device.name
        }
        val detected = if (!prefs.selectedProfileKey.isNullOrEmpty() && prefs.selectedPrinterAddress.equals(address, ignoreCase = true)) {
            val model = catalog.getModel(prefs.selectedModelKey ?: "")
                ?: PrinterModel("active", prefs.selectedProfileKey, name ?: "Thermal Printer", null, emptyList())
            val prof = catalog.getProfile(prefs.selectedProfileKey)
            DetectedPrinter(name ?: "Thermal Printer", address, model, prof, !prof.useSpp)
        } else {
            catalog.detect(name, address)
        }
        val info = buildPrinterInfo(device, detected)
        addPrinters(listOf(info))
    }

    override fun onStopPrinterStateTracking(printerId: PrinterId) {
        Log.d(TAG, "onStopPrinterStateTracking: $printerId")
    }

    override fun onDestroy() {
        Log.d(TAG, "onDestroy called")
        onStopPrinterDiscovery()
    }
}
