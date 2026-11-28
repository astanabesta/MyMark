package com.mymark.app

import com.mymark.app.data.brand.BrandDetector
import com.mymark.app.data.brand.BrandRegistry
import com.mymark.app.data.brand.DetectionConfidence
import com.mymark.app.data.brand.PhotoMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandDetectorTest {

    @Test fun `xiaomi phone detected from make`() {
        val r = BrandDetector.detect("Xiaomi", "Xiaomi 13")
        assertEquals(BrandRegistry.XIAOMI, r.brandId)
        assertEquals(DetectionConfidence.HIGH, r.confidence)
        assertEquals("Xiaomi 13", r.deviceName)
    }

    @Test fun `sony body detected from model prefix even with odd make`() {
        val r = BrandDetector.detect("Sony", "ILCE-6700")
        assertEquals(BrandRegistry.SONY, r.brandId)
        assertEquals("ILCE-6700", r.deviceName)
    }

    @Test fun `canon detected from EOS model`() {
        val r = BrandDetector.detect("Canon", "Canon EOS R5")
        assertEquals(BrandRegistry.CANON, r.brandId)
    }

    @Test fun `fujifilm detected from X-T model`() {
        val r = BrandDetector.detect("FUJIFILM", "X-T4")
        assertEquals(BrandRegistry.FUJIFILM, r.brandId)
    }

    @Test fun `samsung detected from SM model number`() {
        val r = BrandDetector.detect("samsung", "SM-S928B")
        assertEquals(BrandRegistry.SAMSUNG, r.brandId)
    }

    @Test fun `iphone detected`() {
        val r = BrandDetector.detect("Apple", "iPhone 15 Pro")
        assertEquals(BrandRegistry.APPLE, r.brandId)
        assertEquals("iPhone 15 Pro", r.deviceName)
    }

    @Test fun `dji drone detected from FC model`() {
        val r = BrandDetector.detect("DJI", "FC220")
        assertEquals(BrandRegistry.DJI, r.brandId)
    }

    @Test fun `unknown when no exif`() {
        val r = BrandDetector.detect("", "")
        assertEquals(BrandRegistry.UNKNOWN, r.brandId)
        assertEquals(DetectionConfidence.LOW, r.confidence)
    }

    @Test fun `shutter formatting`() {
        assertEquals("1/100s", PhotoMeta.formatShutter(0.01))
        assertEquals("1/500s", PhotoMeta.formatShutter(0.002))
        assertEquals("2s", PhotoMeta.formatShutter(2.0))
        assertEquals("", PhotoMeta.formatShutter(null))
    }

    @Test fun `shutter parsing round trip`() {
        assertEquals(0.01, PhotoMeta.parseShutter("1/100s")!!, 0.0001)
        assertEquals(0.01, PhotoMeta.parseShutter("0.01")!!, 0.0001)
    }

    @Test fun `every brand has a default logo`() {
        BrandRegistry.brands.filter { it.id != BrandRegistry.UNKNOWN }.forEach { brand ->
            assertTrue("No logo for ${brand.id}", BrandRegistry.logosForBrand(brand.id).isNotEmpty())
        }
    }
}
