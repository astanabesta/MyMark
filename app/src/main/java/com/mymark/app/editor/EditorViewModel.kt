package com.mymark.app.editor

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mymark.app.BuildConfig
import com.mymark.app.data.brand.BrandRegistry
import com.mymark.app.data.brand.ExifReader
import com.mymark.app.data.brand.PhotoMeta
import com.mymark.app.update.AppUpdater
import com.mymark.app.update.UpdateInfo
import com.mymark.app.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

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

    // ---------------------------------------------------------------- settings

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings = AppSettings(
        autoDetectBrand = prefs.getBoolean("set_autoDetect", true),
        showDetectionBanner = prefs.getBoolean("set_showBanner", true),
        exportMaxPx = prefs.getInt("set_exportPx", 4000),
        jpegQuality = prefs.getInt("set_jpegQ", 90),
        keepExifOnExport = prefs.getBoolean("set_keepExif", true),
        autoCheckUpdates = prefs.getBoolean("set_autoUpdate", true),
        homeGridColumns = prefs.getInt("set_gridCols", 2),
        darkMode = prefs.getBoolean("set_darkMode", true),
    )

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _settings.update(transform)
        val s = _settings.value
        prefs.edit()
            .putBoolean("set_autoDetect", s.autoDetectBrand)
            .putBoolean("set_showBanner", s.showDetectionBanner)
            .putInt("set_exportPx", s.exportMaxPx)
            .putInt("set_jpegQ", s.jpegQuality)
            .putBoolean("set_keepExif", s.keepExifOnExport)
            .putBoolean("set_autoUpdate", s.autoCheckUpdates)
            .putInt("set_gridCols", s.homeGridColumns)
            .putBoolean("set_darkMode", s.darkMode)
            .apply()
    }

    fun resetSettings() = updateSettings { AppSettings() }

    // ---------------------------------------------------------------- updater

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    /** Quiet launch-time check: reports an update, never an error dialog. */
    fun checkForUpdates() = checkForUpdatesInternal(manual = false)

    /** Settings-button check: failures are surfaced to the user. */
    fun checkForUpdatesManually() = checkForUpdatesInternal(manual = true)

    private fun checkForUpdatesInternal(manual: Boolean) {
        val current = _updateState.value
        if (current is UpdateState.Checking || current is UpdateState.Downloading) return
        _updateState.value = UpdateState.Checking
        viewModelScope.launch {
            _updateState.value = try {
                val info = AppUpdater.fetchUpdate(BuildConfig.VERSION_NAME)
                if (info != null) UpdateState.Available(info)
                else UpdateState.UpToDate(BuildConfig.VERSION_NAME)
            } catch (e: Exception) {
                if (manual) {
                    UpdateState.Error("Could not check for updates (${e.javaClass.simpleName}). Check your connection.")
                } else {
                    UpdateState.Idle
                }
            }
        }
    }

    fun downloadUpdate(info: UpdateInfo) {
        _updateState.value = UpdateState.Downloading(info, 0f)
        viewModelScope.launch {
            try {
                val file = AppUpdater.downloadApk(getApplication(), info) { progress ->
                    _updateState.value = UpdateState.Downloading(info, progress)
                }
                _updateState.value = UpdateState.ReadyToInstall(info, file.absolutePath)
            } catch (e: Exception) {
                _updateState.value = UpdateState.Error("Update download failed (${e.javaClass.simpleName}).")
            }
        }
    }

    /** Opens the system installer (or the "allow from this source" screen first). */
    fun installDownloadedUpdate(info: UpdateInfo, filePath: String) {
        val context = getApplication<Application>()
        if (!AppUpdater.canInstallUnknownApps(context)) {
            _updateState.value = UpdateState.Error(
                "Allow MyMark to install updates: enable it on the next screen, then tap Install again."
            )
            context.startActivity(AppUpdater.unknownAppsSettingsIntent(context))
            // Keep the downloaded file ready for the second tap.
            _updateState.value = UpdateState.ReadyToInstall(info, filePath)
            return
        }
        try {
            context.startActivity(AppUpdater.installIntent(context, File(filePath)))
        } catch (e: Exception) {
            _updateState.value = UpdateState.Error("Could not open the installer (${e.javaClass.simpleName}).")
        }
    }

    fun dismissUpdate() {
        when (_updateState.value) {
            is UpdateState.Available, is UpdateState.Error, is UpdateState.ReadyToInstall ->
                _updateState.value = UpdateState.Idle
            else -> Unit
        }
    }

    // ---------------------------------------------------------------- editor

    fun selectTab(tab: EditorTab) {
        _selectedTab.value = tab
    }

    private var exifJob: Job? = null

    /**
     * A photo was picked. Read EXIF off the main thread, detect the brand,
     * and fluidly swap the logo to the detected brand.
     *
     * Detection is strictly PER PHOTO. The previous implementation leaked
     * state between photos, which is why a Samsung photo after a Xiaomi one
     * still showed Xiaomi:
     *  - a manual logo choice used to stick to every future photo,
     *  - the previous photo's EXIF job could finish late and overwrite the
     *    new photo's result,
     *  - old aperture/ISO/focal/date fields survived when the new photo
     *    had none of its own.
     * All three are reset/guarded below.
     */
    fun onPhotoPicked(uri: Uri) {
        exifJob?.cancel()
        _state.update {
            it.copy(
                photoUri = uri,
                // Nothing from the previous photo may survive into this one.
                meta = PhotoMeta(),
                logoId = if (_settings.value.autoDetectBrand) {
                    BrandRegistry.defaultLogoForBrand(BrandRegistry.UNKNOWN).id
                } else it.logoId,
                logoManuallyChosen = false,
                customLogoUri = null,
                apertureText = "",
                shutterText = "",
                isoText = "",
                focalText = "",
                dateTimeText = "",
                locationName = "",
                latitudeText = "",
                longitudeText = "",
                cropOffsetX = 0f,
                cropOffsetY = 0f,
                cropZoom = 1f
            )
        }
        exifJob = viewModelScope.launch {
            _isReadingExif.value = true
            val meta: PhotoMeta = withContext(Dispatchers.IO) {
                ExifReader.read(getApplication(), uri)
            }
            _state.update { current ->
                // A newer photo was picked while this EXIF was being read:
                // this result is stale and must not overwrite it.
                if (current.photoUri != uri) return@update current
                val detectedLogo = BrandRegistry.defaultLogoForBrand(meta.brandId)
                current.copy(
                    meta = meta,
                    logoId = if (_settings.value.autoDetectBrand) detectedLogo.id else current.logoId,
                    logoManuallyChosen = false,
                    // Seed the parameter fields from THIS photo's EXIF only.
                    apertureText = meta.aperture?.let { trimNumber(it) } ?: "",
                    shutterText = meta.shutterDisplay(),
                    isoText = meta.iso?.toString() ?: "",
                    focalText = meta.focalDisplayMm?.toString() ?: "",
                    dateTimeText = meta.dateTimeDisplay,
                    latitudeText = meta.latitude?.toString() ?: "",
                    longitudeText = meta.longitude?.toString() ?: "",
                )
            }
            if (_state.value.photoUri == uri) _isReadingExif.value = false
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

    /** Re-applies the logo detected from the current photo's EXIF. */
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
