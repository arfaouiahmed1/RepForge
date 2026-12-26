package com.repforge.feature.food

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.oned.UPCEReader

/** Finds the barcode of a product in upright camera frames. Runs on the phone; no picture is kept. */
internal class BarcodeReader(private val onBarcode: (String) -> Unit) : ImageAnalysis.Analyzer {
    override fun analyze(image: ImageProxy) {
        image.use {
            // The first plane is brightness, which is all a barcode needs.
            val plane = it.planes.first()
            val brightness = ByteArray(plane.rowStride * it.height)
            plane.buffer.get(brightness, 0, minOf(plane.buffer.remaining(), brightness.size))
            decodeBarcode(brightness, plane.rowStride, it.width, it.height)?.let(onBarcode)
        }
    }
}

private val reader = MultiFormatReader().apply {
    val formats = listOf(BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A, BarcodeFormat.UPC_E)
    setHints(mapOf(DecodeHintType.POSSIBLE_FORMATS to formats))
}

/** One byte of [brightness] per pixel, in rows of [rowStride]. Null when no product code is in the picture. */
@Synchronized
internal fun decodeBarcode(brightness: ByteArray, rowStride: Int, width: Int, height: Int): String? {
    val source = PlanarYUVLuminanceSource(brightness, rowStride, height, 0, 0, width, height, false)
    val result = try {
        reader.decodeWithState(BinaryBitmap(HybridBinarizer(source)))
    } catch (_: NotFoundException) {
        return null
    } finally {
        reader.reset()
    }
    // The short form leaves digits out; product databases know the full one.
    val isShort = result.barcodeFormat == BarcodeFormat.UPC_E
    return if (isShort) UPCEReader.convertUPCEtoUPCA(result.text) else result.text
}

/** EAN-8 and UPC-E, UPC-A, EAN-13, and the code on a case of them. */
private val CodeLengths = setOf(8, 12, 13, 14)

/** The product number for what is printed under the bars, or null when a digit must be wrong. */
internal fun productCode(typed: String): String? {
    if (typed.length !in CodeLengths) return null
    val isMaybeShort = typed.length == CodeLengths.min() && typed.first() in "01"
    val full = if (isMaybeShort) UPCEReader.convertUPCEtoUPCA(typed) else typed
    return listOf(full, typed).firstOrNull(::hasValidCheckDigit)
}

/** The last digit follows from the others, which catches every single wrong digit. */
private fun hasValidCheckDigit(code: String): Boolean {
    val digits = code.reversed().map { it.digitToInt() }
    val sum = digits.mapIndexed { index, digit -> if (index % 2 == 0) digit else digit * 3 }.sum()
    return sum % 10 == 0
}
