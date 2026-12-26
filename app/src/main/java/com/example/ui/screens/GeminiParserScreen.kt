package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.GeminiAnalysisResult
import com.example.ui.GeminiUiState
import com.example.ui.components.AxionGlassCard
import com.example.ui.components.AxionScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.VoidBlack

@Composable
fun GeminiParserScreen(
    inputText: String,
    hintText: String,
    geminiState: GeminiUiState,
    offlineOnlyMode: Boolean,
    onInputChange: (String) -> Unit,
    onHintChange: (String) -> Unit,
    onAnalyzeText: () -> Unit,
    onAnalyzeImage: (android.graphics.Bitmap) -> Unit,
    onLoadResultAndPlay: (GeminiAnalysisResult) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_ai_wave_banner) else null

    // Zero-permission Android Photo Picker for explicit single-image sheet OCR / analysis
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
                if (bitmap != null) {
                    onAnalyzeImage(bitmap)
                } else {
                    onShowMessage("Could not decode the selected image.")
                }
            }.onFailure {
                onShowMessage("Image read failed: ${it.localizedMessage}")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        AxionScreenHeader(
            title = "Gemini AI Parser",
            subtitle = "Structured JSON notation conversion & sheet OCR",
            trailing = {
                StatusPill(
                    label = if (offlineOnlyMode) "OFFLINE" else "AI READY",
                    color = if (offlineOnlyMode) AmberWarn else NeonVioletBright
                )
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Visual Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, NeonViolet.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_ai_wave_banner,
                        contentDescription = stringResource(R.string.cd_ai_wave),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(VoidBlack.copy(alpha = 0.85f), VoidBlack.copy(alpha = 0.25f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Convert Any Sheet Format",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Note names (C4 E4 G4), Solfege, Jianpu, messy tabs, or selected sheet screenshots — validated locally before playback.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    label = { Text("Unfamiliar Sheet or Raw Notes") },
                    placeholder = { Text("e.g. C4 E4 G4 C5 | D4 F4 A4 | Do Mi Sol") },
                    minLines = 4,
                    maxLines = 9,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gemini_input_text"),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            item {
                OutlinedTextField(
                    value = hintText,
                    onValueChange = onHintChange,
                    label = { Text("Optional Hint (song, tempo, octave)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAnalyzeText,
                        enabled = geminiState !is GeminiUiState.Loading,
                        modifier = Modifier
                            .weight(1.25f)
                            .height(50.dp)
                            .testTag("gemini_analyze_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonViolet,
                            contentColor = MaterialTheme.colorScheme.onBackground
                        )
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Analyze Sheet", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = geminiState !is GeminiUiState.Loading,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("gemini_pick_image_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sheet OCR", maxLines = 1)
                    }
                }
            }

            // State Output Card
            when (val state = geminiState) {
                is GeminiUiState.Idle -> {
                    item {
                        AxionGlassCard(backgroundColor = ObsidianSurfaceElevated) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Privacy-First On-Demand AI",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NeonCyan
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Powered by Firebase AI Logic with App Check (no client API key). Images are only sent when you explicitly pick a screenshot, and every returned note event is strictly validated locally against the 61-key Roblox piano scale.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is GeminiUiState.Loading -> {
                    item {
                        AxionGlassCard(borderColor = NeonViolet.copy(alpha = 0.6f)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = NeonCyan,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column {
                                    Text("Analyzing with Gemini...", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = state.statusMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                is GeminiUiState.Error -> {
                    item {
                        AxionGlassCard(borderColor = CrimsonError.copy(alpha = 0.65f)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CrimsonError)
                                Column {
                                    Text("Gemini Unavailable", style = MaterialTheme.typography.titleSmall, color = CrimsonError)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                is GeminiUiState.Success -> {
                    val result = state.result
                    item {
                        AxionGlassCard(borderColor = EmeraldReady.copy(alpha = 0.55f)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = result.detectedTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    StatusPill("${result.events.size} OK", EmeraldReady)
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Format: ${result.detectedFormat} • ${result.suggestedBpm} BPM • Model: ${result.modelUsed}" +
                                        if (result.rejectedEventCount > 0) " • ${result.rejectedEventCount} rejected locally" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )

                                if (result.normalizedNotation.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text("NORMALIZED ROBLOX NOTATION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = result.normalizedNotation,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(VoidBlack)
                                            .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                            .padding(10.dp)
                                    )
                                }

                                if (result.chordsAndBassSummary.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text("CHORDS & BASS ANALYSIS", style = MaterialTheme.typography.labelSmall, color = NeonVioletBright)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = result.chordsAndBassSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (result.suggestedMappings.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text("SUGGESTED KEY MAPPINGS", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                    result.suggestedMappings.take(6).forEach { m ->
                                        Text(
                                            text = "${m.sourceToken} → '${m.robloxKey}' (${m.rationale})",
                                            fontFamily = MonoFontFamily,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (result.validationIssues.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text("VALIDATION NOTES", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                                    result.validationIssues.take(5).forEach { issue ->
                                        Text(
                                            text = "• $issue",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(Modifier.height(14.dp))
                                Button(
                                    onClick = { onLoadResultAndPlay(result) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("gemini_load_to_player_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Save & Load Validated Events")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
