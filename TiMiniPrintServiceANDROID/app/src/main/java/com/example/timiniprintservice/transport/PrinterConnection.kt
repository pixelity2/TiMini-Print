package com.example.timiniprintservice.transport

interface PrinterConnection : AutoCloseable {
    val isConnected: Boolean
    val transportType: String // "SPP" or "BLE"
    val deviceAddress: String

    /**
     * Send raw protocol payload bytes to the printer.
     */
    fun send(
        data: ByteArray,
        chunkSize: Int = 180,
        delayMs: Int = 15,
        onProgress: ((sent: Int, total: Int) -> Unit)? = null
    )
}
