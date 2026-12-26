package com.example.engine

import android.content.Context
import android.os.SystemClock
import com.example.data.AxionRepository
import com.example.data.PlaybackHistoryEntity
import com.example.service.AxionAccessibilityService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Singleton millisecond-accurate playback scheduler shared between the Compose UI and FloatingPlayerService.
 * Uses SystemClock.elapsedRealtime() monotonic clock for drift-free chord & note scheduling.
 */
class PianoPlaybackEngine private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val repository = AxionRepository.getInstance(appContext)

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var loadedEvents: List<NoteEvent> = emptyList()
    private var playbackJob: Job? = null
    private var currentEventCursor: Int = 0
    private var sessionStartMs: Long = 0L
    private var notesDispatchedInSession: Int = 0
    private var autoStopOnRobloxClose: Boolean = true
    private var configuredRobloxPackage: String = "com.roblox.client"

    init {
        scope.launch {
            repository.settings.collect { settings ->
                autoStopOnRobloxClose = settings.autoStopOnRobloxClose
                configuredRobloxPackage = settings.robloxPackageName
                _state.update {
                    it.copy(
                        speed = settings.defaultSpeed,
                        transpose = settings.defaultTranspose,
                        noteDurationMs = settings.noteDurationMs,
                        arpeggioGapMs = settings.chordArpeggioGapMs,
                        audioPreviewEnabled = settings.audioPreviewEnabled
                    )
                }
            }
        }
    }

    fun getConfiguredRobloxPackage(): String = configuredRobloxPackage

    fun getLoadedEvents(): List<NoteEvent> = loadedEvents

    fun loadParsedSheet(
        sheetId: Long,
        title: String,
        events: List<NoteEvent>,
        sourceLabel: String = "Offline"
    ) {
        stop(recordHistory = false)
        loadedEvents = events
        currentEventCursor = 0
        val totalDuration = events.lastOrNull()?.let { it.timeMs + it.durationMs } ?: 0L
        _state.update {
            it.copy(
                status = PlaybackStatus.IDLE,
                sheetId = sheetId,
                sheetTitle = title.ifBlank { "Untitled Sheet" },
                sourceLabel = sourceLabel,
                currentEventIndex = -1,
                totalEvents = events.size,
                currentTimeMs = 0L,
                totalDurationMs = totalDuration,
                currentNotes = emptyList(),
                currentRawToken = events.firstOrNull()?.displayLabel ?: "—",
                lastStatusMessage = "Loaded ${events.size} events ($sourceLabel)"
            )
        }
    }

    fun play() {
        val current = _state.value
        if (loadedEvents.isEmpty()) {
            _state.update { it.copy(lastStatusMessage = "Load or parse a piano sheet first") }
            return
        }
        if (current.status == PlaybackStatus.PLAYING) return

        if (current.status == PlaybackStatus.COMPLETED || currentEventCursor >= loadedEvents.size) {
            currentEventCursor = 0
        }

        if (currentEventCursor == 0) {
            sessionStartMs = System.currentTimeMillis()
            notesDispatchedInSession = 0
        }

        _state.update {
            it.copy(
                status = PlaybackStatus.PLAYING,
                lastStatusMessage = if (it.accessibilityConnected && it.robloxDetected) {
                    "Playing to Roblox Piano"
                } else {
                    "Playing preview audio"
                }
            )
        }
        startSchedulerLoop()
    }

    fun pause() {
        if (_state.value.status != PlaybackStatus.PLAYING) return
        playbackJob?.cancel()
        playbackJob = null
        _state.update {
            it.copy(
                status = PlaybackStatus.PAUSED,
                lastStatusMessage = "Paused at event ${currentEventCursor + 1}/${loadedEvents.size}"
            )
        }
    }

    fun togglePlayPause() {
        when (_state.value.status) {
            PlaybackStatus.PLAYING -> pause()
            PlaybackStatus.PAUSED, PlaybackStatus.IDLE, PlaybackStatus.STOPPED, PlaybackStatus.COMPLETED -> play()
        }
    }

    fun stop(recordHistory: Boolean = true) {
        val wasPlayingOrPaused = _state.value.status == PlaybackStatus.PLAYING ||
            _state.value.status == PlaybackStatus.PAUSED
        playbackJob?.cancel()
        playbackJob = null

        val playedCount = notesDispatchedInSession
        val snapshot = _state.value

        if (recordHistory && wasPlayingOrPaused && playedCount > 0) {
            persistHistory(snapshot, playedCount, completed = false)
        }

        currentEventCursor = 0
        notesDispatchedInSession = 0
        _state.update {
            it.copy(
                status = PlaybackStatus.STOPPED,
                currentEventIndex = -1,
                currentTimeMs = 0L,
                currentNotes = emptyList(),
                currentRawToken = loadedEvents.firstOrNull()?.displayLabel ?: "—",
                lastStatusMessage = "Playback stopped"
            )
        }
    }

    fun seekToProgress(fraction: Float) {
        if (loadedEvents.isEmpty()) return
        val clamped = fraction.coerceIn(0f, 1f)
        val total = _state.value.totalDurationMs.coerceAtLeast(1L)
        val targetMs = (total * clamped).toLong()
        val targetIdx = loadedEvents.indexOfFirst { it.timeMs >= targetMs }
            .let { if (it == -1) loadedEvents.lastIndex else it }

        val wasPlaying = _state.value.status == PlaybackStatus.PLAYING
        playbackJob?.cancel()
        playbackJob = null
        currentEventCursor = targetIdx
        val evt = loadedEvents[targetIdx]
        _state.update {
            it.copy(
                currentEventIndex = targetIdx,
                currentTimeMs = evt.timeMs,
                currentRawToken = evt.displayLabel,
                currentNotes = emptyList()
            )
        }
        if (wasPlaying) {
            startSchedulerLoop()
        }
    }

    fun setSpeed(speed: Float) {
        val clamped = ((speed * 10f).toInt() / 10f).coerceIn(0.5f, 2.0f)
        _state.update { it.copy(speed = clamped) }
        scope.launch { repository.settingsStore.updateSpeed(clamped) }
    }

    fun adjustSpeed(delta: Float) = setSpeed(_state.value.speed + delta)

    fun setTranspose(semitones: Int) {
        val clamped = semitones.coerceIn(-12, 12)
        _state.update { it.copy(transpose = clamped) }
        scope.launch { repository.settingsStore.updateTranspose(clamped) }
    }

    fun adjustTranspose(delta: Int) = setTranspose(_state.value.transpose + delta)

    fun setNoteDurationMs(ms: Int) {
        val clamped = ms.coerceIn(40, 400)
        _state.update { it.copy(noteDurationMs = clamped) }
        scope.launch { repository.settingsStore.updateNoteDuration(clamped) }
    }

    fun setAudioPreviewEnabled(enabled: Boolean) {
        _state.update { it.copy(audioPreviewEnabled = enabled) }
        scope.launch { repository.settingsStore.updateAudioPreviewEnabled(enabled) }
    }

    fun setFloatingActive(active: Boolean) {
        _state.update { it.copy(isFloatingActive = active) }
    }

    fun setAccessibilityStatus(connected: Boolean) {
        _state.update { it.copy(accessibilityConnected = connected) }
    }

    fun onForegroundAppChanged(packageName: String) {
        val isRoblox = packageName.equals(configuredRobloxPackage, ignoreCase = true) ||
            packageName.contains("roblox", ignoreCase = true)
        val wasRoblox = _state.value.robloxDetected
        _state.update { it.copy(robloxDetected = isRoblox) }

        if (wasRoblox && !isRoblox && autoStopOnRobloxClose && _state.value.status == PlaybackStatus.PLAYING) {
            stop(recordHistory = true)
            _state.update { it.copy(lastStatusMessage = "Auto-stopped because Roblox closed") }
        }
    }

    fun setLastReadBoxText(text: String) {
        _state.update {
            it.copy(
                lastReadBoxText = text,
                lastStatusMessage = "Read ${text.length} chars from active input box"
            )
        }
    }

    fun setStatusMessage(message: String) {
        _state.update { it.copy(lastStatusMessage = message) }
    }

    fun testKey(robloxKey: Char) {
        val transposed = RobloxPianoScale.transposeKey(robloxKey, _state.value.transpose) ?: robloxKey
        RobloxPianoSynth.playKeys(listOf(transposed), 220)
        _state.update {
            it.copy(
                currentNotes = listOf(transposed),
                currentRawToken = transposed.toString(),
                lastStatusMessage = "Tested key '$transposed' (${RobloxPianoScale.pitchNameFor(transposed)})"
            )
        }
    }

    private fun startSchedulerLoop() {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            try {
                var virtualAnchorMs = loadedEvents.getOrNull(currentEventCursor)?.timeMs ?: 0L
                var wallAnchorMs = SystemClock.elapsedRealtime()
                var lastSpeed = _state.value.speed

                while (currentEventCursor < loadedEvents.size) {
                    val cfg = _state.value
                    if (cfg.speed != lastSpeed) {
                        val nowWall = SystemClock.elapsedRealtime()
                        virtualAnchorMs += ((nowWall - wallAnchorMs) * lastSpeed).toLong()
                        wallAnchorMs = nowWall
                        lastSpeed = cfg.speed
                    }

                    val event = loadedEvents[currentEventCursor]
                    val targetOffsetVirtual = (event.timeMs - virtualAnchorMs).coerceAtLeast(0L)
                    val targetWallMs = wallAnchorMs + (targetOffsetVirtual / lastSpeed).toLong()

                    val waitMs = targetWallMs - SystemClock.elapsedRealtime()
                    if (waitMs > 12L) {
                        // Sleep in short slices so speed changes & pause/stop respond instantly
                        delay(minOf(waitMs, 40L))
                        continue
                    } else if (waitMs > 0L) {
                        delay(waitMs)
                    }

                    val transpose = _state.value.transpose
                    val transposedKeys = event.keys.mapNotNull {
                        RobloxPianoScale.transposeKey(it, transpose)
                    }.ifEmpty { event.keys }

                    // Dispatch to audio preview synth if enabled
                    if (_state.value.audioPreviewEnabled) {
                        val dur = (event.durationMs.toInt().coerceAtLeast(_state.value.noteDurationMs) / lastSpeed)
                            .toInt().coerceIn(50, 700)
                        RobloxPianoSynth.playKeys(transposedKeys, dur)
                    }

                    // Dispatch via Accessibility Service when active and Roblox is in foreground
                    val a11y = AxionAccessibilityService.instance
                    if (a11y != null && _state.value.robloxDetected) {
                        val gap = _state.value.arpeggioGapMs.toLong()
                        a11y.dispatchPianoNotes(transposedKeys, _state.value.noteDurationMs.toLong(), gap)
                    }

                    notesDispatchedInSession++
                    _state.update {
                        it.copy(
                            currentEventIndex = currentEventCursor,
                            currentTimeMs = event.timeMs,
                            currentNotes = transposedKeys,
                            currentRawToken = event.displayLabel
                        )
                    }
                    currentEventCursor++
                }

                // Completed full playback
                val endSnapshot = _state.value
                val playedCount = notesDispatchedInSession
                if (playedCount > 0) {
                    persistHistory(endSnapshot, playedCount, completed = true)
                }
                notesDispatchedInSession = 0
                currentEventCursor = 0
                _state.update {
                    it.copy(
                        status = PlaybackStatus.COMPLETED,
                        currentTimeMs = it.totalDurationMs,
                        currentNotes = emptyList(),
                        lastStatusMessage = "Playback finished (${it.totalEvents} events)"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    private fun persistHistory(snapshot: PlaybackState, playedCount: Int, completed: Boolean) {
        val elapsed = (System.currentTimeMillis() - sessionStartMs).coerceAtLeast(100L)
        scope.launch {
            repository.addHistoryEntry(
                PlaybackHistoryEntity(
                    sheetId = snapshot.sheetId,
                    sheetTitle = snapshot.sheetTitle,
                    playedAt = System.currentTimeMillis(),
                    durationMs = elapsed,
                    notesPlayed = playedCount,
                    totalNotes = snapshot.totalEvents,
                    speedMultiplier = snapshot.speed,
                    transposeSemitones = snapshot.transpose,
                    completed = completed,
                    source = snapshot.sourceLabel
                )
            )
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: PianoPlaybackEngine? = null

        fun getInstance(context: Context): PianoPlaybackEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PianoPlaybackEngine(context.applicationContext)
                    .also { INSTANCE = it }
            }
        }
    }
}
