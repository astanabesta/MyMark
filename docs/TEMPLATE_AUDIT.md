# Template audit — MyMark inspo screenshots

Method: the 7 gallery screenshots (MetaCam Grid, 2026‑11‑28 21:31–21:32) were
cropped into enlarged slices and read card-by-card, de-duplicated across
scroll overlaps. The editor screenshots (21:30–21:31) add 1 more template.
**Total: 37 distinct templates.** The previous build distilled these into
15 generic families — that was wrong; below is the 1:1 list implemented in
`TemplateRegistry` (order = first appearance).

| # | Id | Seen as | Defining layout (must not be merged away) |
|---|---|---|---|
| 1 | `classic_script_editor` | Leica editor, B&W portrait | white frame, red script logo centered, `date \| specs`, © line |
| 2 | `emerald_h_split` | Christmas tree, Oppo | green bottom bar: H \| device+date / specs, mascot right |
| 3 | `emerald_framed_stack` | Snow globes, Oppo | thick green frame around photo, device/specs/date stacked left in foot |
| 4 | `leica_q2_split` | B&W shadow street | white foot: device+by left, red dot center, specs+datetime right |
| 5 | `vintage_cream_signature` | Amsterdam cyclists | cream border, "Photo by …" script inside photo bottom-right |
| 6 | `samsung_blue_rounded` | Hot-air balloon | photo rounded on blue gradient, device left / SAMSUNG+specs right |
| 7 | `huawei_dark_gradient` | Pagoda | dark blurred foot: red mark left, "Shot on …" + specs right-aligned |
| 8 | `hasselblad_top_white` | Lighthouse | brand centered on TOP, photo mid, device + `FL/Aperture/Shutter/ISO` labeled row below |
| 9 | `oppo_side_gradient` | Grebe in reeds | photo left, olive gradient right rail: H, device, specs, author |
| 10 | `sony_side_pills` | Mosque | white right rail, 4 vertical spec pills, device + α at base |
| 11 | `canon_pill_bottom` | Yellow flower | foot: device+Canon, pills in order shutter/ISO/mm/f with tiny labels under |
| 12 | `canon_centered_location` | Sydney pool | Canon centered, date\|specs, **location line**, © author |
| 13 | `dji_fullbleed_center` | Night skyline | full bleed, dji+model centered on photo bottom, specs below |
| 14 | `canon_gradient_side` | Kingfisher | blurred/olive right rail: Canon top, device, outlined pills unit-in-pill value-out |
| 15 | `leica_dot_xiaomi_split` | Snow mountains | red dot left, device+specs, **big 23mm**, by+date right |
| 16 | `iphone_frosted_card` | Station (blur bg) | photo card floating on blurred photo bg,  device center, oval outline specs pill |
| 17 | `dji_top_location` | Coffee cup | white border, dji TOP-center, location italic + specs bold bottom-center on photo |
| 18 | `polaroid_calendar` | Red-headed bird | quote+author left, Polaroid w/ rainbow, calendar block 2026/11/July right |
| 19 | `magazine_golden` | Dandelion sunset | cream masthead SHOT ON/LENS/DATE + `+` marks, GOLDEN in pink gradient over photo |
| 20 | `sony_black_letterbox` | Grass at sunset | black letterbox, author-location top-right in bar, date left / SONY device center / specs right in foot |
| 21 | `magazine_bloom` | Red tulip | same masthead, BLOOM in solid blue (separate preset, not a recolor-at-runtime) |
| 22 | `location_ticket` | Rio Christ | dark-blue frame, perforated dashed stub, location/date, specs + barcode |
| 23 | `film_strip_fujifilm` | Orange wall shadow | film sprockets top+bottom, date left / FUJIFILM X-T4 center / specs right in strip |
| 24 | `leica_dot_portrait` | Conical-hat coast | thin white frame, rounded photo, red dot centered, date\|specs, © |
| 25 | `blur_center_leica` | White flower | blurred photo as canvas, inset rounded photo, red dot + white specs/© centered below |
| 26 | `canon_dark_quote` | Rocky coast | charcoal foot: Canon, device, Photo by, Adams quote + attribution |
| 27 | `leica_m10_top_header` | Card top at scroll edge | HEADER above photo: red dot + LEICA M10, specs slashed below, By-line |
| 28 | `fujifilm_side_info` | River city | right white rail: TakenAt/Focal/Aperture/Shutter/ISO/PhotoBy/ShotOn rows with dividers, FUJIFILM base |
| 29 | `fujifilm_black_footer` | Yellow tulips | full bleed, 1-line black foot: `FUJIFILM X100VI • f/2.8 • 1/250s • ISO160 • Jul 2, 2025` |
| 30 | `nikon_shadow_card` | Bench under trees | photo floats with drop shadow on white, Nikon badge centered, device, specs |
| 31 | `leica_q2_frosted` | Red temple | frosted glass strip over photo bottom (split layout on glass) |
| 32 | `fujifilm_photoby_overlay` | Mercedes at night / blossom | full bleed, FUJIFILM \| Photo by + date, model+specs second line, bottom-left on photo |
| 33 | `lumix_rounded_white` | Glass building | rounded photo on white, LUMIX centered, date\|specs\|location, © |
| 34 | `metacam_giant_overlay` | Dandelion sun | giant brand word across photo middle, MAY-date top-right, LENS/SHOT ON block bottom-left (orange labels) |
| 35 | `metacam_quote_poster` | Saudi desert | location+PhotoBy top-right, spaced serif brand top, quote bottom-left, date bottom-right |
| 36 | `mini_inset` | Branch on sage | solid canvas, small polaroid inset low-center, device+specs inside polaroid foot |
| 37 | `aurora_split_footer` | Aurora coast | full bleed, specs bottom-left, author+location bottom-right, dark gradient foot |

Bottom bar (seen in every gallery screenshot, enlarged separately):
floating **liquid-glass capsule** (content behind is blurred and visibly
warped through it, specular top edge, dark tint), icons Home / Create(wand) /
Photos / Settings, selected item = mustard-gold oval pill filling the capsule
height, plus a **separate gold camera circle** overlapping the capsule's
right edge. Implemented as `LiquidGlassBottomBar` with a real backdrop-blur
(Haze) source on the content behind it — not a solid Material NavigationBar.

Duplicates across scrolls were removed (Sony mosque ×3 views, Canon flower ×3,
Bloom ×2, Rio ×2, Leica M10 header ×2). Golden vs Bloom are kept as separate
presets because their title treatment differs (gradient vs solid).
