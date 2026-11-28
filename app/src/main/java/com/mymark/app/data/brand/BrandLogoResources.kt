package com.mymark.app.data.brand

import com.mymark.app.R

/**
 * The REAL brand logos, downloaded from the brands' official logo files
 * (Wikimedia Commons / Simple Icons) into res/drawable-nodpi.
 *
 * Nothing here is redrawn or typeset by the app — these are the genuine
 * logo artworks. Every LogoOption variant of a brand (e.g. Leica script
 * and Leica red dot, Sony and Sony α) resolves to that brand's real logo
 * file; on dark template backgrounds the preview/exporter tints the same
 * artwork white, which is the brands' own reversed usage.
 */
fun logoDrawableRes(logo: LogoOption): Int? = when (logo.id) {
    "none" -> null
    "leica_script", "leica_dot" -> R.drawable.logo_leica
    "canon_red" -> R.drawable.logo_canon
    "nikon_black", "nikon_yellow" -> R.drawable.logo_nikon
    "sony_word", "sony_alpha" -> R.drawable.logo_sony
    "fujifilm" -> R.drawable.logo_fujifilm
    "lumix", "lumix_g" -> R.drawable.logo_lumix
    "hasselblad", "hasselblad_h" -> R.drawable.logo_hasselblad
    "olympus" -> R.drawable.logo_olympus
    "ricoh" -> R.drawable.logo_ricoh
    "pentax" -> R.drawable.logo_pentax
    "sigma" -> R.drawable.logo_sigma
    "dji" -> R.drawable.logo_dji
    "gopro" -> R.drawable.logo_gopro
    "insta360" -> R.drawable.logo_insta360
    "polaroid" -> R.drawable.logo_polaroid
    "kodak" -> R.drawable.logo_kodak
    "apple", "apple_text" -> R.drawable.logo_apple
    "samsung" -> R.drawable.logo_samsung
    "google", "pixel" -> R.drawable.logo_google
    "xiaomi", "xiaomi_mi" -> R.drawable.logo_xiaomi
    "oppo", "oppo_h" -> R.drawable.logo_oppo
    "vivo" -> R.drawable.logo_vivo
    "oneplus" -> R.drawable.logo_oneplus
    "huawei" -> R.drawable.logo_huawei
    "honor" -> R.drawable.logo_honor
    "realme" -> R.drawable.logo_realme
    "nothing" -> R.drawable.logo_nothing
    "motorola" -> R.drawable.logo_motorola
    "asus" -> R.drawable.logo_asus
    "nokia" -> R.drawable.logo_nokia
    else -> when (logo.brandId) {
        BrandRegistry.PANASONIC -> R.drawable.logo_lumix
        BrandRegistry.RICOH_PENTAX -> R.drawable.logo_ricoh
        else -> null
    }
}
