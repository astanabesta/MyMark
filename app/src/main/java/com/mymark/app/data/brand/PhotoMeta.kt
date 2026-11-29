package com.mymark.app.data.brand

import java.util.Locale
import kotlin.math.roundToInt

/** Everything MyMark reads out of a photo (EXIF) plus detection result. */
data class PhotoMeta(
    val make: String = "",
    val model: String = "",
    /** Cleaned device name, e.g. "Xiaomi 13", "ILCE-6700", "iPhone 15". */
    val deviceName: String = "Unknown device",
    val brandId: String = BrandRegistry.UNKNOWN,
    val detectionConfidence: DetectionConfidence = DetectionConfidence.LOW,
    /** Human explanation, shown in the editor ("Detected from EXIF Make: Xiaomi"). */
    val detectionReason: String = "No EXIF brand found",
    val focalLengthMm: Double? = null,
    val focalLength35mm: Int? = null,
    val aperture: Double? = null,
    /** Raw exposure time in seconds, e.g. 0.01. */
    val shutterSeconds: Double? = null,
    val iso: Int? = null,
    /** "28.11.2026" — as shown on the watermark. */
    val dateDisplay: String = "",
    /** "2026.11.28 15:48" */
    val dateTimeDisplay: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
) {
    /** Focal length to print: prefer the 35mm-equivalent, fall back to real focal. */
    val focalDisplayMm: Int? get() = focalLength35mm ?: focalLengthMm?.roundToInt()

    /** "f/1.7" — one decimal, trailing .0 trimmed ("f/2"). */
    fun apertureDisplay(): String {
        val a = aperture ?: return ""
        val text = if (a % 1.0 == 0.0) a.toInt().toString()
        else String.format(Locale.US, "%.1f", a)
        return "f/$text"
    }

    /** "1/100s" from 0.01s, "2s" from 2.0s, "" when unknown. */
    fun shutterDisplay(): String = formatShutter(shutterSeconds)

    /** The classic watermark specs line: "6mm  f/1.7  1/100s  ISO193" (parts omitted when missing). */
    /** "28.11.2026" -> "28 NOV 2026" (Designer header style). */
    fun dateLongDisplay(): String {
        val parts = dateDisplay.split(".", "-", "/")
        if (parts.size != 3) return dateDisplay.uppercase()
        val months = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")
        val month = parts[1].toIntOrNull()?.let { months.getOrNull(it - 1) } ?: return dateDisplay.uppercase()
        return "${parts[0]} $month ${parts[2]}"
    }

    fun specsLine(): String = listOfNotNull(
        focalDisplayMm?.let { "${it}mm" },
        apertureDisplay().takeIf { it.isNotBlank() },
        shutterDisplay().takeIf { it.isNotBlank() },
        iso?.let { "ISO$it" },
    ).joinToString("  ")

    /** "28.11.2026 | 6mm f/1.7 1/100s ISO193" — the line under the logo on Classic templates. */
    fun datedSpecsLine(): String = when {
        dateDisplay.isBlank() -> specsLine()
        specsLine().isBlank() -> dateDisplay
        else -> "$dateDisplay | ${specsLine()}"
    }

    val aspectRatio: Float
        get() = if (imageWidth > 0 && imageHeight > 0) imageWidth.toFloat() / imageHeight else 4f / 3f

    companion object {
        fun formatShutter(seconds: Double?): String {
            if (seconds == null || seconds <= 0.0) return ""
            return if (seconds < 1.0) {
                val denom = (1.0 / seconds).roundToInt().coerceAtLeast(1)
                "1/${denom}s"
            } else {
                val text = if (seconds % 1.0 == 0.0) seconds.toInt().toString()
                else String.format(Locale.US, "%.1f", seconds)
                "${text}s"
            }
        }

        /** Inverse of [formatShutter] for the Parameter editor ("1/100s" or "0.01" -> seconds). */
        fun parseShutter(text: String): Double? {
            val t = text.trim().removeSuffix("s").removeSuffix("S").trim()
            if (t.isBlank()) return null
            return if (t.contains("/")) {
                val parts = t.split("/")
                val num = parts.getOrNull(0)?.toDoubleOrNull() ?: return null
                val den = parts.getOrNull(1)?.toDoubleOrNull() ?: return null
                if (den == 0.0) null else num / den
            } else {
                t.toDoubleOrNull()
            }
        }
    }
}

enum class DetectionConfidence { HIGH, MEDIUM, LOW }
