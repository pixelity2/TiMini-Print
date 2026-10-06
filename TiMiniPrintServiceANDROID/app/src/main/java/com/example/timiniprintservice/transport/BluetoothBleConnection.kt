package com.example.timiniprintservice.transport

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

class BluetoothBleConnection(
    private val context: Context,
    private val device: BluetoothDevice,
    private val preferredWriteCharUuid: String? = null
) : PrinterConnection {

    private var gatt: BluetoothGatt? = null
    private var writeCharacteristic: BluetoothGattCharacteristic? = null
    private var negotiatedMtu: Int = 23
    private var connected: Boolean = false

    override val isConnected: Boolean
        get() = connected && gatt != null && writeCharacteristic != null

    override val transportType: String = "BLE"
    override val deviceAddress: String get() = device.address

    @SuppressLint("MissingPermission")
    fun connect(timeoutSec: Long = 4) {
        val connectLatch = CountDownLatch(1)
        val mtuLatch = CountDownLatch(1)
        var connectError: String? = null

        val callback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    connected = true
                    g.discoverServices()
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    connected = false
                    connectError = "Disconnected with status $status"
                    connectLatch.countDown()
                    mtuLatch.countDown()
                }
            }

            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    writeCharacteristic = findWritableCharacteristic(g)
                    // Request high MTU for faster print transfer
                    g.requestMtu(512)
                    connectLatch.countDown()
                } else {
                    connectError = "Service discovery failed with status $status"
                    connectLatch.countDown()
                }
            }

            override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    negotiatedMtu = mtu
                }
                mtuLatch.countDown()
            }
        }

        val g = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, callback)
        }
        gatt = g

        val success = connectLatch.await(timeoutSec, TimeUnit.SECONDS)
        if (!success || writeCharacteristic == null) {
            close()
            throw IOException(connectError ?: "BLE connection timed out or no writable characteristic found")
        }

        // Wait brief moment for MTU negotiation (proceeds immediately if onMtuChanged fired)
        try {
            mtuLatch.await(350, TimeUnit.MILLISECONDS)
        } catch (ignored: InterruptedException) {}
    }

    private fun findWritableCharacteristic(g: BluetoothGatt): BluetoothGattCharacteristic? {
        val services = g.services ?: return null

        // 1. Check for preferred characteristic if specified
        if (!preferredWriteCharUuid.isNullOrEmpty()) {
            for (service in services) {
                for (ch in service.characteristics) {
                    if (ch.uuid.toString().equals(preferredWriteCharUuid, ignoreCase = true)) {
                        return ch
                    }
                }
            }
        }

        // 2. Search for common mini thermal printer write characteristics
        val commonWriteUuids = listOf(
            "0000ffe1", // FunPrint, WalkPrint, generic UART
            "0000ff02", // Phomemo T02, M02
            "0000ae03", // V5X, Cat printer
            "0000ae01",
            "00002af1", // Eleph TSPL
            "0000fee7",
            "49535343"
        )

        for (service in services) {
            for (ch in service.characteristics) {
                val uuidStr = ch.uuid.toString().lowercase()
                for (target in commonWriteUuids) {
                    if (uuidStr.contains(target)) {
                        val props = ch.properties
                        val canWrite = (props and (BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0
                        if (canWrite) return ch
                    }
                }
            }
        }

        // 3. Fallback: find any characteristic with WRITE or WRITE_NO_RESPONSE property
        for (service in services) {
            for (ch in service.characteristics) {
                val props = ch.properties
                val canWrite = (props and (BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0
                if (canWrite) return ch
            }
        }

        return null
    }

    @SuppressLint("MissingPermission")
    override fun send(
        data: ByteArray,
        chunkSize: Int,
        delayMs: Int,
        onProgress: ((sent: Int, total: Int) -> Unit)?
    ) {
        val g = gatt ?: throw IOException("BLE Gatt not connected")
        val ch = writeCharacteristic ?: throw IOException("BLE Characteristic not found")

        // BLE payload capacity is MTU - 3 bytes GATT header
        val maxBleChunk = max(20, negotiatedMtu - 3)
        val effectiveChunk = min(if (chunkSize > 0) chunkSize else maxBleChunk, maxBleChunk)
        val effectiveDelay = if (delayMs >= 0) delayMs.toLong() else 5L

        val total = data.size
        var sent = 0

        while (sent < total) {
            val len = min(effectiveChunk, total - sent)
            val chunk = ByteArray(len)
            System.arraycopy(data, sent, chunk, 0, len)

            val writeType = if ((ch.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) {
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            } else {
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                g.writeCharacteristic(ch, chunk, writeType)
            } else {
                @Suppress("DEPRECATION")
                ch.value = chunk
                @Suppress("DEPRECATION")
                ch.writeType = writeType
                @Suppress("DEPRECATION")
                g.writeCharacteristic(ch)
            }

            sent += len
            onProgress?.invoke(sent, total)

            if (effectiveDelay > 0) {
                try {
                    Thread.sleep(effectiveDelay)
                } catch (ignored: InterruptedException) {}
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun close() {
        connected = false
        try {
            gatt?.disconnect()
        } catch (ignored: Exception) {}
        try {
            gatt?.close()
        } catch (ignored: Exception) {}
        gatt = null
        writeCharacteristic = null
    }
}
