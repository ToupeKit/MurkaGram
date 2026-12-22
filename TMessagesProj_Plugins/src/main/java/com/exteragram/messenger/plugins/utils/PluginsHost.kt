/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.plugins.utils

import android.app.Activity
import com.exteragram.messenger.plugins.PluginsController
import com.exteragram.messenger.plugins.ui.PluginsActivity
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLog
import org.telegram.messenger.MessageObject
import org.telegram.messenger.UiEdition
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.LaunchActivity
import org.telegram.ui.MurkaHostActivity
import java.io.File

// MurkaGram: dual UI. The screens of the plugins are modern fragments. In the modern interface they are opened in the current
// LaunchActivity, over the classic one in MurkaHostActivity (it is a LaunchActivity too, so getSafeLastFragment() works in it).
object PluginsHost {

    private class PendingInstall(val file: File, val message: MessageObject?)

    private var pendingInstall: PendingInstall? = null

    // null in the classic interface when no modern screen is open. Called by the Python SDK
    @JvmStatic
    fun lastFragment(): BaseFragment? = try {
        LaunchActivity.getSafeLastFragment()?.takeIf { AndroidUtilities.isActivityRunning(it.parentActivity) }
    } catch (e: Throwable) {
        FileLog.e(e)
        null
    }

    @JvmStatic
    fun activity(): Activity? = try {
        lastFragment()?.parentActivity ?: UiEdition.activity()
    } catch (e: Throwable) {
        FileLog.e(e)
        null
    }

    @JvmStatic
    fun open(activity: Activity?, fragment: BaseFragment): Boolean {
        val last = lastFragment()
        if (last != null) {
            return last.presentFragment(fragment)
        }
        return UiEdition.isClassic() && MurkaHostActivity.open(activity ?: UiEdition.activity(), fragment)
    }

    fun showInstallDialog(activity: Activity?, file: File, message: MessageObject?) {
        val last = lastFragment()
        if (last != null) {
            show(last, file, message)
            return
        }
        // the sheet needs a modern fragment: open the list of plugins, it takes the request in onResume
        pendingInstall = PendingInstall(file, message)
        if (!open(activity, PluginsActivity())) {
            pendingInstall = null
        }
    }

    fun takePendingInstall(fragment: BaseFragment) {
        val pending = pendingInstall ?: return
        pendingInstall = null
        show(fragment, pending.file, pending.message)
    }

    private fun show(fragment: BaseFragment, file: File, message: MessageObject?) {
        val controller = PluginsController.getInstance()
        if (message != null) {
            controller.showInstallDialog(fragment, message, file.absolutePath)
        } else {
            controller.showInstallDialog(fragment, file.absolutePath)
        }
    }

    // copies left after the process was killed; the new ones can be in use already
    fun deleteOldTempFiles() {
        PluginsController.runOnPluginsQueue {
            val time = System.currentTimeMillis() - 60 * 60 * 1000L
            tempDir().listFiles()?.forEach { file ->
                if (file.lastModified() < time) {
                    file.delete()
                }
            }
        }
    }

    fun tempDir(): File = File(ApplicationLoader.getFilesDirFixed(), "plugins_temp").also { it.mkdirs() }
}
