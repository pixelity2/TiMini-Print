package com.example.timiniprintservice.transport

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.Context
import com.example.timiniprintservice.catalog.PrinterProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException

object PrinterConnector {

    private var cachedConnection: PrinterConnection? = null
    private var autoDisconnectJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    /**
     * Reuses an already established active connection to the same printer,
     * eliminating reconnection latency for consecutive prints and paper feed.
     */
    @Synchronized
    fun getOrConnect(
        context: Context,
        device: BluetoothDevice,
        profile: PrinterProfile
    ): PrinterConnection {
        autoDisconnectJob?.cancel()

        val current = cachedConnection
        if (current != null && current.isConnected && current.deviceAddress.equals(device.address, ignoreCase = true)) {
            scheduleAutoDisconnect()
            return current
        }

        // Close stale connection if any
        invalidateConnection()

        val newConn = connectDirect(context, device, profile)
        cachedConnection = newConn
        scheduleAutoDisconnect()
        return newConn
    }

    @Synchronized
    fun invalidateConnection() {
        autoDisconnectJob?.cancel()
        autoDisconnectJob = null
        try {
            cachedConnection?.close()
        } catch (ignored: Exception) {}
        cachedConnection = null
    }

    private fun scheduleAutoDisconnect() {
        autoDisconnectJob?.cancel()
        autoDisconnectJob = scope.launch {
            delay(25000) // Keep connected for 25s of idle time
            synchronized(PrinterConnector) {
                try {
                    cachedConnection?.close()
                } catch (ignored: Exception) {}
                cachedConnection = null
            }
        }
    }

    /**
     * Direct connection using device type intelligence and fallback strategy.
     */
    @SuppressLint("MissingPermission")
    private fun connectDirect(
        context: Context,
        device: BluetoothDevice,
        profile: PrinterProfile
    ): PrinterConnection {
        val deviceType = try {
            device.type
        } catch (e: Exception) {
            BluetoothDevice.DEVICE_TYPE_UNKNOWN
        }

        // 1. If device is strictly Classic Bluetooth (not LE), connect SPP directly
        if (deviceType == BluetoothDevice.DEVICE_TYPE_CLASSIC) {
            val spp = BluetoothSppConnection(device)
            spp.connect()
            return spp
        }

        // 2. If device is strictly BLE (not Classic), connect BLE directly
        if (deviceType == BluetoothDevice.DEVICE_TYPE_LE) {
            val ble = BluetoothBleConnection(context, device)
            ble.connect(timeoutSec = 4)
            return ble
        }

        // 3. For DUAL or UNKNOWN devices, follow profile preference with rapid fallback
        val preferSpp = profile.useSpp
        if (preferSpp) {
            try {
                val spp = BluetoothSppConnection(device)
                spp.connect()
                return spp
            } catch (sppError: Exception) {
                try {
                    val ble = BluetoothBleConnection(context, device)
                    ble.connect(timeoutSec = 4)
                    return ble
                } catch (bleError: Exception) {
                    throw IOException("Connection failed (SPP: ${sppError.message}, BLE: ${bleError.message})", sppError)
                }
            }
        } else {
            try {
                val ble = BluetoothBleConnection(context, device)
                ble.connect(timeoutSec = 4)
                return ble
            } catch (bleError: Exception) {
                try {
                    val spp = BluetoothSppConnection(device)
                    spp.connect()
                    return spp
                } catch (sppError: Exception) {
                    throw IOException("Connection failed (BLE: ${bleError.message}, SPP: ${sppError.message})", bleError)
                }
            }
        }
    }
}
