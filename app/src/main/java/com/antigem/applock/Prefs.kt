package com.antigem.applock

import android.content.Context

object Prefs {
    private const val FILE = "app_lock_prefs"
    private const val KEY_PIN = "pin"
    private const val KEY_LOCKED = "locked_packages"
    private const val KEY_FINGERPRINT_ENABLED = "fingerprint_enabled"
    private const val KEY_WALLPAPER_URI = "wallpaper_uri"

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun getPin(context: Context): String? = prefs(context).getString(KEY_PIN, null)

    fun setPin(context: Context, pin: String) {
        prefs(context).edit().putString(KEY_PIN, pin).apply()
    }

    fun isPinSet(context: Context): Boolean = !getPin(context).isNullOrEmpty()

    fun getLockedPackages(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_LOCKED, emptySet())?.toSet() ?: emptySet()

    fun isLocked(context: Context, packageName: String): Boolean =
        getLockedPackages(context).contains(packageName)

    fun setLocked(context: Context, packageName: String, locked: Boolean) {
        val current = getLockedPackages(context).toMutableSet()
        if (locked) current.add(packageName) else current.remove(packageName)
        prefs(context).edit().putStringSet(KEY_LOCKED, current).apply()
    }

    fun setLockedPackages(context: Context, packages: Set<String>) {
        prefs(context).edit().putStringSet(KEY_LOCKED, packages.toSet()).apply()
    }

    fun isFingerprintEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FINGERPRINT_ENABLED, false)

    fun setFingerprintEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FINGERPRINT_ENABLED, enabled).apply()
    }

    fun getWallpaperUri(context: Context): String? =
        prefs(context).getString(KEY_WALLPAPER_URI, null)

    fun setWallpaperUri(context: Context, uri: String?) {
        prefs(context).edit().putString(KEY_WALLPAPER_URI, uri).apply()
    }
}
