package com.mymark.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mymark.app.editor.EditorViewModel
import com.mymark.app.ui.MyMarkApp
import com.mymark.app.ui.theme.MyMarkTheme

class MainActivity : ComponentActivity() {

    private val editorViewModel: EditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingImage(intent)
        setContent {
            val appSettings by editorViewModel.settings.collectAsStateWithLifecycle()
            MyMarkTheme(darkTheme = appSettings.darkMode) {
                MyMarkApp(editorViewModel = editorViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingImage(intent)
    }

    /** Gallery "Open with / Share to MyMark" lands here. */
    @Suppress("DEPRECATION")
    private fun handleIncomingImage(intent: Intent?) {
        val uri: Uri? = when (intent?.action) {
            Intent.ACTION_SEND -> intent.getParcelableExtra(Intent.EXTRA_STREAM)
            Intent.ACTION_VIEW -> intent.data
            else -> null
        }
        uri?.let {
            try {
                contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) { /* picker grants are already persistable; share grants may not be */ }
            editorViewModel.onPhotoPicked(it)
        }
    }
}
