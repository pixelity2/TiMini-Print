package com.example.timiniprintservice.protocol

import org.junit.Assert.assertEquals
import org.junit.Test

class ChecksumsTest {

    @Test
    fun testCrc8StandardVector() {
        val input = "123456789".toByteArray(Charsets.US_ASCII)
        val crc = Checksums.crc8(input)
        assertEquals(0xF4.toByte(), crc)
    }

    @Test
    fun testCrc8Empty() {
        val crc = Checksums.crc8(byteArrayOf())
        assertEquals(0x00.toByte(), crc)
    }

    @Test
    fun testCrc16XmodemStandardVector() {
        val input = "123456789".toByteArray(Charsets.US_ASCII)
        val crc = Checksums.crc16Xmodem(input)
        assertEquals(0x31C3, crc)
    }

    @Test
    fun testCrc16Ccitt() {
        val input = byteArrayOf(0x01, 0x02, 0x03)
        val crc = Checksums.crc16Ccitt(input)
        assert(crc in 0..0xFFFF)
    }
}
