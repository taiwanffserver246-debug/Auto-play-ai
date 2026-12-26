package com.example.data

import com.example.engine.RobloxPianoScale

object DefaultPianoData {

    fun buildDefaultKeyMappings(): List<KeyMappingEntity> {
        return RobloxPianoScale.SCALE_CHARS.mapIndexed { idx, ch ->
            val keyCode = RobloxPianoScale.androidKeyCodeFor(ch)
            val requiresShift = RobloxPianoScale.requiresShift(ch)
            KeyMappingEntity(
                robloxKey = ch.toString(),
                androidKeyCode = keyCode,
                keyLabel = if (requiresShift) "SHIFT+${RobloxPianoScale.keyCodeName(keyCode)}" else RobloxPianoScale.keyCodeName(keyCode),
                requiresShift = requiresShift,
                isSupported = keyCode != android.view.KeyEvent.KEYCODE_UNKNOWN,
                displayOrder = idx,
                pitchName = RobloxPianoScale.pitchNameFor(ch)
            )
        }
    }

    fun buildStarterSheets(): List<SheetEntity> {
        val now = System.currentTimeMillis()
        val odeToJoy = """
            # title: Ode to Joy
            bpm=118
            [8u] [8u] i [8o] | [8o] i u [5y]
            [8t] [8t] y [8u] | u- y y--
            [8u] [8u] i [8o] | [8o] i u [5y]
            [8t] [8t] y [8u] | [5y]- t [8t]--
            [5y] y [8u] t | y [ui] u [8t]
            [5y] [ui] u [5y] | t y [5w]-
            [8u] [8u] i [8o] | [8o] i u [5y]
            [8t] [8t] y [8u] | [5y]- t [8t]
        """.trimIndent()

        val furElise = """
            # title: Fur Elise (Opening)
            bpm=132
            f D f D f a d s [6p]--
            t u p [7a]--
            u O a [6s]--
            u f D f D f a d s [6p]--
            t u p [7a]--
            u s a [6p]
        """.trimIndent()

        val moonlightCadence = """
            # title: Moonlight Arpeggio Study
            bpm=92
            [6up] s f [6up] s f [6up] s f [6up] s f
            [4ip] s f [4ip] s f [5oa] d g [5oa] d g
            [6up] s f [6up] s f [3uo] a f [3uo] a f
            [6up]-- [0eu]-- [6upsf]
        """.trimIndent()

        return listOf(
            SheetEntity(
                title = "Ode to Joy",
                rawNotation = odeToJoy,
                bpm = 118,
                noteCount = 56,
                chordCount = 16,
                durationMs = 24800L,
                source = "Built-in",
                createdAt = now - 3600_000L,
                updatedAt = now - 1000L
            ),
            SheetEntity(
                title = "Fur Elise (Opening)",
                rawNotation = furElise,
                bpm = 132,
                noteCount = 34,
                chordCount = 6,
                durationMs = 17500L,
                source = "Built-in",
                createdAt = now - 7200_000L,
                updatedAt = now - 2000L
            ),
            SheetEntity(
                title = "Moonlight Arpeggio Study",
                rawNotation = moonlightCadence,
                bpm = 92,
                noteCount = 26,
                chordCount = 19,
                durationMs = 18900L,
                source = "Built-in",
                createdAt = now - 10800_000L,
                updatedAt = now - 3000L
            )
        )
    }
}
