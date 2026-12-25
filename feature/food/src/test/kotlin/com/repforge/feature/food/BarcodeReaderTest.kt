package com.repforge.feature.food

import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BarcodeReaderTest {
    @Test
    fun `reads the code of a packet`() {
        assertEquals("3017620422003", read("3017620422003", BarcodeFormat.EAN_13))
        assertEquals("96385074", read("96385074", BarcodeFormat.EAN_8))
    }

    @Test
    fun `a short american code comes back in full`() {
        assertEquals("042100005264", read("04252614", BarcodeFormat.UPC_E))
    }

    @Test
    fun `a blank picture has no code`() {
        assertNull(decodeBarcode(ByteArray(WIDTH * HEIGHT) { WHITE }, WIDTH, WIDTH, HEIGHT))
    }

    /** Draws the code as the camera would deliver it, with unused bytes at the end of each row. */
    private fun read(code: String, format: BarcodeFormat): String? {
        val bars = MultiFormatWriter().encode(code, format, WIDTH, HEIGHT)
        val rowStride = WIDTH + 32
        val brightness = ByteArray(rowStride * HEIGHT) { index ->
            val x = index % rowStride
            if (x < WIDTH && bars.get(x, index / rowStride)) 0 else WHITE
        }
        return decodeBarcode(brightness, rowStride, WIDTH, HEIGHT)
    }

    private companion object {
        const val WIDTH = 640
        const val HEIGHT = 200
        const val WHITE: Byte = -1
    }
}
