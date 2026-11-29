package com.mymark.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mymark.app.data.brand.BrandRegistry
import com.mymark.app.data.brand.pickerLogoOptions
import com.mymark.app.data.template.TemplateRegistry
import com.mymark.app.editor.EditorState
import com.mymark.app.editor.EditorTab
import com.mymark.app.editor.EditorViewModel
import com.mymark.app.editor.FilterChoice
import com.mymark.app.editor.FontChoice
import com.mymark.app.editor.SocialFit
import com.mymark.app.export.WatermarkExporter
import com.mymark.app.data.template.adaptiveGeometry
import com.mymark.app.ui.components.BrandLogo
import com.mymark.app.ui.components.WatermarkCanvas
import com.mymark.app.ui.components.previewSampleFor
import com.mymark.app.ui.components.toFontFamily
import com.mymark.app.ui.theme.AnimatedWatermarkText
import com.mymark.app.ui.theme.MyMarkGold
import com.mymark.app.ui.theme.MyMarkMotion
import com.mymark.app.ui.theme.MyMarkSurface
import com.mymark.app.ui.theme.MyMarkSurfaceHigh
import com.mymark.app.ui.theme.fluidClickable
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The editor. Motion notes:
 *  - The preview frame's aspect ratio is an animated float, so changing
 *    Social fit *stretches* the frame to its new shape on a spring.
 *  - Switching editor tabs AnimatedContents the whole bottom panel
 *    (fade + vertical slide + size spring, clip=false).
 *  - Every text field writes straight into EditorState; the watermark line
 *    itself is AnimatedWatermarkText, so typing animates the preview.
 *  - Selected pills/cards animate colour + scale on MyMarkMotion springs.
 */
@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    onBack: () -> Unit,
    onPickPhoto: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val appSettings by viewModel.settings.collectAsStateWithLifecycle()
    val tab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val readingExif by viewModel.isReadingExif.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    var exported by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Color.Black)) {

        // ---- Top bar ----
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundIconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(Modifier.weight(1f))
            if (readingExif) {
                CircularProgressIndicator(color = MyMarkGold, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Reading EXIF…", color = Color(0xFFA79E8E), fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
            }
            RoundIconButton(onClick = onPickPhoto) {
                Icon(Icons.Filled.Image, contentDescription = "Change photo", tint = Color.White)
            }
            Spacer(Modifier.width(8.dp))
            // Save / export
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (exported) Color(0xFF2E7D32) else MyMarkGold)
                    .fluidClickable(enabled = !exporting && state.photoUri != null) {
                        exporting = true
                        scope.launch {
                            val uri = WatermarkExporter.export(context, state, appSettings)
                            exporting = false
                            if (uri != null) {
                                exported = true
                                Toast.makeText(context, "Saved to Pictures/MyMark", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, "Export failed — pick a photo first", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (exporting) {
                        CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        val checkScale by animateFloatAsState(
                            if (exported) 1f else 0.85f, MyMarkMotion.settlePop(), label = "exportCheck"
                        )
                        Icon(
                            if (exported) Icons.Filled.Check else Icons.Filled.Save,
                            contentDescription = "Export",
                            tint = if (exported) Color.White else Color.Black,
                            modifier = Modifier.graphicsLayer { scaleX = checkScale; scaleY = checkScale }
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (exported) "Saved" else "Export",
                        color = if (exported) Color.White else Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // ---- Detection banner (fluidly appears / changes) ----
        AnimatedVisibility(
            visible = state.photoUri != null && appSettings.showDetectionBanner,
            enter = fadeIn(MyMarkMotion.fadeInTween()) + slideInVertically(MyMarkMotion.fluid()) { -it / 2 },
            exit = fadeOut(MyMarkMotion.fadeOutTween()) + slideOutVertically(MyMarkMotion.fluid()) { -it / 2 }
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedWatermarkText(
                    text = "✦ ${state.meta.detectionReason}",
                    style = TextStyle(fontSize = 12.5.sp),
                    color = MyMarkGold,
                    modifier = Modifier.weight(1f)
                )
                if (state.logoManuallyChosen) {
                    Text(
                        "Logo changed manually · Reset",
                        color = Color(0xFFA79E8E), fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .fluidClickable { viewModel.resetDetection() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // ---- Preview (the template adapts to the photo's ratio) ----
        // "Original": photo shown in full, canvas aspect follows the photo.
        // A chosen ratio fixes the photo frame; dragging on the preview then
        // pans the photo inside the frame and pinch zooms — fluidly, via the
        // crop offsets the exporter applies identically at full resolution.
        val naturalAspect = if (state.photoUri != null) state.meta.aspectRatio
            else previewSampleFor(state.template.layout).second
        val targetAspect = state.template.adaptiveGeometry(
            state.targetPhotoAspect(naturalAspect)
        ).canvasAspect
        val animatedAspect by animateFloatAsState(targetAspect, MyMarkMotion.glide(), label = "canvasAspect")
        Box(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            WatermarkCanvas(
                state = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(animatedAspect.coerceIn(0.35f, 2.6f))
                    .clip(RoundedCornerShape(10.dp))
                    .pointerInput(state.photoUri, state.templateId) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            viewModel.update { current ->
                                current.copy(
                                    cropOffsetX = (current.cropOffsetX - pan.x / (size.width / 2f))
                                        .coerceIn(-1f, 1f),
                                    cropOffsetY = (current.cropOffsetY - pan.y / (size.height / 2f))
                                        .coerceIn(-1f, 1f),
                                    cropZoom = (current.cropZoom * zoom).coerceIn(1f, 3f)
                                )
                            }
                        }
                    }
            )
        }

        // ---- Tab row ----
        LazyRow(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(EditorTab.entries, key = { it.name }) { item ->
                val selected = item == tab
                val bg by animateColorAsState(
                    if (selected) MyMarkGold else MyMarkSurfaceHigh, MyMarkMotion.fluid(), label = "tabBg"
                )
                val fg by animateColorAsState(
                    if (selected) Color.Black else Color.White, MyMarkMotion.fluid(), label = "tabFg"
                )
                Box(
                    Modifier
                        .animateItem(
                            fadeInSpec = MyMarkMotion.fadeInTween(),
                            placementSpec = MyMarkMotion.placement(),
                            fadeOutSpec = MyMarkMotion.fadeOutTween()
                        )
                        .clip(RoundedCornerShape(50))
                        .background(bg)
                        .fluidClickable { viewModel.selectTab(item) }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Text(item.label, color = fg, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp)
                }
            }
        }

        // ---- Bottom panel (AnimatedContent between tabs) ----
        Box(
            Modifier
                .fillMaxWidth()
                .animateContentSize(MyMarkMotion.gentle())
                .background(MyMarkSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    (fadeIn(MyMarkMotion.fadeInTween()) + slideInVertically(MyMarkMotion.fluid()) { it / 4 })
                        .togetherWith(fadeOut(MyMarkMotion.fadeOutTween()) + slideOutVertically(MyMarkMotion.fluid()) { -it / 4 })
                        .using(SizeTransform(clip = false) { _, _ -> MyMarkMotion.gentle() })
                },
                label = "editorPanel"
            ) { target ->
                when (target) {
                    EditorTab.TEMPLATE -> TemplatePanel(state, viewModel)
                    EditorTab.LOGO -> LogoPanel(state, viewModel)
                    EditorTab.SOCIAL_FIT -> SocialFitPanel(state, viewModel)
                    EditorTab.PARAMETER -> ParameterPanel(state, viewModel)
                    EditorTab.TIME -> TimePanel(state, viewModel)
                    EditorTab.LOCATION -> LocationPanel(state, viewModel)
                    EditorTab.TEXT -> TextPanel(state, viewModel)
                    EditorTab.FONT -> FontPanel(state, viewModel)
                    EditorTab.FILTER -> FilterPanel(state, viewModel)
                }
            }
        }
    }
}

@Composable
private fun RoundIconButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    // content is a composable slot (icon)
    Box(
        Modifier.size(42.dp).clip(CircleShape).background(MyMarkSurfaceHigh).fluidClickable { onClick() },
        contentAlignment = Alignment.Center
    ) { content() }
}

// ------------------------------------------------------------------ panels

@Composable
private fun TemplatePanel(state: EditorState, viewModel: EditorViewModel) {
    Column {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(TemplateRegistry.templates, key = { it.id }) { template ->
            val selected = template.id == state.templateId
            val borderColor by animateColorAsState(
                if (selected) MyMarkGold else Color.Transparent, MyMarkMotion.fluid(), label = "tplBorder"
            )
            val scale by animateFloatAsState(if (selected) 1f else 0.94f, MyMarkMotion.fluid(), label = "tplScale")
            Column(
                Modifier
                    .width(132.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(RoundedCornerShape(14.dp))
                    .border(2.dp, borderColor, RoundedCornerShape(14.dp))
                    .fluidClickable { viewModel.chooseTemplate(template.id) }
                    .padding(5.dp)
            ) {
                WatermarkCanvas(
                    state = state.copy(templateId = template.id),
                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.height(6.dp))
                Text(template.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    BackgroundSwatches(state, viewModel)
    }
}

/** Background colour for the watermark canvas: Auto = the template's own. */
@Composable
private fun BackgroundSwatches(state: EditorState, viewModel: EditorViewModel) {
    val options: List<Pair<String, Long?>> = listOf(
        "Auto" to null,
        "Black" to 0xFF000000,
        "Charcoal" to 0xFF232326,
        "White" to 0xFFFFFFFF,
        "Cream" to 0xFFF3EDE2,
        "Sand" to 0xFFC9A86A,
        "Emerald" to 0xFF0B6B4A,
        "Navy" to 0xFF10385C,
        "Burgundy" to 0xFF6E1423,
    )
    Column {
        Text("Background", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(options, key = { it.first }) { (label, argb) ->
                val selected = state.backgroundArgb == argb
                val borderColor by animateColorAsState(
                    if (selected) MyMarkGold else Color(0xFF4A4438), MyMarkMotion.fluid(), label = "bgBorder"
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .then(
                                if (argb == null) {
                                    Modifier.background(
                                        Brush.linearGradient(listOf(Color.White, Color.Black))
                                    )
                                } else {
                                    Modifier.background(Color(argb))
                                }
                            )
                            .border(if (selected) 2.dp else 1.dp, borderColor, CircleShape)
                            .fluidClickable { viewModel.update { it.copy(backgroundArgb = argb) } }
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(label, color = if (selected) MyMarkGold else Color(0xFFA79E8E), fontSize = 9.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun LogoPanel(state: EditorState, viewModel: EditorViewModel) {
    val context = LocalContext.current
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) { /* best effort */ }
            viewModel.chooseCustomLogo(uri)
            Toast.makeText(context, "Custom logo applied", Toast.LENGTH_SHORT).show()
        }
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Detected: ${BrandRegistry.brand(state.meta.brandId).displayName}",
                color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(MyMarkSurfaceHigh)
                    .fluidClickable { logoPicker.launch(arrayOf("image/*")) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) { Text("+ Import logo", color = MyMarkGold, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.height(10.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.height(196.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(pickerLogoOptions(), key = { it.id }) { logo ->
                val selected = logo.id == state.logoId && state.customLogoUri == null
                val borderColor by animateColorAsState(
                    if (selected) MyMarkGold else Color.Transparent, MyMarkMotion.fluid(), label = "logoBorder"
                )
                Box(
                    Modifier
                        .height(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        // Paper tile so dark wordmarks stay visible (brand colours pop on it)
                        .background(Color(0xFFF3EDE2))
                        .border(2.dp, borderColor, RoundedCornerShape(14.dp))
                        .fluidClickable { viewModel.chooseLogo(logo.id) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BrandLogo(logo = logo, heightDp = 18f)
                        Text(logo.label, color = Color(0xFF555555), fontSize = 8.5.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialFitPanel(state: EditorState, viewModel: EditorViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(SocialFit.entries, key = { it.name }) { fit ->
            val selected = fit == state.socialFit
            val borderColor by animateColorAsState(
                if (selected) MyMarkGold else Color(0xFF5A5346), MyMarkMotion.fluid(), label = "fitBorder"
            )
            val labelColor by animateColorAsState(
                if (selected) MyMarkGold else Color.White, MyMarkMotion.fluid(), label = "fitLabel"
            )
            Column(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .fluidClickable {
                        // New frame starts centred; the user drags to frame it.
                        viewModel.update {
                            it.copy(socialFit = fit, cropOffsetX = 0f, cropOffsetY = 0f, cropZoom = 1f)
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Little frame glyph whose shape springs to the chosen ratio
                val glyphAspect = (fit.ratio ?: 4f / 3f).coerceIn(0.55f, 1.8f)
                val animatedGlyph by animateFloatAsState(glyphAspect, MyMarkMotion.fluid(), label = "glyphAspect")
                Box(
                    Modifier
                        .height(38.dp)
                        .aspectRatio(animatedGlyph)
                        .clip(RoundedCornerShape(6.dp))
                        .border(2.dp, borderColor, RoundedCornerShape(6.dp))
                )
                Spacer(Modifier.height(6.dp))
                Text(fit.label, color = labelColor, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
    // Framing help: Original never crops; a fixed ratio is drag-framed.
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (state.socialFit == SocialFit.ORIGINAL)
                "Original: full photo shown — the template adapts to its ratio, nothing is cropped."
            else
                "Drag the photo in the preview to frame it · pinch to zoom.",
            color = Color(0xFFA79E8E), fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
        if (state.cropOffsetX != 0f || state.cropOffsetY != 0f || state.cropZoom != 1f) {
            Box(
                Modifier.clip(RoundedCornerShape(50)).background(MyMarkSurfaceHigh)
                    .fluidClickable {
                        viewModel.update { it.copy(cropOffsetX = 0f, cropOffsetY = 0f, cropZoom = 1f) }
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) { Text("Reset frame", color = MyMarkGold, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }
    }
    }
}

@Composable
private fun EditorTextField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = modifier,
        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MyMarkGold,
            unfocusedBorderColor = Color(0xFF4A4438),
            focusedLabelColor = MyMarkGold,
            unfocusedLabelColor = Color(0xFFA79E8E),
            cursorColor = MyMarkGold,
            focusedContainerColor = MyMarkSurfaceHigh,
            unfocusedContainerColor = MyMarkSurfaceHigh,
        ),
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
private fun ParameterPanel(state: EditorState, viewModel: EditorViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EditorTextField(
            "Device / model name", state.deviceNameText,
            { v -> viewModel.update { it.copy(deviceNameText = v) } }, Modifier.fillMaxWidth()
        )
        Text(
            "From photo: ${state.meta.deviceName} — type to change it, clear to restore.",
            color = Color(0xFFA79E8E), fontSize = 12.sp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorTextField("Aperture (f-number)", state.apertureText, { v -> viewModel.update { it.copy(apertureText = v) } }, Modifier.weight(1f))
            EditorTextField("Shutter (0.01 or 1/100)", state.shutterText, { v -> viewModel.update { it.copy(shutterText = v) } }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorTextField("ISO", state.isoText, { v -> viewModel.update { it.copy(isoText = v.filter { c -> c.isDigit() }) } }, Modifier.weight(1f))
            EditorTextField("Focal Length (mm, 35mm eq.)", state.focalText, { v -> viewModel.update { it.copy(focalText = v.filter { c -> c.isDigit() }) } }, Modifier.weight(1f))
        }
        Text("Seeded from EXIF — edits update the watermark live.", color = Color(0xFFA79E8E), fontSize = 12.sp)
    }
}

@Composable
private fun TimePanel(state: EditorState, viewModel: EditorViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show date & time", color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Switch(
                checked = state.showTime,
                onCheckedChange = { v -> viewModel.update { it.copy(showTime = v) } },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = MyMarkGold,
                    uncheckedThumbColor = Color(0xFFB9B0A0),
                    uncheckedTrackColor = MyMarkSurfaceHigh,
                )
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            EditorTextField(
                "Date & time (yyyy.MM.dd HH:mm)", state.dateTimeText,
                { v -> viewModel.update { it.copy(dateTimeText = v) } }, Modifier.weight(1f)
            )
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MyMarkSurfaceHigh)
                    .fluidClickable {
                        val now = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.US).format(Date())
                        viewModel.update { it.copy(dateTimeText = now) }
                    },
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Shuffle, contentDescription = "Set to now", tint = MyMarkGold) }
        }
        Text("Tap the field to edit — the watermark line animates as you type.", color = Color(0xFFA79E8E), fontSize = 12.sp)
    }
}

@Composable
private fun LocationPanel(state: EditorState, viewModel: EditorViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EditorTextField("Location Name", state.locationName, { v -> viewModel.update { it.copy(locationName = v) } }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorTextField("Latitude", state.latitudeText, { v -> viewModel.update { it.copy(latitudeText = v) } }, Modifier.weight(1f))
            EditorTextField("Longitude", state.longitudeText, { v -> viewModel.update { it.copy(longitudeText = v) } }, Modifier.weight(1f))
        }
        if (state.meta.latitude != null) {
            Text(
                "From EXIF GPS: ${state.meta.latitude}, ${state.meta.longitude}",
                color = MyMarkGold, fontSize = 12.sp,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).fluidClickable {
                    viewModel.update {
                        it.copy(
                            latitudeText = state.meta.latitude.toString(),
                            longitudeText = state.meta.longitude.toString()
                        )
                    }
                }.padding(4.dp)
            )
        }
    }
}

@Composable
private fun TextPanel(state: EditorState, viewModel: EditorViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EditorTextField("Signature (shown as © …)", state.signature, { v -> viewModel.update { it.copy(signature = v) } }, Modifier.fillMaxWidth())
        when {
            state.templateId == "designer_metacam" -> {
                EditorTextField(
                    "Giant word (behind the photo)", state.designerText,
                    { v -> viewModel.update { it.copy(designerText = v) } }, Modifier.fillMaxWidth()
                )
                Text(
                    "Shown huge behind the photo's top edge — your name or handle works well here.",
                    color = Color(0xFFA79E8E), fontSize = 12.sp
                )
            }
            state.templateId.startsWith("magazine") || state.template.layout == com.mymark.app.data.template.TemplateLayout.GIANT_OVERLAY -> {
                EditorTextField("Magazine title", state.magazineTitle, { v -> viewModel.update { it.copy(magazineTitle = v) } }, Modifier.fillMaxWidth())
            }
            else -> {
                Text("Switch to the Magazine or Designer template to edit its giant title.", color = Color(0xFFA79E8E), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun FontPanel(state: EditorState, viewModel: EditorViewModel) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(FontChoice.entries, key = { it.name }) { font ->
            val selected = font == state.font
            val borderColor by animateColorAsState(
                if (selected) MyMarkGold else Color(0xFF4A4438), MyMarkMotion.fluid(), label = "fontBorder"
            )
            Box(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(MyMarkSurfaceHigh)
                    .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                    .fluidClickable { viewModel.update { it.copy(font = font) } }
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Text(font.label, color = Color.White, fontSize = 15.sp, fontFamily = font.toFontFamily(), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            }
        }
        item(key = "import") {
            Box(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(MyMarkSurfaceHigh)
                    .fluidClickable { /* Custom-font import lands with the Create/custom-frame work */ }
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) { Text("+ Import", color = MyMarkGold, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun FilterPanel(state: EditorState, viewModel: EditorViewModel) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(FilterChoice.entries, key = { it.name }) { filter ->
            val selected = filter == state.filter
            val bg by animateColorAsState(
                if (selected) MyMarkGold else MyMarkSurfaceHigh, MyMarkMotion.fluid(), label = "filterBg"
            )
            val fg by animateColorAsState(
                if (selected) Color.Black else Color.White, MyMarkMotion.fluid(), label = "filterFg"
            )
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .fluidClickable { viewModel.update { it.copy(filter = filter) } }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) { Text(filter.label, color = fg, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) }
        }
    }
}
