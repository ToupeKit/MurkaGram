/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.utils

import android.app.Activity
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.exteragram.messenger.plugins.PluginsConstants
import com.exteragram.messenger.plugins.PluginsController
import com.exteragram.messenger.plugins.utils.PluginsHost
import com.exteragram.messenger.pluginsEngine
import com.exteragram.messenger.pluginsSafeMode
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLog
import org.telegram.messenger.Plugins
import org.telegram.messenger.Utilities
import java.io.File
import java.io.IOException
import java.lang.ref.WeakReference
import java.util.Locale
import java.util.UUID

// MurkaGram: only the safe mode shortcut and .plugin files opened from outside. The name and the signature of handleIntent
// are used by the Python SDK (intents.py hooks it).
object IntentsController {
    private const val MAX_FILE_SIZE = 64L * 1024L * 1024L

    // the engine must be started in safe mode, set before the first init
    @Volatile
    var safeModeRequested = false

    // onUiStart was called: from now on the safe mode needs a restart of the engine
    @Volatile
    var engineStartRequested = false

    private var activityRef: WeakReference<Activity>? = null

    fun handleIntent(activity: Activity, intent: Intent): Boolean {
        activityRef = WeakReference(activity)
        return handleIntent(intent)
    }

    @JvmStatic
    fun handleIntent(intent: Intent?): Boolean {
        return when (intent?.action) {
            Plugins.ACTION_SAFE_MODE -> {
                safeModeRequested = true
                pluginsSafeMode = true
                if (pluginsEngine && engineStartRequested) {
                    PluginsController.getInstance().restart(true)
                }
                true
            }
            Intent.ACTION_VIEW -> openFile(intent.data)
            else -> false
        }
    }

    private fun openFile(uri: Uri?): Boolean {
        val activity = activityRef?.get() ?: return false
        if (uri == null || uri.scheme != ContentResolver.SCHEME_CONTENT && uri.scheme != ContentResolver.SCHEME_FILE) {
            return false
        }
        if (!displayName(uri).lowercase(Locale.ROOT).endsWith(PluginsConstants.PLUGINS_EXT) || AndroidUtilities.isInternalUri(uri)) {
            return false
        }
        Utilities.globalQueue.postRunnable {
            val file = try {
                copyToTemp(uri)
            } catch (e: Exception) {
                FileLog.e(e)
                null
            }
            if (file != null) {
                AndroidUtilities.runOnUIThread { PluginsHost.showInstallDialog(activity, file, null) }
            }
        }
        return true
    }

    private fun displayName(uri: Uri): String {
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            try {
                ApplicationLoader.applicationContext.contentResolver
                    .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            cursor.getString(0)?.let { return it }
                        }
                    }
            } catch (e: Exception) {
                FileLog.e(e)
            }
        }
        return uri.path.orEmpty()
    }

    // the name inside our directory is random: the display name comes from another app
    private fun copyToTemp(uri: Uri): File {
        val file = File(PluginsHost.tempDir(), "open_" + UUID.randomUUID() + PluginsConstants.PLUGINS_EXT)
        val input = ApplicationLoader.applicationContext.contentResolver.openInputStream(uri)
            ?: throw IOException("Can not open the file")
        try {
            input.use { source ->
                file.outputStream().use { target ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) {
                            break
                        }
                        total += count
                        if (total > MAX_FILE_SIZE) {
                            throw IOException("The file is too large")
                        }
                        target.write(buffer, 0, count)
                    }
                }
            }
        } catch (e: Exception) {
            file.delete()
            throw e
        }
        return file
    }
}
