package com.mymark.app.data.brand

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

/** Reads EXIF from a picked photo Uri and runs brand detection. */
object ExifReader {

    fun read(context: Context, uri: Uri): PhotoMeta {
        return try {
            val meta = context.contentResolver.openInputStream(uri)?.use { stream ->
                parse(ExifInterface(stream))
            } ?: return PhotoMeta(detectionReason = "Could not open photo")
            if (meta.imageWidth > 0 && meta.imageHeight > 0) return meta
            // Many photos carry no EXIF pixel dimensions — decode the real
            // bounds so the template can adapt to the photo's true ratio
            // instead of falling back to a guessed 4:3 (which cropped it).
            val bounds = decodeBounds(context, uri) ?: return meta
            val rotated = metaOrientationSwapsAxes(context, uri)
            meta.copy(
                imageWidth = if (rotated) bounds.second else bounds.first,
                imageHeight = if (rotated) bounds.first else bounds.second
            )
        } catch (e: Exception) {
            PhotoMeta(detectionReason = "No readable EXIF (${e.javaClass.simpleName})")
        }
    }

    private fun decodeBounds(context: Context, uri: Uri): Pair<Int, Int>? = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeStream(stream, null, opts)
            if (opts.outWidth > 0 && opts.outHeight > 0) opts.outWidth to opts.outHeight else null
        }
    } catch (e: Exception) {
        null
    }

    private fun metaOrientationSwapsAxes(context: Context, uri: Uri): Boolean = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val o = ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )
            o == ExifInterface.ORIENTATION_ROTATE_90 || o == ExifInterface.ORIENTATION_ROTATE_270 ||
                o == ExifInterface.ORIENTATION_TRANSPOSE || o == ExifInterface.ORIENTATION_TRANSVERSE
        } ?: false
    } catch (e: Exception) {
        false
    }

    fun read(file: File): PhotoMeta = try {
        parse(ExifInterface(file))
    } catch (e: Exception) {
        PhotoMeta(detectionReason = "No readable EXIF (${e.javaClass.simpleName})")
    }

    internal fun parse(exif: ExifInterface): PhotoMeta {
        val make = exif.getAttribute(ExifInterface.TAG_MAKE).orEmpty()
        val model = exif.getAttribute(ExifInterface.TAG_MODEL).orEmpty()
        val detected = BrandDetector.detect(make, model)

        val latLong = FloatArray(2)
        val hasGps = try { exif.getLatLong(latLong) } catch (e: Exception) { false }

        val rawDate = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
        val (dateDisplay, dateTimeDisplay) = formatDates(rawDate)

        return PhotoMeta(
            make = make.trim(),
            model = model.trim(),
            deviceName = detected.deviceName,
            brandId = detected.brandId,
            detectionConfidence = detected.confidence,
            detectionReason = detected.reason,
            focalLengthMm = exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, 0.0).takeIf { it > 0 },
            focalLength35mm = exif.getAttributeInt(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, 0).takeIf { it > 0 },
            aperture = exif.getAttributeDouble(ExifInterface.TAG_F_NUMBER, 0.0).takeIf { it > 0 }
                ?: exif.getAttributeDouble(ExifInterface.TAG_APERTURE_VALUE, 0.0).takeIf { it > 0 },
            shutterSeconds = exif.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, 0.0).takeIf { it > 0 },
            iso = exif.getAttributeInt(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, 0).takeIf { it > 0 },
            dateDisplay = dateDisplay,
            dateTimeDisplay = dateTimeDisplay,
            latitude = if (hasGps) latLong[0].toDouble() else null,
            longitude = if (hasGps) latLong[1].toDouble() else null,
            imageWidth = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0),
            imageHeight = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0),
        )
    }

    /** EXIF "2026:11:28 15:48:10" -> ("28.11.2026", "2026.11.28 15:48") */
    internal fun formatDates(raw: String?): Pair<String, String> {
        if (raw.isNullOrBlank()) return "" to ""
        return try {
            val parsed = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).parse(raw.trim())
                ?: return "" to ""
            val date = SimpleDateFormat("dd.MM.yyyy", Locale.US).format(parsed)
            val dateTime = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.US).format(parsed)
            date to dateTime
        } catch (e: Exception) {
            "" to ""
        }
    }
}
