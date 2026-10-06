package com.example.timiniprintservice.transport

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.graphics.Bitmap
import com.example.timiniprintservice.catalog.PrinterCatalog
import com.example.timiniprintservice.catalog.PrinterProfile
import com.example.timiniprintservice.data.AppDataRepository
import com.example.timiniprintservice.protocol.ProtocolEncoderFactory
import com.example.timiniprintservice.rendering.BitmapDitherer
import com.example.timiniprintservice.rendering.DitherMode
import java.io.IOException

object PrintExecutionManager {

    @SuppressLint("MissingPermission")
    fun printBitmaps(
        context: Context,
        deviceAddress: String,
        bitmaps: List<Bitmap>,
        profileOverride: PrinterProfile? = null,
        ditherMode: DitherMode = DitherMode.ATKINSON,
        darkness: Int = 3,
        feedLines: Int = 3,
        contrast: Int = 0,
        invert: Boolean = false,
        onProgress: ((current: Int, total: Int, message: String) -> Unit)? = null
    ) {
        if (bitmaps.isEmpty()) {
            throw IllegalArgumentException("No pages to print")
        }

        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            ?: throw IOException("BluetoothManager unavailable")
        val bluetoothAdapter: BluetoothAdapter = bluetoothManager.adapter
            ?: throw IOException("Bluetooth adapter not found")

        if (!bluetoothAdapter.isEnabled) {
            throw IOException("Bluetooth is not enabled")
        }

        val device = bluetoothAdapter.getRemoteDevice(deviceAddress)
            ?: throw IOException("Could not find Bluetooth device for address $deviceAddress")

        val catalog = PrinterCatalog.getInstance(context)
        val prefs = AppDataRepository.getInstance(context).preferences.value

        val effectiveProfile: PrinterProfile = when {
            profileOverride != null -> profileOverride
            !prefs.selectedProfileKey.isNullOrEmpty() && prefs.selectedPrinterAddress.equals(deviceAddress, ignoreCase = true) -> {
                catalog.getProfile(prefs.selectedProfileKey)
            }
            else -> {
                val effectiveName = if (prefs.selectedPrinterAddress.equals(deviceAddress, ignoreCase = true)) {
                    prefs.selectedPrinterName ?: device.name
                } else {
                    device.name
                }
                catalog.detect(effectiveName, device.address).profile
            }
        }

        val encoder = ProtocolEncoderFactory.getEncoder(effectiveProfile.protocolFamily)

        val displayName = if (prefs.selectedPrinterAddress.equals(deviceAddress, ignoreCase = true)) {
            prefs.selectedPrinterName ?: device.name ?: deviceAddress
        } else {
            device.name ?: deviceAddress
        }
        onProgress?.invoke(0, bitmaps.size, "Connecting to $displayName (${effectiveProfile.protocolFamily.uppercase()})...")

        val connection = PrinterConnector.getOrConnect(context, device, effectiveProfile)
        try {
            val totalPages = bitmaps.size
            for ((index, pageBitmap) in bitmaps.withIndex()) {
                val pageNumber = index + 1
                onProgress?.invoke(
                    index,
                    totalPages,
                    "Rendering page $pageNumber of $totalPages..."
                )

                val ditherResult = BitmapDitherer.dither(
                    input = pageBitmap,
                    targetWidth = effectiveProfile.printheadWidthPx,
                    mode = ditherMode,
                    brightness = -((darkness - 3) * 15),
                    contrast = contrast,
                    invert = invert
                )

                onProgress?.invoke(
                    index,
                    totalPages,
                    "Encoding page $pageNumber (${effectiveProfile.protocolFamily.uppercase()})..."
                )

                val payload = encoder.encode(
                    pixels = ditherResult.pixels,
                    width = ditherResult.width,
                    height = ditherResult.height,
                    darkness = darkness,
                    postFeed = feedLines,
                    dpi = effectiveProfile.devDpi,
                    energyOverride = effectiveProfile.defaultEnergy
                )

                onProgress?.invoke(
                    index,
                    totalPages,
                    "Sending page $pageNumber of $totalPages (${connection.transportType})..."
                )

                connection.send(
                    data = payload,
                    chunkSize = effectiveProfile.chunkSize,
                    delayMs = effectiveProfile.delayMs
                ) { sent, total ->
                    val percent = (sent * 100) / total
                    onProgress?.invoke(
                        index,
                        totalPages,
                        "Page $pageNumber: $percent% sent"
                    )
                }
            }
            onProgress?.invoke(totalPages, totalPages, "Print job completed successfully!")
        } catch (e: Exception) {
            PrinterConnector.invalidateConnection()
            throw e
        }
    }
}
