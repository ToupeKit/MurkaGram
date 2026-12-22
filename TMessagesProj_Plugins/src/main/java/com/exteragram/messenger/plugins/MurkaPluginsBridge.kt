/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.plugins

import android.app.Activity
import android.content.Intent
import android.util.Log
import com.exteragram.messenger.plugins.ui.PluginSettingsActivity
import com.exteragram.messenger.plugins.ui.PluginsActivity
import com.exteragram.messenger.plugins.utils.PluginsHost
import com.exteragram.messenger.pluginsEngine
import com.exteragram.messenger.pluginsSafeMode
import com.exteragram.messenger.utils.IntentsController
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLog
import org.telegram.messenger.MessageObject
import org.telegram.messenger.Plugins
import org.telegram.messenger.PluginsBridge
import org.telegram.messenger.SendMessagesHelper
import org.telegram.tgnet.TLObject
import org.telegram.tgnet.TLRPC
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

// MurkaGram: connects the engine to the core and to both interfaces. Created before ApplicationLoader.applicationContext is
// set, so the constructor does nothing. A failure of a plugin or of the engine must never reach the app: every method
// returns the original object then.
class MurkaPluginsBridge : PluginsBridge {
    private val uiStarted = AtomicBoolean()

    private val controller: PluginsController
        get() = PluginsController.getInstance()

    // there is no applicationHandler yet, AndroidUtilities.runOnUIThread does not work here
    override fun onApplicationCreate() {
        try {
            installCrashHandler()
            PluginsController.applyArtOpts()
        } catch (t: Throwable) {
            FileLog.e(t)
        }
    }

    // the plugin that is in the stack trace is turned off on the next start; if there is none, the safe mode is turned on
    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                saveCrash(error)
            } catch (t: Throwable) {
                FileLog.e(t)
            }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun saveCrash(error: Throwable) {
        if (!pluginsEngine || pluginsSafeMode) {
            return
        }
        val enabled = controller.plugins.values.filter { it.isEnabled() }
        if (enabled.isEmpty()) {
            return
        }
        val stackTrace = Log.getStackTraceString(error)
        val pluginId = enabled.map { it.getId() }.firstOrNull { id ->
            stackTrace.contains("$id.py") || stackTrace.contains("<python>.$id.")
        }
        val editor = controller.preferences.edit().putBoolean("had_crash", true)
        if (pluginId != null) {
            editor.putString("crashed_plugin_id", pluginId)
        }
        editor.commit() // the process is about to die
    }

    override fun onUiStart(activity: Activity) {
        if (!uiStarted.compareAndSet(false, true)) {
            return
        }
        try {
            IntentsController.engineStartRequested = true
            if (!pluginsEngine) {
                return
            }
            controller.init(IntentsController.safeModeRequested || pluginsSafeMode) {
                try {
                    controller.executeOnAppEvent(PluginsConstants.APP_START)
                    if (!ApplicationLoader.mainInterfacePaused) {
                        controller.executeOnAppEvent(PluginsConstants.APP_RESUME)
                    }
                } catch (t: Throwable) {
                    FileLog.e(t)
                }
            }
        } catch (t: Throwable) {
            FileLog.e(t)
        }
    }

    override fun onAppEvent(event: String) {
        try {
            controller.executeOnAppEvent(event)
        } catch (t: Throwable) {
            FileLog.e(t)
        }
    }

    // the plugin SDK has no such event
    override fun onAccountChanged(account: Int) {
    }

    override fun handleIntent(activity: Activity, intent: Intent): Boolean = try {
        IntentsController.handleIntent(activity, intent)
    } catch (t: Throwable) {
        FileLog.e(t)
        false
    }

    override fun isEngineEnabled(): Boolean = try {
        ApplicationLoader.applicationContext != null && pluginsEngine
    } catch (t: Throwable) {
        FileLog.e(t)
        false
    }

    // called for every request and update
    override fun isEngineRunning(): Boolean = try {
        ApplicationLoader.applicationContext != null && pluginsEngine && PluginsController.isPluginEngineAvailable()
    } catch (t: Throwable) {
        FileLog.e(t)
        false
    }

    override fun preRequest(name: String, account: Int, request: TLObject): TLObject? = try {
        controller.executePreRequestHook(name, account, request)
    } catch (t: Throwable) {
        FileLog.e(t)
        request
    }

    override fun postRequest(name: String, account: Int, response: TLObject?, error: TLRPC.TL_error?): Plugins.PostRequest? = try {
        val result = controller.executePostRequestHook(name, account, response, error)
        if (result.response === response && result.error === error) null else Plugins.PostRequest(result.response, result.error)
    } catch (t: Throwable) {
        FileLog.e(t)
        null
    }

    override fun onUpdate(name: String, account: Int, update: TLRPC.Update): TLRPC.Update? = try {
        controller.executeUpdateHook(name, account, update)
    } catch (t: Throwable) {
        FileLog.e(t)
        update
    }

    override fun onUpdates(name: String, account: Int, updates: TLRPC.Updates): TLRPC.Updates? = try {
        controller.executeUpdatesHook(name, account, updates)
    } catch (t: Throwable) {
        FileLog.e(t)
        updates
    }

    override fun onSendMessage(
        account: Int,
        params: SendMessagesHelper.SendMessageParams,
    ): SendMessagesHelper.SendMessageParams? = try {
        controller.executeSendMessageHook(account, params)
    } catch (t: Throwable) {
        FileLog.e(t)
        params
    }

    override fun menuItems(location: String, context: Map<String, Any?>?): List<Plugins.MenuItem> = try {
        val data = HashMap<String, Any>()
        context?.forEach { (key, value) ->
            if (value != null) {
                data[key] = value
            }
        }
        // the keys that exteraGram always adds, see MenuContextBuilder.from
        if (!data.containsKey("fragment")) {
            PluginsHost.lastFragment()?.let { data["fragment"] = it }
        }
        if (!data.containsKey("context")) {
            PluginsHost.activity()?.let { data["context"] = it }
        }
        // the main menu shows the items of the drawer too
        val type = if (location == Plugins.MENU_DRAWER) PluginsConstants.MenuItemTypes.MAIN_MENU else location
        controller.getMenuItemsForLocation(type, data).map { record ->
            Plugins.MenuItem(record.pluginId, record.itemId, record.text, record.subtext, record.iconResId) {
                record.executeClick(data)
            }
        }
    } catch (t: Throwable) {
        FileLog.e(t)
        emptyList()
    }

    // called on the UI thread when a message menu opens: only the name is checked. The engine inside the SDK is Python code,
    // it is asked only about its own extensions
    override fun isPluginFile(file: File?, message: MessageObject?): Boolean = try {
        val name = file?.name?.lowercase(Locale.ROOT).orEmpty()
        name.endsWith(PluginsConstants.PLUGINS_EXT) ||
                PLUGIN_ARCHIVES.any { name.endsWith(it) } && isEngineRunning()
    } catch (t: Throwable) {
        FileLog.e(t)
        false
    }

    override fun showInstallDialog(activity: Activity, file: File, message: MessageObject?) {
        try {
            PluginsHost.showInstallDialog(activity, file, message)
        } catch (t: Throwable) {
            FileLog.e(t)
        }
    }

    override fun openPluginsScreen(activity: Activity) {
        try {
            PluginsHost.open(activity, PluginsActivity())
        } catch (t: Throwable) {
            FileLog.e(t)
        }
    }

    override fun openPluginSettings(activity: Activity, pluginId: String?) {
        try {
            if (PluginsHost.lastFragment() != null) {
                PluginsController.openPluginSettings(pluginId)
                return
            }
            val plugin = pluginId?.let { controller.plugins[it] }
            if (isEngineRunning() && plugin != null && controller.hasPluginSettings(pluginId)) {
                PluginsHost.open(activity, PluginSettingsActivity(plugin))
            } else {
                PluginsHost.open(activity, PluginsActivity())
            }
        } catch (t: Throwable) {
            FileLog.e(t)
        }
    }

    private companion object {
        val PLUGIN_ARCHIVES = arrayOf(".elyx", ".elyx.zip", ".eaf", ".eaf.zip")
    }
}
