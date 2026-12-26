package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.service.PermissionSnapshot
import com.example.service.PermissionStatusHelper
import com.example.ui.components.AxionGlassCard
import com.example.ui.components.AxionScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.VoidBlack

@Composable
fun PermissionsSetupScreen(
    permissions: PermissionSnapshot,
    onBack: () -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onRefresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        AxionScreenHeader(
            title = "Permissions Setup",
            subtitle = "${permissions.grantedCount}/3 required permissions enabled",
            onBack = onBack,
            trailing = {
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("refresh_permissions_button")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh permission status", tint = NeonCyan)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PermissionCard(
                    icon = Icons.Rounded.Layers,
                    title = "Display Over Other Apps",
                    description = "Allows AXION's movable floating controller (Play, Pause, Stop, Speed, Transpose) to remain visible above Roblox Piano.",
                    granted = permissions.overlayGranted,
                    actionLabel = if (permissions.overlayGranted) "Manage Overlay" else "Grant Overlay",
                    testTag = "perm_overlay_button",
                    onAction = { PermissionStatusHelper.openOverlaySettings(context) }
                )
            }

            item {
                PermissionCard(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = "AXION Accessibility Service",
                    description = "Used strictly when enabled by you to detect when Roblox opens/closes (for auto-stop safety), read a visible paste box when you tap Read Box, and dispatch note taps during active playback.",
                    granted = permissions.accessibilityEnabled,
                    actionLabel = if (permissions.accessibilityEnabled) "Open Settings" else "Enable Service",
                    testTag = "perm_accessibility_button",
                    onAction = { PermissionStatusHelper.openAccessibilitySettings(context) }
                )
            }

            item {
                PermissionCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Foreground Service Notification",
                    description = "Keeps the floating player scheduler responsive in the background on Android 13–16 and shows live Play/Pause/Close controls.",
                    granted = permissions.notificationsGranted,
                    actionLabel = if (permissions.notificationsGranted) "Notification Settings" else "Allow Notifications",
                    testTag = "perm_notifications_button",
                    onAction = {
                        if (!permissions.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            PermissionStatusHelper.openNotificationSettings(context)
                        }
                    }
                )
            }

            item {
                AxionGlassCard(borderColor = EmeraldReady.copy(alpha = 0.45f)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.ImageSearch, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Sheet Image Input (OCR)", style = MaterialTheme.typography.titleMedium)
                            }
                            StatusPill("ZERO PERM", EmeraldReady)
                        }
                        Text(
                            text = "AXION uses the built-in Android Photo Picker for optional sheet screenshot OCR. No broad storage or silent screen-capture permissions are requested.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                AxionGlassCard(backgroundColor = ObsidianSurfaceElevated) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Safety & Non-Interception Guarantee", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "AXION never silently captures screen content, never logs unrelated keystrokes, and stops playback automatically when you exit Roblox (configurable in Floating Player Settings).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    testTag: String,
    onAction: () -> Unit
) {
    AxionGlassCard(
        borderColor = if (granted) EmeraldReady.copy(alpha = 0.45f) else AmberWarn.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (granted) EmeraldReady else AmberWarn,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
                StatusPill(
                    label = if (granted) "GRANTED" else "NEEDED",
                    color = if (granted) EmeraldReady else AmberWarn
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (granted) {
                OutlinedButton(
                    onClick = onAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag(testTag),
                    shape = RoundedCornerShape(12.dp)
                ) { Text(actionLabel) }
            } else {
                Button(
                    onClick = onAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag(testTag),
                    shape = RoundedCornerShape(12.dp)
                ) { Text(actionLabel) }
            }
        }
    }
}
