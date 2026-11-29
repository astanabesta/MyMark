# Audit round 2 — iPhone / Ticket / Designer (MetaCam editor screenshots, 2026-11-28 23:14–23:17)

User-supplied evidence: 4 screenshots from MetaCam's editor (`com.dotsdev.metacam`).
Note: the "Unlock pro template" pill and Template/Preset/Photo/Edit bar in these
shots are MetaCam's own app UI, not part of any template design.

Root cause of divergence: our three templates were built from the 7 small Drive
**gallery cards** (see TEMPLATE_AUDIT.md #16/#22/#34). The new **editor**
screenshots are larger, truer evidence — and for two of the three they show
meaningfully different designs.

---

## 1. iPhone Frosted Card (`iphone_frosted_card`) — MOSTLY MATCHES

Same template and structure in both apps: blurred-photo canvas, floating
rounded photo card, brand logo + device name centred below it, outlined
spec pill under that.

| Element | Reference (editor shot) | Ours — preview | Ours — export |
|---|---|---|---|
| Blurred background | Heavy blur, darker toward bottom | `blur(24.dp)` + flat 8% black | Blurred ✓ |
| Photo card | Thin light glass border + soft shadow, large radius | No border, no shadow | No border/shadow |
| Device line | Small logo + bold name, centred | Same layout (name slightly smaller) | **Different**: big centred logo + spec text, no device row |
| Spec pill | Thin outline pill, `6mm \| ƒ/1.7 \| 1/100s \| ISO193` segments | Same idea, wider divider spacing | **Missing** — no pill at all |

Verdict: layout right, finish wrong; exported file does not match the design.

## 2. Location Ticket (`location_ticket`) — DOES NOT MATCH

| Element | Reference | Ours |
|---|---|---|
| Canvas/frame colour | Neutral grey | Navy blue `0xFF10385C` (from the tiny "Rio Christ" gallery card) |
| Stub headline | **Device name**, bold, large | Location name (preview even falls back to "Rio de Janeiro, Brasil"; exporter prints "Unknown location") |
| Stub lines | Device → date → specs → barcode, all left-aligned | Preview: location → date → specs → barcode → extra signature line. Exporter: location → date → specs, barcode on the **right** |
| Perforation | Thick grey dashes exactly on the photo/stub junction | Thin dashes inside panel top |
| Notches | Semicircular cut-outs at both perforation sides + concave cuts at stub bottom corners | None |
| Ticket corners | Rounded ticket outline (~3% w), photo square at the junction | One small uniform radius; panel not clipped |
| Stub colour | White | Pale blue-grey `0xFFF2F6F9` |

Preview and exporter also disagree with each other (barcode side, signature).

## 3. Designer "Metacam" — WE DO NOT HAVE THIS TEMPLATE

The cream designer design in the screenshot is a different MetaCam template.
Our `metacam_giant_overlay` implements the "Giant Brand Overlay" gallery card
(white word across the photo's middle, orange LENS/SHOT ON bottom-left) —
a different design that happens to share the giant-word idea.

Reference designer design:
- Cream canvas (`~0xFFF6F1DE`), black 4-point sparkle stars in both top corners.
- 3-column header, centred: **SHOT ON / LENS / DATE** labels (bold) with
  uppercase values beneath (`REDMI NOTE 13 PRO+ 5G`, `F/1.7 | 23MM | ISO87`, `26 NOV 2026`).
- Giant word ("Metacam") in black, extra-bold, spans the full width and is
  drawn **behind** the photo: the photo's top edge cuts through the letters.
- Photo inset with cream margins on all sides, sharp corners.
- The word is the app's name by default → it must be user-editable text
  (e.g. "Sajjid.onstreet"), case preserved. Today our giant word is only
  editable via the Magazine-title field that appears for `magazine*`
  templates, and the overlay renders it uppercase, white, mid-photo.
- Exporter draws no giant word at all for `metacam_giant_overlay`.

---

## Fix list (when approved)

1. **Ticket (rework)**: grey frame, white stub, device-led stub
   (device → date → specs → barcode bottom-left), perforation dashes on the
   junction, side + bottom notches, ticket corner radius, preview/export parity.
2. **Designer (new template)**: cream canvas, sparkles, centred SHOT ON/LENS/DATE
   header, giant editable word behind the photo's top edge, inset photo.
   Reuse the magazine-title text field (shown for this template too), case preserved.
3. **iPhone (finish + parity)**: glass border + shadow on the card, stronger
   blur/dark gradient, exporter gains the real iPhone panel (device row + spec pill).
