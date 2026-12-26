package com.example.engine

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiSheetAnalyzer"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiSheetAnalyzer {

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "detectedTitle" to Schema.string(description = "Short descriptive song title"),
            "suggestedBpm" to Schema.integer(description = "Recommended playback BPM from 40 to 240"),
            "detectedFormat" to Schema.string(description = "Input notation format such as Virtual Piano, Note Names, Solfege, Numbered, or Mixed"),
            "normalizedNotation" to Schema.string(description = "Clean Roblox Virtual Piano notation using only keys from 1!2@34\$5%6^78*9(0qQwWeErtTyYuiIoOpPasSdDfgGhHjJklLzZxXcCvVbBnm with [chords], spaces, and | bars"),
            "chordsAndBassSummary" to Schema.string(description = "Concise explanation of detected chords, harmony, and bass patterns"),
            "validationIssues" to Schema.array(
                items = Schema.string(),
                description = "Invalid symbols, timing ambiguities, or fixes applied"
            ),
            "suggestedMappings" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sourceToken" to Schema.string(description = "Original token or pitch name"),
                        "robloxKey" to Schema.string(description = "Recommended single Roblox key character"),
                        "rationale" to Schema.string(description = "Short mapping reason")
                    )
                ),
                description = "Suggested key mappings for unusual or non-standard tokens"
            ),
            "events" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "timeMs" to Schema.integer(description = "Event start timestamp in milliseconds, non-negative and monotonic"),
                        "durationMs" to Schema.integer(description = "Note hold duration in milliseconds between 60 and 800"),
                        "keys" to Schema.string(description = "Simultaneous Roblox piano characters concatenated, e.g. 't' or '8u'"),
                        "label" to Schema.string(description = "Optional section or chord label")
                    ),
                    optionalProperties = listOf("label")
                ),
                description = "Structured chronological playable note events"
            )
        )
    )

    private val pingSchema = Schema.obj(
        properties = mapOf(
            "status" to Schema.string(description = "Return OK"),
            "message" to Schema.string(description = "Brief readiness confirmation")
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are AXION Piano AI, an expert Roblox Virtual Piano notation parser and music theory assistant.
            The standard 61-key Roblox piano scale from C2 (lowest) to C7 (highest) is strictly:
            1!2@34$5%6^78*9(0qQwWeErtTyYuiIoOpPasSdDfgGhHjJklLzZxXcCvVbBnm
            Convert unfamiliar notation (note names like C4 E4 G4, solfege Do Re Mi, numbered Jianpu, messy pasted tabs, or sheet screenshots) into accurate playable Roblox Virtual Piano notation and chronological note events.
            Rules:
            - Every character inside each event's 'keys' field MUST come from the 61-key scale above.
            - Keep event timestamps non-negative and monotonically increasing.
            - Group simultaneous chord tones together in a single event's 'keys' string.
            - Flag any unreadable or invalid tokens in 'validationIssues'.
            """.trimIndent()
        )
    }

    private fun structuredConfig(level: ThinkingLevel, schema: Schema, maxTokens: Int = 8192) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAnalysisModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = structuredConfig(ThinkingLevel.LOW, analysisSchema),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackAnalysisModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL, analysisSchema),
            systemInstruction = systemPrompt
        )
    }

    private val primaryPingModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = structuredConfig(ThinkingLevel.LOW, pingSchema, maxTokens = 1024)
        )
    }

    private val fallbackPingModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL, pingSchema, maxTokens = 1024)
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                block(primary, PRIMARY_MODEL_NAME)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            block(fallback, FALLBACK_MODEL_NAME)
        }
    }

    suspend fun analyzeSheetText(
        rawSheet: String,
        hint: String = "",
        onStatus: (String) -> Unit = {}
    ): GeminiAnalysisResult {
        val prompt = buildString {
            appendLine("Analyze and convert the following piano sheet text into structured Roblox Virtual Piano notation and playable events:")
            if (hint.isNotBlank()) {
                appendLine("User hint: $hint")
            }
            appendLine("---")
            appendLine(rawSheet.take(8000))
            appendLine("---")
            appendLine("Limit output events to the most essential chronological sequence (up to 160 events) so the JSON stays complete.")
        }

        val (jsonText, modelUsed) = runWithFallback(primaryAnalysisModel, fallbackAnalysisModel) { model, name ->
            onStatus("Streaming analysis from $name...")
            val buffer = StringBuilder()
            var receivedContent = false
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    receivedContent = true
                    buffer.append(delta)
                    if (receivedContent) {
                        onStatus("Receiving structured notes from $name (${buffer.length} chars)...")
                    }
                }
            }
            buffer.toString() to name
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
        return parseAndValidateResponse(jsonText, modelUsed)
    }

    suspend fun analyzeSheetImage(
        bitmap: Bitmap,
        hint: String = "",
        onStatus: (String) -> Unit = {}
    ): GeminiAnalysisResult {
        val scaled = scaleBitmapSafely(bitmap, maxDim = 1280)
        val promptContent = content {
            image(scaled)
            text(
                buildString {
                    appendLine("Extract the visible piano sheet notation, letter notes, or Roblox piano tab from this image.")
                    if (hint.isNotBlank()) {
                        appendLine("Context: $hint")
                    }
                    appendLine("Convert it to valid Roblox Virtual Piano notation and chronological note events (up to 140 events).")
                    appendLine("Report any blurry, cropped, or ambiguous notes in validationIssues.")
                }
            )
        }

        val (jsonText, modelUsed) = runWithFallback(primaryAnalysisModel, fallbackAnalysisModel) { model, name ->
            onStatus("Scanning selected image with $name...")
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStatus("Transcribing notation (${buffer.length} chars)...")
                }
            }
            buffer.toString() to name
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response for the selected image.")
        }
        return parseAndValidateResponse(jsonText, modelUsed)
    }

    suspend fun testConnection(): Pair<Boolean, String> {
        val (jsonText, modelUsed) = runWithFallback(primaryPingModel, fallbackPingModel) { model, name ->
            val buffer = StringBuilder()
            model.generateContentStream("Respond with status OK and message confirming AXION Piano AI is ready.")
                .collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                }
            buffer.toString() to name
        }
        val obj = JSONObject(jsonText)
        val status = obj.optString("status", "OK")
        val msg = obj.optString("message", "Connected successfully.")
        return (status.equals("OK", ignoreCase = true)) to "$modelUsed: $msg"
    }

    private fun parseAndValidateResponse(jsonText: String, modelUsed: String): GeminiAnalysisResult {
        val root = JSONObject(jsonText)
        val title = root.optString("detectedTitle", "AI Parsed Sheet").ifBlank { "AI Parsed Sheet" }
        val bpm = root.optInt("suggestedBpm", 120).coerceIn(40, 240)
        val format = root.optString("detectedFormat", "Unknown")
        val normalized = root.optString("normalizedNotation", "")
        val summary = root.optString("chordsAndBassSummary", "")

        val issues = mutableListOf<String>()
        root.optJSONArray("validationIssues")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) issues.add(item)
            }
        }

        val mappings = mutableListOf<SuggestedMapping>()
        root.optJSONArray("suggestedMappings")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val src = obj.optString("sourceToken").trim()
                val key = obj.optString("robloxKey").trim()
                val why = obj.optString("rationale").trim()
                if (src.isNotEmpty() && key.isNotEmpty()) {
                    mappings.add(SuggestedMapping(src, key, why))
                }
            }
        }

        val rawEvents = mutableListOf<NoteEvent>()
        root.optJSONArray("events")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val timeMs = obj.optLong("timeMs", 0L)
                val durationMs = obj.optLong("durationMs", 140L)
                val keysStr = obj.optString("keys", "")
                val label = obj.optString("label", "")
                rawEvents.add(
                    NoteEvent(
                        index = i,
                        timeMs = timeMs,
                        durationMs = durationMs,
                        keys = keysStr.toList(),
                        rawToken = keysStr,
                        isChord = keysStr.length > 1,
                        sectionLabel = label
                    )
                )
            }
        }

        val (validatedEvents, rejectedCount) = RobloxSheetParser.validateExternalEvents(rawEvents)

        return GeminiAnalysisResult(
            detectedTitle = title,
            suggestedBpm = bpm,
            detectedFormat = format,
            normalizedNotation = normalized,
            chordsAndBassSummary = summary,
            validationIssues = issues,
            suggestedMappings = mappings,
            events = validatedEvents,
            rejectedEventCount = rejectedCount,
            modelUsed = modelUsed
        )
    }

    private fun scaleBitmapSafely(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = if (w >= h) maxDim.toFloat() / w else maxDim.toFloat() / h
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
