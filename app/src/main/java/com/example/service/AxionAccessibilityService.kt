package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.engine.PianoPlaybackEngine
import com.example.engine.RobloxPianoScale

/**
 * Authorized Accessibility Service for AXION Piano AI.
 * Strictly scoped to:
 * 1. Detecting Roblox foreground open/close events (for safety auto-stop).
 * 2. Reading a visible paste/edit box ONLY when the user explicitly triggers Read Box.
 * 3. Dispatching non-blocking gesture taps along the virtual piano keyboard strip during active playback.
 */
class AxionAccessibilityService : AccessibilityService() {

    private lateinit var engine: PianoPlaybackEngine

    override fun onServiceConnected() {
        super.onServiceConnected()
        engine = PianoPlaybackEngine.getInstance(applicationContext)
        instance = this
        engine.setAccessibilityStatus(true)
        Log.i(TAG, "AXION Accessibility Service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString() ?: return
            // Ignore our own overlay service window updates
            if (pkg == packageName || pkg == "com.android.systemui") return
            engine.onForegroundAppChanged(pkg)
        }
    }

    override fun onInterrupt() {
        Log.w(TAG, "AXION Accessibility Service interrupted")
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        cleanup()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cleanup()
        super.onDestroy()
    }

    private fun cleanup() {
        if (instance === this) {
            instance = null
        }
        if (::engine.isInitialized) {
            engine.setAccessibilityStatus(false)
            engine.onForegroundAppChanged("")
        }
    }

    /**
     * Explicitly triggered by user tap ("Read Box") to extract sheet text from the currently visible
     * editable or sheet-containing text box in Roblox. Never runs automatically in the background.
     */
    fun readVisibleRobloxPasteBox(): String? {
        val root = rootInActiveWindow ?: return null
        val candidates = mutableListOf<String>()
        collectTextCandidates(root, candidates, depth = 0)
        val best = candidates
            .map { it.trim() }
            .filter { it.length >= 2 }
            .maxByOrNull { scoreNotationLikelihood(it) }
        return best
    }

    private fun collectTextCandidates(
        node: AccessibilityNodeInfo?,
        out: MutableList<String>,
        depth: Int
    ) {
        if (node == null || depth > 14) return
        if (node.isEditable || node.className?.toString()?.contains("EditText", true) == true) {
            node.text?.toString()?.let { if (it.isNotBlank()) out.add(it) }
        }
        for (i in 0 until node.childCount) {
            collectTextCandidates(node.getChild(i), out, depth + 1)
        }
    }

    private fun scoreNotationLikelihood(text: String): Int {
        var score = 0
        if (text.contains('[') && text.contains(']')) score += 40
        if (text.contains('|')) score += 15
        val validChars = text.count { RobloxPianoScale.isValidKey(it) }
        score += validChars.coerceAtMost(80)
        return score
    }

    /**
     * Dispatches simultaneous piano key gesture strokes mapped proportionally across the lower
     * interactive landscape piano zone. Only called during active playback when Roblox is visible.
     */
    fun dispatchPianoNotes(keys: List<Char>, durationMs: Long, arpeggioGapMs: Long) {
        if (keys.isEmpty()) return
        val metrics = resources.displayMetrics
        val width = metrics.widthPixels.toFloat().coerceAtLeast(320f)
        val height = metrics.heightPixels.toFloat().coerceAtLeast(320f)

        val builder = GestureDescription.Builder()
        val safeDur = durationMs.coerceIn(35L, 350L)

        // Android GestureDescription supports up to 10 simultaneous strokes per gesture.
        val limited = keys.take(10)
        for ((idx, key) in limited.withIndex()) {
            val scaleIdx = RobloxPianoScale.indexOfKey(key).coerceAtLeast(0)
            val normalizedX = 0.06f + (scaleIdx.toFloat() / (RobloxPianoScale.SCALE_CHARS.length - 1)) * 0.88f
            val isBlack = RobloxPianoScale.isBlackKey(key)
            val normalizedY = if (isBlack) 0.72f else 0.84f

            val path = Path().apply {
                moveTo(width * normalizedX, height * normalizedY)
            }
            val startOffset = (idx * arpeggioGapMs).coerceIn(0L, 120L)
            builder.addStroke(
                GestureDescription.StrokeDescription(path, startOffset, safeDur)
            )
        }

        try {
            dispatchGesture(builder.build(), null, null)
        } catch (e: Exception) {
            Log.w(TAG, "Gesture dispatch skipped: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "AxionA11yService"

        @Volatile
        var instance: AxionAccessibilityService? = null
            private set
    }
}
