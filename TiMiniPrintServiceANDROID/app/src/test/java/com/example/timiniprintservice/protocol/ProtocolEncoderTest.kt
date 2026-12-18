package com.example.timiniprintservice.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolEncoderTest {

    @Test
    fun testV5gFraming() {
        val pixels = BooleanArray(384 * 4) { false }
        val encoder = ProtocolEncoderFactory.getEncoder("v5g")
        val payload = encoder.encode(pixels, 384, 4, darkness = 3, postFeed = 2)

        // Must start with V5G prefix 0x51 0x78
        assertEquals(0x51.toByte(), payload[0])
        assertEquals(0x78.toByte(), payload[1])

        // Must contain command 0xA2 (print row)
        var hasA2 = false
        for (i in 0 until payload.size - 1) {
            if (payload[i] == 0x51.toByte() && payload[i + 1] == 0x78.toByte() && payload[i + 2] == 0xA2.toByte()) {
                hasA2 = true
                break
            }
        }
        assertTrue("V5G payload should contain row packets (0xA2)", hasA2)
    }

    @Test
    fun testV5xFramingPrefix() {
        val pixels = BooleanArray(384 * 2) { false }
        val encoder = ProtocolEncoderFactory.getEncoder("v5x")
        val payload = encoder.encode(pixels, 384, 2)

        // Must start with V5X prefix 0x22 0x21
        assertEquals(0x22.toByte(), payload[0])
        assertEquals(0x21.toByte(), payload[1])
    }

    @Test
    fun testFunnyLxPackets() {
        val pixels = BooleanArray(384 * 4) { true }
        val encoder = ProtocolEncoderFactory.getEncoder("funny_lx")
        val payload = encoder.encode(pixels, 384, 4, darkness = 4)

        // First packet must be darkness command 0x5A 0x0C 0x04
        assertEquals(0x5A.toByte(), payload[0])
        assertEquals(0x0C.toByte(), payload[1])
        assertEquals(0x04.toByte(), payload[2])

        // Next must be header 0x5A 0x04
        assertEquals(0x5A.toByte(), payload[3])
        assertEquals(0x04.toByte(), payload[4])
    }

    @Test
    fun testPhomemoEscPackets() {
        val pixels = BooleanArray(384 * 2) { false }
        val encoder = ProtocolEncoderFactory.getEncoder("phomemo_esc")
        val payload = encoder.encode(pixels, 384, 2)

        // Must start with ESC @ (0x1B 0x40)
        assertEquals(0x1B.toByte(), payload[0])
        assertEquals(0x40.toByte(), payload[1])

        // Must contain GS v 0 (0x1D 0x76 0x30)
        var hasGsV0 = false
        for (i in 0 until payload.size - 2) {
            if (payload[i] == 0x1D.toByte() && payload[i + 1] == 0x76.toByte() && payload[i + 2] == 0x30.toByte()) {
                hasGsV0 = true
                break
            }
        }
        assertTrue("Phomemo ESC payload should contain GS v 0", hasGsV0)
    }

    @Test
    fun testEscPosPackets() {
        val pixels = BooleanArray(384 * 2) { false }
        val encoder = ProtocolEncoderFactory.getEncoder("esc_pos")
        val payload = encoder.encode(pixels, 384, 2)

        // Must start with ESC @
        assertEquals(0x1B.toByte(), payload[0])
        assertEquals(0x40.toByte(), payload[1])
    }

    @Test
    fun testBuildPaperMotionPacket() {
        val feedV5g = com.example.timiniprintservice.transport.PrintExecutionManager.buildPaperMotionPacket("v5g", "feed", 80)
        assertEquals(0x51.toByte(), feedV5g[0])
        assertEquals(0x78.toByte(), feedV5g[1])
        assertEquals(0xA1.toByte(), feedV5g[2])

        val retractV5g = com.example.timiniprintservice.transport.PrintExecutionManager.buildPaperMotionPacket("v5g", "retract", 80)
        assertEquals(0x51.toByte(), retractV5g[0])
        assertEquals(0x78.toByte(), retractV5g[1])
        assertEquals(0xA0.toByte(), retractV5g[2])

        val feedV5x = com.example.timiniprintservice.transport.PrintExecutionManager.buildPaperMotionPacket("v5x", "feed", 80)
        assertEquals(0x22.toByte(), feedV5x[0])
        assertEquals(0x21.toByte(), feedV5x[1])
        assertEquals(0xA1.toByte(), feedV5x[2])

        val retractV5x = com.example.timiniprintservice.transport.PrintExecutionManager.buildPaperMotionPacket("v5x", "retract", 80)
        assertEquals(0x22.toByte(), retractV5x[0])
        assertEquals(0x21.toByte(), retractV5x[1])
        assertEquals(0xA0.toByte(), retractV5x[2])

        val feedEsc = com.example.timiniprintservice.transport.PrintExecutionManager.buildPaperMotionPacket("esc_pos", "feed", 50)
        assertEquals(0x1B.toByte(), feedEsc[0])
        assertEquals(0x4A.toByte(), feedEsc[1])
        assertEquals(50.toByte(), feedEsc[2])

        val retractEsc = com.example.timiniprintservice.transport.PrintExecutionManager.buildPaperMotionPacket("esc_pos", "retract", 50)
        assertEquals(0x1B.toByte(), retractEsc[0])
        assertEquals(0x6A.toByte(), retractEsc[1])
        assertEquals(50.toByte(), retractEsc[2])
    }
}
