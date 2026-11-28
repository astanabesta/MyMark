# Motion — fluid, never snappy

MyMark's feel is its feature. This document is the contract: if you add UI,
your animation goes through `MyMarkMotion` or it doesn't ship.

## Principles

1. **Springs over tweens.** A tween with a 150ms duration *stops dead*.
   A spring (medium-low stiffness, damping 0.80–0.95) decelerates into its
   target like something with mass, and — critically — it is interruptible:
   tap again mid-flight and motion re-targets from current velocity.
   Opacity is the only thing allowed a tween, and even then ≥ 320ms on a
   fluid curve (`CubicBezierEasing(0.22, 1, 0.36, 1)`).
2. **Nothing teleports.** Screen changes, tab panels, logo swaps, template
   swaps, text changes, aspect-ratio changes and selection states all
   animate. If a value changes on screen, there is a composable animating it:
   `AnimatedContent`, `animateFloatAsState`, `animateColorAsState`,
   `animateContentSize`, `animateItem`, `AnimatedVisibility`.
3. **Press = soft, not sharp.** `Modifier.fluidClickable` scales the target
   to 0.97 on the press spring and back on release. Material ripple is
   disabled app-wide in our own controls — its fast expand/fade is exactly
   the "snappy" feel we're avoiding.
4. **Size is animated, clip is off.** Size springs use
   `SizeTransform(clip = false)` / `animateContentSize(gentle())` so content
   is never cut mid-motion; the watermark frame itself *stretches* between
   Social-fit ratios via an animated aspect float.
5. **Motion ripples through lists.** Gallery cards enter staggered
   (45ms apart), Lazy item placement uses the placement spring — things
   arrive in sequence, never all at once.

## The specs (`ui/theme/Motion.kt`)

| Spec | Use for | damping | stiffness |
|---|---|---|---|
| `fluid()` | default: pills, cards, borders, tab panels | 0.86 | 260 |
| `gentle()` | large surfaces, panel size, bottom sheets | 0.92 | 160 |
| `glide()` | full-screen transitions, preview frame aspect | 0.95 | 110 |
| `settlePop()` | ONLY success/confirm moments (export ✓) | 0.72 | 320 |
| `press()` | `fluidClickable` press scale | 0.80 | 380 |
| `placement()` | Lazy `animateItem` placement | 0.88 | 220 |
| `fadeInTween()` / `fadeOutTween()` | opacity only | — | 420 / 320ms, fluid curve |

`Spring.StiffnessMediumLow` (400) and anything above ~400 generally reads
eager/snappy for UI surfaces here; we live at 110–380.

## Do / Don't

- ✅ `animateColorAsState(target, MyMarkMotion.fluid())` for selection colour
- ✅ `AnimatedWatermarkText` for any text that can change (specs line,
  signature, device, detection banner…)
- ✅ `BrandLogo`'s AnimatedContent (fade + 0.92→1 scale + size spring) for
  logo changes — including the automatic swap when EXIF detection lands
- ❌ `tween(100)`, `snap()`, `LinearEasing`, default `clickable` ripple on
  custom controls, `if (x) A() else B()` hard swaps of visible content
- ❌ Animating with different specs "just for this one button" — add a named
  spec to `MyMarkMotion` with a comment instead

## Text changes specifically

Typing in Parameter / Time / Text writes straight into `EditorState`; the
preview line is `AnimatedWatermarkText`: old text fades/slides up-out, new
text fades/slides in, container springs to the new width. The same applies
when detection fills the fields after a photo is picked — the user *sees*
the watermark become correct.
