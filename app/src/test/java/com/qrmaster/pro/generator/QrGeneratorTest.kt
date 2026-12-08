package com.qrmaster.pro.generator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class QrGeneratorTest {
    @Test fun identifiesWebUrl() {
        assertEquals("Website", QrGenerator.classify("https://example.org"))
    }
    @Test fun generatesSquareBitmap() {
        val bitmap = QrGenerator.create("QR MASTER PRO", 256)
        assertEquals(256, bitmap.width)
        assertEquals(256, bitmap.height)
    }
}
