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
    "leica_dot" -> R.drawable.logo_leica
    "leica_script" -> R.drawable.logo_leica_script
    "canon_red" -> R.drawable.logo_canon
    "nikon_black" -> R.drawable.logo_nikon_word
    "nikon_yellow" -> R.drawable.logo_nikon
    "sony_word" -> R.drawable.logo_sony
    "sony_alpha" -> R.drawable.logo_sony_alpha
    "fujifilm" -> R.drawable.logo_fujifilm
    "lumix", "lumix_g" -> R.drawable.logo_lumix
    "hasselblad" -> R.drawable.logo_hasselblad
    "hasselblad_h" -> R.drawable.logo_hasselblad_h
    "olympus" -> R.drawable.logo_olympus
    "ricoh" -> R.drawable.logo_ricoh
    "pentax" -> R.drawable.logo_pentax
    "sigma" -> R.drawable.logo_sigma
    "sigma_word" -> R.drawable.logo_sigma_word
    "dji" -> R.drawable.logo_dji
    "gopro" -> R.drawable.logo_gopro
    "insta360" -> R.drawable.logo_insta360
    "insta360_word" -> R.drawable.logo_insta360_word
    "polaroid" -> R.drawable.logo_polaroid
    "polaroid_mark" -> R.drawable.logo_polaroid_mark
    "kodak" -> R.drawable.logo_kodak
    "kodak_k" -> R.drawable.logo_kodak_k
    "apple", "apple_text" -> R.drawable.logo_apple
    "samsung" -> R.drawable.logo_samsung
    "google", "pixel" -> R.drawable.logo_google
    "google_g" -> R.drawable.logo_google_g
    "xiaomi" -> R.drawable.logo_xiaomi_word
    "xiaomi_mi" -> R.drawable.logo_xiaomi
    "oppo" -> R.drawable.logo_oppo
    "oppo_h" -> R.drawable.logo_hasselblad_h
    "vivo" -> R.drawable.logo_vivo
    "oneplus" -> R.drawable.logo_oneplus
    "huawei" -> R.drawable.logo_huawei
    "huawei_word" -> R.drawable.logo_huawei_word
    "honor" -> R.drawable.logo_honor
    "realme" -> R.drawable.logo_realme
    "nothing" -> R.drawable.logo_nothing
    "motorola" -> R.drawable.logo_motorola
    "motorola_mark" -> R.drawable.logo_motorola_mark
    "asus" -> R.drawable.logo_asus
    "nokia" -> R.drawable.logo_nokia
    else -> when (logo.brandId) {
        BrandRegistry.PANASONIC -> R.drawable.logo_lumix
        BrandRegistry.RICOH_PENTAX -> R.drawable.logo_ricoh
        else -> null
    }
}

/** What the brand's real artwork actually contains. */
enum class LogoArtworkForm {
    /** Symbol only, no brand name in the artwork (Apple, Mi, Huawei fan…). */
    SYMBOL_ONLY,

    /** Brand name only, no symbol (Canon, SONY, FUJIFILM…). */
    WORDMARK_ONLY,

    /** Symbol AND brand name already combined in one artwork
     *  (Leica dot, Nikon badge, Motorola, Sigma, GoPro, Polaroid…). */
    COMBINED,
}

fun logoArtworkForm(logo: LogoOption): LogoArtworkForm? = when (logoDrawableRes(logo)) {
    R.drawable.logo_apple, R.drawable.logo_huawei, R.drawable.logo_xiaomi,
    R.drawable.logo_insta360, R.drawable.logo_oneplus, R.drawable.logo_sony_alpha,
    R.drawable.logo_hasselblad_h, R.drawable.logo_google_g,
    R.drawable.logo_motorola_mark, R.drawable.logo_polaroid_mark ->
        LogoArtworkForm.SYMBOL_ONLY

    R.drawable.logo_leica, R.drawable.logo_sigma,
    R.drawable.logo_nikon, R.drawable.logo_gopro, R.drawable.logo_kodak_k ->
        LogoArtworkForm.COMBINED

    null -> null
    else -> LogoArtworkForm.WORDMARK_ONLY
}

/** True when the artwork itself already spells the brand name. */
fun logoContainsWordmark(logo: LogoOption): Boolean =
    logoArtworkForm(logo).let {
        it == LogoArtworkForm.WORDMARK_ONLY || it == LogoArtworkForm.COMBINED
    }

/**
 * One picker entry per DISTINCT artwork. Several brands offer a symbol
 * variant and a text variant (Leica Script / Leica Dot, Sony / Sony α,
 * Xiaomi / Mi…), but where the brand's real logo file is a single combined
 * symbol+text artwork, both variants would render the identical image —
 * showing both is a duplicate. Such brands get exactly one entry here.
 */
fun pickerLogoOptions(): List<LogoOption> =
    BrandRegistry.logos.distinctBy { logo -> logoDrawableRes(logo) ?: logo.id }

/**
 * Device name with the leading brand word removed ("Canon EOS R5" ->
 * "EOS R5"). Used where a template sets the device name right next to a
 * logo whose artwork already contains the brand wordmark — printing both
 * would show the brand name twice. Symbol-only logos keep the full name.
 */
fun deviceModelOnly(deviceName: String, logo: LogoOption): String {
    if (!logoContainsWordmark(logo)) return deviceName
    val trimmed = deviceName.trim()
    val first = trimmed.substringBefore(' ')
    if (first.isEmpty() || first.length >= trimmed.length) return trimmed
    val brandWords = listOf(
        logo.wordmark.trim(),
        BrandRegistry.brand(logo.brandId).displayName.substringBefore(' ').trim(),
    )
    return if (brandWords.any { it.equals(first, ignoreCase = true) }) {
        trimmed.substring(first.length).trim().ifBlank { trimmed }
    } else {
        trimmed
    }
}
