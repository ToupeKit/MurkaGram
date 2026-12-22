/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.plugins.utils

import android.content.SharedPreferences
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog

// MurkaGram: exteraGram installs a signal handler in its native library, we do not change ours. Instead a flag is saved
// before the engine starts and removed a little after a successful start: if it is still there on the next start, the
// previous one was killed (native crash, crash in a hook, ANR) and the plugins are not loaded (safe mode).
object NativeCrashHandler {
    private const val KEY_STARTING = "engine_starting"
    private const val CLEAR_DELAY = 3000L

    private var clearRunnable: Runnable? = null

    // must be on the disk before any plugin code runs, that is why commit()
    fun setStartFlag(preferences: SharedPreferences) {
        cancelClear()
        preferences.edit().putBoolean(KEY_STARTING, true).commit()
    }

    fun takeStartFlag(preferences: SharedPreferences): Boolean {
        cancelClear()
        if (!preferences.getBoolean(KEY_STARTING, false)) {
            return false
        }
        preferences.edit().remove(KEY_STARTING).commit()
        FileLog.e("The previous start of the plugin engine did not finish. Enabling safe mode for plugins.")
        return true
    }

    fun clearStartFlagLater(preferences: SharedPreferences) {
        cancelClear()
        val runnable = Runnable { clearStartFlag(preferences) }
        synchronized(this) { clearRunnable = runnable }
        AndroidUtilities.runOnUIThread(runnable, CLEAR_DELAY)
    }

    // the app is closed or restarted on purpose
    fun clearStartFlag(preferences: SharedPreferences) {
        cancelClear()
        if (preferences.contains(KEY_STARTING)) {
            preferences.edit().remove(KEY_STARTING).commit()
        }
    }

    private fun cancelClear() {
        synchronized(this) {
            clearRunnable?.let { AndroidUtilities.cancelRunOnUIThread(it) }
            clearRunnable = null
        }
    }
}
