package com.example.timiniprintservice.protocol

object Checksums {

    /**
     * Standard SMBus / ATM CRC-8 calculation (poly 0x07, init 0x00).
     * Used by Tiny Print, V5G, V5X, V5C framing.
     */
    fun crc8(data: ByteArray, offset: Int = 0, length: Int = data.size): Byte {
        var crc = 0
        for (i in offset until (offset + length)) {
            crc = crc xor (data[i].toInt() and 0xFF)
            for (bit in 0 until 8) {
                crc = if ((crc and 0x80) != 0) {
                    ((crc shl 1) xor 0x07) and 0xFF
                } else {
                    (crc shl 1) and 0xFF
                }
            }
        }
        return crc.toByte()
    }

    /**
     * CRC16-XModem calculation (poly 0x1021, init 0x0000).
     * Used by Funny LX (FunPrint) protocol.
     */
    fun crc16Xmodem(data: ByteArray, offset: Int = 0, length: Int = data.size): Int {
        var crc = 0
        for (i in offset until (offset + length)) {
            crc = crc xor ((data[i].toInt() and 0xFF) shl 8)
            for (bit in 0 until 8) {
                crc = if ((crc and 0x8000) != 0) {
                    ((crc shl 1) xor 0x1021) and 0xFFFF
                } else {
                    (crc shl 1) and 0xFFFF
                }
            }
        }
        return crc and 0xFFFF
    }

    /**
     * CRC16-CCITT calculation.
     */
    fun crc16Ccitt(data: ByteArray, offset: Int = 0, length: Int = data.size): Int {
        var crc = 0xFFFF
        for (i in offset until (offset + length)) {
            val b = data[i].toInt() and 0xFF
            crc = ((crc ushr 8) or (crc shl 8)) and 0xFFFF
            crc = crc xor b
            crc = crc xor ((crc and 0xFF) ushr 4)
            crc = crc xor ((crc shl 12) and 0xFFFF)
            crc = crc xor (((crc and 0xFF) shl 5) and 0xFFFF)
        }
        return crc and 0xFFFF
    }
}
