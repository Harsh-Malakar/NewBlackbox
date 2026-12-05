package top.niunaijun.blackboxa.biz.cache

import android.content.SharedPreferences
import androidx.core.content.edit
import top.niunaijun.blackboxa.app.AppManager

/**
 * Tracks per-user visibility of sandboxed packages:
 * - Packages without a launcher Activity (e.g. supporting GMS/service APKs) are hidden by default
 *   unless explicitly unhidden by the user via long-press.
 * - Normal launchable apps are visible by default unless explicitly hidden by the user.
 */
object AppVisibilityPrefs {
    private const val KEY_HIDDEN_PREFIX = "HiddenApps_"
    private const val KEY_UNHIDDEN_PREFIX = "UnhiddenApps_"
    private const val KEY_SHOW_ALL_PREFIX = "ShowHiddenApps_"

    private fun prefs(): SharedPreferences = AppManager.mRemarkSharedPreferences

    fun isShowHiddenApps(userId: Int): Boolean {
        return try {
            prefs().getBoolean("$KEY_SHOW_ALL_PREFIX$userId", false)
        } catch (_: Exception) {
            false
        }
    }

    fun setShowHiddenApps(userId: Int, show: Boolean) {
        prefs().edit {
            putBoolean("$KEY_SHOW_ALL_PREFIX$userId", show)
        }
    }

    fun isAppHidden(userId: Int, packageName: String, hasLaunchActivity: Boolean): Boolean {
        return try {
            if (!hasLaunchActivity) {
                val unhidden = prefs().getStringSet("$KEY_UNHIDDEN_PREFIX$userId", emptySet())
                unhidden == null || !unhidden.contains(packageName)
            } else {
                val hidden = prefs().getStringSet("$KEY_HIDDEN_PREFIX$userId", emptySet())
                hidden != null && hidden.contains(packageName)
            }
        } catch (_: Exception) {
            !hasLaunchActivity
        }
    }

    fun setAppHidden(userId: Int, packageName: String, hasLaunchActivity: Boolean, hide: Boolean) {
        val hiddenSet = (prefs().getStringSet("$KEY_HIDDEN_PREFIX$userId", emptySet()) ?: emptySet()).toMutableSet()
        val unhiddenSet = (prefs().getStringSet("$KEY_UNHIDDEN_PREFIX$userId", emptySet()) ?: emptySet()).toMutableSet()
        if (hide) {
            unhiddenSet.remove(packageName)
            if (hasLaunchActivity) {
                hiddenSet.add(packageName)
            }
        } else {
            hiddenSet.remove(packageName)
            if (!hasLaunchActivity) {
                unhiddenSet.add(packageName)
            }
        }
        prefs().edit {
            putStringSet("$KEY_HIDDEN_PREFIX$userId", hiddenSet)
            putStringSet("$KEY_UNHIDDEN_PREFIX$userId", unhiddenSet)
        }
    }
}
