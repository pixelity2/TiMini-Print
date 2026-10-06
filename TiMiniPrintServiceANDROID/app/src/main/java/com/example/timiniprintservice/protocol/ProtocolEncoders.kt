package com.example.timiniprintservice.protocol

import com.example.timiniprintservice.rendering.RasterPacker
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

interface ProtocolEncoder {
    fun encode(
        pixels: BooleanArray,
        width: Int,
        height: Int,
        darkness: Int = 3,
        postFeed: Int = 2,
        dpi: Int = 203,
        energyOverride: Int? = null
    ): ByteArray
}

object ProtocolEncoderFactory {
    fun getEncoder(protocolFamily: String): ProtocolEncoder {
        return when (protocolFamily.lowercase().trim()) {
            "v5g" -> V5gEncoder(prefix = byteArrayOf(0x51.toByte(), 0x78.toByte()))
            "v5x" -> V5gEncoder(prefix = byteArrayOf(0x22.toByte(), 0x21.toByte()))
            "v5c" -> V5gEncoder(prefix = byteArrayOf(0x56.toByte(), 0x88.toByte()))
            "tiny" -> TinyEncoder(prefix = byteArrayOf(0x51.toByte(), 0x78.toByte()))
            "tiny_prefixed" -> TinyEncoder(prefix = byteArrayOf(0x12.toByte(), 0x51.toByte(), 0x78.toByte()))
            "funny_lx" -> FunnyLxEncoder()
            "phomemo_esc" -> PhomemoEscEncoder()
            "luck_normal", "luck_normal_a4" -> LuckNormalEncoder()
            "niimbot" -> NiimbotEncoder()
            "dck" -> DckEncoder()
            else -> EscPosEncoder()
        }
    }
}

/**
 * Builds a packet wrapped in the standard printer packet framing:
 * [prefix] + [cmd, 0x00, len_lo, len_hi] + [payload] + [crc8(payload), 0xFF]
 */
fun makeFramedPacket(prefix: ByteArray, cmd: Int, payload: ByteArray): ByteArray {
    val length = payload.size
    val out = ByteArray(prefix.size + 4 + length + 2)
    var idx = 0

    System.arraycopy(prefix, 0, out, idx, prefix.size)
    idx += prefix.size

    out[idx++] = (cmd and 0xFF).toByte()
    out[idx++] = 0x00.toByte()
    out[idx++] = (length and 0xFF).toByte()
    out[idx++] = ((length shr 8) and 0xFF).toByte()

    System.arraycopy(payload, 0, out, idx, length)
    idx += length

    val crc = Checksums.crc8(payload)
    out[idx++] = crc
    out[idx] = 0xFF.toByte()

    return out
}

class V5gEncoder(private val prefix: ByteArray) : ProtocolEncoder {
    override fun encode(
        pixels: BooleanArray,
        width: Int,
        height: Int,
        darkness: Int,
        postFeed: Int,
        dpi: Int,
        energyOverride: Int?
    ): ByteArray {
        val stream = ByteArrayOutputStream()
        val qualityLevel = max(1, min(5, darkness))
        val qualityByte = (0x30 + qualityLevel).toByte()

        // 1. Density packet (0xF2)
        val densityVal = (qualityLevel * 38).coerceIn(1, 200).toByte()
        stream.write(makeFramedPacket(prefix, 0xF2, byteArrayOf(0x01, densityVal)))

        // 2. State query (0xA3)
        stream.write(makeFramedPacket(prefix, 0xA3, byteArrayOf(0x00)))

        // 3. Quality (0xA4)
        stream.write(makeFramedPacket(prefix, 0xA4, byteArrayOf(qualityByte)))

        // 4. Start lattice (0xA6)
        val startLattice = byteArrayOf(
            0xAA.toByte(), 0x55.toByte(), 0x17.toByte(), 0x38.toByte(), 0x44.toByte(),
            0x5F.toByte(), 0x5F.toByte(), 0x5F.toByte(), 0x44.toByte(), 0x38.toByte(), 0x2C.toByte()
        )
        stream.write(makeFramedPacket(prefix, 0xA6, startLattice))

        // 5. Energy (0xAF) -> scaled with darkness
        val baseEnergy = energyOverride ?: 9000
        val energy = when (qualityLevel) {
            1 -> (baseEnergy * 0.80).toInt()
            2 -> (baseEnergy * 0.90).toInt()
            3 -> baseEnergy
            4 -> (baseEnergy * 1.08).toInt()
            5 -> (baseEnergy * 1.15).toInt()
            else -> baseEnergy
        }
        val energyBytes = byteArrayOf((energy and 0xFF).toByte(), ((energy shr 8) and 0xFF).toByte())
        stream.write(makeFramedPacket(prefix, 0xAF, energyBytes))

        // 6. Print mode (0xBE) -> 0
        stream.write(makeFramedPacket(prefix, 0xBE, byteArrayOf(0x00)))

        // 7. Feed speed (0xBD) -> 0x0A
        stream.write(makeFramedPacket(prefix, 0xBD, byteArrayOf(0x0A)))

        // 8. Image rows (0xA2) - LSB first
        for (y in 0 until height) {
            val rowBytes = RasterPacker.packLine(pixels, y * width, width, lsbFirst = true)
            stream.write(makeFramedPacket(prefix, 0xA2, rowBytes))
        }

        // 9. Post feed (0xBD) -> 0x19
        stream.write(makeFramedPacket(prefix, 0xBD, byteArrayOf(0x19)))

        // 10. Paper motion (0xA1)
        val paperStep = if (dpi == 300) byteArrayOf(0x48, 0x00) else byteArrayOf(0x30, 0x00)
        val feedCount = max(1, postFeed)
        for (i in 0 until feedCount) {
            stream.write(makeFramedPacket(prefix, 0xA1, paperStep))
        }

        // 11. Finish lattice (0xA6)
        val finishLattice = byteArrayOf(
            0xAA.toByte(), 0x55.toByte(), 0x17.toByte(), 0x00.toByte(), 0x00.toByte(),
            0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x17.toByte()
        )
        stream.write(makeFramedPacket(prefix, 0xA6, finishLattice))

        // 12. Final state query (0xA3)
        stream.write(makeFramedPacket(prefix, 0xA3, byteArrayOf(0x00)))

        return stream.toByteArray()
    }
}

class TinyEncoder(private val prefix: ByteArray) : ProtocolEncoder {
    override fun encode(
        pixels: BooleanArray,
        width: Int,
        height: Int,
        darkness: Int,
        postFeed: Int,
        dpi: Int,
        energyOverride: Int?
    ): ByteArray {
        val stream = ByteArrayOutputStream()
        val qualityLevel = max(1, min(5, darkness))
        val qualityByte = (0x30 + qualityLevel).toByte()

        // Quality (0xA4)
        stream.write(makeFramedPacket(prefix, 0xA4, byteArrayOf(qualityByte)))

        // Energy (0xAF): Hardware heating pulse energy (1.15x for level 5 avoids firmware throttling delays)
        val baseEnergy = energyOverride ?: 9500
        val energy = when (qualityLevel) {
            1 -> (baseEnergy * 0.80).toInt()
            2 -> (baseEnergy * 0.90).toInt()
            3 -> baseEnergy
            4 -> (baseEnergy * 1.08).toInt()
            5 -> (baseEnergy * 1.15).toInt()
            else -> baseEnergy
        }
        val energyBytes = byteArrayOf((energy and 0xFF).toByte(), ((energy shr 8) and 0xFF).toByte())
        stream.write(makeFramedPacket(prefix, 0xAF, energyBytes))

        // Speed (0xBD)
        stream.write(makeFramedPacket(prefix, 0xBD, byteArrayOf(0x0A)))

        // Print mode (0xBE)
        stream.write(makeFramedPacket(prefix, 0xBE, byteArrayOf(0x00)))

        val widthBytes = (width + 7) / 8

        // Image rows: Tiny RLE (0xBF) if shorter than widthBytes, else raw (0xA2)
        for (y in 0 until height) {
            val rle = RasterPacker.rleEncodeLine(pixels, y * width, width)
            if (rle.isNotEmpty() && rle.size <= widthBytes) {
                stream.write(makeFramedPacket(prefix, 0xBF, rle))
            } else {
                val raw = RasterPacker.packLine(pixels, y * width, width, lsbFirst = true)
                stream.write(makeFramedPacket(prefix, 0xA2, raw))
            }

            if ((y + 1) % 200 == 0) {
                stream.write(makeFramedPacket(prefix, 0xBD, byteArrayOf(0x0A)))
            }
        }

        // Stop command (0xA6 0x05)
        stream.write(makeFramedPacket(prefix, 0xA6, byteArrayOf(0x05)))

        // Feed command (0xA1)
        val feedDots = max(1, postFeed) * (if (dpi == 300) 72 else 48)
        val feedPayload = byteArrayOf(
            (feedDots and 0xFF).toByte(),
            ((feedDots shr 8) and 0xFF).toByte(),
            0x11.toByte()
        )
        stream.write(makeFramedPacket(prefix, 0xA1, feedPayload))

        return stream.toByteArray()
    }
}

class FunnyLxEncoder : ProtocolEncoder {
    override fun encode(
        pixels: BooleanArray,
        width: Int,
        height: Int,
        darkness: Int,
        postFeed: Int,
        dpi: Int,
        energyOverride: Int?
    ): ByteArray {
        val stream = ByteArrayOutputStream()
        val rawData = RasterPacker.packAllRows(pixels, width, height, lsbFirst = false)

        val packetDataSize = 96
        val totalPackets = (rawData.size + packetDataSize - 1) / packetDataSize

        // 1. Darkness packet (0x5A 0x0C <level>)
        val level = max(1, min(5, darkness)).toByte()
        stream.write(byteArrayOf(0x5A, 0x0C, level))

        // 2. Header packet (0x5A 0x04 <totalPacketsHi> <totalPacketsLo> 0x00 0x00)
        stream.write(byteArrayOf(
            0x5A, 0x04,
            ((totalPackets shr 8) and 0xFF).toByte(),
            (totalPackets and 0xFF).toByte(),
            0x00, 0x00
        ))

        // 3. Image packets (0x5A 0x01 <indexHi> <indexLo> <96 bytes>)
        for (i in 0 until totalPackets) {
            val pIdx = i + 1
            val chunk = ByteArray(packetDataSize)
            val srcOffset = i * packetDataSize
            val copyLen = min(packetDataSize, rawData.size - srcOffset)
            System.arraycopy(rawData, srcOffset, chunk, 0, copyLen)

            stream.write(byteArrayOf(
                0x5A, 0x01,
                ((pIdx shr 8) and 0xFF).toByte(),
                (pIdx and 0xFF).toByte()
            ))
            stream.write(chunk)
        }

        // 4. Footer packet (0x5A 0x04 <totalPacketsHi> <totalPacketsLo> 0x01)
        stream.write(byteArrayOf(
            0x5A, 0x04,
            ((totalPackets shr 8) and 0xFF).toByte(),
            (totalPackets and 0xFF).toByte(),
            0x01
        ))

        return stream.toByteArray()
    }
}

class PhomemoEscEncoder : ProtocolEncoder {
    override fun encode(
        pixels: BooleanArray,
        width: Int,
        height: Int,
        darkness: Int,
        postFeed: Int,
        dpi: Int,
        energyOverride: Int?
    ): ByteArray {
        val stream = ByteArrayOutputStream()

        // Init: ESC @
        stream.write(byteArrayOf(0x1B, 0x40))

        // Center justify: ESC a 1
        stream.write(byteArrayOf(0x1B, 0x61, 0x01))

        // Density: 1F 11 02 <density>
        val densityVal = max(1, min(5, darkness)).toByte()
        stream.write(byteArrayOf(0x1F, 0x11, 0x02, densityVal))

        // GS v 0 raster blocks in chunks of max 255 lines
        val widthBytes = (width + 7) / 8
        val maxLines = 255
        var line = 0

        while (line < height) {
            val linesInBlock = min(maxLines, height - line)
            stream.write(byteArrayOf(
                0x1D, 0x76, 0x30, 0x00,
                (widthBytes and 0xFF).toByte(),
                ((widthBytes shr 8) and 0xFF).toByte(),
                (linesInBlock and 0xFF).toByte(),
                ((linesInBlock shr 8) and 0xFF).toByte()
            ))

            for (row in 0 until linesInBlock) {
                val rowBytes = RasterPacker.packLine(pixels, (line + row) * width, width, lsbFirst = false)
                stream.write(rowBytes)
            }
            line += linesInBlock
        }

        // Feed lines
        val feed = max(2, postFeed).toByte()
        stream.write(byteArrayOf(0x1B, 0x64, feed))

        return stream.toByteArray()
    }
}

class LuckNormalEncoder : ProtocolEncoder {
    override fun encode(
        pixels: BooleanArray,
        width: Int,
        height: Int,
        darkness: Int,
        postFeed: Int,
        dpi: Int,
        energyOverride: Int?
    ): ByteArray {
        val stream = ByteArrayOutputStream()
        // ESC @
        stream.write(byteArrayOf(0x1B, 0x40))

        // GS v 0
        val widthBytes = (width + 7) / 8
        val maxLines = 255
        var line = 0

        while (line < height) {
            val linesInBlock = min(maxLines, height - line)
            stream.write(byteArrayOf(
                0x1D, 0x76, 0x30, 0x00,
                (widthBytes and 0xFF).toByte(),
                ((widthBytes shr 8) and 0xFF).toByte(),
                (linesInBlock and 0xFF).toByte(),
                ((linesInBlock shr 8) and 0xFF).toByte()
            ))

            for (row in 0 until linesInBlock) {
                val rowBytes = RasterPacker.packLine(pixels, (line + row) * width, width, lsbFirst = false)
                stream.write(rowBytes)
            }
            line += linesInBlock
        }

        // Post-feed
        val feed = max(2, postFeed).toByte()
        stream.write(byteArrayOf(0x1B, 0x64, feed))

        return stream.toByteArray()
    }
}

class NiimbotEncoder : ProtocolEncoder {
    private fun niimbotPacket(cmd: Int, data: ByteArray): ByteArray {
        val len = data.size
        val packet = ByteArray(2 + 1 + 1 + len + 2 + 2)
        packet[0] = 0x55.toByte()
        packet[1] = 0x55.toByte()
        packet[2] = (cmd and 0xFF).toByte()
        packet[3] = (len and 0xFF).toByte()
        System.arraycopy(data, 0, packet, 4, len)
        val crc = Checksums.crc16Ccitt(data)
        packet[4 + len] = ((crc shr 8) and 0xFF).toByte()
        packet[4 + len + 1] = (crc and 0xFF).toByte()
        packet[4 + len + 2] = 0xAA.toByte()
        packet[4 + len + 3] = 0xAA.toByte()
        return packet
    }

    override fun encode(
        pixels: BooleanArray,
        width: Int,
        height: Int,
        darkness: Int,
        postFeed: Int,
        dpi: Int,
        energyOverride: Int?
    ): ByteArray {
        val stream = ByteArrayOutputStream()
        // Start print job
        stream.write(niimbotPacket(0x01, byteArrayOf(0x01)))

        // Set print density (1-5)
        val density = max(1, min(5, darkness)).toByte()
        stream.write(niimbotPacket(0x06, byteArrayOf(density)))

        // Send rows
        for (y in 0 until height) {
            val rowBytes = RasterPacker.packLine(pixels, y * width, width, lsbFirst = false)
            val rowPayload = ByteArray(2 + rowBytes.size)
            rowPayload[0] = ((y shr 8) and 0xFF).toByte()
            rowPayload[1] = (y and 0xFF).toByte()
            System.arraycopy(rowBytes, 0, rowPayload, 2, rowBytes.size)
            stream.write(niimbotPacket(0x85, rowPayload))
        }

        // End print job
        stream.write(niimbotPacket(0xE3, byteArrayOf(0x01)))
        return stream.toByteArray()
    }
}

class DckEncoder : ProtocolEncoder {
    override fun encode(
        pixels: BooleanArray,
        width: Int,
        height: Int,
        darkness: Int,
        postFeed: Int,
        dpi: Int,
        energyOverride: Int?
    ): ByteArray {
        val prefix = byteArrayOf(0x55.toByte(), 0xAA.toByte())
        val stream = ByteArrayOutputStream()
        for (y in 0 until height) {
            val rowBytes = RasterPacker.packLine(pixels, y * width, width, lsbFirst = true)
            stream.write(makeFramedPacket(prefix, 0xA2, rowBytes))
        }
        return stream.toByteArray()
    }
}

class EscPosEncoder : ProtocolEncoder {
    override fun encode(
        pixels: BooleanArray,
        width: Int,
        height: Int,
        darkness: Int,
        postFeed: Int,
        dpi: Int,
        energyOverride: Int?
    ): ByteArray {
        val stream = ByteArrayOutputStream()

        // ESC @ (Initialize printer)
        stream.write(byteArrayOf(0x1B, 0x40))

        // ESC 3 24 (Set line spacing to 24 dots)
        stream.write(byteArrayOf(0x1B, 0x33, 24))

        // GS v 0 0 (Raster bit image)
        val widthBytes = (width + 7) / 8
        stream.write(byteArrayOf(
            0x1D, 0x76, 0x30, 0x00,
            (widthBytes and 0xFF).toByte(),
            ((widthBytes shr 8) and 0xFF).toByte(),
            (height and 0xFF).toByte(),
            ((height shr 8) and 0xFF).toByte()
        ))

        // Packed image rows (MSB first)
        for (y in 0 until height) {
            val rowBytes = RasterPacker.packLine(pixels, y * width, width, lsbFirst = false)
            stream.write(rowBytes)
        }

        // Post print feed: 4 newlines or ESC d
        val feed = max(2, postFeed).toByte()
        stream.write(byteArrayOf(0x1B, 0x64, feed))

        return stream.toByteArray()
    }
}
