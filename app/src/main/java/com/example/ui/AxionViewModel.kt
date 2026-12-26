package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AxionRepository
import com.example.data.AxionSettings
import com.example.data.KeyMappingEntity
import com.example.data.PlaybackHistoryEntity
import com.example.data.SheetEntity
import com.example.engine.GeminiAnalysisResult
import com.example.engine.GeminiSheetAnalyzer
import com.example.engine.ParsedSheet
import com.example.engine.PianoPlaybackEngine
import com.example.engine.PlaybackState
import com.example.engine.RobloxSheetParser
import com.example.service.AxionAccessibilityService
import com.example.service.FloatingPlayerService
import com.example.service.PermissionSnapshot
import com.example.service.PermissionStatusHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GeminiUiState {
    data object Idle : GeminiUiState
    data class Loading(val statusMessage: String) : GeminiUiState
    data class Success(val result: GeminiAnalysisResult) : GeminiUiState
    data class Error(val message: String) : GeminiUiState
}

sealed interface ConnectionTestState {
    data object Idle : ConnectionTestState
    data object Testing : ConnectionTestState
    data class Success(val message: String) : ConnectionTestState
    data class Error(val message: String) : ConnectionTestState
}

class AxionViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = AxionRepository.getInstance(appContext)
    private val engine = PianoPlaybackEngine.getInstance(appContext)
    private val geminiAnalyzer = GeminiSheetAnalyzer()

    val playbackState: StateFlow<PlaybackState> = engine.state

    val sheets: StateFlow<List<SheetEntity>> = repository.allSheets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val keyMappings: StateFlow<List<KeyMappingEntity>> = repository.allKeyMappings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<PlaybackHistoryEntity>> = repository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AxionSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AxionSettings())

    private val _permissions = MutableStateFlow(PermissionStatusHelper.check(appContext))
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    // Editor state
    private val _editorSheetId = MutableStateFlow(0L)
    val editorSheetId: StateFlow<Long> = _editorSheetId.asStateFlow()

    private val _editorTitle = MutableStateFlow("Ode to Joy")
    val editorTitle: StateFlow<String> = _editorTitle.asStateFlow()

    private val _editorText = MutableStateFlow("")
    val editorText: StateFlow<String> = _editorText.asStateFlow()

    private val _editorParsed = MutableStateFlow<ParsedSheet?>(null)
    val editorParsed: StateFlow<ParsedSheet?> = _editorParsed.asStateFlow()

    // AI Parser state
    private val _aiInputText = MutableStateFlow("")
    val aiInputText: StateFlow<String> = _aiInputText.asStateFlow()

    private val _aiHintText = MutableStateFlow("")
    val aiHintText: StateFlow<String> = _aiHintText.asStateFlow()

    private val _geminiState = MutableStateFlow<GeminiUiState>(GeminiUiState.Idle)
    val geminiState: StateFlow<GeminiUiState> = _geminiState.asStateFlow()

    private val _connectionTestState = MutableStateFlow<ConnectionTestState>(ConnectionTestState.Idle)
    val connectionTestState: StateFlow<ConnectionTestState> = _connectionTestState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            val all = repository.allSheets.first()
            val mappings = repository.getKeyMappingsOnce()
            val savedSettings = repository.settings.first()
            val activeSheet = all.find { it.id == savedSettings.activeSheetId } ?: all.firstOrNull()
            if (activeSheet != null) {
                loadSheetIntoEditorAndPlayer(activeSheet, mappings, autoNotice = false)
            }
            refreshPermissions()
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun refreshPermissions() {
        val pkg = settings.value.robloxPackageName
        val snap = PermissionStatusHelper.check(appContext, pkg)
        _permissions.value = snap
        engine.setAccessibilityStatus(snap.accessibilityEnabled && AxionAccessibilityService.instance != null)
    }

    // --- Sheet Editor ---
    fun updateEditorTitle(title: String) {
        _editorTitle.value = title
    }

    fun updateEditorText(text: String) {
        _editorText.value = text
        reparseEditor()
    }

    fun reparseEditor() {
        val raw = _editorText.value
        val fallback = _editorTitle.value.ifBlank { "Untitled Sheet" }
        val parsed = RobloxSheetParser.parse(
            rawNotation = raw,
            fallbackTitle = fallback,
            defaultNoteDurationMs = settings.value.noteDurationMs,
            keyMappings = keyMappings.value
        )
        _editorParsed.value = parsed
        if (parsed.title != fallback && _editorTitle.value.isBlank()) {
            _editorTitle.value = parsed.title
        }
    }

    fun newBlankSheet() {
        _editorSheetId.value = 0L
        _editorTitle.value = "New Roblox Sheet"
        _editorText.value = "# title: New Roblox Sheet\nbpm=120\n[8tu] o [5ry] i | [6ep] s [4ip] a"
        reparseEditor()
    }

    fun selectSheetToLoad(sheet: SheetEntity) {
        loadSheetIntoEditorAndPlayer(sheet, keyMappings.value, autoNotice = true)
    }

    private fun loadSheetIntoEditorAndPlayer(
        sheet: SheetEntity,
        mappings: List<KeyMappingEntity>,
        autoNotice: Boolean
    ) {
        _editorSheetId.value = sheet.id
        _editorTitle.value = sheet.title
        _editorText.value = sheet.rawNotation
        val parsed = RobloxSheetParser.parse(
            rawNotation = sheet.rawNotation,
            fallbackTitle = sheet.title,
            defaultNoteDurationMs = settings.value.noteDurationMs,
            keyMappings = mappings
        )
        _editorParsed.value = parsed
        engine.loadParsedSheet(sheet.id, parsed.title, parsed.events, sheet.source)
        viewModelScope.launch {
            repository.settingsStore.updateActiveSheetId(sheet.id)
        }
        if (autoNotice) {
            showMessage("Loaded \"${parsed.title}\" (${parsed.events.size} events)")
        }
    }

    fun saveEditorSheet(loadToPlayer: Boolean = true) {
        reparseEditor()
        val parsed = _editorParsed.value ?: return
        if (parsed.events.isEmpty()) {
            showMessage("No playable notes found. Check notation before saving.")
            return
        }
        viewModelScope.launch {
            val title = _editorTitle.value.trim().ifBlank { parsed.title }
            val entity = SheetEntity(
                id = _editorSheetId.value,
                title = title,
                rawNotation = _editorText.value,
                bpm = parsed.detectedBpm,
                noteCount = parsed.events.sumOf { it.keys.size },
                chordCount = parsed.chordCount,
                durationMs = parsed.totalDurationMs,
                source = if (_editorSheetId.value == 0L) "Manual" else "Edited"
            )
            val id = repository.saveSheet(entity)
            _editorSheetId.value = id
            repository.settingsStore.updateActiveSheetId(id)
            if (loadToPlayer) {
                engine.loadParsedSheet(id, title, parsed.events, entity.source)
            }
            showMessage("Saved \"$title\" locally (${parsed.events.size} events)")
        }
    }

    fun deleteSheet(sheet: SheetEntity) {
        viewModelScope.launch {
            repository.deleteSheet(sheet)
            if (_editorSheetId.value == sheet.id) {
                _editorSheetId.value = 0L
            }
            showMessage("Deleted \"${sheet.title}\"")
        }
    }

    fun loadEditorIntoPlayer() {
        reparseEditor()
        val parsed = _editorParsed.value ?: return
        if (parsed.events.isEmpty()) {
            showMessage("Nothing to load — paste valid piano notes first.")
            return
        }
        val title = _editorTitle.value.trim().ifBlank { parsed.title }
        engine.loadParsedSheet(_editorSheetId.value, title, parsed.events, "Offline Parser")
        showMessage("Ready to play \"$title\" (${parsed.events.size} events)")
    }

    fun importTxtContent(fileName: String, content: String) {
        val cleanTitle = fileName.substringBeforeLast('.').ifBlank { "Imported Sheet" }
        _editorSheetId.value = 0L
        _editorTitle.value = cleanTitle
        _editorText.value = content
        reparseEditor()
        val count = _editorParsed.value?.events?.size ?: 0
        showMessage("Imported \"$cleanTitle\" ($count playable events)")
    }

    fun readFromRobloxPasteBox() {
        val service = AxionAccessibilityService.instance
        if (service == null) {
            showMessage("Enable AXION Accessibility Service in Permissions Setup first.")
            return
        }
        val text = service.readVisibleRobloxPasteBox()
        if (text.isNullOrBlank()) {
            showMessage("No visible editable paste box found in the active window.")
            return
        }
        engine.setLastReadBoxText(text)
        _editorSheetId.value = 0L
        _editorTitle.value = "Roblox Box Import"
        _editorText.value = text
        reparseEditor()
        val count = _editorParsed.value?.events?.size ?: 0
        showMessage("Read $count events from active Roblox paste box")
    }

    fun sendEditorToGemini() {
        _aiInputText.value = _editorText.value
    }

    // --- Playback Controls ---
    fun togglePlayPause() = engine.togglePlayPause()
    fun play() = engine.play()
    fun pause() = engine.pause()
    fun stop() = engine.stop(recordHistory = true)
    fun seekToProgress(fraction: Float) = engine.seekToProgress(fraction)
    fun setSpeed(speed: Float) = engine.setSpeed(speed)
    fun adjustSpeed(delta: Float) = engine.adjustSpeed(delta)
    fun setTranspose(semitones: Int) = engine.setTranspose(semitones)
    fun adjustTranspose(delta: Int) = engine.adjustTranspose(delta)
    fun setNoteDurationMs(ms: Int) = engine.setNoteDurationMs(ms)
    fun testKey(robloxKey: Char) = engine.testKey(robloxKey)

    fun toggleFloatingPlayer() {
        if (playbackState.value.isFloatingActive) {
            FloatingPlayerService.stopOverlay(appContext)
            showMessage("Floating player closed")
        } else {
            refreshPermissions()
            if (!_permissions.value.overlayGranted) {
                showMessage("Grant \"Display over other apps\" in Permissions Setup first.")
                return
            }
            FloatingPlayerService.startOverlay(appContext)
            showMessage("Floating player launched")
        }
    }

    // --- Gemini AI Parser ---
    fun updateAiInput(text: String) {
        _aiInputText.value = text
    }

    fun updateAiHint(hint: String) {
        _aiHintText.value = hint
    }

    fun analyzeWithGemini() {
        if (settings.value.offlineOnlyMode) {
            _geminiState.value = GeminiUiState.Error(
                "Offline-Only Mode is active. Disable it in API Settings to use Gemini AI."
            )
            return
        }
        val raw = _aiInputText.value.trim()
        if (raw.isEmpty()) {
            _geminiState.value = GeminiUiState.Error("Paste unfamiliar sheet notation or notes first.")
            return
        }
        viewModelScope.launch {
            _geminiState.value = GeminiUiState.Loading("Connecting to Gemini AI...")
            try {
                val result = geminiAnalyzer.analyzeSheetText(
                    rawSheet = raw,
                    hint = _aiHintText.value.trim(),
                    onStatus = { status ->
                        _geminiState.value = GeminiUiState.Loading(status)
                    }
                )
                _geminiState.value = GeminiUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini text analysis timed out", e)
                _geminiState.value = GeminiUiState.Error(
                    "Gemini request timed out. Try a shorter snippet or use the Offline Parser."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini text analysis failed", e)
                _geminiState.value = GeminiUiState.Error(
                    e.localizedMessage ?: "Gemini analysis failed. Offline parser remains available."
                )
            }
        }
    }

    fun analyzeSheetImageWithGemini(bitmap: Bitmap) {
        if (settings.value.offlineOnlyMode) {
            _geminiState.value = GeminiUiState.Error(
                "Offline-Only Mode is active. Disable it in API Settings to analyze images with Gemini."
            )
            return
        }
        viewModelScope.launch {
            _geminiState.value = GeminiUiState.Loading("Preparing selected sheet image...")
            try {
                val result = geminiAnalyzer.analyzeSheetImage(
                    bitmap = bitmap,
                    hint = _aiHintText.value.trim(),
                    onStatus = { status ->
                        _geminiState.value = GeminiUiState.Loading(status)
                    }
                )
                _geminiState.value = GeminiUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini image analysis timed out", e)
                _geminiState.value = GeminiUiState.Error(
                    "Image analysis timed out. Please try a clearer or cropped sheet image."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini image analysis failed", e)
                _geminiState.value = GeminiUiState.Error(
                    e.localizedMessage ?: "Failed to analyze the selected sheet image."
                )
            }
        }
    }

    fun applyGeminiResultToPlayer(result: GeminiAnalysisResult, saveToLibrary: Boolean = true) {
        if (result.events.isEmpty()) {
            showMessage("No validated playable events returned by Gemini.")
            return
        }
        val notationToStore = result.normalizedNotation.ifBlank {
            result.events.joinToString(" ") { it.displayLabel }
        }
        _editorTitle.value = result.detectedTitle
        _editorText.value = "# title: ${result.detectedTitle}\nbpm=${result.suggestedBpm}\n$notationToStore"
        reparseEditor()
        engine.loadParsedSheet(0L, result.detectedTitle, result.events, "Gemini AI")

        if (saveToLibrary) {
            viewModelScope.launch {
                val id = repository.saveSheet(
                    SheetEntity(
                        title = result.detectedTitle,
                        rawNotation = _editorText.value,
                        bpm = result.suggestedBpm,
                        noteCount = result.events.sumOf { it.keys.size },
                        chordCount = result.events.count { it.isChord },
                        durationMs = result.events.lastOrNull()?.let { it.timeMs + it.durationMs } ?: 0L,
                        source = "Gemini AI"
                    )
                )
                _editorSheetId.value = id
                repository.settingsStore.updateActiveSheetId(id)
                showMessage("Saved & loaded \"${result.detectedTitle}\" (${result.events.size} validated events)")
            }
        } else {
            showMessage("Loaded \"${result.detectedTitle}\" into player")
        }
    }

    fun testGeminiConnection() {
        if (settings.value.offlineOnlyMode) {
            _connectionTestState.value = ConnectionTestState.Error(
                "Offline-Only Mode is enabled. Disable it first to ping Gemini."
            )
            return
        }
        viewModelScope.launch {
            _connectionTestState.value = ConnectionTestState.Testing
            try {
                val (ok, message) = geminiAnalyzer.testConnection()
                _connectionTestState.value = if (ok) {
                    ConnectionTestState.Success(message)
                } else {
                    ConnectionTestState.Error(message)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini connection test timed out", e)
                _connectionTestState.value = ConnectionTestState.Error("Connection timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini connection test failed", e)
                _connectionTestState.value = ConnectionTestState.Error(
                    e.localizedMessage ?: "Gemini connection failed."
                )
            }
        }
    }

    // --- Key Mapping ---
    fun updateKeyMapping(mapping: KeyMappingEntity) {
        viewModelScope.launch {
            repository.updateKeyMapping(mapping)
            reparseEditor()
            showMessage("Updated mapping for '${mapping.robloxKey}'")
        }
    }

    fun resetKeyMappings() {
        viewModelScope.launch {
            repository.resetDefaultKeyMappings()
            reparseEditor()
            showMessage("Restored standard 61-key Roblox piano layout")
        }
    }

    // --- History ---
    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch { repository.deleteHistoryById(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            showMessage("Playback history cleared")
        }
    }

    fun replayFromHistory(entry: PlaybackHistoryEntity) {
        viewModelScope.launch {
            val sheet = repository.getSheetById(entry.sheetId)
                ?: sheets.value.find { it.title == entry.sheetTitle }
            if (sheet != null) {
                loadSheetIntoEditorAndPlayer(sheet, keyMappings.value, autoNotice = false)
                engine.setSpeed(entry.speedMultiplier)
                engine.setTranspose(entry.transposeSemitones)
                engine.play()
                showMessage("Replaying \"${sheet.title}\"")
            } else {
                showMessage("Source sheet is no longer in your library.")
            }
        }
    }

    // --- Settings ---
    fun updateFloatingOpacity(opacity: Float) {
        viewModelScope.launch { repository.settingsStore.updateFloatingOpacity(opacity) }
    }

    fun updateFloatingCompactMode(compact: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateFloatingCompactMode(compact) }
    }

    fun updateArpeggioGap(ms: Int) {
        viewModelScope.launch { repository.settingsStore.updateArpeggioGap(ms) }
    }

    fun updateAutoStopOnRobloxClose(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateAutoStopOnRobloxClose(enabled) }
    }

    fun updateAudioPreviewEnabled(enabled: Boolean) {
        engine.setAudioPreviewEnabled(enabled)
    }

    fun updateOfflineOnlyMode(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateOfflineOnlyMode(enabled) }
    }

    fun updateRobloxPackageName(pkg: String) {
        viewModelScope.launch {
            repository.settingsStore.updateRobloxPackageName(pkg)
            refreshPermissions()
        }
    }

    companion object {
        private const val TAG = "AxionViewModel"
    }
}
