package com.mymark.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mymark.app.data.brand.LogoKind
import com.mymark.app.data.brand.LogoOption
import com.mymark.app.data.brand.WordmarkFont
import com.mymark.app.ui.theme.MyMarkMotion

fun WordmarkFont.toComposeFontFamily(): FontFamily = when (this) {
    WordmarkFont.CURSIVE -> FontFamily.Cursive
    WordmarkFont.SERIF -> FontFamily.Serif
    WordmarkFont.SANS -> FontFamily.SansSerif
    WordmarkFont.MONO -> FontFamily.Monospace
}

/**
 * Draws one logo. Typographic wordmarks only (+ simple shapes) — see
 * BrandRegistry for why official artwork is imported, not bundled.
 *
 * When [customLogoUri] is set (user-imported logo), it wins.
 * Logo changes go through AnimatedContent: fade + gentle scale + size spring,
 * so swapping Leica -> Sony *becomes* the new logo instead of snapping.
 */
@Composable
fun BrandLogo(
    logo: LogoOption,
    modifier: Modifier = Modifier,
    heightDp: Float = 22f,
    customLogoUri: android.net.Uri? = null,
    tintOnDark: Boolean = false,
) {
    AnimatedContent(
        targetState = customLogoUri?.toString() ?: logo.id,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(MyMarkMotion.fadeInTween()) + scaleIn(MyMarkMotion.fluid(), initialScale = 0.92f))
                .togetherWith(fadeOut(MyMarkMotion.fadeOutTween()) + scaleOut(MyMarkMotion.fluid(), targetScale = 1.04f))
                .using(SizeTransform(clip = false) { _, _ -> MyMarkMotion.fluid() })
        },
        label = "brandLogoSwap"
    ) { _ ->
        if (customLogoUri != null) {
            AsyncImage(
                model = customLogoUri,
                contentDescription = "Custom logo",
                modifier = Modifier.size(height = heightDp.dp, width = (heightDp * 3).dp),
                contentScale = ContentScale.Fit
            )
            return@AnimatedContent
        }
        if (logo.id == "none" || (logo.wordmark.isBlank() && logo.kind != LogoKind.SYMBOL)) {
            // Apple symbol / "No logo": text wordmark stands in for the symbol
            if (logo.brandId == "apple") {
                Text(
                    text = "Apple",
                    fontSize = (heightDp * 0.8f).sp,
                    fontWeight = FontWeight.Medium,
                    color = if (tintOnDark) Color.White else Color(logo.colorArgb),
                    textAlign = TextAlign.Center
                )
            } else {
                Box(Modifier.size(heightDp.dp))
            }
            return@AnimatedContent
        }
        val color = if (tintOnDark && logo.colorArgb == 0xFF111111L) Color.White else Color(logo.colorArgb)
        val fontSize = (heightDp * if (logo.kind == LogoKind.SYMBOL) 1.5f else 0.95f).sp
        val style = TextStyle(
            fontFamily = logo.font.toComposeFontFamily(),
            fontWeight = if (logo.bold) FontWeight.Bold else FontWeight.Normal,
            fontStyle = if (logo.italic) FontStyle.Italic else FontStyle.Normal,
            letterSpacing = (logo.letterSpacingEm * heightDp).sp,
        )
        val text = if (logo.uppercase) logo.wordmark.uppercase() else logo.wordmark
        when (logo.kind) {
            LogoKind.WORDMARK -> Text(text = text, style = style, fontSize = fontSize, color = color, maxLines = 1)
            LogoKind.SYMBOL -> Text(text = text, style = style, fontSize = fontSize, color = color, maxLines = 1)
            LogoKind.RED_DOT -> Box(
                modifier = Modifier
                    .size(heightDp.dp)
                    .clip(CircleShape)
                    .background(Color(logo.badgeArgb)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    style = style,
                    fontSize = (heightDp * 0.34f).sp,
                    color = Color(logo.colorArgb),
                    maxLines = 1
                )
            }

            LogoKind.ACCENT_SQUARE -> Box(
                modifier = Modifier
                    .size(heightDp.dp)
                    .clip(RoundedCornerShape((heightDp * 0.28f).dp))
                    .background(Color(logo.badgeArgb)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = text, style = style, fontSize = (heightDp * 0.52f).sp, color = Color(logo.colorArgb), maxLines = 1)
            }

            LogoKind.BADGE -> Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(logo.badgeArgb))
                    .padding(horizontal = (heightDp * 0.35f).dp, vertical = (heightDp * 0.12f).dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = text, style = style, fontSize = fontSize, color = color, maxLines = 1)
            }
        }
    }
}
