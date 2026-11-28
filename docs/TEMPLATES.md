# Templates

Templates are **layouts, not images**. Each entry in
`data/template/WatermarkTemplate.kt` is fraction geometry
(`photoRect`, `panelRect`, colours, corner) interpreted twice:

- `ui/components/WatermarkCanvas.kt` — live Compose preview
- `export/WatermarkExporter.kt` — full-res Android `Canvas` renderer

Keep them in sync: change geometry once (the registry), render paths both
consume the same fractions and the same `EditorState.effectiveMeta()`.

## Catalogue (from the MyMark inspo gallery)

| # | Id | Name | Inspo source | Family behaviour |
|---|---|---|---|---|
| 1 | `classic_white` | Classic White | Leica editor screenshots 1–8 | white frame, centered logo, dated specs, © line |
| 2 | `classic_black` | Classic Black | dark variant of the above | same, black frame |
| 3 | `split_bar` | Split Bar | Leica Q2 / Xiaomi 13 cards | device+by left · logo center · specs+datetime right |
| 4 | `emerald_bottom` | Emerald Bottom | Oppo Find X9 Pro Hasselblad cards | solid green bar, logo + device/specs left |
| 5 | `pill_bottom` | Pill Specs | Canon EOS R5 pills card | centered logo, 4 spec pills (mm/F/S/ISO) |
| 6 | `side_pills` | Alpha Side Panel | Sony ILCE-6700 card | right panel, vertical spec pills, device+α at base |
| 7 | `side_info` | Info Side Panel | Fujifilm X-M5 card | right panel info rows TakenAt…ShotOn + FUJIFILM |
| 8 | `full_bleed` | Full Bleed | DJI night-city card | no frame, centered mark overlaid on photo |
| 9 | `magazine` | Magazine | GOLDEN / BLOOM posters | cream header (SHOT ON/LENS/DATE), giant editable title |
| 10 | `film_strip` | Film Strip | Fujifilm X-T4 film card | black sprocket border, device in bottom strip |
| 11 | `polaroid_calendar` | Polaroid Calendar | Polaroid bird card | author+quote left, green calendar block (year/day) |
| 12 | `location_ticket` | Location Ticket | Rio ticket card | dashed perforation, location, datetime, barcode |
| 13 | `frosted_bottom` | Frosted Bottom | Leica Q2 frosted card | white glass strip, split-bar content over photo |
| 14 | `gradient_side` | Gradient Side | Canon kingfisher card | side panel with outlined pills on brand colour |
| 15* | `mini_inset` | Mini Inset | Xiaomi branch polaroid card | solid sage canvas, small polaroid inset + specs |

## Data bound into every template

`deviceName, specsLine (focal/aperture/shutter/ISO), dateDisplay,
dateTimeDisplay, locationName, lat/long, signature, logo, font, filter` —
all from EXIF + editor overrides. Missing EXIF parts are omitted from the
specs line, never printed as "null".

## Editor controls (from inspo screenshots 1–8)

Template · Logo · Social fit (Original/1:1/4:5/3:4/9:16/16:9/3:2) ·
Parameter (aperture/shutter/ISO/focal, seeded from EXIF) · Time (toggle +
editable + set-to-now) · Location (name/lat/long, EXIF GPS) · Text
(signature, magazine title) · Font (MiSans/BreezeSans/Serif/Mono + import
slot) · Filter (None/B&W/Warm/Cool/Vivid/Fade, ColorMatrix in preview,
ColorMatrixColorFilter in export).

## Roadmap

- Custom frame builder (Create → New frame): drag elements on the canvas,
  save as a user `WatermarkTemplate` JSON.
- True blurred-glass frosted panel in export (preview uses translucent white).
- Custom logo in exporter: decode `customLogoUri` bitmap in `drawLogo`
  (preview already honours it).
- Per-template text colour overrides + logo size/position sliders —
  all animated through `MyMarkMotion`, obviously.
