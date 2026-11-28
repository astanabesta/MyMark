package com.mymark.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing

/**
 * MyMark Motion System — "fluid, never snappy".
 *
 * Every animation in the app (screen changes, panel switches, chip selection,
 * logo swaps, text changes, button presses, list reordering, export success)
 * MUST go through these specs. Do not add ad-hoc `tween(150)`, snap specs,
 * or default Material ripple/scale behaviour anywhere else.
 *
 * Why springs instead of short tweens?
 *  - A short tween *ends abruptly* ("snappy"). A spring with medium-low
 *    stiffness and high-ish damping *settles* — it decelerates into place
 *    the way a physical object does, which reads as fluid.
 *  - Springs are interruptible: if the user taps again mid-animation the
 *    motion re-targets from its current velocity instead of jumping.
 *
 * Reading the numbers:
 *  - stiffness: how fast it moves toward the target. Lower = slower / softer.
 *               Spring.StiffnessMediumLow = 400 was still too eager for us;
 *               we live between 90 and 350.
 *  - dampingRatio: 1.0 = no overshoot, glides in. 0.75–0.9 = a whisper of
 *                  overshoot. Below 0.7 starts to feel bouncy / playful,
 *                  which we avoid except for the export-success check.
 */
object MyMarkMotion {

    /** Default for almost everything: pills, cards, bars, icon states. */
    fun <T> fluid(): SpringSpec<T> = spring(
        dampingRatio = 0.86f,
        stiffness = 260f,
        visibilityThreshold = null
    )

    /** Large surfaces: bottom panels, screen-size changes, photo frame resize. */
    fun <T> gentle(): SpringSpec<T> = spring(
        dampingRatio = 0.92f,
        stiffness = 160f,
        visibilityThreshold = null
    )

    /** Slowest, for full-screen transitions and the watermark frame itself. */
    fun <T> glide(): SpringSpec<T> = spring(
        dampingRatio = 0.95f,
        stiffness = 110f,
        visibilityThreshold = null
    )

    /** The ONLY place a little life/overshoot is welcome: export success, selection confirm. */
    fun <T> settlePop(): SpringSpec<T> = spring(
        dampingRatio = 0.72f,
        stiffness = 320f,
        visibilityThreshold = null
    )

    /**
     * Press feedback. Deliberately NOT a fast scale-down/scale-up pair —
     * a single spring to 0.97 while held, spring back on release.
     */
    fun <T> press(): SpringSpec<T> = spring(
        dampingRatio = 0.80f,
        stiffness = 380f,
        visibilityThreshold = null
    )

    /** Lazy list item placement (template re-ordering / filtering). */
    fun <T> placement(): SpringSpec<T> = spring(
        dampingRatio = 0.88f,
        stiffness = 220f,
        visibilityThreshold = null
    )

    // -- Tween fallbacks -----------------------------------------------------
    // Fades read better as eased tweens than springs (opacity has no mass).
    // Even here we use long, fluid curves — never LinearEasing, never < 250ms.

    /** easeOutQuint-like: rushes out of the start, floats into the end. */
    val FluidEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

    fun <T> fadeInTween() = tween<T>(durationMillis = 420, easing = FluidEasing)
    fun <T> fadeOutTween() = tween<T>(durationMillis = 320, easing = FastOutSlowInEasing)

    object Duration {
        const val FADE_IN = 420
        const val FADE_OUT = 320
        const val PANEL = 520
        const val SCREEN = 560
        /** Stagger step for list entrances — motion ripples, never pops in all at once. */
        const val STAGGER_STEP_MS = 45
    }
}
