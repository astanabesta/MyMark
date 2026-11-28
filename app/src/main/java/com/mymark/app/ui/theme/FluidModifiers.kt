package com.mymark.app.ui.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.Text
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign

/**
 * A click that feels like pressing something soft, not triggering a switch.
 *
 * - No Material ripple (its fast expand/fade reads as "snappy").
 * - The whole target scales to 97% on one spring while pressed and springs
 *   back on release. Because it is a spring, pressing again mid-release
 *   continues from the current scale instead of jumping.
 */
fun Modifier.fluidClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    onClick: () -> Unit
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = MyMarkMotion.press(),
        label = "fluidPressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null, // intentionally no ripple — see MyMarkMotion
            enabled = enabled,
            onClick = onClick
        )
}

/** Fluid colour change for selected / unselected states (chips, pills, borders). */
@Composable
fun fluidColor(target: Color, label: String = "fluidColor"): Color {
    val color by animateColorAsState(
        targetValue = target,
        animationSpec = MyMarkMotion.fluid(),
        label = label
    )
    return color
}

/**
 * Text that *becomes* the new text instead of being replaced by it.
 *
 * Used for the live watermark line ("28.11.2026 | 6mm f/1.7 1/100s ISO193"),
 * the signature, the device name, page titles — anywhere a value changes.
 * The old text fades/slides out while the new one fades/slides in and the
 * container springs to its new size (clip = false so nothing is cut off
 * mid-flight).
 */
@Composable
fun AnimatedWatermarkText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = 1
) {
    AnimatedContent(
        targetState = text,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(MyMarkMotion.fadeInTween()) +
                slideInVertically(MyMarkMotion.fluid()) { height -> height / 3 })
                .togetherWith(
                    fadeOut(MyMarkMotion.fadeOutTween()) +
                        slideOutVertically(MyMarkMotion.fluid()) { height -> -height / 3 }
                )
                .using(SizeTransform(clip = false) { _, _ -> MyMarkMotion.fluid() })
        },
        label = "animatedWatermarkText"
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            textAlign = textAlign,
            maxLines = maxLines,
        )
    }
}
