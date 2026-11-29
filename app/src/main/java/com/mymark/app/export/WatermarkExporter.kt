package com.mymark.app.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.mymark.app.data.brand.LogoOption
import com.mymark.app.data.brand.WordmarkFont
import com.mymark.app.data.brand.deviceModelOnly
import com.mymark.app.data.brand.logoDrawableRes
import com.mymark.app.data.template.TemplateFamily
import com.mymark.app.data.template.TemplateLayout
import com.mymark.app.data.template.adaptiveGeometry
import com.mymark.app.data.template.WatermarkTemplate
import com.mymark.app.editor.AppSettings
import com.mymark.app.editor.EditorState
import com.mymark.app.editor.FilterChoice
import com.mymark.app.editor.FontChoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Renders a template to a full-resolution JPEG.
 *
 * Geometry comes from the same FractionRect spec as the Compose preview
 * (WatermarkCanvas), scaled to [outputMaxPx] on the long edge — matching the
 * reference app's "4000px · JPG 90% · Exif On" photo setting.
 */
object WatermarkExporter {

    /** Set at the start of every export; used to decode the real logo files. */
    @Volatile
    private var logoContext: Context? = null
    private val logoBitmapCache = mutableMapOf<Int, Bitmap>()

    private fun realLogoBitmap(state: EditorState): Bitmap? {
        // A user-imported custom logo wins, exactly as in the preview.
        val ctx = logoContext ?: return null
        state.customLogoUri?.let { uri ->
            try {
                ctx.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.let { return it }
                }
            } catch (e: Exception) { /* fall through to the brand logo */ }
        }
        val res = logoDrawableRes(state.logo) ?: return null
        return logoBitmapCache.getOrPut(res) {
            BitmapFactory.decodeResource(ctx.resources, res) ?: return null
        }
    }

    suspend fun export(
        context: Context,
        state: EditorState,
        settings: AppSettings = AppSettings(),
    ): Uri? = withContext(Dispatchers.IO) {
            val outputMaxPx = settings.exportMaxPx
            val photoUri = state.photoUri ?: return@withContext null
            val source = decodeOriented(context, photoUri) ?: return@withContext null
            val meta = state.effectiveMeta()
            val template = state.template
            logoContext = context.applicationContext
            // Same adaptive rule as the preview: "Original" keeps the photo's
            // own aspect (no crop, template grows around it); a Social-fit
            // ratio fixes the photo frame and cropOffset/cropZoom frame it.
            val naturalAspect = source.width.toFloat() / source.height
            val geometry = template.adaptiveGeometry(state.targetPhotoAspect(naturalAspect))
            val canvasAspect = geometry.canvasAspect

            val canvasW: Int
            val canvasH: Int
            if (canvasAspect >= 1f) {
                canvasW = outputMaxPx
                canvasH = (outputMaxPx / canvasAspect).roundToInt()
            } else {
                canvasH = outputMaxPx
                canvasW = (outputMaxPx * canvasAspect).roundToInt()
            }

            val out = Bitmap.createBitmap(canvasW, canvasH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(template.bgArgb.toInt())

            // Blurred-photo canvases: the whole canvas is the photo, blurred.
            if (template.family == TemplateFamily.BLURRED_CANVAS) {
                drawBlurredBackground(canvas, source, canvasW, canvasH, state.filter)
            }

            // Designer header goes UNDER the photo: the photo covers the
            // giant word's lower half, like the reference.
            if (template.family == TemplateFamily.DESIGNER) {
                drawDesignerHeader(canvas, state, geometry, canvasW, canvasH)
            }

            // --- Photo ---
            val pr = geometry.photoRect
            val photoRect = RectF(
                pr.left * canvasW, pr.top * canvasH,
                pr.right * canvasW, pr.bottom * canvasH
            )
            drawPhotoCropped(
                canvas, source, photoRect, template.photoCorner * canvasW, state.filter,
                state.cropOffsetX, state.cropOffsetY, state.cropZoom,
                topOnlyCorner = template.layout == TemplateLayout.LOCATION_TICKET
            )

            // --- Magazine header + title ---
            if (template.family == TemplateFamily.MAGAZINE) {
                drawMagazineHeader(canvas, state, canvasW, canvasH)
                val paint = textPaint(state.font, canvasW * 0.145f, template.fgArgb, bold = true)
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText(
                    state.magazineTitle.uppercase(), canvasW * 0.035f,
                    geometry.photoRect.top * canvasH + canvasW * 0.045f, paint
                )
            }

            if (template.family == TemplateFamily.FILM_STRIP) {
                drawSprockets(canvas, canvasW, canvasH * 0.018f, canvasH * 0.045f, template.fgArgb)
                drawSprockets(canvas, canvasW, canvasH * 0.935f, canvasH * 0.045f, template.fgArgb)
            }

            // --- Panel ---
            geometry.panelRect?.let { fr ->
                val fullPanel = RectF(fr.left * canvasW, fr.top * canvasH, fr.right * canvasW, fr.bottom * canvasH)
                // Mini Inset content lives only in the strip below the photo
                val panel = if (template.family == TemplateFamily.MINI_INSET) {
                    RectF(fullPanel.left, geometry.photoRect.bottom * canvasH, fullPanel.right, fullPanel.bottom)
                } else fullPanel
                if (template.panelArgb != 0L && template.family != TemplateFamily.MINI_INSET) {
                    canvas.drawRect(fullPanel, Paint().apply { color = template.panelArgb.toInt() })
                }
                when (template.family) {
                    TemplateFamily.CLASSIC_BOTTOM ->
                        drawCentered(canvas, state, panel, canvasW, meta.datedSpecsLine().takeIf { state.showTime } ?: meta.specsLine())

                    TemplateFamily.SPLIT_BOTTOM, TemplateFamily.FROSTED_BOTTOM ->
                        drawSplit(canvas, state, panel, canvasW)

                    TemplateFamily.EMERALD_BOTTOM -> drawEmerald(canvas, state, panel, canvasW)
                    TemplateFamily.PILL_BOTTOM -> drawPills(canvas, state, panel, canvasW, outline = false)
                    TemplateFamily.SIDE_PANEL_PILLS -> drawSidePills(canvas, state, panel, canvasW, outline = false)
                    TemplateFamily.SIDE_PANEL_INFO -> drawSideInfo(canvas, state, panel, canvasW)
                    TemplateFamily.FULL_BLEED_OVERLAY ->
                        drawCentered(canvas, state, panel, canvasW, if (state.showTime) meta.datedSpecsLine() else meta.specsLine(), onPhoto = true)

                    TemplateFamily.FILM_STRIP -> {
                        val p = textPaint(state.font, canvasW * 0.03f, template.fgArgb, bold = true)
                        p.textAlign = Paint.Align.CENTER
                        canvas.drawText(meta.deviceName.uppercase(), panel.centerX(), panel.centerY() + canvasW * 0.011f, p)
                    }

                    TemplateFamily.POLAROID_CALENDAR -> drawPolaroid(canvas, state, panel, canvasW)
                    TemplateFamily.LOCATION_TICKET -> drawTicket(canvas, state, panel, canvasW)
                    TemplateFamily.GRADIENT_SIDE -> drawSidePills(canvas, state, panel, canvasW, outline = true, onDark = true)
                    TemplateFamily.MINI_INSET ->
                        drawCentered(canvas, state, panel, canvasW, meta.specsLine(), compact = true)

                    TemplateFamily.MAGAZINE -> Unit

                    TemplateFamily.DESIGNER -> Unit // header drawn under the photo

                    TemplateFamily.TOP_HEADER ->
                        drawCentered(canvas, state, panel, canvasW, meta.specsLine())

                    TemplateFamily.BLURRED_CANVAS ->
                        if (template.layout == TemplateLayout.IPHONE_FROSTED) {
                            drawIPhonePanel(canvas, state, panel, canvasW)
                        } else {
                            drawCentered(canvas, state, panel, canvasW, meta.specsLine(), onPhoto = true)
                        }

                    TemplateFamily.QUOTE_POSTER ->
                        drawCentered(canvas, state, panel, canvasW, meta.specsLine(), onPhoto = true)
                }
            }

            saveJpeg(context, out, photoUri, settings)
        }

    // ------------------------------------------------------------------ save

    private fun saveJpeg(
        context: Context,
        bitmap: Bitmap,
        sourceUri: Uri,
        settings: AppSettings,
    ): Uri? {
        val name = "MyMark_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
        val quality = settings.jpegQuality.coerceIn(1, 100)
        val savedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/MyMark")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            uri?.also {
                context.contentResolver.openOutputStream(it)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                }
            }
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "MyMark")
            dir.mkdirs()
            val file = File(dir, name)
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it) }
            Uri.fromFile(file)
        }
        if (savedUri != null && settings.keepExifOnExport) {
            copyPhotoExif(context, sourceUri, savedUri)
        }
        return savedUri
    }

    /** Copies the source photo's capture EXIF into the exported JPEG. */
    private fun copyPhotoExif(context: Context, sourceUri: Uri, outputUri: Uri) {
        try {
            val tags = listOf(
                ExifInterface.TAG_MAKE,
                ExifInterface.TAG_MODEL,
                ExifInterface.TAG_DATETIME,
                ExifInterface.TAG_DATETIME_ORIGINAL,
                ExifInterface.TAG_DATETIME_DIGITIZED,
                ExifInterface.TAG_F_NUMBER,
                ExifInterface.TAG_EXPOSURE_TIME,
                ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
                ExifInterface.TAG_FOCAL_LENGTH,
                ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM,
                ExifInterface.TAG_GPS_LATITUDE,
                ExifInterface.TAG_GPS_LATITUDE_REF,
                ExifInterface.TAG_GPS_LONGITUDE,
                ExifInterface.TAG_GPS_LONGITUDE_REF,
                ExifInterface.TAG_GPS_ALTITUDE,
                ExifInterface.TAG_IMAGE_DESCRIPTION,
            )
            val values = mutableMapOf<String, String>()
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                val sourceExif = ExifInterface(stream)
                tags.forEach { tag -> sourceExif.getAttribute(tag)?.let { values[tag] = it } }
            }
            if (outputUri.scheme == "file") {
                val outputExif = ExifInterface(File(outputUri.path ?: return))
                values.forEach { (tag, value) -> outputExif.setAttribute(tag, value) }
                outputExif.setAttribute(ExifInterface.TAG_SOFTWARE, "MyMark")
                outputExif.saveAttributes()
            } else {
                context.contentResolver.openFileDescriptor(outputUri, "rw")?.use { descriptor ->
                    val outputExif = ExifInterface(descriptor.fileDescriptor)
                    values.forEach { (tag, value) -> outputExif.setAttribute(tag, value) }
                    outputExif.setAttribute(ExifInterface.TAG_SOFTWARE, "MyMark")
                    outputExif.saveAttributes()
                }
            }
        } catch (e: Exception) {
            // Export still succeeds if a provider refuses EXIF rewriting.
        }
    }

    // ------------------------------------------------------------------ photo

    private fun decodeOriented(context: Context, uri: Uri): Bitmap? {
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            ?: return null
        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }
        return if (matrix.isIdentity) raw
        else Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    }

    /**
     * Draws the photo into [dest] honouring the user's manual framing.
     * The crop window has the destination's aspect, is shrunk by [zoom],
     * and is positioned by [offsetX]/[offsetY] (-1..1, 0 = centre) — exactly
     * the drag/pinch framing from the preview. When dest has the photo's
     * own aspect and zoom is 1, the window is the whole photo: no crop.
     */
    private fun drawPhotoCropped(
        canvas: Canvas, photo: Bitmap, dest: RectF, cornerPx: Float, filter: FilterChoice,
        offsetX: Float = 0f, offsetY: Float = 0f, zoom: Float = 1f,
        topOnlyCorner: Boolean = false,
    ) {
        val destAspect = dest.width() / dest.height()
        val srcAspect = photo.width.toFloat() / photo.height
        var winW: Float
        var winH: Float
        if (srcAspect > destAspect) {
            winH = photo.height.toFloat(); winW = winH * destAspect
        } else {
            winW = photo.width.toFloat(); winH = winW / destAspect
        }
        val z = zoom.coerceIn(1f, 3f)
        winW /= z; winH /= z
        val maxLeft = photo.width - winW
        val maxTop = photo.height - winH
        val left = ((offsetX.coerceIn(-1f, 1f) + 1f) / 2f * maxLeft).toInt()
        val top = ((offsetY.coerceIn(-1f, 1f) + 1f) / 2f * maxTop).toInt()
        val src = Rect(left, top, (left + winW).toInt().coerceAtMost(photo.width), (top + winH).toInt().coerceAtMost(photo.height))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        filterColorMatrix(filter)?.let { paint.colorFilter = ColorMatrixColorFilter(it) }

        if (cornerPx > 0f) {
            val path = Path().apply {
                if (topOnlyCorner) {
                    addRoundRect(
                        dest,
                        floatArrayOf(cornerPx, cornerPx, cornerPx, cornerPx, 0f, 0f, 0f, 0f),
                        Path.Direction.CW
                    )
                } else {
                    addRoundRect(dest, cornerPx, cornerPx, Path.Direction.CW)
                }
            }
            canvas.save()
            canvas.clipPath(path)
            canvas.drawBitmap(photo, src, dest, paint)
            canvas.restore()
        } else {
            canvas.drawBitmap(photo, src, dest, paint)
        }
    }

    /** Whole photo, blurred, filling the canvas (downscale + upscale trick). */
    private fun drawBlurredBackground(canvas: Canvas, photo: Bitmap, canvasW: Int, canvasH: Int, filter: FilterChoice) {
        val small = Bitmap.createScaledBitmap(photo, (canvasW / 24).coerceAtLeast(2), (canvasH / 24).coerceAtLeast(2), true)
        val blurred = Bitmap.createScaledBitmap(small, canvasW, canvasH, true)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        filterColorMatrix(filter)?.let { paint.colorFilter = ColorMatrixColorFilter(it) }
        canvas.drawBitmap(blurred, 0f, 0f, paint)
    }

    private fun filterColorMatrix(filter: FilterChoice): ColorMatrix? = when (filter) {
        FilterChoice.NONE -> null
        FilterChoice.BW -> ColorMatrix().apply { setSaturation(0f) }
        FilterChoice.VIVID -> ColorMatrix().apply { setSaturation(1.45f) }
        FilterChoice.FADE -> ColorMatrix().apply { setSaturation(0.65f) }
        FilterChoice.WARM -> ColorMatrix(
            floatArrayOf(1.12f, 0f, 0f, 0f, 8f, 0f, 1.02f, 0f, 0f, 0f, 0f, 0f, 0.88f, 0f, -6f, 0f, 0f, 0f, 1f, 0f)
        )

        FilterChoice.COOL -> ColorMatrix(
            floatArrayOf(0.90f, 0f, 0f, 0f, -4f, 0f, 1.02f, 0f, 0f, 0f, 0f, 0f, 1.14f, 0f, 8f, 0f, 0f, 0f, 1f, 0f)
        )
    }

    // ------------------------------------------------------------------ text helpers

    private fun typefaceFor(font: FontChoice, bold: Boolean, italic: Boolean): Typeface {
        val family = when (font) {
            FontChoice.MISANS, FontChoice.BREEZE -> Typeface.SANS_SERIF
            FontChoice.SERIF -> Typeface.SERIF
            FontChoice.MONO -> Typeface.MONOSPACE
        }
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Typeface.create(family, style)
    }

    private fun textPaint(font: FontChoice, sizePx: Float, argb: Long, bold: Boolean = false, italic: Boolean = false): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = argb.toInt()
            textSize = sizePx
            typeface = typefaceFor(font, bold, italic)
        }

    // ------------------------------------------------------------------ logo

    /** Draws the logo centered at (cx, cy); returns the height used. */
    private fun drawLogo(canvas: Canvas, context: Context?, state: EditorState, cx: Float, cy: Float, heightPx: Float, onDark: Boolean) {
        // The brand's REAL logo artwork (downloaded official logo file, or
        // the user's imported logo) — same image as the preview.
        realLogoBitmap(state)?.let { bmp ->
            val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1)
            val drawW = heightPx * aspect
            val rect = RectF(cx - drawW / 2f, cy - heightPx / 2f, cx + drawW / 2f, cy + heightPx / 2f)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            if (onDark) {
                paint.colorFilter = android.graphics.PorterDuffColorFilter(
                    android.graphics.Color.WHITE, android.graphics.PorterDuff.Mode.SRC_IN
                )
            }
            canvas.drawBitmap(bmp, null, rect, paint)
            return
        }
        val logo: LogoOption = state.logo
        val color = if (onDark && logo.colorArgb == 0xFF111111L) 0xFFFFFFFFL else logo.colorArgb
        when (logo.kind.name) {
            "RED_DOT" -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = logo.badgeArgb.toInt() }
                canvas.drawCircle(cx, cy, heightPx / 2f, paint)
                val p = logoPaint(logo, heightPx * 0.34f, 0xFFFFFFFFL)
                p.textAlign = Paint.Align.CENTER
                canvas.drawText(logo.wordmark, cx, cy + heightPx * 0.12f, p)
            }

            "ACCENT_SQUARE" -> {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = logo.badgeArgb.toInt() }
                val rect = RectF(cx - heightPx / 2f, cy - heightPx / 2f, cx + heightPx / 2f, cy + heightPx / 2f)
                canvas.drawRoundRect(rect, heightPx * 0.28f, heightPx * 0.28f, paint)
                val p = logoPaint(logo, heightPx * 0.52f, 0xFFFFFFFFL)
                p.textAlign = Paint.Align.CENTER
                canvas.drawText(logo.wordmark, cx, cy + heightPx * 0.18f, p)
            }

            "BADGE" -> {
                val p = logoPaint(logo, heightPx * 0.9f, color)
                val wText = p.measureText(logo.wordmark)
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = logo.badgeArgb.toInt() }
                val rect = RectF(cx - wText / 2f - heightPx * 0.35f, cy - heightPx * 0.65f, cx + wText / 2f + heightPx * 0.35f, cy + heightPx * 0.65f)
                canvas.drawRoundRect(rect, heightPx * 0.12f, heightPx * 0.12f, bg)
                p.textAlign = Paint.Align.CENTER
                canvas.drawText(logo.wordmark, cx, cy + heightPx * 0.32f, p)
            }

            else -> {
                val wordmark = logo.wordmark.ifBlank {
                    if (logo.brandId == "apple") "Apple" else return
                }
                val p = logoPaint(logo, heightPx * 0.95f, color)
                p.textAlign = Paint.Align.CENTER
                canvas.drawText(wordmark, cx, cy + heightPx * 0.34f, p)
            }
        }
    }

    private fun logoPaint(logo: LogoOption, sizePx: Float, argb: Long): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = argb.toInt()
        textSize = sizePx
        val family = when (logo.font) {
            WordmarkFont.CURSIVE -> Typeface.create("cursive", Typeface.NORMAL)
            WordmarkFont.SERIF -> Typeface.SERIF
            WordmarkFont.SANS -> Typeface.SANS_SERIF
            WordmarkFont.MONO -> Typeface.MONOSPACE
        }
        val style = when {
            logo.bold && logo.italic -> Typeface.BOLD_ITALIC
            logo.bold -> Typeface.BOLD
            logo.italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        typeface = Typeface.create(family, style)
        letterSpacing = logo.letterSpacingEm
    }

    // ------------------------------------------------------------------ families

    private fun drawCentered(canvas: Canvas, state: EditorState, panel: RectF, w: Int, specs: String, onPhoto: Boolean = false, compact: Boolean = false) {
        val template: WatermarkTemplate = state.template
        val fg = if (onPhoto) 0xFFFFFFFFL else template.fgArgb
        val muted = if (onPhoto) 0xFFE8E8E8L else template.mutedArgb
        drawLogo(canvas, null, state, panel.centerX(), panel.centerY() - panel.height() * 0.18f, w * if (compact) 0.045f else 0.062f, onPhoto)
        val p = textPaint(state.font, w * 0.028f, muted)
        p.textAlign = Paint.Align.CENTER
        canvas.drawText(specs, panel.centerX(), panel.centerY() + panel.height() * 0.22f, p)
        if (state.signature.isNotBlank() && !compact) {
            val s = textPaint(state.font, w * 0.024f, muted)
            s.textAlign = Paint.Align.CENTER
            canvas.drawText("© ${state.signature}", panel.centerX(), panel.centerY() + panel.height() * 0.42f, s)
        }
        @Suppress("UNUSED_VARIABLE") val unused = fg
    }

    private fun drawSplit(canvas: Canvas, state: EditorState, panel: RectF, w: Int) {
        val meta = state.effectiveMeta()
        val template = state.template
        val cy = panel.centerY()
        val left = textPaint(state.font, w * 0.032f, template.fgArgb, bold = true)
        left.textAlign = Paint.Align.LEFT
        canvas.drawText(meta.deviceName, panel.left + w * 0.035f, cy, left)
        val by = textPaint(state.font, w * 0.024f, template.mutedArgb)
        by.textAlign = Paint.Align.LEFT
        if (state.signature.isNotBlank()) canvas.drawText("by ${state.signature}", panel.left + w * 0.035f, cy + w * 0.038f, by)

        drawLogo(canvas, null, state, panel.centerX(), cy, w * 0.055f, false)

        val right = textPaint(state.font, w * 0.028f, template.fgArgb, bold = true)
        right.textAlign = Paint.Align.RIGHT
        canvas.drawText(meta.specsLine(), panel.right - w * 0.035f, cy, right)
        if (state.showTime && meta.dateTimeDisplay.isNotBlank()) {
            val d = textPaint(state.font, w * 0.023f, template.mutedArgb)
            d.textAlign = Paint.Align.RIGHT
            canvas.drawText(meta.dateTimeDisplay, panel.right - w * 0.035f, cy + w * 0.036f, d)
        }
    }

    private fun drawEmerald(canvas: Canvas, state: EditorState, panel: RectF, w: Int) {
        val meta = state.effectiveMeta()
        drawLogo(canvas, null, state, panel.left + w * 0.055f, panel.centerY(), w * 0.06f, true)
        val name = textPaint(state.font, w * 0.031f, 0xFFFFFFFFL, bold = true)
        canvas.drawText(deviceModelOnly(meta.deviceName, state.logo), panel.left + w * 0.11f, panel.centerY() - w * 0.006f, name)
        val specs = textPaint(state.font, w * 0.024f, 0xFFCDE8DAL)
        canvas.drawText(meta.specsLine(), panel.left + w * 0.11f, panel.centerY() + w * 0.032f, specs)
    }

    private fun drawPill(canvas: Canvas, cx: Float, cy: Float, value: String, unit: String, state: EditorState, w: Int, fg: Long, muted: Long, outline: Boolean) {
        val vp = textPaint(state.font, w * 0.028f, fg, bold = true)
        vp.textAlign = Paint.Align.CENTER
        val up = textPaint(state.font, w * 0.02f, muted)
        up.textAlign = Paint.Align.CENTER
        val textW = maxOf(vp.measureText(value), up.measureText(unit))
        val rect = RectF(cx - textW / 2f - w * 0.028f, cy - w * 0.032f, cx + textW / 2f + w * 0.028f, cy + w * 0.032f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG)
        if (outline) {
            bg.style = Paint.Style.STROKE
            bg.strokeWidth = w * 0.0015f
            bg.color = fg.toInt()
        } else {
            bg.color = (muted and 0x00FFFFFFL or 0x24000000L).toInt()
        }
        canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, bg)
        canvas.drawText(value, cx, cy + w * 0.002f, vp)
        if (unit.isNotBlank()) canvas.drawText(unit, cx, cy + w * 0.024f, up)
    }

    private fun drawPills(canvas: Canvas, state: EditorState, panel: RectF, w: Int, outline: Boolean) {
        val meta = state.effectiveMeta()
        val template = state.template
        drawLogo(canvas, null, state, panel.centerX(), panel.top + panel.height() * 0.3f, w * 0.045f, false)
        val values = listOf(
            (meta.focalDisplayMm?.toString() ?: "—") to "mm",
            trimNum(meta.aperture) to "F",
            meta.shutterDisplay().removeSuffix("s").ifBlank { "—" } to "S",
            (meta.iso?.toString() ?: "—") to "ISO",
        )
        val cy = panel.top + panel.height() * 0.72f
        values.forEachIndexed { i, (v, u) ->
            drawPill(canvas, panel.left + panel.width() * (0.2f + i * 0.2f), cy, v, u, state, w, template.fgArgb, template.mutedArgb, outline)
        }
    }

    private fun drawSidePills(canvas: Canvas, state: EditorState, panel: RectF, w: Int, outline: Boolean, onDark: Boolean = false) {
        val meta = state.effectiveMeta()
        val template = state.template
        val fg = if (onDark) 0xFFFFFFFFL else template.fgArgb
        val muted = if (onDark) 0xFFFFEFC2L else template.mutedArgb
        val values = listOf(
            (meta.focalDisplayMm?.toString() ?: "—") to "mm",
            trimNum(meta.aperture) to "F",
            meta.shutterDisplay().removeSuffix("s").ifBlank { "—" } to "S",
            (meta.iso?.toString() ?: "—") to "ISO",
        )
        var cy = panel.top + panel.height() * 0.22f
        values.forEach { (v, u) ->
            drawPill(canvas, panel.centerX(), cy, v, u, state, w, fg, muted, outline)
            cy += panel.height() * 0.13f
        }
        val name = textPaint(state.font, w * 0.024f, fg, bold = true)
        name.textAlign = Paint.Align.CENTER
        canvas.drawText(deviceModelOnly(meta.deviceName, state.logo), panel.centerX(), cy + panel.height() * 0.05f, name)
        drawLogo(canvas, null, state, panel.centerX(), cy + panel.height() * 0.14f, w * 0.045f, onDark)
    }

    private fun drawSideInfo(canvas: Canvas, state: EditorState, panel: RectF, w: Int) {
        val meta = state.effectiveMeta()
        val template = state.template
        val rows = listOf(
            "TakenAt" to meta.dateDisplay,
            "Focal" to (meta.focalDisplayMm?.let { "${it}mm" } ?: "—"),
            "Aperture" to meta.apertureDisplay().ifBlank { "—" },
            "Shutter" to meta.shutterDisplay().ifBlank { "—" },
            "ISO" to (meta.iso?.let { "ISO$it" } ?: "—"),
            "PhotoBy" to state.signature.ifBlank { "—" },
            "ShotOn" to meta.deviceName,
        )
        var y = panel.top + panel.height() * 0.24f
        rows.forEach { (label, value) ->
            val lp = textPaint(state.font, w * 0.022f, template.mutedArgb)
            canvas.drawText(label, panel.left + w * 0.02f, y, lp)
            val vp = textPaint(state.font, w * 0.024f, template.fgArgb, bold = true)
            vp.textAlign = Paint.Align.RIGHT
            canvas.drawText(value, panel.right - w * 0.02f, y, vp)
            y += panel.height() * 0.075f
        }
        drawLogo(canvas, null, state, panel.centerX(), y + panel.height() * 0.04f, w * 0.04f, false)
    }

    private fun drawPolaroid(canvas: Canvas, state: EditorState, panel: RectF, w: Int) {
        val meta = state.effectiveMeta()
        val template = state.template
        val sig = textPaint(state.font, w * 0.03f, template.fgArgb, bold = true)
        canvas.drawText(state.signature.ifBlank { "MyMark" }, panel.left + w * 0.035f, panel.centerY() - w * 0.01f, sig)
        drawLogo(canvas, null, state, panel.left + w * 0.09f, panel.centerY() + panel.height() * 0.28f, w * 0.035f, false)
        // calendar block
        val day = meta.dateDisplay.take(2).ifBlank { "11" }
        val year = meta.dateDisplay.takeLast(4).ifBlank { "2026" }
        val block = RectF(panel.right - w * 0.19f, panel.top + panel.height() * 0.18f, panel.right - w * 0.035f, panel.bottom - panel.height() * 0.18f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5A7247.toInt() }
        canvas.drawRoundRect(block, w * 0.012f, w * 0.012f, bg)
        val yp = textPaint(state.font, w * 0.02f, 0xFFFFFFFFL)
        yp.textAlign = Paint.Align.CENTER
        canvas.drawText(year, block.centerX(), block.top + block.height() * 0.3f, yp)
        val dp = textPaint(state.font, w * 0.05f, 0xFFFFFFFFL, bold = true)
        dp.textAlign = Paint.Align.CENTER
        canvas.drawText(day, block.centerX(), block.top + block.height() * 0.78f, dp)
    }

    private fun drawTicket(canvas: Canvas, state: EditorState, panel: RectF, w: Int) {
        val meta = state.effectiveMeta()
        val template = state.template
        // Perforation dashes on the photo/stub junction.
        val dashPaint = Paint().apply { color = template.mutedArgb.toInt(); strokeWidth = w * 0.0022f }
        var x = panel.left
        while (x < panel.right) {
            canvas.drawLine(x, panel.top, (x + w * 0.011f).coerceAtMost(panel.right), panel.top, dashPaint)
            x += w * 0.02f
        }
        val name = textPaint(state.font, w * 0.030f, template.fgArgb, bold = true)
        canvas.drawText(meta.deviceName, panel.left + w * 0.035f, panel.top + panel.height() * 0.30f, name)
        val dt = textPaint(state.font, w * 0.020f, template.mutedArgb)
        canvas.drawText(meta.dateTimeDisplay, panel.left + w * 0.035f, panel.top + panel.height() * 0.44f, dt)
        val sp = textPaint(state.font, w * 0.020f, template.fgArgb)
        canvas.drawText(meta.specsLine(), panel.left + w * 0.035f, panel.top + panel.height() * 0.78f, sp)
        drawBarcode(
            canvas,
            RectF(panel.left + w * 0.035f, panel.top + panel.height() * 0.83f, panel.left + w * 0.255f, panel.top + panel.height() * 0.945f),
            template.fgArgb
        )
        // Notches: canvas-coloured semicircles cut into the perforation
        // sides and the stub's bottom corners.
        val notch = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = template.bgArgb.toInt() }
        val r = w * 0.020f
        canvas.drawCircle(panel.left, panel.top, r, notch)
        canvas.drawCircle(panel.right, panel.top, r, notch)
        canvas.drawCircle(panel.left, panel.bottom, r, notch)
        canvas.drawCircle(panel.right, panel.bottom, r, notch)
    }

    /** Designer header: sparkles, SHOT ON / LENS / DATE columns, giant word. */
    private fun drawDesignerHeader(
        canvas: Canvas, state: EditorState,
        geometry: com.mymark.app.data.template.AdaptiveGeometry, w: Int, h: Int,
    ) {
        val meta = state.effectiveMeta()
        val template = state.template
        val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = template.fgArgb.toInt() }
        fun sparkle(cx: Float, cy: Float, r: Float) {
            val k = r * 0.20f
            val path = Path().apply {
                moveTo(cx, cy - r); lineTo(cx + k, cy - k); lineTo(cx + r, cy); lineTo(cx + k, cy + k)
                lineTo(cx, cy + r); lineTo(cx - k, cy + k); lineTo(cx - r, cy); lineTo(cx - k, cy - k)
                close()
            }
            canvas.drawPath(path, fg)
        }
        sparkle(w * 0.055f, w * 0.042f, w * 0.0275f)
        sparkle(w * 0.945f, w * 0.042f, w * 0.0275f)

        val colW = w / 3f
        fun col(index: Int, label: String, value: String) {
            val cx = colW * index + colW / 2f
            val lp = textPaint(state.font, w * 0.019f, template.fgArgb, bold = true)
            lp.textAlign = Paint.Align.CENTER
            canvas.drawText(label, cx, w * 0.118f, lp)
            val vp = textPaint(state.font, w * 0.020f, template.fgArgb)
            vp.textAlign = Paint.Align.CENTER
            canvas.drawText(value.uppercase(), cx, w * 0.152f, vp)
        }
        col(0, "SHOT ON", meta.deviceName)
        col(
            1, "LENS",
            listOfNotNull(
                meta.apertureDisplay().takeIf { it.isNotBlank() },
                meta.focalDisplayMm?.let { "${it}mm" },
                meta.iso?.let { "ISO$it" },
            ).joinToString(" | ")
        )
        col(2, "DATE", meta.dateLongDisplay())

        // Giant word behind the photo's top edge.
        val word = state.designerText.ifBlank { "Metacam" }
        val paint = textPaint(state.font, 100f, template.fgArgb, bold = true)
        val scale = (w * 0.92f) / paint.measureText(word).coerceAtLeast(1f)
        paint.textSize = (100f * scale).coerceAtMost(w * 0.22f)
        val photoTop = geometry.photoRect.top * h
        canvas.drawText(word, w * 0.028f, photoTop + paint.textSize * 0.30f, paint)
    }

    /** iPhone frosted panel: logo + device row and the outlined spec pill. */
    private fun drawIPhonePanel(canvas: Canvas, state: EditorState, panel: RectF, w: Int) {
        val meta = state.effectiveMeta()
        val cy = panel.top + panel.height() * 0.30f
        val namePaint = textPaint(state.font, w * 0.032f, 0xFFFFFFFFL, bold = true)
        val nameW = namePaint.measureText(meta.deviceName)
        val logoBmp = realLogoBitmap(state)
        val logoH = w * 0.040f
        val logoW = if (logoBmp != null) logoH * logoBmp.width / logoBmp.height.coerceAtLeast(1) else 0f
        val gap = if (logoBmp != null) w * 0.012f else 0f
        val totalW = logoW + gap + nameW
        var x = panel.centerX() - totalW / 2f
        if (logoBmp != null) {
            drawLogo(canvas, null, state, x + logoW / 2f, cy, logoH, onDark = true)
            x += logoW + gap
        }
        canvas.drawText(meta.deviceName, x, cy + w * 0.011f, namePaint)

        val segments = listOfNotNull(
            meta.focalDisplayMm?.let { "${it}mm" },
            meta.apertureDisplay().takeIf { it.isNotBlank() },
            meta.shutterDisplay().takeIf { it.isNotBlank() },
            meta.iso?.let { "ISO$it" },
        )
        if (segments.isNotEmpty()) {
            val specPaint = textPaint(state.font, w * 0.024f, 0xFFFFFFFFL)
            val text = segments.joinToString("   |   ")
            val textW = specPaint.measureText(text)
            val pillH = w * 0.052f
            val pillTop = cy + w * 0.038f
            val rect = RectF(
                panel.centerX() - textW / 2f - w * 0.035f, pillTop,
                panel.centerX() + textW / 2f + w * 0.035f, pillTop + pillH
            )
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * 0.0012f
                color = 0xBFFFFFFF.toInt()
            }
            canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, stroke)
            specPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(text, panel.centerX(), pillTop + pillH * 0.68f, specPaint)
        }
    }

    private fun drawBarcode(canvas: Canvas, rect: RectF, argb: Long) {
        val paint = Paint().apply { color = argb.toInt() }
        val pattern = intArrayOf(2, 1, 3, 1, 1, 2, 1, 4, 1, 1, 2, 2, 1, 3, 1, 1, 2, 1, 1, 2, 3, 1)
        var x = rect.left
        var i = 0
        while (x < rect.right) {
            val barW = pattern[i % pattern.size] * rect.width() / 72f
            if (i % 2 == 0) canvas.drawRect(x, rect.top, x + barW, rect.bottom, paint)
            x += barW + rect.width() / 90f
            i++
        }
    }

    private fun drawSprockets(canvas: Canvas, w: Int, topY: Float, heightPx: Float, argb: Long) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (argb and 0x00FFFFFFL or 0x47000000L).toInt() }
        val holeW = w * 0.026f
        val gap = (w - 14 * holeW) / 15f
        var x = gap
        repeat(14) {
            canvas.drawRoundRect(RectF(x, topY, x + holeW, topY + heightPx * 0.55f), 4f, 4f, paint)
            x += holeW + gap
        }
    }

    private fun drawMagazineHeader(canvas: Canvas, state: EditorState, w: Int, h: Int) {
        val meta = state.effectiveMeta()
        val template = state.template
        val cols = listOf(
            "SHOT ON" to meta.deviceName,
            "LENS" to meta.specsLine(),
            "DATE" to meta.dateDisplay,
        )
        cols.forEachIndexed { i, (label, value) ->
            val x = w * 0.04f + i * (w * 0.32f)
            val lp = textPaint(state.font, w * 0.02f, template.fgArgb, bold = true)
            canvas.drawText(label, x, h * 0.055f, lp)
            val vp = textPaint(state.font, w * 0.02f, template.mutedArgb)
            canvas.drawText(value.ifBlank { "—" }, x, h * 0.085f, vp)
        }
    }

    private fun trimNum(v: Double?): String = when {
        v == null -> "—"
        v % 1.0 == 0.0 -> v.toInt().toString()
        else -> String.format(Locale.US, "%.1f", v)
    }
}
