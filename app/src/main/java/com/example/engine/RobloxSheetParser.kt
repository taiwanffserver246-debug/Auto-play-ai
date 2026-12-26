package com.example.engine

import com.example.data.KeyMappingEntity

/**
 * Offline Roblox Virtual Piano sheet parser.
 * Supports:
 * - Simultaneous chords inside brackets: [qwerty], [135], [q e t]
 * - Fast arpeggiated runs inside parentheses or curly braces: (ert), {tyu}
 * - Timing markers: spaces (beat rest), | (bar pause), - / . (short rest), line breaks
 * - Metadata headers: # title: My Song, bpm=120, [bpm:140], tempo=95
 * - Local validation against saved KeyMappingEntity rows.
 */
object RobloxSheetParser {

    private val BPM_REGEX = Regex("""(?i)(?:\[\s*bpm\s*[:=]\s*(\d{2,3})\s*\]|(?:bpm|tempo)\s*[:=]\s*(\d{2,3}))""")
    private val TITLE_REGEX = Regex("""(?i)^(?:#|//)\s*title\s*[:=]\s*(.+)$""")

    fun parse(
        rawNotation: String,
        fallbackTitle: String = "Untitled Sheet",
        defaultNoteDurationMs: Int = 140,
        keyMappings: List<KeyMappingEntity> = emptyList()
    ): ParsedSheet {
        val supportedMap = if (keyMappings.isNotEmpty()) {
            keyMappings.associate { it.robloxKey[0] to it.isSupported }
        } else {
            emptyMap()
        }

        val warnings = mutableListOf<ParseWarning>()
        val events = mutableListOf<NoteEvent>()
        val unsupportedKeys = linkedSetOf<Char>()
        val uniqueKeys = linkedSetOf<Char>()

        var title = fallbackTitle.ifBlank { "Untitled Sheet" }
        var bpm = 120
        var cursorMs = 0L

        val lines = rawNotation.replace("\r\n", "\n").split('\n')

        for ((lineIndex, rawLine) in lines.withIndex()) {
            val lineNum = lineIndex + 1
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue

            // Check title header
            TITLE_REGEX.find(trimmed)?.let { match ->
                val extracted = match.groupValues[1].trim()
                if (extracted.isNotEmpty()) {
                    title = extracted
                }
                return@let
            }

            // Skip pure comments after checking metadata
            if (trimmed.startsWith("#") || trimmed.startsWith("//")) {
                BPM_REGEX.find(trimmed)?.let { m ->
                    val valStr = m.groupValues[1].ifEmpty { m.groupValues[2] }
                    valStr.toIntOrNull()?.let { bpm = it.coerceIn(40, 280) }
                }
                continue
            }

            // Extract inline BPM declarations and remove them from playable stream
            var line = rawLine
            BPM_REGEX.findAll(line).forEach { m ->
                val valStr = m.groupValues[1].ifEmpty { m.groupValues[2] }
                valStr.toIntOrNull()?.let {
                    bpm = it.coerceIn(40, 280)
                    warnings.add(
                        ParseWarning(
                            line = lineNum,
                            token = m.value,
                            message = "Tempo set to $bpm BPM",
                            severity = WarningSeverity.INFO
                        )
                    )
                }
            }
            line = BPM_REGEX.replace(line, " ")

            val beatMs = (60_000.0 / bpm).toLong().coerceIn(180L, 1500L)
            val eighthMs = (beatMs / 2L).coerceAtLeast(95L)
            val fastRunMs = (beatMs / 4L).coerceAtLeast(55L)
            val noteDur = defaultNoteDurationMs.toLong().coerceIn(40L, 400L)

            var i = 0
            while (i < line.length) {
                val ch = line[i]
                when {
                    ch == '[' -> {
                        val closeIdx = line.indexOf(']', startIndex = i + 1)
                        if (closeIdx == -1) {
                            warnings.add(
                                ParseWarning(
                                    line = lineNum,
                                    token = line.substring(i).take(12),
                                    message = "Unclosed chord bracket '['",
                                    severity = WarningSeverity.ERROR
                                )
                            )
                            i++
                            continue
                        }
                        val inside = line.substring(i + 1, closeIdx)
                        val chordKeys = mutableListOf<Char>()
                        for (c in inside) {
                            if (c.isWhitespace()) continue
                            if (RobloxPianoScale.isValidKey(c)) {
                                chordKeys.add(c)
                                uniqueKeys.add(c)
                                if (supportedMap[c] == false) {
                                    unsupportedKeys.add(c)
                                    warnings.add(
                                        ParseWarning(
                                            line = lineNum,
                                            token = c.toString(),
                                            message = "Key '$c' is marked unsupported in Key Mapping",
                                            severity = WarningSeverity.WARNING
                                        )
                                    )
                                }
                            } else {
                                unsupportedKeys.add(c)
                                warnings.add(
                                    ParseWarning(
                                        line = lineNum,
                                        token = c.toString(),
                                        message = "Ignored invalid character '$c' inside chord",
                                        severity = WarningSeverity.WARNING
                                    )
                                )
                            }
                        }
                        if (chordKeys.isNotEmpty()) {
                            events.add(
                                NoteEvent(
                                    index = events.size,
                                    timeMs = cursorMs,
                                    durationMs = noteDur,
                                    keys = chordKeys.distinct(),
                                    rawToken = "[$inside]",
                                    isChord = chordKeys.distinct().size > 1
                                )
                            )
                            cursorMs += eighthMs
                        } else {
                            warnings.add(
                                ParseWarning(
                                    line = lineNum,
                                    token = "[$inside]",
                                    message = "Empty chord group",
                                    severity = WarningSeverity.WARNING
                                )
                            )
                        }
                        i = closeIdx + 1
                    }

                    ch == '(' || ch == '{' -> {
                        val expectedClose = if (ch == '(') ')' else '}'
                        val closeIdx = line.indexOf(expectedClose, startIndex = i + 1)
                        if (closeIdx == -1) {
                            warnings.add(
                                ParseWarning(
                                    line = lineNum,
                                    token = line.substring(i).take(12),
                                    message = "Unclosed run group '$ch'",
                                    severity = WarningSeverity.WARNING
                                )
                            )
                            i++
                            continue
                        }
                        val inside = line.substring(i + 1, closeIdx)
                        for (c in inside) {
                            if (c.isWhitespace()) continue
                            if (RobloxPianoScale.isValidKey(c)) {
                                uniqueKeys.add(c)
                                if (supportedMap[c] == false) unsupportedKeys.add(c)
                                events.add(
                                    NoteEvent(
                                        index = events.size,
                                        timeMs = cursorMs,
                                        durationMs = fastRunMs.coerceAtMost(noteDur),
                                        keys = listOf(c),
                                        rawToken = "$ch$c$expectedClose",
                                        isChord = false
                                    )
                                )
                                cursorMs += fastRunMs
                            } else {
                                unsupportedKeys.add(c)
                            }
                        }
                        i = closeIdx + 1
                    }

                    ch == '|' -> {
                        cursorMs += eighthMs
                        i++
                    }

                    ch == '-' || ch == '.' || ch == '_' -> {
                        cursorMs += (eighthMs * 0.75).toLong()
                        i++
                    }

                    ch.isWhitespace() -> {
                        cursorMs += (eighthMs * 0.65).toLong()
                        i++
                    }

                    RobloxPianoScale.isValidKey(ch) -> {
                        uniqueKeys.add(ch)
                        if (supportedMap[ch] == false) {
                            unsupportedKeys.add(ch)
                            warnings.add(
                                ParseWarning(
                                    line = lineNum,
                                    token = ch.toString(),
                                    message = "Key '$ch' is disabled/unsupported in Key Mapping",
                                    severity = WarningSeverity.WARNING
                                )
                            )
                        }
                        events.add(
                            NoteEvent(
                                index = events.size,
                                timeMs = cursorMs,
                                durationMs = noteDur,
                                keys = listOf(ch),
                                rawToken = ch.toString(),
                                isChord = false
                            )
                        )
                        cursorMs += eighthMs
                        i++
                    }

                    else -> {
                        if (ch != ',' && ch != ';' && ch != ':' && ch != ']' && ch != ')' && ch != '}') {
                            unsupportedKeys.add(ch)
                            warnings.add(
                                ParseWarning(
                                    line = lineNum,
                                    token = ch.toString(),
                                    message = "Unsupported token '$ch' skipped",
                                    severity = WarningSeverity.WARNING
                                )
                            )
                        }
                        i++
                    }
                }
            }

            // Phrase break between lines
            if (events.isNotEmpty()) {
                cursorMs += (eighthMs * 0.5).toLong()
            }
        }

        val totalDuration = events.lastOrNull()?.let { it.timeMs + it.durationMs } ?: 0L

        return ParsedSheet(
            title = title,
            rawNotation = rawNotation,
            events = events,
            warnings = warnings,
            detectedBpm = bpm,
            totalDurationMs = totalDuration,
            unsupportedKeys = unsupportedKeys,
            uniqueKeys = uniqueKeys
        )
    }

    /**
     * Validates structured events returned by Gemini AI before allowing playback.
     * Drops any malformed or unsupported note tokens and enforces strictly monotonic timestamps.
     */
    fun validateExternalEvents(
        rawEvents: List<NoteEvent>,
        maxEvents: Int = 600
    ): Pair<List<NoteEvent>, Int> {
        val valid = mutableListOf<NoteEvent>()
        var rejected = 0
        var lastTime = 0L

        for (event in rawEvents.take(maxEvents)) {
            val cleanKeys = event.keys.filter { RobloxPianoScale.isValidKey(it) }.distinct()
            if (cleanKeys.isEmpty()) {
                rejected++
                continue
            }
            val safeTime = event.timeMs.coerceAtLeast(lastTime)
            val safeDuration = event.durationMs.coerceIn(40L, 1200L)
            valid.add(
                NoteEvent(
                    index = valid.size,
                    timeMs = safeTime,
                    durationMs = safeDuration,
                    keys = cleanKeys,
                    rawToken = if (cleanKeys.size > 1) "[${cleanKeys.joinToString("")}]" else cleanKeys[0].toString(),
                    isChord = cleanKeys.size > 1,
                    sectionLabel = event.sectionLabel.take(40)
                )
            )
            lastTime = safeTime
        }
        if (rawEvents.size > maxEvents) {
            rejected += (rawEvents.size - maxEvents)
        }
        return valid to rejected
    }
}
