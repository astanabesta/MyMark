package com.mymark.app.data.brand

/**
 * Camera + smartphone brand registry.
 *
 * About the artwork: the logos are the brands' REAL logo files, downloaded
 * from the official logo uploads (Wikimedia Commons / Simple Icons) into
 * res/drawable-nodpi — see BrandLogoResources.kt for the id -> file map.
 * The wordmark/kind fields below only describe each variant for the picker;
 * the rendered artwork is always the genuine downloaded logo. Users can
 * still import their own logo per-photo from the Logo editor tab.
 */

enum class WordmarkFont { CURSIVE, SERIF, SANS, MONO }

enum class LogoKind {
    /** Styled wordmark text only, e.g. Canon / SONY / FUJIFILM. */
    WORDMARK,

    /** Red circle with white script inside — Leica-style dot. */
    RED_DOT,

    /** Orange rounded square with white letters — Xiaomi "mi"-style / Lumix G-style. */
    ACCENT_SQUARE,

    /** Single large symbol, e.g. Sony α. */
    SYMBOL,

    /** Wordmark inside a coloured pill/square (legacy Nikon yellow style). */
    BADGE
}

data class LogoOption(
    val id: String,
    val brandId: String,
    val label: String,
    val wordmark: String,
    val kind: LogoKind = LogoKind.WORDMARK,
    /** ARGB colour of the wordmark / shape. */
    val colorArgb: Long = 0xFF111111,
    /** ARGB background for BADGE / ACCENT_SQUARE kinds. */
    val badgeArgb: Long = 0x00000000,
    val font: WordmarkFont = WordmarkFont.SANS,
    val bold: Boolean = true,
    val italic: Boolean = false,
    /** Extra letter spacing in em units (0.2 = very spaced, SONY-style). */
    val letterSpacingEm: Float = 0f,
    val uppercase: Boolean = false,
)

data class CameraBrand(
    val id: String,
    val displayName: String,
    /** True for dedicated cameras, false for phones — used to group the picker. */
    val isCameraBrand: Boolean,
)

object BrandRegistry {

    val LEICA = "leica"
    val CANON = "canon"
    val NIKON = "nikon"
    val SONY = "sony"
    val FUJIFILM = "fujifilm"
    val PANASONIC = "panasonic"
    val HASSELBLAD = "hasselblad"
    val OLYMPUS = "olympus"
    val RICOH_PENTAX = "ricoh_pentax"
    val SIGMA = "sigma"
    val DJI = "dji"
    val GOPRO = "gopro"
    val INSTA360 = "insta360"
    val POLAROID = "polaroid"
    val KODAK = "kodak"

    val APPLE = "apple"
    val SAMSUNG = "samsung"
    val GOOGLE = "google"
    val XIAOMI = "xiaomi"
    val OPPO = "oppo"
    val VIVO = "vivo"
    val ONEPLUS = "oneplus"
    val HUAWEI = "huawei"
    val HONOR = "honor"
    val REALME = "realme"
    val NOTHING = "nothing"
    val MOTOROLA = "motorola"
    val ASUS = "asus"
    val NOKIA_HMD = "nokia_hmd"

    val UNKNOWN = "unknown"

    val brands: List<CameraBrand> = listOf(
        // Dedicated cameras
        CameraBrand(LEICA, "Leica", true),
        CameraBrand(CANON, "Canon", true),
        CameraBrand(NIKON, "Nikon", true),
        CameraBrand(SONY, "Sony", true),
        CameraBrand(FUJIFILM, "Fujifilm", true),
        CameraBrand(PANASONIC, "Panasonic Lumix", true),
        CameraBrand(HASSELBLAD, "Hasselblad", true),
        CameraBrand(OLYMPUS, "OM System / Olympus", true),
        CameraBrand(RICOH_PENTAX, "Ricoh / Pentax", true),
        CameraBrand(SIGMA, "Sigma", true),
        CameraBrand(DJI, "DJI", true),
        CameraBrand(GOPRO, "GoPro", true),
        CameraBrand(INSTA360, "Insta360", true),
        CameraBrand(POLAROID, "Polaroid", true),
        CameraBrand(KODAK, "Kodak", true),
        // Phones
        CameraBrand(APPLE, "Apple iPhone", false),
        CameraBrand(SAMSUNG, "Samsung Galaxy", false),
        CameraBrand(GOOGLE, "Google Pixel", false),
        CameraBrand(XIAOMI, "Xiaomi / Redmi / POCO", false),
        CameraBrand(OPPO, "OPPO", false),
        CameraBrand(VIVO, "vivo / iQOO", false),
        CameraBrand(ONEPLUS, "OnePlus", false),
        CameraBrand(HUAWEI, "Huawei", false),
        CameraBrand(HONOR, "HONOR", false),
        CameraBrand(REALME, "realme", false),
        CameraBrand(NOTHING, "Nothing", false),
        CameraBrand(MOTOROLA, "Motorola", false),
        CameraBrand(ASUS, "ASUS", false),
        CameraBrand(NOKIA_HMD, "Nokia / HMD", false),
        CameraBrand(UNKNOWN, "Unknown / Other", false),
    )

    fun brand(id: String): CameraBrand = brands.firstOrNull { it.id == id } ?: brands.last()

    /**
     * Every selectable logo, in picker order. Several brands have more than
     * one variant (exactly like the reference screenshots: Leica script AND
     * Leica red dot, Sony AND α, Nikon black AND Nikon yellow…).
     */
    val logos: List<LogoOption> = listOf(
        // --- Cameras ---
        LogoOption("leica_dot", LEICA, "Leica Dot", "Leica", LogoKind.RED_DOT, 0xFFFFFFFF, badgeArgb = 0xFFE30613, font = WordmarkFont.CURSIVE, italic = true),
        LogoOption("leica_script", LEICA, "Leica Script", "Leica", LogoKind.WORDMARK, 0xFFE30613, font = WordmarkFont.CURSIVE, italic = true),
        LogoOption("canon_red", CANON, "Canon", "Canon", LogoKind.WORDMARK, 0xFFBC0024, font = WordmarkFont.SERIF, italic = true),
        LogoOption("nikon_black", NIKON, "Nikon", "Nikon", LogoKind.WORDMARK, 0xFF111111, font = WordmarkFont.SANS, italic = true),
        LogoOption("nikon_yellow", NIKON, "Nikon Yellow", "Nikon", LogoKind.BADGE, 0xFF111111, badgeArgb = 0xFFFFE600, font = WordmarkFont.SANS, italic = true),
        LogoOption("sony_word", SONY, "Sony", "SONY", LogoKind.WORDMARK, 0xFF111111, font = WordmarkFont.SERIF, letterSpacingEm = 0.18f),
        LogoOption("sony_alpha", SONY, "Sony α", "α", LogoKind.SYMBOL, 0xFFFF6A00, font = WordmarkFont.SERIF, italic = true),
        LogoOption("fujifilm", FUJIFILM, "Fujifilm", "FUJIFILM", LogoKind.WORDMARK, 0xFF111111, font = WordmarkFont.SANS, letterSpacingEm = 0.06f),
        LogoOption("lumix", PANASONIC, "Lumix", "LUMIX", LogoKind.WORDMARK, 0xFF111111, font = WordmarkFont.SANS, letterSpacingEm = 0.24f),
        LogoOption("lumix_g", PANASONIC, "Lumix G", "G", LogoKind.ACCENT_SQUARE, 0xFFFFFFFF, badgeArgb = 0xFFFF5A00, font = WordmarkFont.SANS),
        LogoOption("hasselblad", HASSELBLAD, "Hasselblad", "HASSELBLAD", LogoKind.WORDMARK, 0xFF111111, font = WordmarkFont.SANS, bold = false, letterSpacingEm = 0.34f),
        LogoOption("hasselblad_h", HASSELBLAD, "Hasselblad H", "H", LogoKind.SYMBOL, 0xFF111111, font = WordmarkFont.SERIF, italic = true),
        LogoOption("olympus", OLYMPUS, "OM System", "OM SYSTEM", LogoKind.WORDMARK, 0xFF111111, letterSpacingEm = 0.12f),
        LogoOption("ricoh", RICOH_PENTAX, "Ricoh", "RICOH", LogoKind.WORDMARK, 0xFFD9001B, letterSpacingEm = 0.1f),
        LogoOption("pentax", RICOH_PENTAX, "Pentax", "PENTAX", LogoKind.WORDMARK, 0xFF111111, letterSpacingEm = 0.14f),
        LogoOption("sigma", SIGMA, "Sigma Badge", "SIGMA", LogoKind.WORDMARK, 0xFF111111, letterSpacingEm = 0.2f),
        LogoOption("sigma_word", SIGMA, "Sigma", "SIGMA", LogoKind.WORDMARK, 0xFF111111, letterSpacingEm = 0.2f),
        LogoOption("dji", DJI, "DJI", "dji", LogoKind.WORDMARK, 0xFFFFFFFF, font = WordmarkFont.SANS, italic = true),
        LogoOption("gopro", GOPRO, "GoPro", "GoPro", LogoKind.WORDMARK, 0xFFFFFFFF),
        LogoOption("insta360", INSTA360, "Insta360 Mark", "Insta360", LogoKind.SYMBOL, 0xFFFFD900),
        LogoOption("insta360_word", INSTA360, "Insta360", "Insta360", LogoKind.WORDMARK, 0xFF111111),
        LogoOption("polaroid", POLAROID, "Polaroid", "Polaroid", LogoKind.WORDMARK, 0xFF111111, font = WordmarkFont.SERIF, italic = true),
        LogoOption("polaroid_mark", POLAROID, "Polaroid Mark", "", LogoKind.SYMBOL, 0xFF111111),
        LogoOption("kodak", KODAK, "Kodak", "Kodak", LogoKind.WORDMARK, 0xFFE30613, font = WordmarkFont.SERIF),
        LogoOption("kodak_k", KODAK, "Kodak K", "K", LogoKind.BADGE, 0xFFE30613, badgeArgb = 0xFFFFC900, font = WordmarkFont.SERIF),
        // --- Phones ---
        LogoOption("apple", APPLE, "Apple", "", LogoKind.SYMBOL, 0xFF111111),
        LogoOption("apple_text", APPLE, "iPhone", "iPhone", LogoKind.WORDMARK, 0xFF111111, bold = false),
        LogoOption("samsung", SAMSUNG, "Samsung", "SAMSUNG", LogoKind.WORDMARK, 0xFF1428A0, letterSpacingEm = 0.16f),
        LogoOption("google", GOOGLE, "Google", "Google", LogoKind.WORDMARK, 0xFF4285F4, bold = false),
        LogoOption("google_g", GOOGLE, "Google G", "G", LogoKind.SYMBOL, 0xFF4285F4),
        LogoOption("pixel", GOOGLE, "Pixel", "Pixel", LogoKind.WORDMARK, 0xFF111111, bold = false),
        LogoOption("xiaomi_mi", XIAOMI, "Mi", "mi", LogoKind.ACCENT_SQUARE, 0xFFFFFFFF, badgeArgb = 0xFFFF6900),
        LogoOption("xiaomi", XIAOMI, "Xiaomi", "Xiaomi", LogoKind.WORDMARK, 0xFFFF6900),
        LogoOption("oppo", OPPO, "OPPO", "OPPO", LogoKind.WORDMARK, 0xFF0B6B3A, letterSpacingEm = 0.22f),
        LogoOption("oppo_h", OPPO, "OPPO Hasselblad H", "H", LogoKind.SYMBOL, 0xFFFFFFFF, font = WordmarkFont.SERIF, italic = true),
        LogoOption("vivo", VIVO, "vivo", "vivo", LogoKind.WORDMARK, 0xFF0057FF, bold = false),
        LogoOption("oneplus", ONEPLUS, "OnePlus", "OnePlus", LogoKind.WORDMARK, 0xFFEB0028),
        LogoOption("huawei", HUAWEI, "Huawei Mark", "", LogoKind.SYMBOL, 0xFFC7000B),
        LogoOption("huawei_word", HUAWEI, "Huawei", "HUAWEI", LogoKind.WORDMARK, 0xFFC7000B, letterSpacingEm = 0.12f),
        LogoOption("honor", HONOR, "HONOR", "HONOR", LogoKind.WORDMARK, 0xFF00B4F0, letterSpacingEm = 0.18f),
        LogoOption("realme", REALME, "realme", "realme", LogoKind.WORDMARK, 0xFFFFC900, bold = true),
        LogoOption("nothing", NOTHING, "Nothing", "NOTHING", LogoKind.WORDMARK, 0xFF111111, font = WordmarkFont.MONO, letterSpacingEm = 0.2f),
        LogoOption("motorola", MOTOROLA, "Motorola", "motorola", LogoKind.WORDMARK, 0xFF005DB1, bold = false),
        LogoOption("motorola_mark", MOTOROLA, "Motorola M", "M", LogoKind.SYMBOL, 0xFF005DB1),
        LogoOption("asus", ASUS, "ASUS", "ASUS", LogoKind.WORDMARK, 0xFF00539B, letterSpacingEm = 0.14f),
        LogoOption("nokia", NOKIA_HMD, "Nokia", "NOKIA", LogoKind.WORDMARK, 0xFF0055B8, letterSpacingEm = 0.18f),
        LogoOption("none", UNKNOWN, "No logo", "", LogoKind.WORDMARK, 0xFF111111),
    )

    fun logo(id: String): LogoOption = logos.firstOrNull { it.id == id } ?: logos.last()
    fun logosForBrand(brandId: String): List<LogoOption> = logos.filter { it.brandId == brandId }
    fun defaultLogoForBrand(brandId: String): LogoOption =
        logosForBrand(brandId).firstOrNull() ?: logo("none")
}
