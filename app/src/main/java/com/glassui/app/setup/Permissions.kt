package com.glassui.app.setup

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.BLUETOOTH_CONNECT
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.glassui.app.controls.ShizukuShell
import com.glassui.app.controls.has
import com.glassui.app.notifications.GlassNotificationListener
import rikka.shizuku.Shizuku

fun grantedSteps(context: Context): Set<SetupStep> = SetupStep.entries.filter { isGranted(context, it) }.toSet()

private fun isGranted(context: Context, step: SetupStep): Boolean = when (step) {
    SetupStep.ACCESSIBILITY -> context.getSystemService(AccessibilityManager::class.java)
        .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any { it.resolveInfo?.serviceInfo?.packageName == context.packageName }
    SetupStep.NOTIFICATIONS -> context.getSystemService(NotificationManager::class.java)
        .isNotificationListenerAccessGranted(listener(context))
    SetupStep.WRITE_SETTINGS -> Settings.System.canWrite(context)
    SetupStep.OVERLAY -> Settings.canDrawOverlays(context)
    SetupStep.BATTERY -> context.getSystemService(PowerManager::class.java)
        .isIgnoringBatteryOptimizations(context.packageName)
    SetupStep.NAMES -> context.has(ACCESS_FINE_LOCATION) && context.has(BLUETOOTH_CONNECT)
    SetupStep.SHIZUKU -> ShizukuShell.state() == ShizukuShell.State.READY
}

/** Opens the place where the user can grant [step]. */
fun request(context: Context, step: SetupStep) {
    val self = Uri.fromParts("package", context.packageName, null)
    val intent = when (step) {
        SetupStep.ACCESSIBILITY -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        SetupStep.NOTIFICATIONS -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener(context).flattenToString())
        SetupStep.WRITE_SETTINGS -> Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, self)
        SetupStep.OVERLAY -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, self)
        SetupStep.BATTERY -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, self)
        SetupStep.NAMES -> {
            (context as Activity).requestPermissions(
                arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, BLUETOOTH_CONNECT), 0,
            )
            return
        }
        SetupStep.SHIZUKU -> {
            if (ShizukuShell.state() == ShizukuShell.State.NOT_ALLOWED) {
                Shizuku.requestPermission(0)
                return
            }
            context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/"))
        }
    }
    runCatching { context.startActivity(intent) }
}

fun openAppInfo(context: Context) {
    context.startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null),
        ),
    )
}

private fun listener(context: Context) = ComponentName(context, GlassNotificationListener::class.java)
