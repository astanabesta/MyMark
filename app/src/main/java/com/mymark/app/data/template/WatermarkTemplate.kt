package com.mymark.app.data.template

/** A rectangle inside the output canvas, as fractions of canvas width/height (0f..1f). */
data class FractionRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/** Template geometry solved for one concrete photo aspect. */
data class AdaptiveGeometry(
    /** Width/height the whole watermark canvas should have for this photo. */
    val canvasAspect: Float,
    val photoRect: FractionRect,
    val panelRect: FractionRect?,
)

/**
 * Recomputes this template around a photo of [targetPhotoAspect] (w/h).
 *
 * The stored [photoRect]/[panelRect] describe the template as seen in the
 * reference screenshots, on a canvas of [designAspect]. Everything except
 * the photo's height is preserved in *width units* (margins, panel heights,
 * gaps), and the photo area is then given exactly [targetPhotoAspect] —
 * so a landscape photo makes a wide, short template and a portrait photo
 * makes a tall one, and the photo itself is never cropped to fit a fixed
 * frame. This is how the reference app behaves (see the Location Ticket
 * template with a landscape vs. a portrait photo).
 */
fun WatermarkTemplate.adaptiveGeometry(targetPhotoAspect: Float): AdaptiveGeometry {
    val design = designAspect()
    val p = targetPhotoAspect.coerceIn(0.25f, 4f)
    val photo = photoRect
    val panel = panelRect

    val photoW = photo.width
    val photoHInW = photoW / p
    val photoTopInW = photo.top / design
    val photoBottomMarginInW = (1f - photo.bottom) / design

    fun rectFromW(left: Float, topInW: Float, right: Float, heightInW: Float, totalHInW: Float): FractionRect {
        val aspect = 1f / totalHInW
        return FractionRect(left, topInW * aspect, right, (topInW + heightInW) * aspect)
    }

    if (panel == null) {
        val total = photoTopInW + photoHInW + photoBottomMarginInW
        return AdaptiveGeometry(1f / total, rectFromW(photo.left, photoTopInW, photo.right, photoHInW, total), null)
    }

    val enclosesPhoto = panel.left <= photo.left && panel.top <= photo.top &&
        panel.right >= photo.right && panel.bottom >= photo.bottom
    val isRightRail = !enclosesPhoto && panel.left >= photo.right - 0.001f
    val isAbove = !enclosesPhoto && !isRightRail && panel.bottom <= photo.top + 0.001f
    val isBelow = !enclosesPhoto && !isRightRail && !isAbove && panel.top >= photo.bottom - 0.001f

    return when {
        enclosesPhoto -> {
            // Polaroid-style backing card: it grows with the photo inside it.
            val panelTopInW = panel.top / design
            val topGapInW = (photo.top - panel.top) / design
            val bottomGapInW = (panel.bottom - photo.bottom) / design
            val afterInW = (1f - panel.bottom) / design
            val panelHInW = topGapInW + photoHInW + bottomGapInW
            val total = panelTopInW + panelHInW + afterInW
            AdaptiveGeometry(
                1f / total,
                rectFromW(photo.left, panelTopInW + topGapInW, photo.right, photoHInW, total),
                rectFromW(panel.left, panelTopInW, panel.right, panelHInW, total)
            )
        }

        isRightRail -> {
            // Side rail stretches to whatever height the photo needs.
            val total = photoTopInW + photoHInW + photoBottomMarginInW
            val aspect = 1f / total
            val panelTopInW = panel.top / design
            val panelBottomInW = total - (1f - panel.bottom) / design
            AdaptiveGeometry(
                aspect,
                rectFromW(photo.left, photoTopInW, photo.right, photoHInW, total),
                FractionRect(panel.left, panelTopInW * aspect, panel.right, panelBottomInW * aspect)
            )
        }

        isAbove -> {
            val panelTopInW = panel.top / design
            val panelHInW = panel.height / design
            val gapInW = (photo.top - panel.bottom) / design
            val photoTopSolvedInW = panelTopInW + panelHInW + gapInW
            val total = photoTopSolvedInW + photoHInW + photoBottomMarginInW
            AdaptiveGeometry(
                1f / total,
                rectFromW(photo.left, photoTopSolvedInW, photo.right, photoHInW, total),
                rectFromW(panel.left, panelTopInW, panel.right, panelHInW, total)
            )
        }

        isBelow -> {
            val gapInW = (panel.top - photo.bottom) / design
            val panelHInW = panel.height / design
            val panelTopInW = photoTopInW + photoHInW + gapInW
            val total = panelTopInW + panelHInW + (1f - panel.bottom) / design
            AdaptiveGeometry(
                1f / total,
                rectFromW(photo.left, photoTopInW, photo.right, photoHInW, total),
                rectFromW(panel.left, panelTopInW, panel.right, panelHInW, total)
            )
        }

        else -> {
            // Panel overlays the photo's bottom edge (frosted strip, footers on-photo).
            val total = photoTopInW + photoHInW + photoBottomMarginInW
            val panelHInW = panel.height / design
            val panelBottomInW = total - (1f - panel.bottom) / design
            AdaptiveGeometry(
                1f / total,
                rectFromW(photo.left, photoTopInW, photo.right, photoHInW, total),
                rectFromW(panel.left, panelBottomInW - panelHInW, panel.right, panelHInW, total)
            )
        }
    }
}

/** Canvas aspect of the reference screenshot each layout was audited from. */
private fun WatermarkTemplate.designAspect(): Float = when (layout) {
    TemplateLayout.MAGAZINE_GOLDEN, TemplateLayout.MAGAZINE_BLOOM -> 0.62f
    TemplateLayout.MINI_INSET -> 0.72f
    TemplateLayout.LEICA_TOP_HEADER, TemplateLayout.HASSELBLAD_TOP -> 0.80f
    TemplateLayout.IPHONE_FROSTED -> 0.98f
    TemplateLayout.LOCATION_TICKET -> 1.05f
    TemplateLayout.SONY_LETTERBOX, TemplateLayout.FILM_STRIP, TemplateLayout.FUJI_BLACK_FOOTER -> 1.15f
    TemplateLayout.OPPO_SIDE, TemplateLayout.SONY_SIDE_PILLS,
    TemplateLayout.CANON_GRADIENT_SIDE, TemplateLayout.FUJI_SIDE_INFO -> 0.95f
    TemplateLayout.DJI_TOP, TemplateLayout.DJI_FULLBLEED, TemplateLayout.FUJI_PHOTOBY_OVERLAY,
    TemplateLayout.GIANT_OVERLAY, TemplateLayout.QUOTE_POSTER, TemplateLayout.AURORA_SPLIT -> 1.0f
    TemplateLayout.DESIGNER -> 0.70f
    else -> 0.85f
}

enum class TemplateFamily {
    CLASSIC_BOTTOM, SPLIT_BOTTOM, EMERALD_BOTTOM, PILL_BOTTOM,
    SIDE_PANEL_PILLS, SIDE_PANEL_INFO, FULL_BLEED_OVERLAY, MAGAZINE,
    FILM_STRIP, POLAROID_CALENDAR, LOCATION_TICKET, FROSTED_BOTTOM,
    GRADIENT_SIDE, MINI_INSET, TOP_HEADER, BLURRED_CANVAS, QUOTE_POSTER,
    DESIGNER,
}

/** The exact layout of one audited template. See docs/TEMPLATE_AUDIT.md. */
enum class TemplateLayout {
    CLASSIC_SCRIPT, EMERALD_H_SPLIT, EMERALD_FRAMED, LEICA_SPLIT,
    VINTAGE_CREAM, SAMSUNG_BLUE, HUAWEI_DARK, HASSELBLAD_TOP,
    OPPO_SIDE, SONY_SIDE_PILLS, CANON_PILLS, CANON_CENTERED_LOCATION,
    DJI_FULLBLEED, CANON_GRADIENT_SIDE, LEICA_DOT_SPLIT, IPHONE_FROSTED,
    DJI_TOP, POLAROID_CALENDAR, MAGAZINE_GOLDEN, SONY_LETTERBOX,
    MAGAZINE_BLOOM, LOCATION_TICKET, FILM_STRIP, LEICA_DOT_PORTRAIT,
    BLUR_CENTER, CANON_DARK_QUOTE, LEICA_TOP_HEADER, FUJI_SIDE_INFO,
    FUJI_BLACK_FOOTER, NIKON_SHADOW, LEICA_FROSTED, FUJI_PHOTOBY_OVERLAY,
    LUMIX_ROUNDED, GIANT_OVERLAY, QUOTE_POSTER, MINI_INSET, AURORA_SPLIT,
    DESIGNER,
}

data class WatermarkTemplate(
    val id: String,
    val name: String,
    val tagline: String,
    val family: TemplateFamily,
    val layout: TemplateLayout,
    val bgArgb: Long,
    val fgArgb: Long,
    val mutedArgb: Long,
    val photoRect: FractionRect,
    val panelRect: FractionRect? = null,
    val panelArgb: Long = 0x00000000,
    /** Accent colour for this template's own details (title, labels, calendar block…). */
    val accentArgb: Long = 0xFFE30613,
    val photoCorner: Float = 0f,
)

private fun t(
    id: String, name: String, tagline: String,
    family: TemplateFamily, layout: TemplateLayout,
    bg: Long, fg: Long, muted: Long,
    photo: FractionRect, panel: FractionRect? = null, panelArgb: Long = 0L,
    accent: Long = 0xFFE30613, corner: Float = 0f,
) = WatermarkTemplate(id, name, tagline, family, layout, bg, fg, muted, photo, panel, panelArgb, accent, corner)

/**
 * All 37 templates from the inspo audit, in first-appearance order.
 * Geometry/colours are per-template; brand/device/specs/date/location/
 * signature are filled live from the photo + editor (logo stays changeable).
 */
object TemplateRegistry {

    val templates: List<WatermarkTemplate> = listOf(
        t("classic_script_editor", "Classic Script", "White frame · script logo · dated specs",
            TemplateFamily.CLASSIC_BOTTOM, TemplateLayout.CLASSIC_SCRIPT,
            0xFFFFFFFF, 0xFF161616, 0xFF6B6B6B,
            FractionRect(0.055f, 0.045f, 0.945f, 0.755f), FractionRect(0f, 0.755f, 1f, 1f)),
        t("emerald_h_split", "Emerald H Split", "Green bar · H mark · device + specs",
            TemplateFamily.EMERALD_BOTTOM, TemplateLayout.EMERALD_H_SPLIT,
            0xFF0B6B4A, 0xFFFFFFFF, 0xFFCDE8DA,
            FractionRect(0f, 0f, 1f, 0.845f), FractionRect(0f, 0.845f, 1f, 1f), 0xFF0B6B4A, accent = 0xFFFFFFFF),
        t("emerald_framed_stack", "Emerald Framed", "Green frame · stacked device/specs/date",
            TemplateFamily.EMERALD_BOTTOM, TemplateLayout.EMERALD_FRAMED,
            0xFF0B6B4A, 0xFFFFFFFF, 0xFFCDE8DA,
            FractionRect(0.028f, 0.025f, 0.972f, 0.775f), FractionRect(0.028f, 0.775f, 0.972f, 0.975f), accent = 0xFFFFFFFF),
        t("leica_q2_split", "Leica Split Bar", "Device+by left · dot center · specs right",
            TemplateFamily.SPLIT_BOTTOM, TemplateLayout.LEICA_SPLIT,
            0xFFFFFFFF, 0xFF161616, 0xFF6B6B6B,
            FractionRect(0f, 0f, 1f, 0.845f), FractionRect(0f, 0.845f, 1f, 1f)),
        t("vintage_cream_signature", "Vintage Cream", "Cream border · Photo by script on photo",
            TemplateFamily.CLASSIC_BOTTOM, TemplateLayout.VINTAGE_CREAM,
            0xFFF3E9D2, 0xFF2A2118, 0xFF8A7A63,
            FractionRect(0.035f, 0.03f, 0.965f, 0.97f), null, accent = 0xFFFFFFFF),
        t("samsung_blue_rounded", "Samsung Blue", "Rounded photo on blue · device/SAMSUNG split",
            TemplateFamily.SPLIT_BOTTOM, TemplateLayout.SAMSUNG_BLUE,
            0xFF0B5ED7, 0xFFFFFFFF, 0xFFD6E6FF,
            FractionRect(0.035f, 0.03f, 0.965f, 0.845f), FractionRect(0f, 0.845f, 1f, 1f), accent = 0xFFFFFFFF, corner = 0.022f),
        t("huawei_dark_gradient", "Huawei Dark", "Dark foot · mark left · Shot on right",
            TemplateFamily.FROSTED_BOTTOM, TemplateLayout.HUAWEI_DARK,
            0xFF17130F, 0xFFFFFFFF, 0xFFE8DDD0,
            FractionRect(0f, 0f, 1f, 0.865f), FractionRect(0f, 0.865f, 1f, 1f), accent = 0xFFDE2E2E),
        t("hasselblad_top_white", "Hasselblad Top", "Brand on top · labeled spec row below",
            TemplateFamily.TOP_HEADER, TemplateLayout.HASSELBLAD_TOP,
            0xFFFFFFFF, 0xFF161616, 0xFF8A8A8A,
            FractionRect(0.035f, 0.125f, 0.965f, 0.815f), FractionRect(0f, 0.815f, 1f, 1f), accent = 0xFF161616),
        t("oppo_side_gradient", "Oppo Side Gradient", "Olive side rail · H · author",
            TemplateFamily.GRADIENT_SIDE, TemplateLayout.OPPO_SIDE,
            0xFF5A6248, 0xFFFFFFFF, 0xFFE4E8D8,
            FractionRect(0.025f, 0.025f, 0.685f, 0.975f), FractionRect(0.685f, 0f, 1f, 1f), accent = 0xFFFFFFFF),
        t("sony_side_pills", "Sony Side Pills", "White side rail · vertical spec pills · α",
            TemplateFamily.SIDE_PANEL_PILLS, TemplateLayout.SONY_SIDE_PILLS,
            0xFFFFFFFF, 0xFF161616, 0xFF8A8A8A,
            FractionRect(0.025f, 0.03f, 0.675f, 0.97f), FractionRect(0.675f, 0f, 1f, 1f), accent = 0xFF161616),
        t("canon_pill_bottom", "Canon Pill Bottom", "Device+logo · shutter/ISO/mm/f pills",
            TemplateFamily.PILL_BOTTOM, TemplateLayout.CANON_PILLS,
            0xFFFFFFFF, 0xFF161616, 0xFF8A8A8A,
            FractionRect(0f, 0f, 1f, 0.815f), FractionRect(0f, 0.815f, 1f, 1f), accent = 0xFFBC0024),
        t("canon_centered_location", "Canon Centered + Location", "Logo center · specs · location · ©",
            TemplateFamily.CLASSIC_BOTTOM, TemplateLayout.CANON_CENTERED_LOCATION,
            0xFFFFFFFF, 0xFF161616, 0xFF6B6B6B,
            FractionRect(0f, 0f, 1f, 0.80f), FractionRect(0f, 0.80f, 1f, 1f), accent = 0xFFBC0024),
        t("dji_fullbleed_center", "DJI Full Bleed", "Logo+model centered on photo · specs",
            TemplateFamily.FULL_BLEED_OVERLAY, TemplateLayout.DJI_FULLBLEED,
            0xFF000000, 0xFFFFFFFF, 0xFFE8E8E8,
            FractionRect(0f, 0f, 1f, 1f), FractionRect(0f, 0.845f, 1f, 1f), accent = 0xFFFFFFFF),
        t("canon_gradient_side", "Canon Gradient Side", "Logo top on rail · unit-in-pill values",
            TemplateFamily.GRADIENT_SIDE, TemplateLayout.CANON_GRADIENT_SIDE,
            0xFF7A6A2F, 0xFFFFFFFF, 0xFFFFEFC2,
            FractionRect(0.02f, 0.03f, 0.79f, 0.97f), FractionRect(0.79f, 0f, 1f, 1f), accent = 0xFFFF2A2A),
        t("leica_dot_xiaomi_split", "Leica Dot Split", "Dot left · big focal · by/date right",
            TemplateFamily.SPLIT_BOTTOM, TemplateLayout.LEICA_DOT_SPLIT,
            0xFFFFFFFF, 0xFF161616, 0xFF6B6B6B,
            FractionRect(0f, 0f, 1f, 0.86f), FractionRect(0f, 0.86f, 1f, 1f), accent = 0xFFE30613),
        t("iphone_frosted_card", "iPhone Frosted Card", "Floating card on blurred photo · oval specs",
            TemplateFamily.BLURRED_CANVAS, TemplateLayout.IPHONE_FROSTED,
            0xFF8A7A68, 0xFFFFFFFF, 0xFFF0E8DC,
            FractionRect(0.055f, 0.045f, 0.945f, 0.76f), FractionRect(0f, 0.76f, 1f, 1f), accent = 0xFFFFFFFF, corner = 0.025f),
        t("dji_top_location", "DJI Top + Location", "Logo top-center · location/specs bottom",
            TemplateFamily.FULL_BLEED_OVERLAY, TemplateLayout.DJI_TOP,
            0xFFFFFFFF, 0xFFFFFFFF, 0xFFE8E8E8,
            FractionRect(0.018f, 0.018f, 0.982f, 0.982f), null, accent = 0xFFFFFFFF),
        t("polaroid_calendar", "Polaroid Calendar", "Quote left · calendar block right",
            TemplateFamily.POLAROID_CALENDAR, TemplateLayout.POLAROID_CALENDAR,
            0xFFFFFFFF, 0xFF161616, 0xFF6B6B6B,
            FractionRect(0.03f, 0.025f, 0.97f, 0.735f), FractionRect(0f, 0.735f, 1f, 1f), accent = 0xFF5A7247),
        t("magazine_golden", "Magazine · Golden", "Masthead + GOLDEN gradient title",
            TemplateFamily.MAGAZINE, TemplateLayout.MAGAZINE_GOLDEN,
            0xFFF7F1DF, 0xFF161616, 0xFF6B6152,
            FractionRect(0.045f, 0.235f, 0.955f, 0.965f), FractionRect(0f, 0f, 1f, 0.235f), accent = 0xFFC65D9E),
        t("sony_black_letterbox", "Sony Black Letterbox", "Black bars · date/device/specs foot",
            TemplateFamily.FILM_STRIP, TemplateLayout.SONY_LETTERBOX,
            0xFF050505, 0xFFF5EFE0, 0xFFB9AC93,
            FractionRect(0.035f, 0.085f, 0.965f, 0.895f), FractionRect(0f, 0.895f, 1f, 1f), accent = 0xFFF5EFE0),
        t("magazine_bloom", "Magazine · Bloom", "Masthead + BLOOM blue title",
            TemplateFamily.MAGAZINE, TemplateLayout.MAGAZINE_BLOOM,
            0xFFF7F1DF, 0xFF161616, 0xFF6B6152,
            FractionRect(0.045f, 0.235f, 0.955f, 0.965f), FractionRect(0f, 0f, 1f, 0.235f), accent = 0xFF1450B4),
        t("location_ticket", "Location Ticket", "Grey ticket · perforated device stub · barcode",
            TemplateFamily.LOCATION_TICKET, TemplateLayout.LOCATION_TICKET,
            0xFF84817B, 0xFF161616, 0xFF7A7A7A,
            FractionRect(0.05f, 0.035f, 0.95f, 0.68f), FractionRect(0.05f, 0.68f, 0.95f, 0.965f), 0xFFFFFFFF, accent = 0xFF161616, corner = 0.02f),
        t("film_strip_fujifilm", "Film Strip", "Sprockets · device center in strip",
            TemplateFamily.FILM_STRIP, TemplateLayout.FILM_STRIP,
            0xFF050505, 0xFFF5EFE0, 0xFF9A927F,
            FractionRect(0.015f, 0.075f, 0.985f, 0.875f), FractionRect(0f, 0.875f, 1f, 0.955f), accent = 0xFFF5EFE0),
        t("leica_dot_portrait", "Leica Dot Portrait", "Rounded photo · dot · dated specs · ©",
            TemplateFamily.CLASSIC_BOTTOM, TemplateLayout.LEICA_DOT_PORTRAIT,
            0xFFFFFFFF, 0xFF161616, 0xFF6B6B6B,
            FractionRect(0.035f, 0.03f, 0.965f, 0.795f), FractionRect(0f, 0.795f, 1f, 1f), accent = 0xFFE30613, corner = 0.018f),
        t("blur_center_leica", "Blur Center", "Blurred canvas · inset photo · white specs",
            TemplateFamily.BLURRED_CANVAS, TemplateLayout.BLUR_CENTER,
            0xFF44543A, 0xFFFFFFFF, 0xFFE8EDE2,
            FractionRect(0.045f, 0.035f, 0.955f, 0.755f), FractionRect(0f, 0.755f, 1f, 1f), accent = 0xFFE30613, corner = 0.02f),
        t("canon_dark_quote", "Canon Dark Quote", "Charcoal foot · quote + attribution",
            TemplateFamily.CLASSIC_BOTTOM, TemplateLayout.CANON_DARK_QUOTE,
            0xFF2B2B2B, 0xFFFFFFFF, 0xFFB9B9B9,
            FractionRect(0f, 0f, 1f, 0.775f), FractionRect(0f, 0.775f, 1f, 1f), 0xFF2B2B2B, accent = 0xFFFF2A2A),
        t("leica_m10_top_header", "Leica Top Header", "Dot+device header above photo",
            TemplateFamily.TOP_HEADER, TemplateLayout.LEICA_TOP_HEADER,
            0xFFFFFFFF, 0xFF161616, 0xFF6B6B6B,
            FractionRect(0f, 0.155f, 1f, 1f), FractionRect(0f, 0f, 1f, 0.155f), accent = 0xFFE30613),
        t("fujifilm_side_info", "Fujifilm Info Rail", "Taken/Focal/… rows · FUJIFILM base",
            TemplateFamily.SIDE_PANEL_INFO, TemplateLayout.FUJI_SIDE_INFO,
            0xFFFFFFFF, 0xFF161616, 0xFF8A8A8A,
            FractionRect(0.025f, 0.03f, 0.635f, 0.97f), FractionRect(0.635f, 0f, 1f, 1f), accent = 0xFF161616),
        t("fujifilm_black_footer", "Fujifilm Black Footer", "One-line device • specs • date foot",
            TemplateFamily.FILM_STRIP, TemplateLayout.FUJI_BLACK_FOOTER,
            0xFF000000, 0xFFFFFFFF, 0xFFD8D8D8,
            FractionRect(0f, 0f, 1f, 0.935f), FractionRect(0f, 0.935f, 1f, 1f), 0xFF000000, accent = 0xFFFFFFFF),
        t("nikon_shadow_card", "Nikon Shadow Card", "Photo floats on white · badge center",
            TemplateFamily.CLASSIC_BOTTOM, TemplateLayout.NIKON_SHADOW,
            0xFFFFFFFF, 0xFF161616, 0xFF6B6B6B,
            FractionRect(0.045f, 0.035f, 0.955f, 0.765f), FractionRect(0f, 0.765f, 1f, 1f), accent = 0xFFFFE600),
        t("leica_q2_frosted", "Leica Frosted Strip", "Glass split strip over photo bottom",
            TemplateFamily.FROSTED_BOTTOM, TemplateLayout.LEICA_FROSTED,
            0xFF000000, 0xFF161616, 0xFF555555,
            FractionRect(0f, 0f, 1f, 1f), FractionRect(0f, 0.865f, 1f, 1f), 0xE6FFFFFF, accent = 0xFFE30613),
        t("fujifilm_photoby_overlay", "Fujifilm PhotoBy Overlay", "Brand | Photo by on photo · specs",
            TemplateFamily.FULL_BLEED_OVERLAY, TemplateLayout.FUJI_PHOTOBY_OVERLAY,
            0xFF000000, 0xFFFFFFFF, 0xFFE8E8E8,
            FractionRect(0f, 0f, 1f, 1f), FractionRect(0f, 0.845f, 1f, 1f), accent = 0xFFFFFFFF),
        t("lumix_rounded_white", "Lumix Rounded", "Rounded photo · LUMIX · location · ©",
            TemplateFamily.CLASSIC_BOTTOM, TemplateLayout.LUMIX_ROUNDED,
            0xFFFFFFFF, 0xFF161616, 0xFF6B6B6B,
            FractionRect(0.045f, 0.035f, 0.955f, 0.785f), FractionRect(0f, 0.785f, 1f, 1f), accent = 0xFF161616, corner = 0.022f),
        t("metacam_giant_overlay", "Giant Brand Overlay", "Huge word mid-photo · LENS/SHOT ON",
            TemplateFamily.FULL_BLEED_OVERLAY, TemplateLayout.GIANT_OVERLAY,
            0xFF000000, 0xFFFFFFFF, 0xFFFFE8C2,
            FractionRect(0f, 0f, 1f, 1f), FractionRect(0f, 0.79f, 1f, 1f), accent = 0xFFFF7A1A),
        t("metacam_quote_poster", "Quote Poster", "Serif brand top · quote bottom-left",
            TemplateFamily.QUOTE_POSTER, TemplateLayout.QUOTE_POSTER,
            0xFF000000, 0xFFFFFFFF, 0xFFF0E2CC,
            FractionRect(0f, 0f, 1f, 1f), FractionRect(0f, 0.72f, 1f, 1f), accent = 0xFFFFFFFF),
        t("designer_metacam", "Designer · Metacam", "Cream · sparkles · giant word behind photo",
            TemplateFamily.DESIGNER, TemplateLayout.DESIGNER,
            0xFFF6F1DE, 0xFF161616, 0xFF6B6152,
            FractionRect(0.035f, 0.30f, 0.965f, 0.965f), FractionRect(0f, 0f, 1f, 0.30f), accent = 0xFF161616),
        t("mini_inset", "Mini Inset", "Sage canvas · small polaroid inset",
            TemplateFamily.MINI_INSET, TemplateLayout.MINI_INSET,
            0xFFDCE8DC, 0xFF161616, 0xFF6B6B6B,
            FractionRect(0.245f, 0.505f, 0.755f, 0.885f), FractionRect(0.225f, 0.485f, 0.775f, 0.955f), 0xFFFFFFFF, accent = 0xFFE30613),
        t("aurora_split_footer", "Aurora Split Footer", "Specs left · author/location right",
            TemplateFamily.FULL_BLEED_OVERLAY, TemplateLayout.AURORA_SPLIT,
            0xFF000000, 0xFFFFFFFF, 0xFFE8E8E8,
            FractionRect(0f, 0f, 1f, 1f), FractionRect(0f, 0.875f, 1f, 1f), accent = 0xFFFFFFFF),
    )

    fun byId(id: String): WatermarkTemplate = templates.firstOrNull { it.id == id } ?: templates.first()
}
