package com.mymark.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.mymark.app.editor.EditorViewModel
import com.mymark.app.update.UpdateState
import com.mymark.app.ui.screens.CreateScreen
import com.mymark.app.ui.screens.EditorScreen
import com.mymark.app.ui.screens.HomeScreen
import com.mymark.app.ui.screens.SettingsScreen
import com.mymark.app.ui.theme.MyMarkGold
import com.mymark.app.ui.theme.MyMarkMotion
import com.mymark.app.ui.theme.fluidClickable

enum class AppScreen(val label: String) {
    HOME("Home"),
    CREATE("Create"),
    EDITOR("Editor"),
    SETTINGS("Settings"),
}

private data class GlassTab(val screen: AppScreen?, val icon: ImageVector, val description: String)

/**
 * The floating liquid-glass bottom bar from the reference screenshots:
 *
 *  - a long, fully-rounded, smoked-glass capsule floating over the content
 *    (the screens scroll *behind* it; the capsule is translucent with a
 *    bright specular top edge, so the content shows through, tinted and
 *    softened — the liquid-glass feel),
 *  - the selected tab sits inside a mustard-gold oval that fills the
 *    capsule's height and *glides* to the next tab on a spring,
 *  - no text labels, just icons, and no separate camera circle — the
 *    capsule spans the full width on every screen.
 *
 * Screen changes are AnimatedContent with a spring slide + fade — screens
 * glide in from the side and the outgoing one floats out. No instant swaps.
 */
@Composable
fun MyMarkApp(editorViewModel: EditorViewModel) {
    val context = LocalContext.current
    var screen by remember { mutableStateOf(AppScreen.HOME) }
    val editorState by editorViewModel.state.collectAsStateWithLifecycle()
    val appSettings by editorViewModel.settings.collectAsStateWithLifecycle()
    val updateState by editorViewModel.updateState.collectAsStateWithLifecycle()

    // In-app updater: quietly check GitHub Releases when the app opens.
    LaunchedEffect(appSettings.autoCheckUpdates) {
        if (appSettings.autoCheckUpdates) editorViewModel.checkForUpdates()
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) { /* best effort */ }
            editorViewModel.onPhotoPicked(uri)
            screen = AppScreen.EDITOR
        }
    }
    val pickPhoto = {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    // Liquid glass source: everything the bar floats over is recorded into
    // this layer; the bar then samples it (blur + lens refraction).
    val backdrop = rememberLayerBackdrop {
        drawRect(Color.Black)
        drawContent()
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                (fadeIn(MyMarkMotion.fadeInTween()) +
                    slideInHorizontally(MyMarkMotion.glide()) { width -> if (forward) width / 6 else -width / 6 })
                    .togetherWith(
                        fadeOut(MyMarkMotion.fadeOutTween()) +
                            slideOutHorizontally(MyMarkMotion.glide()) { width -> if (forward) -width / 6 else width / 6 }
                    )
                    .using(SizeTransform(clip = false) { _, _ -> MyMarkMotion.glide() })
            },
            label = "screenTransition",
            modifier = Modifier.fillMaxSize().layerBackdrop(backdrop)
        ) { target ->
            when (target) {
                AppScreen.HOME -> HomeScreen(
                    editorState = editorState,
                    gridColumns = appSettings.homeGridColumns,
                    onGridColumnsChange = { columns ->
                        editorViewModel.updateSettings { it.copy(homeGridColumns = columns) }
                    },
                    onTemplateChosen = { templateId ->
                        editorViewModel.chooseTemplate(templateId)
                        pickPhoto()
                    }
                )

                AppScreen.CREATE -> CreateScreen(
                    onNewFrame = { screen = AppScreen.EDITOR }
                )

                AppScreen.EDITOR -> EditorScreen(
                    viewModel = editorViewModel,
                    onBack = { screen = AppScreen.HOME },
                    onPickPhoto = pickPhoto
                )

                AppScreen.SETTINGS -> SettingsScreen(viewModel = editorViewModel)
            }
        }

        if (screen != AppScreen.EDITOR) {
            LiquidGlassBottomBar(
                screen = screen,
                backdrop = backdrop,
                onHome = { screen = AppScreen.HOME },
                onCreate = { screen = AppScreen.CREATE },
                onPhotos = pickPhoto,
                onSettings = { screen = AppScreen.SETTINGS },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        UpdateDialogs(viewModel = editorViewModel, state = updateState)
    }
}

@Composable
private fun UpdateDialogs(viewModel: EditorViewModel, state: UpdateState) {
    when (state) {
        is UpdateState.Available -> AlertDialog(
            onDismissRequest = viewModel::dismissUpdate,
            title = { Text("Update available — v${state.info.version}") },
            text = {
                Text(
                    state.info.notes.ifBlank { "A newer MyMark version is ready to install." }
                        .take(500)
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.downloadUpdate(state.info) }) { Text("Download update") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissUpdate) { Text("Later") }
            }
        )

        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = { },
            title = { Text("Downloading v${state.info.version}") },
            text = {
                androidx.compose.foundation.layout.Column {
                    Text("${(state.progress * 100).toInt()}% downloaded")
                    androidx.compose.foundation.layout.Spacer(Modifier.size(12.dp))
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = { }
        )

        is UpdateState.ReadyToInstall -> AlertDialog(
            onDismissRequest = { viewModel.dismissUpdate() },
            title = { Text("Update downloaded") },
            text = { Text("v${state.info.version} is ready. Android will ask you to confirm the install.") },
            confirmButton = {
                TextButton(onClick = { viewModel.installDownloadedUpdate(state.info, state.filePath) }) {
                    Text("Install")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissUpdate) { Text("Later") } }
        )

        is UpdateState.Error -> AlertDialog(
            onDismissRequest = viewModel::dismissUpdate,
            title = { Text("Updater") },
            text = { Text(state.message) },
            confirmButton = { TextButton(onClick = viewModel::dismissUpdate) { Text("OK") } }
        )

        else -> Unit
    }
}

@Composable
private fun LiquidGlassBottomBar(
    screen: AppScreen,
    backdrop: Backdrop,
    onHome: () -> Unit,
    onCreate: () -> Unit,
    onPhotos: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(
        GlassTab(AppScreen.HOME, Icons.Filled.Home, "Home"),
        GlassTab(AppScreen.CREATE, Icons.Filled.AutoAwesome, "Create"),
        GlassTab(null, Icons.Filled.PhotoLibrary, "Photos"),
        GlassTab(AppScreen.SETTINGS, Icons.Filled.Settings, "Settings"),
    )
    val selectedIndex = tabs.indexOfFirst { it.screen == screen }.coerceAtLeast(0)

    Box(
        modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 22.dp)
            .height(86.dp)
    ) {
        // --- Liquid-glass capsule ---
        // Real effect, not a tint: Kyant Backdrop samples the recorded
        // screen layer behind the bar and runs vibrancy (saturation) ->
        // blur -> AGSL lens refraction (API 33+; blur-only on 31-32,
        // tint fallback below), then a smoked surface + specular edge.
        // Liquid, not frosted: keep the blur LOW and the surface mostly
        // clear so content stays recognisable through the glass, and let
        // the strong lens bend/refract it at the edges — heavy blur + a
        // milky surface is what made it read as frosted glass.
        val density = LocalDensity.current
        val blurPx = with(density) { 3.dp.toPx() }
        val lensHeightPx = with(density) { 24.dp.toPx() }
        val lensAmountPx = with(density) { 32.dp.toPx() }
        BoxWithConstraints(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .height(70.dp)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RoundedCornerShape(50) },
                    effects = {
                        vibrancy()
                        blur(blurPx)
                        lens(lensHeightPx, lensAmountPx, chromaticAberration = true)
                    },
                    onDrawSurface = {
                        drawRect(Color(0xFF0B0B0E).copy(alpha = 0.28f))
                        drawRect(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.10f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.10f)
                                )
                            )
                        )
                    }
                )
                // Specular top edge of the glass.
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.10f))
                    ),
                    RoundedCornerShape(50)
                )
                .clip(RoundedCornerShape(50))
                .padding(5.dp)
        ) {
            val pillWidth = maxWidth / tabs.size.toFloat()
            val pillOffset by animateDpAsState(
                targetValue = pillWidth * selectedIndex.toFloat(),
                animationSpec = MyMarkMotion.glide(),
                label = "glassPillGlide"
            )
            // Gold oval for the selected tab — glides, never jumps.
            Box(
                Modifier
                    .offset(x = pillOffset)
                    .size(width = pillWidth, height = maxHeight)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFFFFC61A), Color(0xFFF5A301)))
                    )
            )
            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, tab ->
                    val selected = index == selectedIndex
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .fluidClickable {
                                when (tab.screen) {
                                    AppScreen.HOME -> onHome()
                                    AppScreen.CREATE -> onCreate()
                                    AppScreen.SETTINGS -> onSettings()
                                    else -> onPhotos()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = tab.description,
                            tint = if (selected) Color.Black else Color.White,
                            modifier = Modifier.size(27.dp)
                        )
                    }
                }
            }
        }

        // No separate camera circle on any screen (removed by request) —
        // the glass capsule spans the full width everywhere; photos are
        // added from the gallery tab or by tapping a template.
    }
}
