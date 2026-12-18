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

    @SuppressLint("MissingPermission")
    fun feedPaper(
        context: Context,
        deviceAddress: String,
        dots: Int = 80
    ) {
        sendMotion(context, deviceAddress, "feed", dots)
    }

    @SuppressLint("MissingPermission")
    fun retractPaper(
        context: Context,
        deviceAddress: String,
        dots: Int = 80
    ) {
        sendMotion(context, deviceAddress, "retract", dots)
    }

    fun buildPaperMotionPacket(protocolFamily: String, action: String, dots: Int = 80): ByteArray {
        val family = protocolFamily.lowercase().trim()
        val isFeed = action.equals("feed", ignoreCase = true)
        val cmd = if (isFeed) 0xA1 else 0xA0
        val stepLo = (dots and 0xFF).toByte()
        val stepHi = ((dots shr 8) and 0xFF).toByte()
        val payload = byteArrayOf(stepLo, stepHi)

        return when (family) {
            "v5c" -> {
                com.example.timiniprintservice.protocol.makeFramedPacket(
                    byteArrayOf(0x56.toByte(), 0x88.toByte()),
                    cmd,
                    payload
                )
            }
            "tiny_prefixed" -> {
                com.example.timiniprintservice.protocol.makeFramedPacket(
                    byteArrayOf(0x12.toByte(), 0x51.toByte(), 0x78.toByte()),
                    cmd,
                    payload
                )
            }
            "v5x" -> {
                com.example.timiniprintservice.protocol.makeFramedPacket(
                    byteArrayOf(0x22.toByte(), 0x21.toByte()),
                    cmd,
                    payload
                )
            }
            "v5g", "tiny" -> {
                com.example.timiniprintservice.protocol.makeFramedPacket(
                    byteArrayOf(0x51.toByte(), 0x78.toByte()),
                    cmd,
                    payload
                )
            }
            else -> {
                // ESC/POS: ESC J n (feed n dots), ESC j n (reverse feed n dots)
                if (isFeed) {
                    byteArrayOf(0x1B, 0x4A, (dots.coerceIn(1, 255)).toByte())
                } else {
                    byteArrayOf(0x1B, 0x6A, (dots.coerceIn(1, 255)).toByte())
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendMotion(
        context: Context,
        deviceAddress: String,
        action: String,
        dots: Int
    ) {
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

        val motionPacket = buildPaperMotionPacket(effectiveProfile.protocolFamily, action, dots)
        val connection = PrinterConnector.getOrConnect(context, device, effectiveProfile)
        try {
            connection.send(
                data = motionPacket,
                chunkSize = effectiveProfile.chunkSize,
                delayMs = effectiveProfile.delayMs
            )
        } catch (e: Exception) {
            PrinterConnector.invalidateConnection()
            throw e
        }
    }
}
