package com.example.engine

import android.view.KeyEvent
import kotlin.math.pow

/**
 * Standard 61-key Roblox Virtual Piano scale ordered strictly from lowest pitch (C2) to highest (C7).
 */
object RobloxPianoScale {
    const val SCALE_CHARS: String =
        "1!2@34\$5%6^78*9(0qQwWeErtTyYuiIoOpPasSdDfgGhHjJklLzZxXcCvVbBnm"

    private val PITCH_NAMES = listOf(
        "C2", "C#2", "D2", "D#2", "E2", "F2", "F#2", "G2", "G#2", "A2", "A#2", "B2",
        "C3", "C#3", "D3", "D#3", "E3", "F3", "F#3", "G3", "G#3", "A3", "A#3", "B3",
        "C4", "C#4", "D4", "D#4", "E4", "F4", "F#4", "G4", "G#4", "A4", "A#4", "B4",
        "C5", "C#5", "D5", "D#5", "E5", "F5", "F#5", "G5", "G#5", "A5", "A#5", "B5",
        "C6", "C#6", "D6", "D#6", "E6", "F6", "F#6", "G6", "G#6", "A6", "A#6", "B6",
        "C7"
    )

    private val CHAR_TO_INDEX: Map<Char, Int> = SCALE_CHARS.withIndex().associate { it.value to it.index }

    fun indexOfKey(key: Char): Int = CHAR_TO_INDEX[key] ?: -1

    fun isValidKey(key: Char): Boolean = CHAR_TO_INDEX.containsKey(key)

    fun isBlackKey(key: Char): Boolean {
        val idx = indexOfKey(key)
        if (idx < 0) return false
        return PITCH_NAMES.getOrNull(idx)?.contains("#") == true
    }

    fun pitchNameFor(key: Char): String {
        val idx = indexOfKey(key)
        return if (idx in PITCH_NAMES.indices) PITCH_NAMES[idx] else "?"
    }

    fun frequencyHzFor(key: Char): Double {
        val idx = indexOfKey(key)
        if (idx < 0) return 440.0
        // Index 0 = C2 (MIDI 36). A4 (MIDI 69) = index 33 = 440 Hz.
        val midi = 36 + idx
        return 440.0 * 2.0.pow((midi - 69) / 12.0)
    }

    fun transposeKey(key: Char, semitones: Int): Char? {
        if (semitones == 0) return key
        val idx = indexOfKey(key)
        if (idx < 0) return null
        val target = idx + semitones
        return if (target in SCALE_CHARS.indices) SCALE_CHARS[target] else null
    }

    fun requiresShift(key: Char): Boolean {
        return key.isUpperCase() || key in "!@\$%^*("
    }

    fun baseUnshiftedChar(key: Char): Char = when (key) {
        '!' -> '1'
        '@' -> '2'
        '$' -> '4'
        '%' -> '5'
        '^' -> '6'
        '*' -> '8'
        '(' -> '9'
        else -> key.lowercaseChar()
    }

    fun androidKeyCodeFor(key: Char): Int = when (baseUnshiftedChar(key)) {
        '0' -> KeyEvent.KEYCODE_0
        '1' -> KeyEvent.KEYCODE_1
        '2' -> KeyEvent.KEYCODE_2
        '3' -> KeyEvent.KEYCODE_3
        '4' -> KeyEvent.KEYCODE_4
        '5' -> KeyEvent.KEYCODE_5
        '6' -> KeyEvent.KEYCODE_6
        '7' -> KeyEvent.KEYCODE_7
        '8' -> KeyEvent.KEYCODE_8
        '9' -> KeyEvent.KEYCODE_9
        'a' -> KeyEvent.KEYCODE_A
        'b' -> KeyEvent.KEYCODE_B
        'c' -> KeyEvent.KEYCODE_C
        'd' -> KeyEvent.KEYCODE_D
        'e' -> KeyEvent.KEYCODE_E
        'f' -> KeyEvent.KEYCODE_F
        'g' -> KeyEvent.KEYCODE_G
        'h' -> KeyEvent.KEYCODE_H
        'i' -> KeyEvent.KEYCODE_I
        'j' -> KeyEvent.KEYCODE_J
        'k' -> KeyEvent.KEYCODE_K
        'l' -> KeyEvent.KEYCODE_L
        'm' -> KeyEvent.KEYCODE_M
        'n' -> KeyEvent.KEYCODE_N
        'o' -> KeyEvent.KEYCODE_O
        'p' -> KeyEvent.KEYCODE_P
        'q' -> KeyEvent.KEYCODE_Q
        'r' -> KeyEvent.KEYCODE_R
        's' -> KeyEvent.KEYCODE_S
        't' -> KeyEvent.KEYCODE_T
        'u' -> KeyEvent.KEYCODE_U
        'v' -> KeyEvent.KEYCODE_V
        'w' -> KeyEvent.KEYCODE_W
        'x' -> KeyEvent.KEYCODE_X
        'y' -> KeyEvent.KEYCODE_Y
        'z' -> KeyEvent.KEYCODE_Z
        else -> KeyEvent.KEYCODE_UNKNOWN
    }

    fun keyCodeName(keyCode: Int): String {
        val raw = KeyEvent.keyCodeToString(keyCode)
        return raw.removePrefix("KEYCODE_")
    }

    fun registerLabel(index: Int): String = when {
        index < 17 -> "Lower (1-0)"
        index < 34 -> "Mid (q-p)"
        index < 49 -> "Upper (a-l)"
        else -> "High (z-m)"
    }
}

data class NoteEvent(
    val index: Int,
    val timeMs: Long,
    val durationMs: Long,
    val keys: List<Char>,
    val rawToken: String,
    val isChord: Boolean = keys.size > 1,
    val sectionLabel: String = ""
) {
    val displayLabel: String
        get() = if (keys.size == 1) keys[0].toString() else "[${keys.joinToString("")}]"
}

enum class WarningSeverity {
    INFO,
    WARNING,
    ERROR
}

data class ParseWarning(
    val line: Int,
    val token: String,
    val message: String,
    val severity: WarningSeverity = WarningSeverity.WARNING
)

data class ParsedSheet(
    val title: String,
    val rawNotation: String,
    val events: List<NoteEvent>,
    val warnings: List<ParseWarning>,
    val detectedBpm: Int,
    val totalDurationMs: Long,
    val unsupportedKeys: Set<Char>,
    val uniqueKeys: Set<Char>
) {
    val chordCount: Int get() = events.count { it.isChord }
    val singleNoteCount: Int get() = events.count { !it.isChord }
}

enum class PlaybackStatus {
    IDLE,
    PLAYING,
    PAUSED,
    COMPLETED,
    STOPPED
}

data class PlaybackState(
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val sheetId: Long = 0L,
    val sheetTitle: String = "No Sheet Loaded",
    val sourceLabel: String = "Offline",
    val currentEventIndex: Int = -1,
    val totalEvents: Int = 0,
    val currentTimeMs: Long = 0L,
    val totalDurationMs: Long = 0L,
    val currentNotes: List<Char> = emptyList(),
    val currentRawToken: String = "—",
    val speed: Float = 1.0f,
    val transpose: Int = 0,
    val noteDurationMs: Int = 140,
    val arpeggioGapMs: Int = 0,
    val audioPreviewEnabled: Boolean = true,
    val robloxDetected: Boolean = false,
    val accessibilityConnected: Boolean = false,
    val isFloatingActive: Boolean = false,
    val lastStatusMessage: String? = null,
    val lastReadBoxText: String? = null
) {
    val progress: Float
        get() = if (totalDurationMs <= 0L) 0f else (currentTimeMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
}

data class SuggestedMapping(
    val sourceToken: String,
    val robloxKey: String,
    val rationale: String
)

data class GeminiAnalysisResult(
    val detectedTitle: String,
    val suggestedBpm: Int,
    val detectedFormat: String,
    val normalizedNotation: String,
    val chordsAndBassSummary: String,
    val validationIssues: List<String>,
    val suggestedMappings: List<SuggestedMapping>,
    val events: List<NoteEvent>,
    val rejectedEventCount: Int,
    val modelUsed: String
)
