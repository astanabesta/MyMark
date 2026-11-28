package com.mymark.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mymark.app.data.brand.LogoOption
import com.mymark.app.data.brand.WordmarkFont
import com.mymark.app.data.brand.logoDrawableRes
import com.mymark.app.ui.theme.MyMarkMotion

fun WordmarkFont.toComposeFontFamily(): androidx.compose.ui.text.font.FontFamily = when (this) {
    WordmarkFont.CURSIVE -> androidx.compose.ui.text.font.FontFamily.Cursive
    WordmarkFont.SERIF -> androidx.compose.ui.text.font.FontFamily.Serif
    WordmarkFont.SANS -> androidx.compose.ui.text.font.FontFamily.SansSerif
    WordmarkFont.MONO -> androidx.compose.ui.text.font.FontFamily.Monospace
}

/**
 * Draws one logo — the brand's REAL logo artwork (downloaded official logo
 * files in res/drawable-nodpi, see BrandLogoResources), never a redrawn
 * wordmark. When [customLogoUri] is set (user-imported logo), it wins.
 *
 * On dark template backgrounds ([tintOnDark]) the same artwork is tinted
 * white — the reversed form brands themselves use on dark surfaces.
 *
 * Logo changes go through AnimatedContent: fade + gentle scale + size
 * spring, so swapping Leica -> Sony *becomes* the new logo instead of
 * snapping.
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
        val res = logoDrawableRes(logo)
        if (res == null) {
            Box(Modifier.size(heightDp.dp))
            return@AnimatedContent
        }
        val painter = painterResource(res)
        val intrinsic = painter.intrinsicSize
        val aspect = if (intrinsic.height > 0f) intrinsic.width / intrinsic.height else 1f
        Image(
            painter = painter,
            contentDescription = logo.label,
            modifier = Modifier.size(width = (heightDp * aspect).dp, height = heightDp.dp),
            contentScale = ContentScale.Fit,
            colorFilter = if (tintOnDark) ColorFilter.tint(Color.White) else null
        )
    }
}
