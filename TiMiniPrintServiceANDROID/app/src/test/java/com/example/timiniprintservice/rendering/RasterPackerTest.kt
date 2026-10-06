package com.example.timiniprintservice.rendering

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class RasterPackerTest {

    @Test
    fun testPackLineMsbFirst() {
        // First pixel true, others false -> bit 7 set -> 0x80
        val pixels = booleanArrayOf(true, false, false, false, false, false, false, false)
        val packed = RasterPacker.packLine(pixels, 0, 8, lsbFirst = false)
        assertEquals(1, packed.size)
        assertEquals(0x80.toByte(), packed[0])
    }

    @Test
    fun testPackLineLsbFirst() {
        // First pixel true, others false -> bit 0 set -> 0x01
        val pixels = booleanArrayOf(true, false, false, false, false, false, false, false)
        val packed = RasterPacker.packLine(pixels, 0, 8, lsbFirst = true)
        assertEquals(1, packed.size)
        assertEquals(0x01.toByte(), packed[0])
    }

    @Test
    fun testPackAllRows() {
        val pixels = booleanArrayOf(
            true, true, true, true, true, true, true, true,
            false, false, false, false, false, false, false, false
        )
        val packed = RasterPacker.packAllRows(pixels, 8, 2, lsbFirst = false)
        assertEquals(2, packed.size)
        assertEquals(0xFF.toByte(), packed[0])
        assertEquals(0x00.toByte(), packed[1])
    }

    @Test
    fun testRleEncodeLineAllWhite() {
        val pixels = BooleanArray(16) { false }
        val rle = RasterPacker.rleEncodeLine(pixels, 0, 16)
        // 16 white pixels: color 0, count 16 -> (0 << 7) | 16 = 16
        assertArrayEquals(byteArrayOf(16), rle)
    }

    @Test
    fun testRleEncodeLineAllBlack() {
        val pixels = BooleanArray(8) { true }
        val rle = RasterPacker.rleEncodeLine(pixels, 0, 8)
        // 8 black pixels: color 1, count 8 -> (1 << 7) | 8 = 128 + 8 = 136 = 0x88
        assertArrayEquals(byteArrayOf(0x88.toByte()), rle)
    }
}
