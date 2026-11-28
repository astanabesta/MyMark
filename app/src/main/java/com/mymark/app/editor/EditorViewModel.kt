package com.mymark.app.editor

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mymark.app.data.brand.BrandRegistry
import com.mymark.app.data.brand.ExifReader
import com.mymark.app.data.brand.PhotoMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EditorViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("mymark_editor", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        EditorState(signature = prefs.getString("signature", "sajjid.onstreet") ?: "sajjid.onstreet")
    )
    val state: StateFlow<EditorState> = _state.asStateFlow()

    private val _selectedTab = MutableStateFlow(EditorTab.TEMPLATE)
    val selectedTab: StateFlow<EditorTab> = _selectedTab.asStateFlow()

    private val _isReadingExif = MutableStateFlow(false)
    val isReadingExif: StateFlow<Boolean> = _isReadingExif.asStateFlow()

    fun selectTab(tab: EditorTab) {
        _selectedTab.value = tab
    }

    /**
     * A photo was picked. Read EXIF off the main thread, detect the brand,
     * and — unless the user already picked a logo by hand — fluidly swap the
     * logo to the detected brand (the preview AnimatedContent does the motion).
     */
    fun onPhotoPicked(uri: Uri) {
        // A new photo starts centered and unzoomed; the user drags to frame.
        _state.update { it.copy(photoUri = uri, cropOffsetX = 0f, cropOffsetY = 0f, cropZoom = 1f) }
        viewModelScope.launch {
            _isReadingExif.value = true
            val meta: PhotoMeta = withContext(Dispatchers.IO) {
                ExifReader.read(getApplication(), uri)
            }
            _state.update { current ->
                val detectedLogo = BrandRegistry.defaultLogoForBrand(meta.brandId)
                current.copy(
                    meta = meta,
                    logoId = if (current.logoManuallyChosen) current.logoId else detectedLogo.id,
                    // Seed the parameter fields from EXIF so editing starts from truth.
                    apertureText = meta.aperture?.let { trimNumber(it) } ?: current.apertureText,
                    shutterText = meta.shutterDisplay().ifBlank { current.shutterText },
                    isoText = meta.iso?.toString() ?: current.isoText,
                    focalText = meta.focalDisplayMm?.toString() ?: current.focalText,
                    dateTimeText = meta.dateTimeDisplay.ifBlank { current.dateTimeText },
                    latitudeText = meta.latitude?.toString() ?: current.latitudeText,
                    longitudeText = meta.longitude?.toString() ?: current.longitudeText,
                )
            }
            _isReadingExif.value = false
        }
    }

    fun update(transform: (EditorState) -> EditorState) {
        _state.update(transform)
        // Persist the signature — it's personal branding, typed once.
        prefs.edit().putString("signature", _state.value.signature).apply()
    }

    fun chooseTemplate(id: String) = update { it.copy(templateId = id) }

    fun chooseLogo(id: String) = update { it.copy(logoId = id, logoManuallyChosen = true, customLogoUri = null) }

    fun chooseCustomLogo(uri: Uri) = update { it.copy(customLogoUri = uri, logoManuallyChosen = true) }

    fun resetDetection() = update {
        it.copy(
            logoManuallyChosen = false,
            logoId = BrandRegistry.defaultLogoForBrand(it.meta.brandId).id,
            customLogoUri = null
        )
    }

    private fun trimNumber(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else v.toString()
}
