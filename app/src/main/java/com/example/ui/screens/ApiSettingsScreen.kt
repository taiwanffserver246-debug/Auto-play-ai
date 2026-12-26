package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.ConnectionTestState
import com.example.ui.components.AxionGlassCard
import com.example.ui.components.AxionScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.VoidBlack

@Composable
fun ApiSettingsScreen(
    offlineOnlyMode: Boolean,
    connectionTestState: ConnectionTestState,
    onBack: () -> Unit,
    onOfflineOnlyChange: (Boolean) -> Unit,
    onTestConnection: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        AxionScreenHeader(
            title = "API & AI Settings",
            subtitle = "Firebase AI Logic • App Check • Offline mode",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AxionGlassCard(borderColor = NeonVioletBright.copy(alpha = 0.5f)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Keyless App Check Security", style = MaterialTheme.typography.titleMedium)
                            }
                            StatusPill("ACTIVE", EmeraldReady)
                        }
                        Text(
                            text = "AXION Piano AI connects to Gemini securely through Firebase AI Logic with App Check attestation. No API key is stored in the app source code or on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        ConfigRow("Provider", "Firebase AI Logic")
                        ConfigRow("Primary Model", "gemini-4-hydrogen (LOW)")
                        ConfigRow("Fallback Model", "gemini-3.5-flash-lite (MINIMAL)")
                        ConfigRow("Output Format", "Strict JSON Schema (validated locally)")
                    }
                }
            }

            item {
                AxionGlassCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("CONNECTION CHECK", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        Button(
                            onClick = onTestConnection,
                            enabled = connectionTestState !is ConnectionTestState.Testing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("test_gemini_connection_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (connectionTestState is ConnectionTestState.Testing) {
                                CircularProgressIndicator(
                                    color = VoidBlack,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Testing Gemini...")
                            } else {
                                Icon(Icons.Rounded.WifiFind, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Test Gemini Connection")
                            }
                        }

                        when (connectionTestState) {
                            is ConnectionTestState.Success -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(18.dp))
                                    Text(connectionTestState.message, style = MaterialTheme.typography.bodySmall, color = EmeraldReady)
                                }
                            }
                            is ConnectionTestState.Error -> {
                                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                                    Text(connectionTestState.message, style = MaterialTheme.typography.bodySmall, color = CrimsonError)
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }

            item {
                AxionGlassCard(borderColor = if (offlineOnlyMode) AmberWarn.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Offline-Only Mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Blocks all Gemini cloud calls. The offline sheet parser, synthesizer, key mapper, and floating player continue working normally.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = offlineOnlyMode,
                            onCheckedChange = onOfflineOnlyChange,
                            modifier = Modifier.testTag("offline_only_switch")
                        )
                    }
                }
            }

            item {
                AxionGlassCard(backgroundColor = ObsidianSurfaceElevated) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Text("DATA & PRIVACY", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        }
                        Text(
                            text = "• AXION never sends continuous screenshots or background screen captures to Gemini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Sheet images are only uploaded when you explicitly pick one via the Android Photo Picker.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• All sheets, key mappings, and playback history stay stored locally on your device in Room.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ConfigRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = MonoFontFamily, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
    }
}
