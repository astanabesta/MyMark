# MyMark

**Fluid-motion camera watermark studio for Android.**

Pick a photo → MyMark reads its EXIF, detects the camera/phone brand, and
frames it in a watermark template (logo, device, focal length, aperture,
shutter, ISO, date, location, your signature). Edit anything — every change
animates fluidly. Export at 4000px to `Pictures/MyMark`.

Inspired by the MetaCam screenshots in the **MyMark** Drive inspo folder;
all layouts, code and wordmark renderings here are original.

## The one rule: fluid, never snappy

Every interaction uses the spring specs in
[`Motion.kt`](app/src/main/java/com/mymark/app/ui/theme/Motion.kt) —
screens glide, panels stretch, logos morph, watermark text *becomes* the
new text, buttons press softly to 97% with no ripple. There are no short
tweens, no snap specs, and no instant swaps anywhere. See
[`docs/MOTION.md`](docs/MOTION.md) before adding any animation.

## Features

- **EXIF auto-detection** — Make/Model → brand (30+ camera & phone brands:
  Leica, Canon, Nikon, Sony, Fujifilm, Lumix, Hasselblad, DJI, Apple,
  Samsung, Google, Xiaomi/Redmi/POCO, OPPO, vivo, OnePlus, Huawei, …),
  device name, focal (35mm-eq.), aperture, shutter, ISO, date/time, GPS.
  Always overridable in **Editor → Logo**. Full table:
  [`docs/LOGOS_AND_DETECTION.md`](docs/LOGOS_AND_DETECTION.md)
- **Logo picker** — multiple variants per brand (Leica script *and* red dot,
  Sony *and* α, Nikon black *and* yellow…) + import your own logo image.
  Built-ins are typographic renderings, not bundled trademark artwork.
- **15 templates** — Classic White/Black, Split Bar, Emerald Bottom,
  Pill Specs, Alpha Side Panel, Info Side Panel, Full Bleed, Magazine,
  Film Strip, Polaroid Calendar, Location Ticket, Frosted Bottom,
  Gradient Side, Mini Inset. Specs: [`docs/TEMPLATES.md`](docs/TEMPLATES.md)
- **Editor tabs** — Template · Logo · Social fit (Original/1:1/4:5/3:4/9:16/
  16:9/3:2, frame aspect *springs* between ratios) · Parameter · Time ·
  Location · Text (signature) · Font · Filter (B&W/Warm/Cool/Vivid/Fade)
- **Export** — same template spec rendered on `Canvas` at 4000px, JPG 90%,
  saved via MediaStore to `Pictures/MyMark`. No storage permission on
  Android 10+ (system Photo Picker everywhere).

## Build & release (GitHub Actions — no local APK builds needed)

The APK is built **only** in GitHub Actions.

**Every push to `main` / PR** ([`android-ci.yml`](.github/workflows/android-ci.yml)):
unit tests + a downloadable debug APK artifact.

**Release** ([`android-release.yml`](.github/workflows/android-release.yml)):

```bash
git tag v0.1.0
git push origin v0.1.0
```

→ builds `MyMark-v0.1.0.apk` and publishes it on **GitHub Releases**.
You can also run it manually (Actions → *Build & Release APK* → Run workflow).

### Signing (do this before your first public release)

Without secrets, CI signs with the debug key (installable, fine for tests).
For a stable production identity:

1. Create a keystore once, locally:
   `keytool -genkeypair -v -keystore mymark.jks -alias mymark -keyalg RSA -keysize 2048 -validity 10000`
2. Add repository secrets: `KEYSTORE_BASE64` (`base64 -w0 mymark.jks`),
   `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
3. Tag again — the workflow decodes the keystore and signs with it.
   **Back up the keystore + passwords; losing them ends updateability.**

## Run locally (optional, for development)

Android Studio (JDK 17) → open this folder → Run `app`.
CLI: `./gradlew :app:assembleDebug`

## Project map

```
app/src/main/java/com/mymark/app/
  MainActivity.kt            entry, share/open-with handling
  ui/MyMarkApp.kt            screen routing (fluid AnimatedContent)
  ui/theme/Motion.kt         THE motion system (springs, easings)
  ui/theme/FluidModifiers.kt fluidClickable, AnimatedWatermarkText
  ui/screens/                Home (gallery) · Editor · Create · Settings
  ui/components/             BrandLogo, WatermarkCanvas (live preview)
  data/brand/                brand/logo registry, BrandDetector, ExifReader
  data/template/             14 template specs (fraction geometry)
  editor/                    EditorState + EditorViewModel
  export/WatermarkExporter.kt full-res Canvas renderer (same spec)
docs/                        MOTION · TEMPLATES · LOGOS_AND_DETECTION
```

Stack: Kotlin · Jetpack Compose (Material 3) · ExifInterface · Coil ·
Coroutines/StateFlow. Min SDK 26, target SDK 35.
