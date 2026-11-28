package com.dhyanmandir.library.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a UPI payment QR code as a Bitmap and writes it to the cache so it can be
 * shared (e.g. attached to a WhatsApp dues message) via a FileProvider URI.
 */
object QrCodeGenerator {

    /**
     * Builds the standard UPI deep-link payload. [amount] and [note] are optional; many
     * UPI apps ignore a pre-filled amount, but it is shown as a hint to the payer.
     */
    fun upiPayload(upiId: String, payeeName: String, amount: Double? = null, note: String? = null): String {
        val sb = StringBuilder("upi://pay?pa=").append(upiId.trim())
            .append("&pn=").append(java.net.URLEncoder.encode(payeeName, "UTF-8"))
            .append("&cu=INR")
        amount?.let { sb.append("&am=").append(String.format(java.util.Locale.US, "%.2f", it)) }
        note?.takeIf { it.isNotBlank() }?.let {
            sb.append("&tn=").append(java.net.URLEncoder.encode(it, "UTF-8"))
        }
        return sb.toString()
    }

    /** Renders [content] to a square QR [Bitmap] of [size] px, or null on failure. */
    fun encodeBitmap(content: String, size: Int = 640): Bitmap? = try {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                pixels[y * w + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    } catch (e: Exception) {
        null
    }

    /**
     * Writes the QR to a cache file and returns a shareable FileProvider URI string,
     * or null on failure.
     */
    fun writeShareableQr(context: Context, content: String, fileName: String = "upi_qr.png"): String? {
        val bmp = encodeBitmap(content) ?: return null
        return try {
            val dir = File(context.cacheDir, "qr").apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()
        } catch (e: Exception) {
            null
        }
    }
}
