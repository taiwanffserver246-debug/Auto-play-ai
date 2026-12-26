package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.PlaybackState
import com.example.engine.PlaybackStatus
import com.example.service.PermissionSnapshot
import com.example.service.PermissionStatusHelper
import com.example.ui.components.AxionGlassCard
import com.example.ui.components.PianoVisualizer
import com.example.ui.components.StatBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.VoidBlack
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    playbackState: PlaybackState,
    permissions: PermissionSnapshot,
    sheetCount: Int,
    robloxPackageName: String,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onSeek: (Float) -> Unit,
    onAdjustSpeed: (Float) -> Unit,
    onAdjustTranspose: (Int) -> Unit,
    onKeyTap: (Char) -> Unit,
    onToggleFloating: () -> Unit,
    onOpenRoute: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_piano_hero) else null
    val isPlaying = playbackState.status == PlaybackStatus.PLAYING

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(22.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.55f), NeonViolet.copy(alpha = 0.45f))),
                        RoundedCornerShape(22.dp)
                    )
            ) {
                AsyncImage(
                    model = R.drawable.img_piano_hero,
                    contentDescription = stringResource(R.string.cd_hero_piano),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    VoidBlack.copy(alpha = 0.15f),
                                    VoidBlack.copy(alpha = 0.65f),
                                    VoidBlack.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = when {
                                isPlaying -> "PLAYING LIVE"
                                playbackState.robloxDetected -> "ROBLOX DETECTED"
                                playbackState.isFloatingActive -> "OVERLAY ACTIVE"
                                else -> "ENGINE READY"
                            },
                            color = when {
                                isPlaying -> EmeraldReady
                                playbackState.robloxDetected -> NeonCyan
                                playbackState.isFloatingActive -> NeonVioletBright
                                else -> NeonCyan
                            },
                            pulsing = isPlaying || playbackState.isFloatingActive
                        )
                        StatusPill(
                            label = "${permissions.grantedCount}/3 PERMS",
                            color = if (permissions.allCoreGranted) EmeraldReady else AmberWarn
                        )
                    }
                    Column {
                        Text(
                            text = "AXION Piano AI",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Precision Roblox Piano scheduler • Floating overlay • Gemini AI parser",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // Primary Actions: Floating Player + Open Roblox
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onToggleFloating,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(52.dp)
                        .testTag("launch_floating_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (playbackState.isFloatingActive) NeonViolet else NeonCyan,
                        contentColor = if (playbackState.isFloatingActive) Color.White else VoidBlack
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (playbackState.isFloatingActive) "Close Overlay" else "Floating Player",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        val launched = PermissionStatusHelper.launchRoblox(context, robloxPackageName)
                        if (!launched) {
                            onShowMessage("Roblox ($robloxPackageName) is not installed on this device.")
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("open_roblox_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Roblox", maxLines = 1)
                }
            }
        }

        // Active Deck Card
        item {
            AxionGlassCard(
                borderColor = if (isPlaying) NeonCyan.copy(alpha = 0.6f) else HairlineBorder
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVE SHEET • ${playbackState.sourceLabel.uppercase(Locale.US)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = playbackState.sheetTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = playbackState.currentRawToken,
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = NeonCyan
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Slider(
                        value = playbackState.progress,
                        onValueChange = onSeek,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonCyan,
                            activeTrackColor = NeonCyan,
                            inactiveTrackColor = ObsidianSurfaceElevated
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationMs(playbackState.currentTimeMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Event ${if (playbackState.currentEventIndex >= 0) playbackState.currentEventIndex + 1 else 0} / ${playbackState.totalEvents}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatDurationMs(playbackState.totalDurationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onTogglePlayPause,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("dashboard_play_pause_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isPlaying) "Pause" else "Play")
                        }
                        FilledTonalButton(
                            onClick = onStop,
                            modifier = Modifier
                                .weight(0.9f)
                                .height(48.dp)
                                .testTag("dashboard_stop_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Speed & Transpose Quick Steppers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniStepperCard(
                            label = "SPEED",
                            value = String.format(Locale.US, "%.1fx", playbackState.speed),
                            accent = NeonCyan,
                            onDec = { onAdjustSpeed(-0.1f) },
                            onInc = { onAdjustSpeed(0.1f) },
                            modifier = Modifier.weight(1f)
                        )
                        MiniStepperCard(
                            label = "TRANSPOSE",
                            value = if (playbackState.transpose > 0) "+${playbackState.transpose}" else "${playbackState.transpose}",
                            accent = NeonVioletBright,
                            onDec = { onAdjustTranspose(-1) },
                            onInc = { onAdjustTranspose(1) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!playbackState.lastStatusMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = playbackState.lastStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Interactive Piano Visualizer
        item {
            PianoVisualizer(
                activeKeys = playbackState.currentNotes,
                isPlaying = isPlaying,
                onKeyTap = onKeyTap
            )
        }

        // Quick Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatBadge("Sheets", "$sheetCount saved", NeonCyan, Modifier.weight(1f))
                StatBadge("Note Hold", "${playbackState.noteDurationMs} ms", NeonVioletBright, Modifier.weight(1f))
                StatBadge(
                    "Audio Synth",
                    if (playbackState.audioPreviewEnabled) "ON" else "OFF",
                    if (playbackState.audioPreviewEnabled) EmeraldReady else AmberWarn,
                    Modifier.weight(1f)
                )
            }
        }

        // Studio Tools Navigation Grid (access to all 8 screens)
        item {
            Text(
                text = "STUDIO MODULES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        title = "Floating Settings",
                        subtitle = "Opacity, timing, auto-stop",
                        icon = Icons.Rounded.Tune,
                        accent = NeonCyan,
                        onClick = { onOpenRoute("floating_settings") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_floating_settings")
                    )
                    QuickTile(
                        title = "Permissions",
                        subtitle = "${permissions.grantedCount}/3 ready",
                        icon = Icons.Rounded.Security,
                        accent = if (permissions.allCoreGranted) EmeraldReady else AmberWarn,
                        onClick = { onOpenRoute("permissions") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_permissions")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        title = "AI Settings",
                        subtitle = "Firebase AI Logic & offline",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = NeonVioletBright,
                        onClick = { onOpenRoute("api_settings") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_api_settings")
                    )
                    QuickTile(
                        title = "History",
                        subtitle = "Past sessions & replays",
                        icon = Icons.Rounded.History,
                        accent = NeonCyan,
                        onClick = { onOpenRoute("history") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tile_history")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        title = "Key Mapping",
                        subtitle = "61 keys editable & testable",
                        icon = Icons.Rounded.Keyboard,
                        accent = NeonVioletBright,
                        onClick = { onOpenRoute("mapping") },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        title = "Sheet Editor",
                        subtitle = "Paste, TXT & Roblox box",
                        icon = Icons.Rounded.Settings,
                        accent = NeonCyan,
                        onClick = { onOpenRoute("editor") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Bottom Readiness Banner
        if (!permissions.allCoreGranted) {
            item {
                AxionGlassCard(
                    borderColor = AmberWarn.copy(alpha = 0.5f),
                    backgroundColor = ObsidianSurfaceElevated,
                    modifier = Modifier.clickable { onOpenRoute("permissions") }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Finish Android Permissions for Roblox Overlay",
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberWarn
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Enable Display over other apps and AXION Accessibility Service to control and play sheets directly above Roblox Piano.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { permissions.grantedCount / 3f },
                            color = AmberWarn,
                            trackColor = ObsidianCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun MiniStepperCard(
    label: String,
    value: String,
    accent: Color,
    onDec: () -> Unit,
    onInc: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianSurfaceElevated)
            .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onDec),
            contentAlignment = Alignment.Center
        ) {
            Text("−", style = MaterialTheme.typography.titleLarge, color = accent)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontFamily = MonoFontFamily, style = MaterialTheme.typography.titleSmall, color = accent)
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onInc),
            contentAlignment = Alignment.Center
        ) {
            Text("+", style = MaterialTheme.typography.titleLarge, color = accent)
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianCard)
            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accent,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
