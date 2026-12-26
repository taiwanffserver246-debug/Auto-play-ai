package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AxionSettings
import com.example.ui.components.AxionGlassCard
import com.example.ui.components.AxionScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.VoidBlack
import java.util.Locale

@Composable
fun FloatingPlayerSettingsScreen(
    settings: AxionSettings,
    isFloatingActive: Boolean,
    onBack: () -> Unit,
    onToggleFloating: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onCompactModeChange: (Boolean) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onTransposeChange: (Int) -> Unit,
    onNoteDurationChange: (Int) -> Unit,
    onArpeggioGapChange: (Int) -> Unit,
    onAudioPreviewChange: (Boolean) -> Unit,
    onAutoStopChange: (Boolean) -> Unit,
    onRobloxPackageChange: (String) -> Unit
) {
    var packageInput by remember(settings.robloxPackageName) { mutableStateOf(settings.robloxPackageName) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        AxionScreenHeader(
            title = "Floating Player Settings",
            subtitle = "Overlay appearance, scheduler & Roblox safety",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Overlay Preview Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(settings.floatingOpacity)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianCard)
                        .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill("OVERLAY PREVIEW", if (isFloatingActive) EmeraldReady else NeonCyan, pulsing = isFloatingActive)
                        Text(
                            text = "${(settings.floatingOpacity * 100).toInt()}% opacity",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    if (settings.floatingCompactMode) {
                        Text(
                            text = "AXION • [8u]  •  ${String.format(Locale.US, "%.1fx", settings.defaultSpeed)}  •  T:${settings.defaultTranspose}",
                            fontFamily = MonoFontFamily,
                            color = NeonCyan
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("[8u]", fontFamily = MonoFontFamily, color = NeonCyan, style = MaterialTheme.typography.titleMedium)
                            LinearProgressIndicator(
                                progress = { 0.42f },
                                color = NeonCyan,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = String.format(Locale.US, "%.1fx", settings.defaultSpeed),
                                fontFamily = MonoFontFamily,
                                color = NeonVioletBright,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onToggleFloating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_toggle_floating_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFloatingActive) NeonViolet else NeonCyan,
                        contentColor = if (isFloatingActive) Color.White else VoidBlack
                    )
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isFloatingActive) "Close Floating Player" else "Launch Floating Player")
                }
            }

            // Appearance Card
            item {
                AxionGlassCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("OVERLAY APPEARANCE", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        Text("Opacity: ${(settings.floatingOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = settings.floatingOpacity,
                            onValueChange = onOpacityChange,
                            valueRange = 0.55f..1.0f
                        )
                        ToggleSettingRow(
                            title = "Start in compact pill mode",
                            subtitle = "Launches minimized until you tap to expand",
                            checked = settings.floatingCompactMode,
                            onCheckedChange = onCompactModeChange
                        )
                    }
                }
            }

            // Timing & Engine Card
            item {
                AxionGlassCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("PIANO SCHEDULER TUNING", style = MaterialTheme.typography.labelSmall, color = NeonVioletBright)
                        Text("Default Speed: ${String.format(Locale.US, "%.1fx", settings.defaultSpeed)}", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = settings.defaultSpeed,
                            onValueChange = onSpeedChange,
                            valueRange = 0.5f..2.0f,
                            steps = 14
                        )
                        Text(
                            text = "Default Transpose: ${if (settings.defaultTranspose > 0) "+${settings.defaultTranspose}" else settings.defaultTranspose} semitones",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = settings.defaultTranspose.toFloat(),
                            onValueChange = { onTransposeChange(it.toInt()) },
                            valueRange = -12f..12f,
                            steps = 23
                        )
                        Text("Note Hold Duration: ${settings.noteDurationMs} ms", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = settings.noteDurationMs.toFloat(),
                            onValueChange = { onNoteDurationChange(it.toInt()) },
                            valueRange = 40f..400f
                        )
                        Text("Chord Micro-Stagger (Arpeggio Gap): ${settings.chordArpeggioGapMs} ms", style = MaterialTheme.typography.bodyMedium)
                        Slider(
                            value = settings.chordArpeggioGapMs.toFloat(),
                            onValueChange = { onArpeggioGapChange(it.toInt()) },
                            valueRange = 0f..25f
                        )
                    }
                }
            }

            // Audio & Roblox Safety Card
            item {
                AxionGlassCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("AUDIO & SAFETY", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        ToggleSettingRow(
                            title = "Built-in Audio Preview",
                            subtitle = "Play harmonic piano tones locally while running sheets",
                            checked = settings.audioPreviewEnabled,
                            onCheckedChange = onAudioPreviewChange
                        )
                        ToggleSettingRow(
                            title = "Auto-Stop When Roblox Closes",
                            subtitle = "Immediately halts note dispatch if you leave Roblox",
                            checked = settings.autoStopOnRobloxClose,
                            onCheckedChange = onAutoStopChange
                        )
                        OutlinedTextField(
                            value = packageInput,
                            onValueChange = {
                                packageInput = it
                                onRobloxPackageChange(it)
                            },
                            label = { Text("Target Roblox Package") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
