package com.mymark.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mymark.app.editor.EditorViewModel
import com.mymark.app.ui.screens.CreateScreen
import com.mymark.app.ui.screens.EditorScreen
import com.mymark.app.ui.screens.HomeScreen
import com.mymark.app.ui.screens.SettingsScreen
import com.mymark.app.ui.theme.MyMarkGold
import com.mymark.app.ui.theme.MyMarkMotion
import com.mymark.app.ui.theme.MyMarkSurface

enum class AppScreen(val label: String) {
    HOME("Home"),
    CREATE("Create"),
    EDITOR("Editor"),
    SETTINGS("Settings"),
}

/**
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

    Scaffold(
        containerColor = Color.Black,
        bottomBar = {
            if (screen != AppScreen.EDITOR) {
                NavigationBar(containerColor = MyMarkSurface) {
                    BottomItem(
                        selected = screen == AppScreen.HOME,
                        label = "Home",
                        icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                        onClick = { screen = AppScreen.HOME }
                    )
                    BottomItem(
                        selected = screen == AppScreen.CREATE,
                        label = "Create",
                        icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = "Create") },
                        onClick = { screen = AppScreen.CREATE }
                    )
                    BottomItem(
                        selected = false,
                        label = "Photos",
                        icon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = "Photos") },
                        onClick = pickPhoto
                    )
                    BottomItem(
                        selected = screen == AppScreen.SETTINGS,
                        label = "Settings",
                        icon = { Icon(Icons.Filled.Settings, contentDescription = "Settings") },
                        onClick = { screen = AppScreen.SETTINGS }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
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
                label = "screenTransition"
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
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BottomItem(
    selected: Boolean,
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = icon,
        label = { Text(label) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Color.Black,
            selectedTextColor = MyMarkGold,
            indicatorColor = MyMarkGold,
            unselectedIconColor = Color(0xFFB9B0A0),
            unselectedTextColor = Color(0xFFB9B0A0),
        )
    )
}
