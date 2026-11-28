# Logos & brand detection

## How detection works

`ExifReader` pulls EXIF via AndroidX `ExifInterface`; `BrandDetector`
decides the brand in this order (first match wins):

1. **Model rules** — most specific. `ILCE-/ILCA-/DSC-/ZV-` → Sony,
   `EOS` → Canon, `X-T/X100/X-H/X-S/X-M/GFX` → Fujifilm, `SM-/Galaxy` →
   Samsung, `iPhone` → Apple, `Pixel` → Google, `FC` → DJI (drones),
   `HERO` → GoPro, `REDMI/POCO/MI ` → Xiaomi…
2. **Make rules** — `Canon, Nikon, Sony, Fujifilm, Leica, Panasonic/Lumix,
   Hasselblad, Olympus/OM System, Ricoh, Pentax, Sigma, DJI, GoPro,
   Insta360, Polaroid, Kodak, Apple, Samsung, Google, Xiaomi, Huawei,
   HONOR, OPPO, vivo, OnePlus, realme, Nothing, Motorola, ASUS, Nokia/HMD`.
3. **Model contains a Make keyword** — e.g. Model="Canon EOS R5", Make empty.

Confidence: HIGH when Make and Model agree (or Model rule + Make present),
MEDIUM for a single-source match, LOW for unknown. The editor banner shows
the reason ("Detected from EXIF Model: ILCE-6700"); picking a logo manually
sets `logoManuallyChosen` so later photos won't silently override the user,
and "Reset" re-arms detection.

Focal length prefers `FOCAL_LENGTH_IN_35MM_FILM`; shutter seconds are
formatted as fractions (`0.01 → 1/100s`); ISO, aperture, GPS and
`DATETIME_ORIGINAL` are read when present. Everything is editable after.

## The logo catalogue

39 typographic variants in `BrandRegistry.logos` — multiple per brand where
the inspo showed them (Leica script + red dot, Sony + α, Nikon black +
yellow badge, Lumix + G square, Xiaomi + mi square, Hasselblad + H…).

In the picker they sit on paper tiles so dark wordmarks stay legible; on
dark templates, near-black wordmarks are tinted white automatically.

## Trademark note (important)

The built-in logos are **styled text and simple shapes drawn in code** —
they are not official logo artwork, and this repo does not bundle any
brand's logo files. Camera/phone logos are trademarks of their owners.

To use official artwork (only with the rights to do so):

- **Per photo:** Editor → Logo → **+ Import logo**, pick the brand's
  transparent PNG/SVG-rendered PNG. It replaces the wordmark in the preview
  (exporter bitmap path is on the roadmap in `docs/TEMPLATES.md`).
- **Permanently:** add the asset under `app/src/main/assets/logos/<brand>.png`
  and load it in `BrandLogo` before the typographic path.

Also note the obvious: a MyMark watermark states what *you* choose to print
on the frame. Auto-detection reads the photo's real EXIF; if you relabel a
photo with another brand's mark, that's your editorial responsibility.

## Adding a brand

1. Add the brand to `BrandRegistry.brands` + at least one `LogoOption`.
2. Add Make/Model rules to `BrandDetector` (model prefixes first).
3. Add a row to `BrandDetectorTest` — CI runs it on every push.
   (`every brand has a default logo` test guards step 1.)
