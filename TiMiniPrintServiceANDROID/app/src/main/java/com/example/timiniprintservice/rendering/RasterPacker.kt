package com.example.timiniprintservice.rendering

object RasterPacker {

    /**
     * Packs a 1-bit line (width pixels) into bytes.
     * If lsbFirst is true, pixel 0 is in bit 0 (1 << 0).
     * If lsbFirst is false (MSB first), pixel 0 is in bit 7 (1 << 7).
     */
    fun packLine(pixels: BooleanArray, offset: Int, width: Int, lsbFirst: Boolean = false): ByteArray {
        val widthBytes = (width + 7) / 8
        val out = ByteArray(widthBytes)

        for (byteIdx in 0 until widthBytes) {
            var byteVal = 0
            for (bit in 0 until 8) {
                val pixelX = byteIdx * 8 + bit
                if (pixelX < width) {
                    val isBlack = pixels[offset + pixelX]
                    if (isBlack) {
                        byteVal = if (lsbFirst) {
                            byteVal or (1 shl bit)
                        } else {
                            byteVal or (1 shl (7 - bit))
                        }
                    }
                }
            }
            out[byteIdx] = byteVal.toByte()
        }
        return out
    }

    /**
     * Packs all rows of a 1-bit raster into contiguous bytes.
     */
    fun packAllRows(pixels: BooleanArray, width: Int, height: Int, lsbFirst: Boolean = false): ByteArray {
        val widthBytes = (width + 7) / 8
        val out = ByteArray(widthBytes * height)
        for (row in 0 until height) {
            val lineBytes = packLine(pixels, row * width, width, lsbFirst)
            System.arraycopy(lineBytes, 0, out, row * widthBytes, widthBytes)
        }
        return out
    }

    /**
     * Encodes a single run of color (0 = white, 1 = black) and count.
     */
    private fun encodeRun(color: Int, count: Int, out: MutableList<Byte>) {
        var remaining = count
        while (remaining > 127) {
            out.add(((color shl 7) or 127).toByte())
            remaining -= 127
        }
        if (remaining > 0) {
            out.add(((color shl 7) or remaining).toByte())
        }
    }

    /**
     * RLE-encode a 1-bit pixel line (Tiny Print format).
     */
    fun rleEncodeLine(pixels: BooleanArray, offset: Int, width: Int): ByteArray {
        if (width <= 0) return byteArrayOf()
        val out = mutableListOf<Byte>()
        var prev = if (pixels[offset]) 1 else 0
        var count = 1
        var hasBlack = (prev == 1)

        for (x in 1 until width) {
            val pix = if (pixels[offset + x]) 1 else 0
            if (pix == 1) hasBlack = true
            if (pix == prev) {
                count++
            } else {
                encodeRun(prev, count, out)
                prev = pix
                count = 1
            }
        }

        if (hasBlack || out.isEmpty()) {
            encodeRun(prev, count, out)
        }

        return out.toByteArray()
    }
}
