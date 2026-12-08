package com.qrmaster.pro.generator

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrGenerator {
    fun classify(value: String): String = when {
        value.startsWith("WIFI:", true) -> "Wi-Fi"
        value.startsWith("BEGIN:VCARD", true) -> "Contact"
        value.startsWith("mailto:", true) -> "Email"
        value.startsWith("tel:", true) -> "Phone"
        value.startsWith("sms:", true) -> "SMS"
        value.startsWith("https://", true) || value.startsWith("http://", true) -> "Website"
        value.startsWith("geo:", true) -> "Location"
        else -> "Text"
    }

    fun create(value: String, size: Int = 720): Bitmap {
        require(value.isNotBlank()) { "Введите данные для QR-кода" }
        require(size in 256..2048) { "Размер QR должен быть от 256 до 2048" }
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 2
        )
        val matrix = MultiFormatWriter().encode(value, BarcodeFormat.QR_CODE, size, size, hints)
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
            for (x in 0 until size) for (y in 0 until size) {
                bitmap.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
    }
}
