package com.example.ui.screens

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeyMappingEntity
import com.example.engine.RobloxPianoScale
import com.example.ui.components.AxionGlassCard
import com.example.ui.components.AxionScreenHeader
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.VoidBlack

@Composable
fun KeyMappingScreen(
    mappings: List<KeyMappingEntity>,
    onTestKey: (Char) -> Unit,
    onUpdateMapping: (KeyMappingEntity) -> Unit,
    onResetDefaults: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var unsupportedOnly by remember { mutableStateOf(false) }
    var editingMapping by remember { mutableStateOf<KeyMappingEntity?>(null) }

    val filtered = remember(mappings, searchQuery, unsupportedOnly) {
        mappings.filter { item ->
            val matchesUnsupported = !unsupportedOnly || !item.isSupported
            val matchesQuery = searchQuery.isBlank() ||
                item.robloxKey.contains(searchQuery, ignoreCase = false) ||
                item.pitchName.contains(searchQuery, ignoreCase = true) ||
                item.keyLabel.contains(searchQuery, ignoreCase = true)
            matchesUnsupported && matchesQuery
        }
    }

    val unsupportedCount = remember(mappings) { mappings.count { !it.isSupported } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        AxionScreenHeader(
            title = "Key Mapping",
            subtitle = "${mappings.size} keys • $unsupportedCount unsupported",
            trailing = {
                IconButton(
                    onClick = onResetDefaults,
                    modifier = Modifier.testTag("reset_mappings_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset default mappings", tint = NeonCyan)
                }
            }
        )

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search key or pitch (e.g. C4, q)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mapping_search_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !unsupportedOnly,
                    onClick = { unsupportedOnly = false },
                    label = { Text("All (${mappings.size})") },
                    modifier = Modifier.height(48.dp)
                )
                FilterChip(
                    selected = unsupportedOnly,
                    onClick = { unsupportedOnly = true },
                    label = { Text("Unsupported ($unsupportedCount)") },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { mapping ->
                val isBlack = RobloxPianoScale.isBlackKey(mapping.robloxKey[0])
                AxionGlassCard(
                    borderColor = if (mapping.isSupported) HairlineBorder else AmberWarn.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isBlack) ObsidianSurfaceElevated else MaterialTheme.colorScheme.primaryContainer)
                                .border(
                                    1.dp,
                                    if (isBlack) NeonVioletBright.copy(alpha = 0.6f) else NeonCyan.copy(alpha = 0.6f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onTestKey(mapping.robloxKey[0]) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mapping.robloxKey,
                                fontFamily = MonoFontFamily,
                                fontSize = 18.sp,
                                color = if (isBlack) NeonVioletBright else NeonCyan
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${mapping.pitchName}  •  ${mapping.keyLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Code ${mapping.androidKeyCode} • ${if (mapping.isSupported) "Supported" else "Disabled / Unsupported"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (mapping.isSupported) EmeraldReady else AmberWarn
                            )
                        }
                        IconButton(onClick = { onTestKey(mapping.robloxKey[0]) }) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Test ${mapping.robloxKey}", tint = NeonCyan)
                        }
                        IconButton(onClick = { editingMapping = mapping }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit ${mapping.robloxKey}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    editingMapping?.let { target ->
        EditKeyMappingDialog(
            mapping = target,
            onDismiss = { editingMapping = null },
            onSave = { updated ->
                onUpdateMapping(updated)
                editingMapping = null
            }
        )
    }
}

@Composable
private fun EditKeyMappingDialog(
    mapping: KeyMappingEntity,
    onDismiss: () -> Unit,
    onSave: (KeyMappingEntity) -> Unit
) {
    var keyCodeText by remember { mutableStateOf(mapping.androidKeyCode.toString()) }
    var labelText by remember { mutableStateOf(mapping.keyLabel) }
    var requiresShift by remember { mutableStateOf(mapping.requiresShift) }
    var isSupported by remember { mutableStateOf(mapping.isSupported) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Key '${mapping.robloxKey}' (${mapping.pitchName})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = keyCodeText,
                    onValueChange = { keyCodeText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Android KeyCode (e.g. ${KeyEvent.KEYCODE_Q})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    label = { Text("Display Key Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Requires SHIFT")
                    Switch(checked = requiresShift, onCheckedChange = { requiresShift = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Supported for Playback")
                    Switch(checked = isSupported, onCheckedChange = { isSupported = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val code = keyCodeText.toIntOrNull() ?: mapping.androidKeyCode
                    onSave(
                        mapping.copy(
                            androidKeyCode = code,
                            keyLabel = labelText.trim().ifBlank { RobloxPianoScale.keyCodeName(code) },
                            requiresShift = requiresShift,
                            isSupported = isSupported
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
