package com.qrmaster.pro.generator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class QrGeneratorTest {
    @Test fun identifiesWebUrl() {
        assertEquals("Website", QrGenerator.classify("https://example.org"))
    }

    @Test fun identifiesWifiPayload() {
        assertEquals("Wi-Fi", QrGenerator.classify("WIFI:T:WPA;S:Example;P:password;;"))
    }

    @Test fun identifiesEmailAndPhonePayloads() {
        assertEquals("Email", QrGenerator.classify("mailto:hello@example.org"))
        assertEquals("Phone", QrGenerator.classify("tel:+431234567"))
        assertEquals("SMS", QrGenerator.classify("sms:+431234567"))
    }

    @Test fun rejectsBlankPayload() {
        assertThrows(IllegalArgumentException::class.java) {
            QrGenerator.create(" ")
        }
    }

    @Test fun rejectsOutOfRangeBitmapSize() {
        assertThrows(IllegalArgumentException::class.java) {
            QrGenerator.create("QR MASTER PRO", 100)
        }
    }
}
