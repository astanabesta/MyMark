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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mymark.app.editor.EditorViewModel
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
 *  - no text labels, just icons,
 *  - and a separate, larger gold circle with the camera, overlapping the
 *    capsule's right edge.
 *
 * Screen changes are AnimatedContent with a spring slide + fade — screens
 * glide in from the side and the outgoing one floats out. No instant swaps.
 */
@Composable
fun MyMarkApp(editorViewModel: EditorViewModel) {
    val context = LocalContext.current
    var screen by remember { mutableStateOf(AppScreen.HOME) }
    val editorState by editorViewModel.state.collectAsStateWithLifecycle()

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
            modifier = Modifier.fillMaxSize()
        ) { target ->
            when (target) {
                AppScreen.HOME -> HomeScreen(
                    editorState = editorState,
                    onPickPhoto = pickPhoto,
                    onTemplateChosen = { templateId ->
                        editorViewModel.chooseTemplate(templateId)
                        pickPhoto()
                    },
                    onOpenEditor = { screen = AppScreen.EDITOR }
                )

                AppScreen.CREATE -> CreateScreen(
                    onNewFrame = { screen = AppScreen.EDITOR }
                )

                AppScreen.EDITOR -> EditorScreen(
                    viewModel = editorViewModel,
                    onBack = { screen = AppScreen.HOME },
                    onPickPhoto = pickPhoto
                )

                AppScreen.SETTINGS -> SettingsScreen(editorState = editorState)
            }
        }

        if (screen != AppScreen.EDITOR) {
            LiquidGlassBottomBar(
                screen = screen,
                onHome = { screen = AppScreen.HOME },
                onCreate = { screen = AppScreen.CREATE },
                onPhotos = pickPhoto,
                onSettings = { screen = AppScreen.SETTINGS },
                onCamera = pickPhoto,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun LiquidGlassBottomBar(
    screen: AppScreen,
    onHome: () -> Unit,
    onCreate: () -> Unit,
    onPhotos: () -> Unit,
    onSettings: () -> Unit,
    onCamera: () -> Unit,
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
        // --- Smoked liquid-glass capsule ---
        BoxWithConstraints(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.815f)
                .height(70.dp)
                .shadow(18.dp, RoundedCornerShape(50), clip = false)
                .clip(RoundedCornerShape(50))
                // Translucent smoke: whatever scrolls behind shows through.
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF3A3A3E).copy(alpha = 0.62f),
                            Color(0xFF101013).copy(alpha = 0.78f)
                        )
                    )
                )
                // Specular top edge of the glass.
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f))
                    ),
                    RoundedCornerShape(50)
                )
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

        // --- Separate gold camera circle, overlapping the capsule ---
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .size(86.dp)
                .shadow(16.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFFFC61A), Color(0xFFF5A301))))
                .fluidClickable { onCamera() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.CameraAlt,
                contentDescription = "Add a photo",
                tint = Color.Black,
                modifier = Modifier.size(38.dp)
            )
        }
    }
}
