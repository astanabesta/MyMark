package com.mymark.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mymark.app.data.template.TemplateRegistry
import com.mymark.app.data.template.WatermarkTemplate
import com.mymark.app.data.template.adaptiveGeometry
import com.mymark.app.editor.EditorState
import com.mymark.app.ui.components.WatermarkCanvas
import com.mymark.app.ui.components.previewSampleFor
import com.mymark.app.ui.theme.MyMarkGold
import com.mymark.app.ui.theme.MyMarkMotion
import com.mymark.app.ui.theme.MyMarkSurface
import com.mymark.app.ui.theme.fluidClickable
import kotlinx.coroutines.delay

/**
 * Template gallery — the app opens here, like the reference screenshots:
 * a grid of live template cards. Cards ripple in with a stagger on first
 * appearance, and each card is itself a fluidClickable (soft press, no snap).
 */
@Composable
fun HomeScreen(
    editorState: EditorState,
    gridColumns: Int = 2,
    onPickPhoto: () -> Unit,
    onTemplateChosen: (String) -> Unit,
    onOpenEditor: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        // Header
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "MyMark",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                color = MyMarkGold,
                modifier = Modifier.weight(1f)
            )
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(MyMarkSurface)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.GridView, contentDescription = null, tint = Color.White, modifier = Modifier.height(18.dp))
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("Grid", color = Color.White, fontSize = 15.sp)
            }
        }

        // Pick-photo hero
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MyMarkGold)
                .fluidClickable { onPickPhoto() }
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AddAPhoto, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.padding(horizontal = 6.dp))
                Column {
                    Text("Add a photo", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.Black)
                    Text(
                        "Brand, camera & specs are detected from EXIF automatically",
                        fontSize = 13.sp, color = Color(0xFF4A3800)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(gridColumns.coerceIn(1, 3)),
            modifier = Modifier.fillMaxSize(),
            // Bottom space so the floating liquid-glass bar never covers cards
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(TemplateRegistry.templates, key = { _, t -> t.id }) { index, template ->
                TemplateCard(
                    template = template,
                    editorState = editorState,
                    index = index,
                    onClick = { onTemplateChosen(template.id) },
                    modifier = Modifier.animateItem(
                        fadeInSpec = MyMarkMotion.fadeInTween(),
                        placementSpec = MyMarkMotion.placement(),
                        fadeOutSpec = MyMarkMotion.fadeOutTween()
                    )
                )
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: WatermarkTemplate,
    editorState: EditorState,
    index: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Staggered entrance: each card fades/slides in a beat after the previous.
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * MyMarkMotion.Duration.STAGGER_STEP_MS.toLong())
        visible = true
    }
    val alpha by animateFloatAsState(if (visible) 1f else 0f, MyMarkMotion.fadeInTween(), label = "cardFade")
    val ty by animateFloatAsState(if (visible) 0f else 36f, MyMarkMotion.gentle(), label = "cardSlide")

    Column(
        modifier = modifier
            .graphicsLayer { this.alpha = alpha; translationY = ty }
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF111111))
            .fluidClickable { onClick() }
            .padding(6.dp)
    ) {
        // Live mini-render of the template with a real sample photo in it,
        // sized by the template's own adaptive aspect so each card shows
        // the template's true shape (tall, wide, letterboxed…)
        val sampleAspect = if (editorState.photoUri != null) editorState.meta.aspectRatio
            else previewSampleFor(template.layout).second
        val cardAspect = template.adaptiveGeometry(sampleAspect).canvasAspect.coerceIn(0.62f, 1.66f)
        WatermarkCanvas(
            state = editorState.copy(templateId = template.id, cropOffsetX = 0f, cropOffsetY = 0f, cropZoom = 1f),
            modifier = Modifier.fillMaxWidth().aspectRatio(cardAspect).clip(RoundedCornerShape(12.dp))
        )
        Spacer(Modifier.height(8.dp))
        Text(template.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Text(template.tagline, color = Color(0xFFA79E8E), fontSize = 11.sp, maxLines = 1)
        if (template.isProStyle) {
            Text("PRO STYLE", color = MyMarkGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}
