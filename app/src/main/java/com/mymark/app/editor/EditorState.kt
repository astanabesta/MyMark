package com.mymark.app.editor

import android.net.Uri
import com.mymark.app.data.brand.BrandRegistry
import com.mymark.app.data.brand.PhotoMeta
import com.mymark.app.data.template.TemplateRegistry
import com.mymark.app.data.template.WatermarkTemplate

enum class SocialFit(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    SQUARE("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    PORTRAIT_3_4("3:4", 3f / 4f),
    STORY_9_16("9:16", 9f / 16f),
    WIDE_16_9("16:9", 16f / 9f),
    CLASSIC_3_2("3:2", 3f / 2f),
}

enum class FontChoice(val label: String) {
    MISANS("MiSans"),
    BREEZE("BreezeSans"),
    SERIF("Serif"),
    MONO("Mono"),
}

enum class FilterChoice(val label: String) {
    NONE("None"),
    BW("B&W"),
    WARM("Warm"),
    COOL("Cool"),
    VIVID("Vivid"),
    FADE("Fade"),
}

enum class EditorTab(val label: String) {
    TEMPLATE("Template"),
    LOGO("Logo"),
    SOCIAL_FIT("Social fit"),
    PARAMETER("Parameter"),
    TIME("Time"),
    LOCATION("Location"),
    TEXT("Text"),
    FONT("Font"),
    FILTER("Filter"),
}

/** Everything the user can change about one watermarked photo. Immutable; copied on edit. */
data class EditorState(
    val photoUri: Uri? = null,
    val meta: PhotoMeta = PhotoMeta(),
    val templateId: String = TemplateRegistry.templates.first().id,
    /** Logo option id from BrandRegistry.logos. Auto-set from EXIF detection, user-overridable. */
    val logoId: String = BrandRegistry.defaultLogoForBrand(BrandRegistry.UNKNOWN).id,
    /** True after the user picks a logo manually — detection will not overwrite it again. */
    val logoManuallyChosen: Boolean = false,
    /** Optional user-imported logo image; when set it replaces the typographic wordmark. */
    val customLogoUri: Uri? = null,
    val socialFit: SocialFit = SocialFit.ORIGINAL,
    // Editable EXIF overrides ("" = use EXIF value)
    val apertureText: String = "",
    val shutterText: String = "",
    val isoText: String = "",
    val focalText: String = "",
    val showTime: Boolean = true,
    /** Device/model name override ("" = use the detected EXIF name). */
    val deviceNameText: String = "",
    /** Background colour override as ARGB (null = the template's own). */
    val backgroundArgb: Long? = null,
    /** "2026.11.28 15:48" override; "" = EXIF. */
    val dateTimeText: String = "",
    val locationName: String = "",
    val latitudeText: String = "",
    val longitudeText: String = "",
    /** Signature without the © — rendered as "© sajjid.onstreet". */
    val signature: String = "sajjid.onstreet",
    val magazineTitle: String = "GOLDEN",
    /** Giant word on the Designer template, drawn behind the photo. */
    val designerText: String = "Metacam",
    val font: FontChoice = FontChoice.MISANS,
    val filter: FilterChoice = FilterChoice.NONE,
    /**
     * Manual framing, used when a Social-fit ratio crops the photo:
     * drag offsets in -1..1 (which part of the photo the frame looks at)
     * and pinch zoom 1..3. In "Original" the whole photo is shown and
     * these only take effect once the user zooms past 1x.
     */
    val cropOffsetX: Float = 0f,
    val cropOffsetY: Float = 0f,
    val cropZoom: Float = 1f,
) {
    /**
     * The chosen template, with the user's background colour applied when
     * set: the canvas/panel take the colour and the text colours are
     * re-derived from its luminance so the watermark stays readable.
     * Every renderer (preview + exporter) reads colours through here.
     */
    val template: WatermarkTemplate
        get() {
            val base = TemplateRegistry.byId(templateId)
            val bg = backgroundArgb ?: return base
            val r = ((bg shr 16) and 0xFF).toFloat() / 255f
            val g = ((bg shr 8) and 0xFF).toFloat() / 255f
            val b = (bg and 0xFF).toFloat() / 255f
            val dark = (0.2126f * r + 0.7152f * g + 0.0722f * b) < 0.45f
            return base.copy(
                bgArgb = bg,
                panelArgb = if (base.panelArgb != 0L) bg else base.panelArgb,
                fgArgb = if (dark) 0xFFFFFFFF else 0xFF141414,
                mutedArgb = if (dark) 0xFFB9B9B9 else 0xFF666666,
            )
        }
    val logo get() = BrandRegistry.logo(logoId)

    /** Meta with editor overrides applied — this is what templates render. */
    fun effectiveMeta(): PhotoMeta {
        val base = meta
        return base.copy(
            deviceName = deviceNameText.ifBlank { base.deviceName },
            aperture = apertureText.toDoubleOrNull() ?: base.aperture,
            shutterSeconds = shutterText.takeIf { it.isNotBlank() }
                ?.let { PhotoMeta.parseShutter(it) } ?: base.shutterSeconds,
            iso = isoText.toIntOrNull() ?: base.iso,
            focalLength35mm = focalText.toIntOrNull() ?: base.focalLength35mm,
            focalLengthMm = if (focalText.isNotBlank()) focalText.toDoubleOrNull() ?: base.focalLengthMm else base.focalLengthMm,
            dateTimeDisplay = dateTimeText.ifBlank { base.dateTimeDisplay },
            dateDisplay = dateDisplayFrom(dateTimeText).ifBlank { base.dateDisplay },
            latitude = latitudeText.toDoubleOrNull() ?: base.latitude,
            longitude = longitudeText.toDoubleOrNull() ?: base.longitude,
        )
    }

    /** Canvas width/height for the chosen Social fit. */
    fun canvasAspect(photoAspect: Float): Float = socialFit.ratio ?: photoAspect

    /**
     * Aspect (width/height) the PHOTO area should have.
     * "Original" (= no ratio chosen) means: the photo's own aspect, so the
     * photo is shown in full and the template grows/shrinks around it —
     * nothing is cropped. Picking 1:1, 4:5… fixes the photo frame to that
     * ratio instead, and the user drags/zooms the photo inside it.
     */
    fun targetPhotoAspect(photoAspect: Float): Float = socialFit.ratio ?: photoAspect

    companion object {
        /** "2026.11.28 15:48" -> "28.11.2026" (best effort). */
        fun dateDisplayFrom(dateTime: String): String {
            val t = dateTime.trim()
            if (t.length < 10) return ""
            val datePart = t.take(10)
            val parts = datePart.split(".", "-", "/")
            if (parts.size != 3) return ""
            val (y, m, d) = parts
            if (y.length != 4) return ""
            return "$d.$m.$y"
        }
    }
}
