package com.kot2010.coloring

import android.graphics.Bitmap

/**
 * Low-cost helper for Adaptive mode. Reads only a narrow top strip,
 * samples at most about 32 x 8 pixels and allocates no pixel arrays.
 */
object TopColorSampler {
    fun averageTopColor(bitmap: Bitmap, heightFraction: Float = 0.12f): Int {
        if (bitmap.width <= 0 || bitmap.height <= 0) return 0xFF000000.toInt()

        val sampleHeight = (bitmap.height * heightFraction.coerceIn(0.02f, 0.30f))
            .toInt().coerceAtLeast(1)
        val xStep = (bitmap.width / 32).coerceAtLeast(1)
        val yStep = (sampleHeight / 8).coerceAtLeast(1)

        var red = 0L
        var green = 0L
        var blue = 0L
        var count = 0L

        var y = 0
        while (y < sampleHeight) {
            var x = 0
            while (x < bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                red += (pixel shr 16) and 0xFF
                green += (pixel shr 8) and 0xFF
                blue += pixel and 0xFF
                count++
                x += xStep
            }
            y += yStep
        }

        if (count == 0L) return 0xFF000000.toInt()
        val r = (red / count).toInt()
        val g = (green / count).toInt()
        val b = (blue / count).toInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
