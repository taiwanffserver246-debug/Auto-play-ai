package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SheetEntity
import com.example.engine.ParsedSheet
import com.example.engine.WarningSeverity
import com.example.ui.components.AxionGlassCard
import com.example.ui.components.AxionScreenHeader
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatBadge
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonVioletBright
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.VoidBlack

@Composable
fun SheetEditorScreen(
    title: String,
    notationText: String,
    parsedSheet: ParsedSheet?,
    savedSheets: List<SheetEntity>,
    onTitleChange: (String) -> Unit,
    onTextChange: (String) -> Unit,
    onNewBlank: () -> Unit,
    onSave: () -> Unit,
    onLoadToPlayerAndPlay: () -> Unit,
    onImportTxt: (fileName: String, content: String) -> Unit,
    onReadRobloxBox: () -> Unit,
    onSendToGemini: () -> Unit,
    onSelectSavedSheet: (SheetEntity) -> Unit,
    onDeleteSavedSheet: (SheetEntity) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    // Zero-permission Storage Access Framework TXT picker
    val txtPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                var displayName = "imported_sheet.txt"
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx != -1 && cursor.moveToFirst()) {
                        displayName = cursor.getString(nameIdx) ?: displayName
                    }
                }
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: ""
                if (content.isNotBlank()) {
                    onImportTxt(displayName, content)
                } else {
                    onShowMessage("Selected file is empty.")
                }
            }.onFailure {
                onShowMessage("Could not read file: ${it.localizedMessage}")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        AxionScreenHeader(
            title = "Sheet Editor",
            subtitle = "Offline parser • [chords] • spaces • BPM",
            trailing = {
                IconButton(onClick = onNewBlank, modifier = Modifier.testTag("new_sheet_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = "New sheet", tint = NeonCyan)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Import & Read Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { txtPickerLauncher.launch(arrayOf("text/plain", "text/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_txt_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import TXT", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onReadRobloxBox,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("read_roblox_box_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Roblox Box", maxLines = 1)
                    }
                }
            }

            // Title & Monospace Notation Input
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = { Text("Sheet Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_title_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            item {
                OutlinedTextField(
                    value = notationText,
                    onValueChange = onTextChange,
                    label = { Text("Roblox Piano Notation") },
                    placeholder = { Text("Example: bpm=120\n[8u] [8u] i [8o] | [8o] i u [5y]") },
                    textStyle = TextStyle(
                        fontFamily = MonoFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_notation_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // Save / Play / AI Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onLoadToPlayerAndPlay,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("editor_play_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Play", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onSave,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("editor_save_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onSendToGemini,
                        modifier = Modifier
                            .weight(0.9f)
                            .height(48.dp)
                            .testTag("send_to_gemini_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI", maxLines = 1)
                    }
                }
            }

            // Live Parsed Preview Stats
            if (parsedSheet != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatBadge("Events", "${parsedSheet.events.size}", NeonCyan, Modifier.weight(1f))
                        StatBadge("Chords", "${parsedSheet.chordCount}", NeonVioletBright, Modifier.weight(1f))
                        StatBadge("BPM / Dur", "${parsedSheet.detectedBpm} • ${formatDurationMs(parsedSheet.totalDurationMs)}", EmeraldReady, Modifier.weight(1.3f))
                    }
                }

                // Event Token Preview Strip
                if (parsedSheet.events.isNotEmpty()) {
                    item {
                        AxionGlassCard {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "PARSED NOTE SEQUENCE (FIRST ${minOf(parsedSheet.events.size, 40)} EVENTS)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    parsedSheet.events.take(40).forEach { evt ->
                                        Column(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(ObsidianSurfaceElevated)
                                                .border(
                                                    1.dp,
                                                    if (evt.isChord) NeonVioletBright.copy(alpha = 0.6f) else HairlineBorder,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .padding(horizontal = 9.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = evt.displayLabel,
                                                fontFamily = MonoFontFamily,
                                                fontSize = 12.sp,
                                                color = if (evt.isChord) NeonVioletBright else NeonCyan
                                            )
                                            Text(
                                                text = "${evt.timeMs}ms",
                                                fontFamily = MonoFontFamily,
                                                fontSize = 9.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Warnings & Invalid Token Report
                val actionableWarnings = parsedSheet.warnings.filter { it.severity != WarningSeverity.INFO }
                if (actionableWarnings.isNotEmpty()) {
                    item {
                        AxionGlassCard(borderColor = AmberWarn.copy(alpha = 0.55f)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "VALIDATION (${actionableWarnings.size} issues)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberWarn
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                actionableWarnings.take(5).forEach { warn ->
                                    Text(
                                        text = "Line ${warn.line}: ${warn.message}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (warn.severity == WarningSeverity.ERROR) CrimsonError else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Saved Sheet Library
            item {
                Text(
                    text = "LOCAL SHEET LIBRARY (${savedSheets.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (savedSheets.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Rounded.Description,
                        title = "No saved sheets yet",
                        description = "Paste notation, import a TXT file, or parse with Gemini AI to build your offline library."
                    )
                }
            } else {
                items(savedSheets, key = { it.id }) { sheet ->
                    AxionGlassCard(
                        modifier = Modifier
                            .clickable { onSelectSavedSheet(sheet) }
                            .testTag("saved_sheet_card_${sheet.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sheet.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${sheet.source} • ${sheet.bpm} BPM • ${sheet.noteCount} notes • ${sheet.chordCount} chords",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onDeleteSavedSheet(sheet) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete ${sheet.title}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
