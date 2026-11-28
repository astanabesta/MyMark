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
        // Brands whose symbol/text variants share one combined artwork
        // (Leica, Sony, Nikon, Lumix, Hasselblad, Apple, Google, Xiaomi,
        // OPPO) collapse to a single entry; distinct artworks stay.
        assertEquals(1, picker.count { it.brandId == BrandRegistry.LEICA })
        assertEquals(1, picker.count { it.brandId == BrandRegistry.SONY })
        assertEquals(1, picker.count { it.brandId == BrandRegistry.XIAOMI })
        assertEquals(2, picker.count { it.brandId == BrandRegistry.RICOH_PENTAX })
    }

    @Test fun `combined and wordmark artworks report containing the wordmark`() {
        assertTrue(logoContainsWordmark(BrandRegistry.logo("leica_dot")))
        assertTrue(logoContainsWordmark(BrandRegistry.logo("canon_red")))
        assertFalse(logoContainsWordmark(BrandRegistry.logo("apple")))
        assertFalse(logoContainsWordmark(BrandRegistry.logo("xiaomi_mi")))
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
        // Brand word not present: untouched.
        assertEquals(
            "Galaxy S24 Ultra",
            deviceModelOnly("Galaxy S24 Ultra", BrandRegistry.logo("samsung"))
        )
    }
}
