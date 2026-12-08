package com.doodlepair.app.ui.home

import android.Manifest
import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.doodlepair.app.wallpaper.DoodleWallpaperService

data class SetupStatus(
    val canDrawOverlays: Boolean = false,
    val isWallpaperActive: Boolean = false,
    /** Battery saver can stop the wallpaper's updates and the drawing service. */
    val isBatteryUnrestricted: Boolean = true,
    /** Some phone makers also need "Autostart" turned on, which apps can't check. */
    val needsAutostartHint: Boolean = false,
)

/** Reads and opens the system settings the app depends on. */
object DeviceSetup {

    fun readStatus(context: Context) = SetupStatus(
        canDrawOverlays = Settings.canDrawOverlays(context),
        isWallpaperActive = isLiveWallpaperActive(context),
        isBatteryUnrestricted = isIgnoringBatteryOptimizations(context),
        needsAutostartHint = Build.MANUFACTURER.lowercase() in AUTOSTART_MANUFACTURERS,
    )

    fun hasStoragePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("BatteryLife") // Staying awake for the partner's drawings is this app's core job.
    fun openBatterySettings(context: Context) {
        val requestIntent = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}"),
        )
        try {
            context.startActivity(requestIntent)
        } catch (e: ActivityNotFoundException) {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    fun needsNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )
        context.startActivity(intent)
    }

    fun openLiveWallpaperPicker(context: Context) {
        val previewIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(context, DoodleWallpaperService::class.java),
        )
        try {
            context.startActivity(previewIntent)
        } catch (e: ActivityNotFoundException) {
            // Some manufacturers only ship the generic live wallpaper list.
            context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
        }
    }

    private fun isIgnoringBatteryOptimizations(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    private val AUTOSTART_MANUFACTURERS = setOf("xiaomi", "redmi", "poco", "oppo", "realme", "vivo", "iqoo", "oneplus", "huawei", "honor")

    private fun isLiveWallpaperActive(context: Context): Boolean =
        WallpaperManager.getInstance(context).wallpaperInfo?.packageName == context.packageName
}
