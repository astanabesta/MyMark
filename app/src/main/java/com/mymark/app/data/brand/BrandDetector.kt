package com.mymark.app.data.brand

/**
 * Decides which brand a photo was taken with, from EXIF Make / Model.
 *
 * Rule order matters:
 *  1. Model prefixes are checked FIRST because they are the most specific
 *     (e.g. a Sony "ILCE-6700" might carry Make="Sony", but a Sigma lens on
 *     a Sony body can muddy Make; "ILCE-" is unambiguous).
 *  2. Make keywords.
 *  3. Model keywords.
 * The user can always override the result in the Logo editor tab.
 */
object BrandDetector {

    data class Result(
        val brandId: String,
        val deviceName: String,
        val confidence: DetectionConfidence,
        val reason: String,
    )

    /** Model-prefix rules: (prefix or keyword in model) -> brandId. */
    private val modelRules: List<Pair<String, String>> = listOf(
        "IPHONE" to BrandRegistry.APPLE,
        "PIXEL" to BrandRegistry.GOOGLE,
        "SM-" to BrandRegistry.SAMSUNG,          // Samsung model numbers, e.g. SM-S928B
        "GALAXY" to BrandRegistry.SAMSUNG,
        "ILCE" to BrandRegistry.SONY,            // Sony Alpha bodies
        "ILCA" to BrandRegistry.SONY,
        "DSC-" to BrandRegistry.SONY,
        "ZV-" to BrandRegistry.SONY,
        "EOS" to BrandRegistry.CANON,            // Canon EOS R5, EOS 5D…
        "POWERSHOT" to BrandRegistry.CANON,
        "NIKON" to BrandRegistry.NIKON,          // Nikon sometimes puts brand in Model
        "X-T" to BrandRegistry.FUJIFILM,
        "X100" to BrandRegistry.FUJIFILM,
        "X-H" to BrandRegistry.FUJIFILM,
        "X-S" to BrandRegistry.FUJIFILM,
        "X-M" to BrandRegistry.FUJIFILM,
        "GFX" to BrandRegistry.FUJIFILM,
        "LEICA" to BrandRegistry.LEICA,
        "HERO" to BrandRegistry.GOPRO,
        "FC" to BrandRegistry.DJI,               // DJI drone cameras, e.g. FC220
        "REDMI" to BrandRegistry.XIAOMI,
        "POCO" to BrandRegistry.XIAOMI,
        "MI " to BrandRegistry.XIAOMI,
    )

    /** Make-keyword rules, checked when no model prefix matched. */
    private val makeRules: List<Pair<String, String>> = listOf(
        "APPLE" to BrandRegistry.APPLE,
        "SAMSUNG" to BrandRegistry.SAMSUNG,
        "GOOGLE" to BrandRegistry.GOOGLE,
        "XIAOMI" to BrandRegistry.XIAOMI,
        "HUAWEI" to BrandRegistry.HUAWEI,
        "HONOR" to BrandRegistry.HONOR,
        "OPPO" to BrandRegistry.OPPO,
        "VIVO" to BrandRegistry.VIVO,
        "ONEPLUS" to BrandRegistry.ONEPLUS,
        "REALME" to BrandRegistry.REALME,
        "NOTHING" to BrandRegistry.NOTHING,
        "MOTOROLA" to BrandRegistry.MOTOROLA,
        "ASUS" to BrandRegistry.ASUS,
        "HMD" to BrandRegistry.NOKIA_HMD,
        "NOKIA" to BrandRegistry.NOKIA_HMD,
        "CANON" to BrandRegistry.CANON,
        "NIKON" to BrandRegistry.NIKON,
        "SONY" to BrandRegistry.SONY,
        "FUJIFILM" to BrandRegistry.FUJIFILM,
        "FUJI" to BrandRegistry.FUJIFILM,
        "LEICA" to BrandRegistry.LEICA,
        "PANASONIC" to BrandRegistry.PANASONIC,
        "LUMIX" to BrandRegistry.PANASONIC,
        "HASSELBLAD" to BrandRegistry.HASSELBLAD,
        "OLYMPUS" to BrandRegistry.OLYMPUS,
        "OM SYSTEM" to BrandRegistry.OLYMPUS,
        "RICOH" to BrandRegistry.RICOH_PENTAX,
        "PENTAX" to BrandRegistry.RICOH_PENTAX,
        "SIGMA" to BrandRegistry.SIGMA,
        "DJI" to BrandRegistry.DJI,
        "GOPRO" to BrandRegistry.GOPRO,
        "INSTA360" to BrandRegistry.INSTA360,
        "POLAROID" to BrandRegistry.POLAROID,
        "KODAK" to BrandRegistry.KODAK,
    )

    fun detect(makeRaw: String, modelRaw: String): Result {
        val make = makeRaw.trim()
        val model = modelRaw.trim()
        val makeUp = make.uppercase()
        val modelUp = model.uppercase()

        val device = cleanDeviceName(make, model)

        // 1. Model prefix / keyword
        for ((keyword, brandId) in modelRules) {
            if (modelUp.contains(keyword)) {
                val makeAgrees = makeRules.any { (mk, b) -> makeUp.contains(mk) && b == brandId }
                return Result(
                    brandId = brandId,
                    deviceName = device,
                    confidence = if (makeAgrees || make.isBlank()) DetectionConfidence.HIGH else DetectionConfidence.MEDIUM,
                    reason = "Detected from EXIF Model: $model"
                )
            }
        }
        // 2. Make keyword
        for ((keyword, brandId) in makeRules) {
            if (makeUp.contains(keyword)) {
                return Result(
                    brandId = brandId,
                    deviceName = device,
                    confidence = if (model.isNotBlank()) DetectionConfidence.HIGH else DetectionConfidence.MEDIUM,
                    reason = "Detected from EXIF Make: $make"
                )
            }
        }
        // 3. Model keyword against make rules (e.g. Model="Canon EOS R5", Make empty)
        for ((keyword, brandId) in makeRules) {
            if (modelUp.contains(keyword)) {
                return Result(
                    brandId = brandId,
                    deviceName = device,
                    confidence = DetectionConfidence.MEDIUM,
                    reason = "Detected from EXIF Model: $model"
                )
            }
        }
        return Result(
            brandId = BrandRegistry.UNKNOWN,
            deviceName = device,
            confidence = DetectionConfidence.LOW,
            reason = if (make.isBlank() && model.isBlank()) "No EXIF Make/Model — pick a logo manually"
            else "Unrecognised EXIF Make/Model: $make / $model"
        )
    }

    /**
     * "Canon" + "Canon EOS R5" -> "EOS R5"; "Xiaomi" + "Xiaomi 13" -> "Xiaomi 13" is kept
     * for phones (brand is part of the product name), camera bodies are trimmed.
     */
    fun cleanDeviceName(make: String, model: String): String {
        val m = model.trim()
        if (m.isBlank()) return make.trim().ifBlank { "Unknown device" }
        val mk = make.trim()
        val result = if (mk.isNotBlank() && m.startsWith(mk, ignoreCase = true)) {
            val stripped = m.substring(mk.length).trim()
            // Keep the brand in phone names ("Xiaomi 13"), drop it for "Canon EOS R5" style dupes
            if (stripped.isBlank()) m else if (m.uppercase().contains("EOS") || stripped.firstOrNull()?.isDigit() == false && stripped.length <= 3) stripped else m
        } else m
        return result.ifBlank { "Unknown device" }
    }
}
