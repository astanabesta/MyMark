package com.mymark.app.editor

/** App-wide settings, persisted in SharedPreferences by EditorViewModel. */
data class AppSettings(
    /** Swap the logo automatically to the brand detected from EXIF. */
    val autoDetectBrand: Boolean = true,
    /** Show the "Detected from EXIF…" banner above the editor preview. */
    val showDetectionBanner: Boolean = true,
    /** Long-edge size of exported JPEGs. */
    val exportMaxPx: Int = 4000,
    /** JPEG quality of exports, 50..100. */
    val jpegQuality: Int = 90,
    /** Copy the source photo's EXIF into the exported JPEG. */
    val keepExifOnExport: Boolean = true,
    /** Check GitHub Releases for a newer version when the app opens. */
    val autoCheckUpdates: Boolean = true,
    /** Template grid density on Home. */
    val homeGridColumns: Int = 2,
    /** Dark (reference-style) theme. */
    val darkMode: Boolean = true,
)
