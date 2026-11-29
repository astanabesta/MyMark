package com.mymark.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.mymark.app.R
import com.mymark.app.data.brand.deviceModelOnly
import com.mymark.app.data.template.FractionRect
import com.mymark.app.data.template.TemplateLayout
import com.mymark.app.data.template.adaptiveGeometry
import com.mymark.app.editor.EditorState
import com.mymark.app.editor.FilterChoice
import com.mymark.app.editor.FontChoice
import com.mymark.app.ui.theme.AnimatedWatermarkText

fun FontChoice.toFontFamily(): FontFamily = when (this) {
    FontChoice.MISANS -> FontFamily.SansSerif
    FontChoice.BREEZE -> FontFamily.SansSerif
    FontChoice.SERIF -> FontFamily.Serif
    FontChoice.MONO -> FontFamily.Monospace
}

fun FilterChoice.toColorFilter(): ColorFilter? {
    val matrix = when (this) {
        FilterChoice.NONE -> return null
        FilterChoice.BW -> ColorMatrix().apply { setToSaturation(0f) }
        FilterChoice.VIVID -> ColorMatrix().apply { setToSaturation(1.45f) }
        FilterChoice.FADE -> ColorMatrix().apply { setToSaturation(0.65f) }
        FilterChoice.WARM -> ColorMatrix(floatArrayOf(1.12f, 0f, 0f, 0f, 8f, 0f, 1.02f, 0f, 0f, 0f, 0f, 0f, 0.88f, 0f, -6f, 0f, 0f, 0f, 1f, 0f))
        FilterChoice.COOL -> ColorMatrix(floatArrayOf(0.90f, 0f, 0f, 0f, -4f, 0f, 1.02f, 0f, 0f, 0f, 0f, 0f, 1.14f, 0f, 8f, 0f, 0f, 0f, 1f, 0f))
    }
    return ColorFilter.colorMatrix(matrix)
}

@Composable
fun PlaceholderPhoto(modifier: Modifier = Modifier) {
    Box(modifier.background(Brush.verticalGradient(listOf(Color(0xFFBFD9E8), Color(0xFFE8D9A8), Color(0xFF7A9B6D))))) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color(0xFFFFF3B0), radius = size.minDimension * 0.13f, center = Offset(size.width * 0.76f, size.height * 0.28f))
            val m1 = Path().apply { moveTo(0f, size.height); lineTo(size.width * 0.34f, size.height * 0.42f); lineTo(size.width * 0.55f, size.height); close() }
            val m2 = Path().apply { moveTo(size.width * 0.38f, size.height); lineTo(size.width * 0.72f, size.height * 0.52f); lineTo(size.width, size.height); close() }
            drawPath(m1, Color(0xFF4A6741)); drawPath(m2, Color(0xFF2F4A2A))
        }
    }
}

/**
 * Bundled sample photos (and their aspects) shown in template previews when
 * the user has not picked a photo yet — this is what makes every template
 * card on Home instantly recognisable.
 *
 * Each template picks from a POOL of different subjects suited to its
 * orientation, rotated by the template's position in the registry — so
 * neighbouring cards never show the same photo and the Home mosaic reads
 * like a real gallery instead of one photo repeated 37 times.
 */
private val PREVIEW_LANDSCAPE_POOL: List<Pair<Int, Float>> = listOf(
    R.drawable.preview_landscape to 1.5f,
    R.drawable.preview_city to 1.5f,
    R.drawable.preview_bird to 1.5f,
    R.drawable.preview_desert to 1.5f,
    R.drawable.preview_mosque to 1.5f,
    R.drawable.preview_snow to 1.5f,
    R.drawable.preview_aurora to 1.5f,
    R.drawable.preview_car to 1.78f,
)

private val PREVIEW_PORTRAIT_POOL: List<Pair<Int, Float>> = listOf(
    R.drawable.preview_portrait to 0.75f,
    R.drawable.preview_temple to 0.75f,
    R.drawable.preview_balloon to 0.75f,
    R.drawable.preview_tulip to 0.75f,
)

private val PREVIEW_SQUARE_POOL: List<Pair<Int, Float>> = listOf(
    R.drawable.preview_still to 1f,
    R.drawable.preview_bird to 1f,
    R.drawable.preview_mosque to 1f,
    R.drawable.preview_tulip to 1f,
)

fun previewSampleFor(layout: TemplateLayout, templateId: String = ""): Pair<Int, Float> {
    val pool = when (layout) {
        TemplateLayout.IPHONE_FROSTED, TemplateLayout.SONY_LETTERBOX, TemplateLayout.FILM_STRIP,
        TemplateLayout.FUJI_BLACK_FOOTER, TemplateLayout.FUJI_SIDE_INFO, TemplateLayout.LOCATION_TICKET,
        TemplateLayout.CANON_PILLS, TemplateLayout.LEICA_DOT_SPLIT, TemplateLayout.HASSELBLAD_TOP,
        TemplateLayout.LEICA_TOP_HEADER, TemplateLayout.DJI_TOP -> PREVIEW_LANDSCAPE_POOL

        TemplateLayout.POLAROID_CALENDAR, TemplateLayout.MINI_INSET,
        TemplateLayout.BLUR_CENTER, TemplateLayout.CANON_CENTERED_LOCATION -> PREVIEW_SQUARE_POOL

        else -> PREVIEW_PORTRAIT_POOL
    }
    val index = com.mymark.app.data.template.TemplateRegistry.templates
        .indexOfFirst { it.id == templateId }
    val rotation = if (index >= 0) index else templateId.hashCode()
    return pool[Math.floorMod(rotation, pool.size)]
}

@Composable
private fun PhotoContent(
    state: EditorState,
    modifier: Modifier = Modifier,
    framed: Boolean = true,
    previewRes: Int = R.drawable.preview_portrait,
) {
    // Manual framing: the alignment picks which part of the photo the frame
    // looks at, the graphics-layer scale is the pinch zoom. With zoom = 1
    // and a photo area of the photo's own aspect this crops nothing.
    val alignment = if (framed) {
        androidx.compose.ui.BiasAlignment(state.cropOffsetX, state.cropOffsetY)
    } else Alignment.Center
    val zoom = if (framed) state.cropZoom else 1f
    val framedModifier = modifier.graphicsLayer {
        scaleX = zoom
        scaleY = zoom
    }
    if (state.photoUri != null) {
        AsyncImage(
            model = state.photoUri, contentDescription = "Selected photo",
            modifier = framedModifier, contentScale = ContentScale.Crop,
            alignment = alignment, colorFilter = state.filter.toColorFilter()
        )
    } else {
        Image(
            painter = painterResource(previewRes), contentDescription = "Template preview photo",
            modifier = framedModifier, contentScale = ContentScale.Crop,
            alignment = alignment, colorFilter = state.filter.toColorFilter()
        )
    }
}

/**
 * Live preview. Dispatches on the template's exact audited layout
 * (docs/TEMPLATE_AUDIT.md), using the same FractionRect geometry as the exporter.
 */
@Composable
fun WatermarkCanvas(state: EditorState, modifier: Modifier = Modifier) {
    val template = state.template
    val meta = state.effectiveMeta()
    val fg = Color(template.fgArgb)
    val muted = Color(template.mutedArgb)
    val accent = Color(template.accentArgb)
    val fontFamily = state.font.toFontFamily()
    val specs = if (state.showTime) meta.datedSpecsLine() else meta.specsLine()
    val signatureLine = state.signature.takeIf { it.isNotBlank() }?.let { "© $it" } ?: ""
    val layout = template.layout

    // The template adapts to the photo: in "Original" the photo area takes
    // the photo's own aspect (nothing cropped) and the canvas grows around
    // it; a chosen Social-fit ratio fixes the photo frame instead, and the
    // photo can be dragged/zoomed inside it (EditorState.crop*).
    val (previewRes, previewAspect) = previewSampleFor(layout, template.id)
    val naturalAspect = if (state.photoUri != null) meta.aspectRatio else previewAspect
    val geometry = template.adaptiveGeometry(state.targetPhotoAspect(naturalAspect))
    val photoRect = geometry.photoRect
    val panelRect = geometry.panelRect

    BoxWithConstraints(modifier.background(Color(template.bgArgb))) {
        // Fit the adaptive canvas inside whatever box the caller gave us,
        // centered — callers that size by geometry.canvasAspect fill exactly.
        val containerAspect = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
        val canvasAspect = geometry.canvasAspect
        val fittedW: Dp
        val fittedH: Dp
        if (containerAspect > canvasAspect) {
            fittedH = maxHeight; fittedW = maxHeight * canvasAspect
        } else {
            fittedW = maxWidth; fittedH = maxWidth / canvasAspect
        }
        val ox = (maxWidth - fittedW) / 2f
        val oy = (maxHeight - fittedH) / 2f
        val w = fittedW
        val h = fittedH
        val canvasBox = Modifier.offset(x = ox, y = oy).size(width = w, height = h)
        fun rectBox(rect: FractionRect): Modifier = Modifier.offset(x = ox + w * rect.left, y = oy + h * rect.top).size(width = w * rect.width, height = h * rect.height)

        // Blurred-photo canvases (iPhone frosted card, Leica blur center)
        if (layout == TemplateLayout.IPHONE_FROSTED || layout == TemplateLayout.BLUR_CENTER) {
            PhotoContent(state, canvasBox.blur(32.dp), framed = false, previewRes = previewRes)
            Box(
                canvasBox.background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.05f), Color.Black.copy(alpha = 0.38f))
                    )
                )
            )
        }
        // Mini inset polaroid backing behind photo
        if (layout == TemplateLayout.MINI_INSET && panelRect != null) {
            Box(rectBox(panelRect).background(Color(template.panelArgb)))
        }
        // Nikon shadow behind photo
        if (layout == TemplateLayout.NIKON_SHADOW) {
            Box(rectBox(photoRect).offset(y = w * 0.018f).background(Color.Black.copy(alpha = 0.22f)))
        }
        // Hasselblad brand on top
        if (layout == TemplateLayout.HASSELBLAD_TOP) {
            Box(Modifier.offset(x = ox, y = oy + h * 0.018f).size(width = w, height = h * 0.09f), contentAlignment = Alignment.Center) {
                BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.038f)
            }
        }
        if (template.family.name == "MAGAZINE" && panelRect != null) {
            MagazineHeader(state, fg, muted, fontFamily, w, modifier = rectBox(panelRect))
        }
        if (layout == TemplateLayout.DESIGNER && panelRect != null) {
            DesignerHeader(state, fg, fontFamily, w, modifier = rectBox(panelRect))
        }

        // Photo
        val photoShape = if (layout == TemplateLayout.LOCATION_TICKET) {
            RoundedCornerShape(topStart = w * template.photoCorner, topEnd = w * template.photoCorner)
        } else {
            RoundedCornerShape(w * template.photoCorner)
        }
        Box(
            rectBox(photoRect)
                .then(
                    if (layout == TemplateLayout.IPHONE_FROSTED) {
                        Modifier.shadow(w * 0.035f, photoShape, clip = false)
                    } else {
                        Modifier
                    }
                )
                .clip(photoShape)
                .then(
                    if (layout == TemplateLayout.IPHONE_FROSTED) {
                        Modifier.border(1.dp, Color.White.copy(alpha = 0.55f), photoShape)
                    } else {
                        Modifier
                    }
                )
        ) {
            PhotoContent(state, Modifier.fillMaxSize(), previewRes = previewRes)
            // On-photo overlays
            when (layout) {
                TemplateLayout.VINTAGE_CREAM -> Box(Modifier.fillMaxSize().padding(w * 0.03f), contentAlignment = Alignment.BottomEnd) {
                    Text("Photo by ${state.signature}", style = TextStyle(fontFamily = FontFamily.Cursive, fontStyle = FontStyle.Italic, fontSize = (w.value * 0.034f).sp), color = Color.White)
                }
                TemplateLayout.DJI_TOP -> {
                    Box(Modifier.fillMaxSize().padding(top = w * 0.025f), contentAlignment = Alignment.TopCenter) {
                        BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.05f, tintOnDark = true)
                    }
                    Box(Modifier.fillMaxSize().padding(bottom = w * 0.035f), contentAlignment = Alignment.BottomCenter) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (state.locationName.isNotBlank()) Text(state.locationName, style = TextStyle(fontFamily = fontFamily, fontStyle = FontStyle.Italic, fontSize = (w.value * 0.026f).sp), color = Color.White)
                            AnimatedWatermarkText(text = meta.specsLine(), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, fontSize = (w.value * 0.032f).sp), color = Color.White, textAlign = TextAlign.Center)
                        }
                    }
                }
                TemplateLayout.GIANT_OVERLAY -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (state.magazineTitle == "GOLDEN") "MYMARK" else state.magazineTitle.uppercase(),
                        style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Black, fontSize = (w.value * 0.115f).sp, letterSpacing = (w.value * 0.004f).sp),
                        color = Color.White, maxLines = 1
                    )
                }
                TemplateLayout.QUOTE_POSTER -> {
                    Box(Modifier.fillMaxSize().padding(w * 0.035f), contentAlignment = Alignment.TopStart) {
                        Text("M Y M A R K", style = TextStyle(fontFamily = FontFamily.Serif, fontSize = (w.value * 0.052f).sp, letterSpacing = (w.value * 0.006f).sp), color = Color.White)
                    }
                    Box(Modifier.fillMaxSize().padding(w * 0.035f), contentAlignment = Alignment.TopEnd) {
                        Column(horizontalAlignment = Alignment.End) {
                            if (state.locationName.isNotBlank()) Text(state.locationName.uppercase(), style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.02f).sp), color = Color.White)
                            Text("Photo by ${state.signature}", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.02f).sp), color = Color.White)
                        }
                    }
                }
                else -> Unit
            }
        }

        if (layout == TemplateLayout.FILM_STRIP) {
            SprocketRow(fg, Modifier.offset(x = ox, y = oy + h * 0.015f).size(width = w, height = h * 0.05f))
            SprocketRow(fg, Modifier.offset(x = ox, y = oy + h * 0.945f).size(width = w, height = h * 0.05f))
        }
        if (template.family.name == "MAGAZINE") {
            val titleBrush = if (layout == TemplateLayout.MAGAZINE_GOLDEN)
                Brush.horizontalGradient(listOf(Color(0xFF8E6BB8), Color(0xFFC65D9E), Color(0xFFE88CA0)))
            else null
            Text(
                text = state.magazineTitle.uppercase(),
                modifier = Modifier.offset(x = ox + w * 0.035f, y = oy + (h * photoRect.top - w * 0.075f).coerceAtLeast(0.dp)).fillMaxWidth(),
                style = TextStyle(
                    fontFamily = fontFamily, fontWeight = FontWeight.Black, fontSize = (w.value * 0.145f).sp,
                    color = if (titleBrush == null) accent else Color(0xFFC65D9E),
                    letterSpacing = (w.value * 0.002f).sp
                ),
                maxLines = 1
            )
        }

        // Panel / footer / rail
        val panel = panelRect
        if (panel != null && template.family.name != "MAGAZINE" && template.family.name != "DESIGNER") {
            val effectivePanel = if (layout == TemplateLayout.MINI_INSET)
                FractionRect(panel.left, photoRect.bottom, panel.right, panel.bottom) else panel
            val panelBg = when (layout) {
                TemplateLayout.OPPO_SIDE -> Modifier.background(Brush.verticalGradient(listOf(Color(0xFF6B7455), Color(0xFF8A7A3A))))
                TemplateLayout.CANON_GRADIENT_SIDE -> Modifier.background(Brush.verticalGradient(listOf(Color(0xFF9A8A4A), Color(0xFF6B5A24))))
                TemplateLayout.LEICA_FROSTED -> Modifier.background(Color.White.copy(alpha = 0.88f))
                TemplateLayout.FUJI_PHOTOBY_OVERLAY, TemplateLayout.AURORA_SPLIT,
                TemplateLayout.DJI_FULLBLEED, TemplateLayout.QUOTE_POSTER ->
                    Modifier.background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))
                TemplateLayout.MINI_INSET, TemplateLayout.IPHONE_FROSTED,
                TemplateLayout.BLUR_CENTER, TemplateLayout.HUAWEI_DARK -> Modifier
                else -> if (template.panelArgb != 0L) Modifier.background(Color(template.panelArgb)) else Modifier
            }
            Box(rectBox(effectivePanel).then(panelBg).padding(horizontal = w * 0.035f, vertical = h * 0.012f)) {
                when (layout) {
                    TemplateLayout.CLASSIC_SCRIPT, TemplateLayout.LEICA_DOT_PORTRAIT,
                    TemplateLayout.LUMIX_ROUNDED -> CenteredBar(state, specs, signatureLine, fg, muted, fontFamily, w, location = state.locationName)

                    TemplateLayout.CANON_CENTERED_LOCATION -> CenteredBar(state, specs, signatureLine, fg, muted, fontFamily, w, location = state.locationName.ifBlank { "Sydney, Australia" })
                    TemplateLayout.EMERALD_H_SPLIT -> EmeraldBar(state, specs, fontFamily, w)
                    TemplateLayout.EMERALD_FRAMED -> EmeraldFramed(state, fontFamily, w)
                    TemplateLayout.LEICA_SPLIT, TemplateLayout.LEICA_FROSTED,
                    TemplateLayout.SAMSUNG_BLUE -> SplitBar(state, fg, muted, fontFamily, w, tintLogoOnDark = layout == TemplateLayout.SAMSUNG_BLUE)

                    TemplateLayout.HUAWEI_DARK -> HuaweiBar(state, fontFamily, w)
                    TemplateLayout.HASSELBLAD_TOP -> HasselbladBottom(state, fg, muted, fontFamily, w)
                    TemplateLayout.OPPO_SIDE -> SideInfoStack(state, Color.White, Color(0xFFE4E8D8), fontFamily, w, bigSymbol = true)
                    TemplateLayout.SONY_SIDE_PILLS -> SidePills(state, fg, muted, fontFamily, w)
                    TemplateLayout.CANON_PILLS -> CanonPills(state, fg, muted, fontFamily, w)
                    TemplateLayout.DJI_FULLBLEED -> CenteredBar(state, specs, signatureLine, Color.White, Color(0xFFE8E8E8), fontFamily, w, onPhoto = true)
                    TemplateLayout.CANON_GRADIENT_SIDE -> SidePills(state, Color.White, Color(0xFFFFEFC2), fontFamily, w, outline = true, logoFirst = true)
                    TemplateLayout.LEICA_DOT_SPLIT -> LeicaDotSplit(state, fg, muted, fontFamily, w)
                    TemplateLayout.IPHONE_FROSTED -> IPhonePanel(state, fontFamily, w)
                    TemplateLayout.POLAROID_CALENDAR -> PolaroidBar(state, fg, muted, accent, fontFamily, w)
                    TemplateLayout.SONY_LETTERBOX -> LetterboxBar(state, fg, muted, fontFamily, w)
                    TemplateLayout.LOCATION_TICKET -> TicketBar(state, fg, muted, fontFamily, w)
                    TemplateLayout.FILM_STRIP -> FilmStripBar(state, fg, muted, fontFamily, w)
                    TemplateLayout.BLUR_CENTER -> CenteredBar(state, specs, signatureLine, Color.White, Color(0xFFE8EDE2), fontFamily, w, onPhoto = true)
                    TemplateLayout.CANON_DARK_QUOTE -> CanonDarkQuote(state, fontFamily, w)
                    TemplateLayout.LEICA_TOP_HEADER -> LeicaTopHeader(state, fg, muted, fontFamily, w)
                    TemplateLayout.FUJI_SIDE_INFO -> SideInfo(state, fg, muted, fontFamily, w)
                    TemplateLayout.FUJI_BLACK_FOOTER -> CenterLine(state, fg, fontFamily, w)
                    TemplateLayout.NIKON_SHADOW -> CenteredBar(state, meta.specsLine(), signatureLine, fg, muted, fontFamily, w, compact = true, showDeviceFirst = true)
                    TemplateLayout.FUJI_PHOTOBY_OVERLAY -> FujiPhotoBy(state, fontFamily, w)
                    TemplateLayout.GIANT_OVERLAY -> GiantBottom(state, accent, fontFamily, w)
                    TemplateLayout.QUOTE_POSTER -> QuoteBottom(state, fontFamily, w)
                    TemplateLayout.MINI_INSET -> CenteredBar(state, meta.specsLine(), signatureLine, fg, muted, fontFamily, w, compact = true)
                    TemplateLayout.AURORA_SPLIT -> AuroraBar(state, fontFamily, w)
                    TemplateLayout.DJI_TOP, TemplateLayout.VINTAGE_CREAM,
                    TemplateLayout.MAGAZINE_GOLDEN, TemplateLayout.MAGAZINE_BLOOM,
                    TemplateLayout.DESIGNER -> Unit
                }
            }
        }

        // Ticket notches: semicircles of canvas colour cut into the
        // perforation sides and the stub's bottom corners.
        if (layout == TemplateLayout.LOCATION_TICKET && panel != null) {
            val notchR = w * 0.020f
            val bgc = Color(template.bgArgb)
            listOf(
                (panel.left to panel.top), (panel.right to panel.top),
                (panel.left to panel.bottom), (panel.right to panel.bottom),
            ).forEach { (fx, fy) ->
                Box(
                    Modifier
                        .offset(x = ox + w * fx - notchR, y = oy + h * fy - notchR)
                        .size(notchR * 2)
                        .clip(CircleShape)
                        .background(bgc)
                )
            }
        }
    }
}

// ---------------------------------------------------------------- helpers

@Composable
private fun CenterLine(state: EditorState, color: Color, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedWatermarkText(
            text = "${meta.deviceName.uppercase()}  •  ${meta.specsLine().replace("  ", " • ")}  •  ${meta.dateDisplay}",
            style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.026f).sp),
            color = color, textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CenteredBar(state: EditorState, specs: String, signatureLine: String, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp, onPhoto: Boolean = false, compact: Boolean = false, location: String = "", showDeviceFirst: Boolean = false) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (showDeviceFirst) {
            AnimatedWatermarkText(text = deviceModelOnly(state.effectiveMeta().deviceName, state.logo), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = (w.value * 0.028f).sp), color = fg, textAlign = TextAlign.Center)
            Spacer(Modifier.height(w * 0.012f))
        }
        BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * if (compact) 0.045f else 0.06f, tintOnDark = onPhoto)
        Spacer(Modifier.height(w * 0.016f))
        AnimatedWatermarkText(text = specs, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.027f).sp), color = if (onPhoto) Color.White else muted, textAlign = TextAlign.Center)
        if (location.isNotBlank()) {
            Text(location, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.024f).sp), color = if (onPhoto) Color.White else muted)
        }
        if (signatureLine.isNotBlank() && !compact) {
            Spacer(Modifier.height(w * 0.007f))
            AnimatedWatermarkText(text = signatureLine, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.023f).sp), color = if (onPhoto) Color(0xFFE8E8E8) else muted, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SplitBar(state: EditorState, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp, tintLogoOnDark: Boolean = false) {
    val meta = state.effectiveMeta()
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            AnimatedWatermarkText(text = meta.deviceName, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.031f).sp), color = fg)
            if (state.signature.isNotBlank()) Text("by ${state.signature}", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.023f).sp), color = muted)
        }
        BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.052f, tintOnDark = tintLogoOnDark)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            AnimatedWatermarkText(text = meta.specsLine(), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.027f).sp), color = fg, textAlign = TextAlign.End)
            if (state.showTime && meta.dateTimeDisplay.isNotBlank()) Text(meta.dateTimeDisplay, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.022f).sp), color = muted, textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun EmeraldBar(state: EditorState, specs: String, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Text("H", style = TextStyle(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.075f).sp), color = Color.White)
        Spacer(Modifier.width(w * 0.02f))
        Box(Modifier.width(1.dp).height(w * 0.09f).background(Color.White.copy(alpha = 0.7f)))
        Spacer(Modifier.width(w * 0.025f))
        Column(Modifier.weight(1f)) {
            Row {
                Text(meta.deviceName, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.03f).sp), color = Color.White)
                Spacer(Modifier.width(w * 0.02f))
                Text(meta.dateDisplay, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.026f).sp), color = Color(0xFFCDE8DA))
            }
            Text(meta.specsLine(), style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.026f).sp), color = Color.White)
        }
        Text(state.signature, style = TextStyle(fontFamily = FontFamily.Cursive, fontSize = (w.value * 0.022f).sp), color = Color(0xFF9FD8BE))
    }
}

@Composable
private fun EmeraldFramed(state: EditorState, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(meta.deviceName, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.032f).sp), color = Color.White)
            Text(meta.specsLine(), style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.025f).sp), color = Color(0xFFCDE8DA))
            Text(meta.dateTimeDisplay, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.025f).sp), color = Color(0xFFCDE8DA))
        }
        Text(state.signature, style = TextStyle(fontFamily = FontFamily.Cursive, fontSize = (w.value * 0.022f).sp), color = Color(0xFF9FD8BE))
    }
}

@Composable
private fun HuaweiBar(state: EditorState, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.05f, tintOnDark = true)
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            AnimatedWatermarkText(text = "Shot on ${meta.deviceName}", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.03f).sp), color = Color.White, textAlign = TextAlign.End)
            Text(meta.specsLine(), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.026f).sp), color = Color.White)
        }
    }
}

@Composable
private fun HasselbladBottom(state: EditorState, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        AnimatedWatermarkText(text = meta.deviceName, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = (w.value * 0.032f).sp), color = fg, textAlign = TextAlign.Center)
        Spacer(Modifier.height(w * 0.018f))
        Row(horizontalArrangement = Arrangement.spacedBy(w * 0.045f)) {
            LabeledSpec("FL", meta.focalDisplayMm?.let { "${it}mm" } ?: "—", fg, muted, fontFamily, w)
            LabeledSpec("Aperture", meta.apertureDisplay().ifBlank { "—" }, fg, muted, fontFamily, w)
            LabeledSpec("Shutter", meta.shutterDisplay().removeSuffix("s").ifBlank { "—" }, fg, muted, fontFamily, w)
            LabeledSpec("ISO", meta.iso?.toString() ?: "—", fg, muted, fontFamily, w)
        }
    }
}

@Composable
private fun LabeledSpec(label: String, value: String, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp) {
    Row {
        Text("$label  ", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.02f).sp), color = muted)
        Text(value, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = (w.value * 0.022f).sp), color = fg)
    }
}

@Composable
private fun SideInfoStack(state: EditorState, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp, bigSymbol: Boolean = false) {
    val meta = state.effectiveMeta()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("H", style = TextStyle(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.085f).sp), color = fg)
        Spacer(Modifier.height(w * 0.02f))
        Text(meta.deviceName, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.024f).sp), color = fg, textAlign = TextAlign.Center)
        Spacer(Modifier.height(w * 0.012f))
        Text(meta.specsLine(), style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.02f).sp), color = muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(w * 0.012f))
        Text(state.signature, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.02f).sp), color = muted)
    }
}

@Composable
private fun SpecPill(value: String, unit: String, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp, outline: Boolean = false) {
    Column(
        Modifier.clip(RoundedCornerShape(50)).then(if (outline) Modifier.border(1.dp, fg.copy(alpha = 0.85f), RoundedCornerShape(50)) else Modifier.background(muted.copy(alpha = 0.14f)))
            .padding(horizontal = w * 0.026f, vertical = w * 0.011f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.027f).sp), color = fg)
        if (unit.isNotBlank()) Text(unit, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.019f).sp), color = muted)
    }
}

@Composable
private fun SidePills(state: EditorState, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp, outline: Boolean = false, logoFirst: Boolean = false) {
    val meta = state.effectiveMeta()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (logoFirst) {
            BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.042f, tintOnDark = true)
            Spacer(Modifier.height(w * 0.014f))
            Text(deviceModelOnly(meta.deviceName, state.logo), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.023f).sp), color = fg, textAlign = TextAlign.Center)
            Spacer(Modifier.height(w * 0.02f))
        }
        SpecPill(meta.focalDisplayMm?.toString() ?: "—", "mm", fg, muted, fontFamily, w, outline)
        Spacer(Modifier.height(w * 0.016f))
        SpecPill(meta.aperture?.let { trimNum(it) } ?: "—", "F", fg, muted, fontFamily, w, outline)
        Spacer(Modifier.height(w * 0.016f))
        SpecPill(meta.shutterDisplay().removeSuffix("s").ifBlank { "—" }, "S", fg, muted, fontFamily, w, outline)
        Spacer(Modifier.height(w * 0.016f))
        SpecPill(meta.iso?.toString() ?: "—", "ISO", fg, muted, fontFamily, w, outline)
        if (!logoFirst) {
            Spacer(Modifier.height(w * 0.03f))
            Text(deviceModelOnly(meta.deviceName, state.logo), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.023f).sp), color = fg, textAlign = TextAlign.Center)
            Spacer(Modifier.height(w * 0.01f))
            BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.045f, tintOnDark = outline)
        }
    }
}

@Composable
private fun CanonPills(state: EditorState, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(deviceModelOnly(meta.deviceName, state.logo), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = (w.value * 0.026f).sp), color = fg)
            Spacer(Modifier.width(w * 0.03f))
            BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.042f)
        }
        Spacer(Modifier.height(w * 0.018f))
        Row(horizontalArrangement = Arrangement.spacedBy(w * 0.018f)) {
            SpecPill(meta.shutterDisplay().removeSuffix("s").ifBlank { "—" }, "s", fg, muted, fontFamily, w)
            SpecPill(meta.iso?.toString() ?: "—", "ISO", fg, muted, fontFamily, w)
            SpecPill(meta.focalDisplayMm?.toString() ?: "—", "mm", fg, muted, fontFamily, w)
            SpecPill(meta.aperture?.let { trimNum(it) } ?: "—", "f", fg, muted, fontFamily, w)
        }
    }
}

@Composable
private fun LeicaDotSplit(state: EditorState, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.055f)
        Spacer(Modifier.width(w * 0.035f))
        Column {
            Text(deviceModelOnly(meta.deviceName, state.logo), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.03f).sp), color = fg)
            Text(meta.specsLine(), style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.021f).sp), color = muted)
        }
        Spacer(Modifier.width(w * 0.03f))
        Text(meta.focalDisplayMm?.let { "${it}mm" } ?: "", style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Light, fontSize = (w.value * 0.052f).sp), color = fg)
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text("by ${state.signature}", style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.024f).sp), color = fg)
            Text(meta.dateTimeDisplay, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.021f).sp), color = muted)
        }
    }
}

@Composable
private fun IPhonePanel(state: EditorState, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.04f, tintOnDark = true)
            Spacer(Modifier.width(w * 0.015f))
            Text(deviceModelOnly(meta.deviceName, state.logo), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = (w.value * 0.032f).sp), color = Color.White)
        }
        Spacer(Modifier.height(w * 0.018f))
        Box(Modifier.clip(RoundedCornerShape(50)).border(1.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(50)).padding(horizontal = w * 0.05f, vertical = w * 0.014f)) {
            Text(
                listOf(meta.focalDisplayMm?.let { "${it}mm" }, meta.apertureDisplay(), meta.shutterDisplay(), meta.iso?.let { "ISO$it" }).filterNotNull().joinToString("   |   "),
                style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.024f).sp), color = Color.White
            )
        }
    }
}

@Composable
private fun LetterboxBar(state: EditorState, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Text(meta.dateTimeDisplay, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.021f).sp), color = muted, modifier = Modifier.weight(1f))
        Text(meta.deviceName.uppercase(), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.026f).sp, letterSpacing = (w.value * 0.002f).sp), color = fg)
        Text(meta.specsLine(), style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.021f).sp), color = muted, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

@Composable
private fun FilmStripBar(state: EditorState, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Text(meta.dateTimeDisplay, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.02f).sp), color = muted, modifier = Modifier.weight(1f))
        Text(meta.deviceName.uppercase(), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.027f).sp, letterSpacing = (w.value * 0.003f).sp), color = fg)
        Text(meta.specsLine(), style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.02f).sp), color = muted, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

@Composable
private fun CanonDarkQuote(state: EditorState, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.048f, tintOnDark = true)
        Spacer(Modifier.height(w * 0.01f))
        Text(deviceModelOnly(meta.deviceName, state.logo), style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.024f).sp), color = Color.White)
        Text("Photo by ${state.signature}", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.022f).sp), color = Color(0xFFB9B9B9))
        Spacer(Modifier.height(w * 0.012f))
        Text("\"You don't take a photograph, you make it.\"", style = TextStyle(fontFamily = fontFamily, fontStyle = FontStyle.Italic, fontSize = (w.value * 0.021f).sp), color = Color(0xFFB9B9B9))
        Text("Ansel Adams", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.018f).sp), color = Color(0xFF8F8F8F))
    }
}

@Composable
private fun LeicaTopHeader(state: EditorState, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.042f)
            Spacer(Modifier.width(w * 0.018f))
            Text(deviceModelOnly(meta.deviceName, state.logo).uppercase(), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Black, fontSize = (w.value * 0.036f).sp, letterSpacing = (w.value * 0.002f).sp), color = fg)
        }
        Spacer(Modifier.height(w * 0.008f))
        Text(meta.specsLine().replace("  ", "  /  "), style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.023f).sp), color = muted)
        Text("By ${state.signature}", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.02f).sp), color = muted)
    }
}

@Composable
private fun FujiPhotoBy(state: EditorState, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.042f, tintOnDark = true)
        Spacer(Modifier.width(w * 0.025f))
        Box(Modifier.width(1.dp).height(w * 0.085f).background(Color.White.copy(alpha = 0.8f)))
        Spacer(Modifier.width(w * 0.025f))
        Column {
            Row {
                Text("Photo by ${state.signature}", style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.026f).sp), color = Color.White)
                Spacer(Modifier.width(w * 0.02f))
                Text(meta.dateDisplay, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.023f).sp), color = Color(0xFFE8E8E8))
            }
            Text("${deviceModelOnly(meta.deviceName, state.logo)}  ${meta.specsLine()}", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.022f).sp), color = Color(0xFFE8E8E8))
        }
    }
}

@Composable
private fun GiantBottom(state: EditorState, accent: Color, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text("LENS", style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.022f).sp), color = accent)
        Text(meta.specsLine().replace("  ", "  ·  "), style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.024f).sp), color = Color.White)
        Spacer(Modifier.height(w * 0.014f))
        Text("SHOT ON", style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.022f).sp), color = accent)
        Text(meta.deviceName.uppercase(), style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.024f).sp), color = Color.White)
    }
}

@Composable
private fun QuoteBottom(state: EditorState, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Text("“", style = TextStyle(fontFamily = FontFamily.Serif, fontSize = (w.value * 0.05f).sp), color = Color.White)
            Text("There are no rules for good photographs,\nthere are only good photographs.", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.024f).sp), color = Color.White)
            Text("•  Ansel Adams", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.02f).sp), color = Color(0xFFF0E2CC))
        }
        Text(meta.dateDisplay, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.02f).sp), color = Color.White)
    }
}

@Composable
private fun AuroraBar(state: EditorState, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Text(meta.specsLine(), style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.026f).sp), color = Color.White, modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(state.signature, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.024f).sp), color = Color.White)
            if (state.locationName.isNotBlank()) Text(state.locationName, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.021f).sp), color = Color(0xFFE8E8E8))
        }
    }
}

@Composable
private fun SideInfo(state: EditorState, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    val rows = listOf(
        "TakenAt" to meta.dateDisplay, "Focal" to (meta.focalDisplayMm?.let { "${it}mm" } ?: "—"),
        "Aperture" to meta.apertureDisplay().ifBlank { "—" }, "Shutter" to meta.shutterDisplay().ifBlank { "—" },
        "ISO" to (meta.iso?.let { "ISO$it" } ?: "—"), "PhotoBy" to state.signature.ifBlank { "—" }, "ShotOn" to meta.deviceName,
    )
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        rows.forEach { (label, value) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.021f).sp), color = muted)
                AnimatedWatermarkText(text = value, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontSize = (w.value * 0.023f).sp), color = fg, textAlign = TextAlign.End)
            }
            Box(Modifier.fillMaxWidth().padding(vertical = w * 0.008f).height(0.7.dp).background(muted.copy(alpha = 0.25f)))
        }
        Spacer(Modifier.height(w * 0.018f))
        BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.04f)
    }
}

@Composable
private fun PolaroidBar(state: EditorState, fg: Color, muted: Color, accent: Color, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    val day = meta.dateDisplay.take(2).ifBlank { "11" }
    val year = meta.dateDisplay.takeLast(4).ifBlank { "2026" }
    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(state.signature.ifBlank { "Ansel Adams" }, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = (w.value * 0.029f).sp), color = fg)
                Spacer(Modifier.width(w * 0.02f))
                Box(Modifier.width(w * 0.07f).height(2.dp).background(fg))
            }
            Text("There are no rules for good photographs, there are only good photographs.", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.019f).sp), color = muted, maxLines = 2)
            Spacer(Modifier.height(w * 0.01f))
            BrandLogo(logo = state.logo, customLogoUri = state.customLogoUri, heightDp = w.value * 0.034f)
        }
        Spacer(Modifier.width(w * 0.035f))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(year, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.023f).sp), color = fg)
            Column(Modifier.clip(RoundedCornerShape(3.dp)).background(accent).padding(horizontal = w * 0.028f, vertical = w * 0.012f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(day, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Black, fontSize = (w.value * 0.05f).sp), color = Color.White)
            }
            Box(Modifier.clip(RoundedCornerShape(3.dp)).background(accent.copy(alpha = 0.75f)).padding(horizontal = w * 0.02f, vertical = 2.dp)) {
                Text("July", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.018f).sp), color = Color.White)
            }
        }
    }
}

@Composable
private fun TicketBar(state: EditorState, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp) {
    val meta = state.effectiveMeta()
    Column(Modifier.fillMaxSize()) {
        // Perforation dashes on the photo/stub junction.
        Canvas(Modifier.fillMaxWidth().height(3.dp)) {
            val dash = size.width / 30f
            var x = 0f
            while (x < size.width) {
                drawLine(muted, Offset(x, 1.5f), Offset(x + dash * 0.55f, 1.5f), strokeWidth = 3f)
                x += dash
            }
        }
        Spacer(Modifier.height(w * 0.022f))
        AnimatedWatermarkText(
            text = meta.deviceName,
            style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.030f).sp),
            color = fg
        )
        Text(
            meta.dateTimeDisplay,
            style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.020f).sp),
            color = muted
        )
        Spacer(Modifier.weight(1f))
        Text(
            meta.specsLine(),
            style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.020f).sp),
            color = fg
        )
        Spacer(Modifier.height(w * 0.008f))
        Barcode(Modifier.width(w * 0.22f).height(w * 0.035f), fg)
    }
}

@Composable
fun Barcode(modifier: Modifier = Modifier, color: Color = Color.Black) {
    Canvas(modifier) {
        var x = 0f; var i = 0
        val pattern = intArrayOf(2, 1, 3, 1, 1, 2, 1, 4, 1, 1, 2, 2, 1, 3, 1, 1, 2, 1, 1, 2, 3, 1)
        while (x < size.width) {
            val barW = pattern[i % pattern.size] * size.width / 72f
            if (i % 2 == 0) drawRect(color, Offset(x, 0f), androidx.compose.ui.geometry.Size(barW, size.height))
            x += barW + size.width / 90f; i++
        }
    }
}

@Composable
private fun MagazineHeader(state: EditorState, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp, modifier: Modifier = Modifier) {
    val meta = state.effectiveMeta()
    Box(modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = w * 0.04f, vertical = w * 0.018f), horizontalArrangement = Arrangement.SpaceBetween) {
            HeaderCol("SHOT ON", meta.deviceName, fg, muted, fontFamily, w, Modifier.weight(1f))
            HeaderCol("LENS", meta.specsLine(), fg, muted, fontFamily, w, Modifier.weight(1f))
            HeaderCol("DATE", meta.dateDisplay, fg, muted, fontFamily, w, Modifier.weight(1f))
        }
        Text("+", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.035f).sp), color = fg, modifier = Modifier.align(Alignment.TopStart).padding(start = w * 0.012f))
        Text("+", style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.035f).sp), color = fg, modifier = Modifier.align(Alignment.TopEnd).padding(end = w * 0.012f))
    }
}

@Composable
private fun Sparkle(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        val k = r * 0.20f
        val path = Path().apply {
            moveTo(cx, cy - r); lineTo(cx + k, cy - k); lineTo(cx + r, cy); lineTo(cx + k, cy + k)
            lineTo(cx, cy + r); lineTo(cx - k, cy + k); lineTo(cx - r, cy); lineTo(cx - k, cy - k)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
private fun DesignerCol(label: String, value: String, fg: Color, fontFamily: FontFamily, w: Dp, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.019f).sp, letterSpacing = (w.value * 0.003f).sp),
            color = fg, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(w * 0.006f))
        Text(
            value.uppercase(),
            style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.020f).sp),
            color = fg, textAlign = TextAlign.Center, maxLines = 1
        )
    }
}

/**
 * Designer header (cream templates): sparkles in the top corners, the
 * centred SHOT ON / LENS / DATE columns, and the giant editable word
 * anchored to the header's bottom edge — the photo is drawn after this
 * and covers the word's lower half, exactly like the reference.
 */
@Composable
private fun DesignerHeader(state: EditorState, fg: Color, fontFamily: FontFamily, w: Dp, modifier: Modifier = Modifier) {
    val meta = state.effectiveMeta()
    Box(modifier) {
        Sparkle(
            Modifier.align(Alignment.TopStart).padding(start = w * 0.028f, top = w * 0.014f).size(w * 0.055f),
            fg
        )
        Sparkle(
            Modifier.align(Alignment.TopEnd).padding(end = w * 0.028f, top = w * 0.014f).size(w * 0.055f),
            fg
        )
        Row(
            Modifier.align(Alignment.TopCenter).padding(top = w * 0.088f).fillMaxWidth()
                .padding(horizontal = w * 0.015f)
        ) {
            DesignerCol("SHOT ON", meta.deviceName, fg, fontFamily, w, Modifier.weight(1f))
            DesignerCol(
                "LENS",
                listOfNotNull(
                    meta.apertureDisplay().takeIf { it.isNotBlank() },
                    meta.focalDisplayMm?.let { "${it}mm" },
                    meta.iso?.let { "ISO$it" },
                ).joinToString(" | "),
                fg, fontFamily, w, Modifier.weight(1f)
            )
            DesignerCol("DATE", meta.dateLongDisplay(), fg, fontFamily, w, Modifier.weight(1f))
        }
        val word = state.designerText.ifBlank { "Metacam" }
        val wordSp = (w.value * (0.92f / (0.60f * word.length.coerceAtLeast(1))))
            .coerceAtMost(w.value * 0.22f)
        Text(
            word,
            style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Black, fontSize = wordSp.sp),
            color = fg, maxLines = 1,
            modifier = Modifier.align(Alignment.BottomStart).offset(y = w * 0.055f)
                .padding(start = w * 0.008f)
        )
    }
}

@Composable
private fun HeaderCol(label: String, value: String, fg: Color, muted: Color, fontFamily: FontFamily, w: Dp, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (w.value * 0.019f).sp, letterSpacing = (w.value * 0.003f).sp), color = fg)
        AnimatedWatermarkText(text = value.ifBlank { "—" }, style = TextStyle(fontFamily = fontFamily, fontSize = (w.value * 0.019f).sp), color = muted)
    }
}

@Composable
private fun SprocketRow(color: Color, modifier: Modifier = Modifier) {
    Row(modifier.padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        repeat(14) {
            Box(Modifier.size(width = 14.dp, height = 9.dp).clip(RoundedCornerShape(2.dp)).background(color.copy(alpha = 0.28f)))
        }
    }
}

internal fun trimNum(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
