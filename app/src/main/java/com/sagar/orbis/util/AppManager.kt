package com.sagar.orbis.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledApp(
    val name: String,
    val packageName: String,
    val icon: Bitmap,
    var isPinned: Boolean = false,
    var isEssential: Boolean = false
)

object AppManager {
    private const val PREFS_NAME = "OrbisPrefs"
    private const val PINNED_APPS_KEY = "PinnedApps"
    private const val ESSENTIAL_APPS_KEY = "EssentialApps"
    
    private var cachedApps: List<InstalledApp>? = null

    suspend fun getInstalledApps(context: Context, forceReload: Boolean = false): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pinnedPackages = getPinnedPackages(context)
        val essentialPackages = getEssentialPackages(context)

        if (!forceReload && cachedApps != null) {
            return@withContext cachedApps!!.map { 
                it.copy(
                    isPinned = pinnedPackages.contains(it.packageName),
                    isEssential = essentialPackages.contains(it.packageName)
                ) 
            }
        }

        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        
        val apps = pm.queryIntentActivities(intent, 0)
        
        val loadedApps = apps.mapNotNull { resolveInfo ->
            try {
                val drawable = resolveInfo.loadIcon(pm)
                val pkgName = resolveInfo.activityInfo.packageName
                InstalledApp(
                    name = resolveInfo.loadLabel(pm).toString(),
                    packageName = pkgName,
                    icon = drawableToBitmap(drawable),
                    isPinned = pinnedPackages.contains(pkgName),
                    isEssential = essentialPackages.contains(pkgName)
                )
            } catch (e: Exception) {
                null
            }
        }.sortedBy { it.name.lowercase() }
        
        cachedApps = loadedApps
        loadedApps
    }

    private fun getPinnedPackages(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(PINNED_APPS_KEY, emptySet()) ?: emptySet()
    }

    private fun getEssentialPackages(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(ESSENTIAL_APPS_KEY, emptySet()) ?: emptySet()
    }

    fun togglePin(context: Context, packageName: String, pin: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentPinned = prefs.getStringSet(PINNED_APPS_KEY, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (pin) currentPinned.add(packageName) else currentPinned.remove(packageName)
        prefs.edit().putStringSet(PINNED_APPS_KEY, currentPinned).apply()
        
        cachedApps = cachedApps?.map {
            if (it.packageName == packageName) it.copy(isPinned = pin) else it
        }
    }

    fun toggleEssential(context: Context, packageName: String, essential: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentEssential = prefs.getStringSet(ESSENTIAL_APPS_KEY, emptySet())?.toMutableSet() ?: mutableSetOf()
        if (essential) currentEssential.add(packageName) else currentEssential.remove(packageName)
        prefs.edit().putStringSet(ESSENTIAL_APPS_KEY, currentEssential).apply()
        
        cachedApps = cachedApps?.map {
            if (it.packageName == packageName) it.copy(isEssential = essential) else it
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable) return drawable.bitmap
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth.coerceAtMost(144) else 144
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight.coerceAtMost(144) else 144
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
