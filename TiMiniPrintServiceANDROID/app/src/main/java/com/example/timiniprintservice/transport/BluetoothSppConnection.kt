package com.example.timiniprintservice.transport

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import java.io.IOException
import java.io.OutputStream
import java.util.UUID
import kotlin.math.min

class BluetoothSppConnection(
    private val device: BluetoothDevice
) : PrinterConnection {

    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private var socket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null

    override val isConnected: Boolean
        get() = socket?.isConnected == true

    override val transportType: String = "SPP"
    override val deviceAddress: String get() = device.address

    @SuppressLint("MissingPermission")
    fun connect() {
        var lastException: Exception? = null

        // 1. Standard RFCOMM connection
        try {
            val sock = device.createRfcommSocketToServiceRecord(SPP_UUID)
            sock.connect()
            socket = sock
            outputStream = sock.outputStream
            return
        } catch (e: Exception) {
            lastException = e
        }

        // 2. Insecure RFCOMM fallback
        try {
            val sock = device.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
            sock.connect()
            socket = sock
            outputStream = sock.outputStream
            return
        } catch (e: Exception) {
            lastException = e
        }

        // 3. Reflection fallback (Channel 1)
        try {
            val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
            val sock = method.invoke(device, 1) as BluetoothSocket
            sock.connect()
            socket = sock
            outputStream = sock.outputStream
            return
        } catch (e: Exception) {
            lastException = e
        }

        throw IOException("Failed to connect via Bluetooth SPP: ${lastException.message}", lastException)
    }

    override fun send(
        data: ByteArray,
        chunkSize: Int,
        delayMs: Int,
        onProgress: ((sent: Int, total: Int) -> Unit)?
    ) {
        val stream = outputStream ?: throw IOException("Printer not connected")
        val effectiveChunk = if (chunkSize <= 0) 512 else chunkSize
        val total = data.size
        var sent = 0

        while (sent < total) {
            val chunkLen = min(effectiveChunk, total - sent)
            stream.write(data, sent, chunkLen)
            stream.flush()
            sent += chunkLen
            onProgress?.invoke(sent, total)

            if (delayMs > 0 && sent < total) {
                try {
                    Thread.sleep(delayMs.toLong())
                } catch (ignored: InterruptedException) {}
            }
        }
    }

    override fun close() {
        try {
            outputStream?.close()
        } catch (ignored: Exception) {}
        try {
            socket?.close()
        } catch (ignored: Exception) {}
        outputStream = null
        socket = null
    }
}
