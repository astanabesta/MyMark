package com.mymark.app

import com.mymark.app.data.brand.BrandRegistry
import com.mymark.app.data.brand.deviceModelOnly
import com.mymark.app.data.brand.logoContainsWordmark
import com.mymark.app.data.brand.logoDrawableRes
import com.mymark.app.data.brand.pickerLogoOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogoArtworkTest {

    @Test fun `picker shows each distinct logo artwork only once`() {
        val picker = pickerLogoOptions()
        val artworks = picker.map { logoDrawableRes(it) ?: it.id }
        assertEquals(
            "duplicate logo artwork in picker: $artworks",
            artworks.size, artworks.toSet().size
        )
        // Brands with a genuine mark + wordmark pair show both; brands
        // whose variants share one artwork collapse to a single entry.
        assertEquals(2, picker.count { it.brandId == BrandRegistry.LEICA })
        assertEquals(2, picker.count { it.brandId == BrandRegistry.SONY })
        assertEquals(2, picker.count { it.brandId == BrandRegistry.XIAOMI })
        assertEquals(2, picker.count { it.brandId == BrandRegistry.NIKON })
        assertEquals(2, picker.count { it.brandId == BrandRegistry.HUAWEI })
        assertEquals(2, picker.count { it.brandId == BrandRegistry.GOOGLE })
        assertEquals(2, picker.count { it.brandId == BrandRegistry.KODAK })
        assertEquals(2, picker.count { it.brandId == BrandRegistry.SIGMA })
        assertEquals(2, picker.count { it.brandId == BrandRegistry.MOTOROLA })
        assertEquals(2, picker.count { it.brandId == BrandRegistry.POLAROID })
        assertEquals(2, picker.count { it.brandId == BrandRegistry.INSTA360 })
        assertEquals(2, picker.count { it.brandId == BrandRegistry.RICOH_PENTAX })
        assertEquals(1, picker.count { it.brandId == BrandRegistry.APPLE })
    }

    @Test fun `combined and wordmark artworks report containing the wordmark`() {
        assertTrue(logoContainsWordmark(BrandRegistry.logo("leica_dot")))
        assertTrue(logoContainsWordmark(BrandRegistry.logo("leica_script")))
        assertTrue(logoContainsWordmark(BrandRegistry.logo("canon_red")))
        assertFalse(logoContainsWordmark(BrandRegistry.logo("apple")))
        assertFalse(logoContainsWordmark(BrandRegistry.logo("xiaomi_mi")))
        assertFalse(logoContainsWordmark(BrandRegistry.logo("sony_alpha")))
        assertFalse(logoContainsWordmark(BrandRegistry.logo("hasselblad_h")))
        assertFalse(logoContainsWordmark(BrandRegistry.logo("google_g")))
    }

    @Test fun `model only strips the brand word beside a wordmark logo`() {
        assertEquals(
            "EOS R5",
            deviceModelOnly("Canon EOS R5", BrandRegistry.logo("canon_red"))
        )
        assertEquals(
            "Q3 43",
            deviceModelOnly("Leica Q3 43", BrandRegistry.logo("leica_dot"))
        )
        // Symbol-only artwork: full device name is kept.
        assertEquals(
            "iPhone 15 Pro",
            deviceModelOnly("iPhone 15 Pro", BrandRegistry.logo("apple"))
        )
        assertEquals(
            "Sony A7R V",
            deviceModelOnly("Sony A7R V", BrandRegistry.logo("sony_alpha"))
        )
        assertEquals(
            "A7R V",
            deviceModelOnly("Sony A7R V", BrandRegistry.logo("sony_word"))
        )
        // Brand word not present: untouched.
        assertEquals(
            "Galaxy S24 Ultra",
            deviceModelOnly("Galaxy S24 Ultra", BrandRegistry.logo("samsung"))
        )
    }
}
