package com.example.service

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

data class PermissionSnapshot(
    val overlayGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val notificationsGranted: Boolean = true,
    val robloxInstalled: Boolean = false
) {
    val allCoreGranted: Boolean
        get() = overlayGranted && accessibilityEnabled && notificationsGranted

    val grantedCount: Int
        get() = listOf(overlayGranted, accessibilityEnabled, notificationsGranted).count { it }
}

object PermissionStatusHelper {

    fun check(context: Context, robloxPackage: String = "com.roblox.client"): PermissionSnapshot {
        val overlay = Settings.canDrawOverlays(context)
        val a11y = isAccessibilityServiceEnabled(context, AxionAccessibilityService::class.java)
        val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val robloxInstalled = try {
            context.packageManager.getPackageInfo(robloxPackage, 0)
            true
        } catch (_: Exception) {
            false
        }
        return PermissionSnapshot(
            overlayGranted = overlay,
            accessibilityEnabled = a11y,
            notificationsGranted = notif,
            robloxInstalled = robloxInstalled
        )
    }

    fun isAccessibilityServiceEnabled(context: Context, serviceClass: Class<*>): Boolean {
        val expectedComponent = ComponentName(context, serviceClass).flattenToString()
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabledServices.split(':')
            .any { it.equals(expectedComponent, ignoreCase = true) }
    }

    fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent().apply {
            action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun launchRoblox(context: Context, robloxPackage: String = "com.roblox.client"): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(robloxPackage) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
