package com.example.timiniprintservice.rendering

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.max
import kotlin.math.min

enum class DitherMode {
    FLOYD_STEINBERG,
    ATKINSON,
    BAYER_4,
    BAYER_8,
    THRESHOLD
}

data class DitherResult(
    val bitmap: Bitmap,
    val pixels: BooleanArray, // true = black dot (print), false = white paper
    val width: Int,
    val height: Int
)

object BitmapDitherer {

    private val BAYER_4_MATRIX = arrayOf(
        intArrayOf(0, 8, 2, 10),
        intArrayOf(12, 4, 14, 6),
        intArrayOf(3, 11, 1, 9),
        intArrayOf(15, 7, 13, 5)
    )

    private val BAYER_8_MATRIX = arrayOf(
        intArrayOf(0, 32, 8, 40, 2, 34, 10, 42),
        intArrayOf(48, 16, 56, 24, 50, 18, 58, 26),
        intArrayOf(12, 44, 4, 36, 14, 46, 6, 38),
        intArrayOf(60, 28, 52, 20, 62, 30, 54, 22),
        intArrayOf(3, 35, 11, 43, 1, 33, 9, 41),
        intArrayOf(51, 19, 59, 27, 49, 17, 57, 25),
        intArrayOf(15, 47, 7, 39, 13, 45, 5, 37),
        intArrayOf(63, 31, 55, 23, 61, 29, 53, 21)
    )

    fun dither(
        input: Bitmap,
        targetWidth: Int = input.width,
        mode: DitherMode = DitherMode.ATKINSON,
        brightness: Int = 0, // -100 to +100
        contrast: Int = 0,   // -100 to +100
        invert: Boolean = false
    ): DitherResult {
        // 1. Scale proportionally to targetWidth only if width != targetWidth
        val scaled = if (input.width == targetWidth) {
            input
        } else {
            val scale = targetWidth.toFloat() / input.width.toFloat()
            val targetHeight = max(1, (input.height * scale).toInt())
            Bitmap.createScaledBitmap(input, targetWidth, targetHeight, true)
        }

        val width = scaled.width
        val height = scaled.height
        val rawPixels = IntArray(width * height)
        scaled.getPixels(rawPixels, 0, width, 0, 0, width, height)
        if (scaled != input) {
            scaled.recycle()
        }

        // 2. Convert to grayscale with brightness and contrast adjustments
        // contrast factor:
        val cFactor = (259.0f * (contrast + 255.0f)) / (255.0f * (259.0f - contrast))
        val grayValues = FloatArray(width * height)

        var sumGray = 0.0
        for (i in rawPixels.indices) {
            val p = rawPixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF

            // standard luminance
            var lum = (0.299f * r + 0.587f * g + 0.114f * b)
            // Apply brightness
            lum += brightness.toFloat()
            // Apply contrast around midpoint 128
            lum = cFactor * (lum - 128.0f) + 128.0f
            lum = max(0.0f, min(255.0f, lum))

            // Document & text tone curve:
            // 1. Pure paper background: values near white become pure white (no dither noise)
            // 2. Strong text contrast: anti-aliased font strokes (lum 100-215) get darkened
            // to prevent light/washed-out text where thin strokes otherwise fall above 128
            if (lum >= 240.0f) {
                lum = 255.0f
            } else if (lum < 215.0f) {
                lum = (Math.pow((lum / 215.0).coerceIn(0.0, 1.0), 1.6) * 215.0).toFloat()
            }

            if (invert) {
                lum = 255.0f - lum
            }

            grayValues[i] = lum
            sumGray += lum
        }

        val resultDots = BooleanArray(width * height)

        when (mode) {
            DitherMode.FLOYD_STEINBERG -> {
                // Floyd-Steinberg error diffusion
                val buffer = grayValues.copyOf()
                for (y in 0 until height) {
                    for (x in 0 until width) {
                        val idx = y * width + x
                        val oldVal = buffer[idx]
                        val newVal = if (oldVal < 128.0f) 0.0f else 255.0f
                        // 0 is black (dot printed), 255 is white (no dot)
                        resultDots[idx] = (newVal == 0.0f)
                        val err = oldVal - newVal

                        if (x + 1 < width) {
                            buffer[idx + 1] += err * (7.0f / 16.0f)
                        }
                        if (y + 1 < height) {
                            if (x - 1 >= 0) {
                                buffer[(y + 1) * width + (x - 1)] += err * (3.0f / 16.0f)
                            }
                            buffer[(y + 1) * width + x] += err * (5.0f / 16.0f)
                            if (x + 1 < width) {
                                buffer[(y + 1) * width + (x + 1)] += err * (1.0f / 16.0f)
                            }
                        }
                    }
                }
            }

            DitherMode.ATKINSON -> {
                // Atkinson error diffusion: 75% diffusion rate (25% discarded), preserves high contrast and pure whites
                val buffer = grayValues.copyOf()
                for (y in 0 until height) {
                    val rowIdx = y * width
                    val nextRowIdx = rowIdx + width
                    val next2RowIdx = nextRowIdx + width
                    val hasNextY = (y + 1 < height)
                    val hasNext2Y = (y + 2 < height)

                    for (x in 0 until width) {
                        val idx = rowIdx + x
                        val oldVal = buffer[idx]
                        val newVal = if (oldVal < 128.0f) 0.0f else 255.0f
                        resultDots[idx] = (newVal == 0.0f)
                        val err = (oldVal - newVal) / 8.0f

                        if (x + 1 < width) {
                            val target = idx + 1
                            buffer[target] = max(0.0f, min(255.0f, buffer[target] + err))
                        }
                        if (x + 2 < width) {
                            val target = idx + 2
                            buffer[target] = max(0.0f, min(255.0f, buffer[target] + err))
                        }
                        if (hasNextY) {
                            if (x > 0) {
                                val target = nextRowIdx + (x - 1)
                                buffer[target] = max(0.0f, min(255.0f, buffer[target] + err))
                            }
                            val target = nextRowIdx + x
                            buffer[target] = max(0.0f, min(255.0f, buffer[target] + err))
                            if (x + 1 < width) {
                                val target = nextRowIdx + (x + 1)
                                buffer[target] = max(0.0f, min(255.0f, buffer[target] + err))
                            }
                        }
                        if (hasNext2Y) {
                            val target = next2RowIdx + x
                            buffer[target] = max(0.0f, min(255.0f, buffer[target] + err))
                        }
                    }
                }
            }

            DitherMode.BAYER_4 -> {
                val scaleFactor = 255.0f / 16.0f
                for (y in 0 until height) {
                    for (x in 0 until width) {
                        val idx = y * width + x
                        val threshold = (BAYER_4_MATRIX[y % 4][x % 4] + 0.5f) * scaleFactor
                        resultDots[idx] = (grayValues[idx] <= threshold)
                    }
                }
            }

            DitherMode.BAYER_8 -> {
                val scaleFactor = 255.0f / 64.0f
                for (y in 0 until height) {
                    for (x in 0 until width) {
                        val idx = y * width + x
                        val threshold = (BAYER_8_MATRIX[y % 8][x % 8] + 0.5f) * scaleFactor
                        resultDots[idx] = (grayValues[idx] <= threshold)
                    }
                }
            }

            DitherMode.THRESHOLD -> {
                val avg = (sumGray / grayValues.size).toFloat()
                val threshold = max(0.0f, min(255.0f, avg - 13.0f))
                for (i in grayValues.indices) {
                    resultDots[i] = (grayValues[i] <= threshold)
                }
            }
        }

        // Generate preview Bitmap (White and Black pixels)
        val previewPixels = IntArray(width * height)
        for (i in resultDots.indices) {
            previewPixels[i] = if (resultDots[i]) Color.BLACK else Color.WHITE
        }
        val previewBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        previewBitmap.setPixels(previewPixels, 0, width, 0, 0, width, height)

        return DitherResult(
            bitmap = previewBitmap,
            pixels = resultDots,
            width = width,
            height = height
        )
    }
}
