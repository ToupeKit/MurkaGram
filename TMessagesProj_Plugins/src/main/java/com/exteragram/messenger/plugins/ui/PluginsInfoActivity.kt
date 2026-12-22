/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.plugins.ui

import com.exteragram.messenger.R as PR
import android.view.View
import androidx.core.content.edit
import com.exteragram.messenger.plugins.PluginsController
import com.exteragram.messenger.plugins.PythonPluginsEngine
import com.exteragram.messenger.plugins.ui.components.UnknownSourcesBottomSheet
import com.exteragram.messenger.pluginsCompactView
import com.exteragram.messenger.pluginsDevMode
import com.exteragram.messenger.pluginsDisableArtOpts
import com.exteragram.messenger.pluginsEngine
import com.exteragram.messenger.pluginsSafeMode
import com.exteragram.messenger.pluginsUnknownSources
import com.exteragram.messenger.preferences.BasePreferencesActivity
import com.exteragram.messenger.utils.ui.checkItem
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.messenger.browser.Browser
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter

// MurkaGram: no analyzer, no updates of the SDK over the air, no trusted channels; the origin of the engine and the licenses
// are added. The enum, fillItems and onClick are used by the Python SDK.
class PluginsInfoActivity : BasePreferencesActivity(),
    NotificationCenter.NotificationCenterDelegate {
    enum class PreferenceItem {
        DEVELOPER_MODE,
        COMPACT_VIEW,
        SAFE_MODE,
        RESTORE_SDK_FROM_APK,
        DOCUMENTATION,
        PLUGINS_DISABLE_ART_OPTS,
        UNKNOWN_SOURCES,
        EXTERAGRAM,
        CHAQUOPY,
        LICENSES;

        fun getId(): Int = ordinal + 1
    }

    override fun getTitle(): String = getString(PR.string.MurkaPluginsAbout)

    override fun onFragmentCreate(): Boolean {
        super.onFragmentCreate()
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.pluginsPySdkInfoChanged)
        PythonPluginsEngine.Updater.notifyWhenChangeStatus = true
        return true
    }

    override fun onFragmentDestroy() {
        super.onFragmentDestroy()
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.pluginsPySdkInfoChanged)
        PythonPluginsEngine.Updater.notifyWhenChangeStatus = false
    }

    override fun didReceivedNotification(id: Int, account: Int, vararg args: Any?) {
        if (id == NotificationCenter.pluginsPySdkInfoChanged && fragmentView != null) {
            updateList(true)
        }
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asHeader(getString(R.string.Settings)))
        items.add(
            checkItem(
                PreferenceItem.UNKNOWN_SOURCES.getId(),
                getString(PR.string.PluginsUnknownSources),
                getString(PR.string.PluginsUnknownSourcesInfo2)
            ).setChecked(pluginsUnknownSources).setEnabled(pluginsEngine)
        )
        items.add(
            checkItem(PreferenceItem.COMPACT_VIEW.getId(), getString(PR.string.PluginsCompactView), null)
                .setChecked(pluginsCompactView).setEnabled(pluginsEngine)
        )
        items.add(
            checkItem(
                PreferenceItem.PLUGINS_DISABLE_ART_OPTS.getId(),
                getString(PR.string.PluginsDisableArt),
                getString(PR.string.PluginsDisableArtInfo)
            ).setChecked(pluginsDisableArtOpts).setEnabled(pluginsEngine)
        )
        items.add(
            checkItem(
                PreferenceItem.DEVELOPER_MODE.getId(),
                getString(PR.string.PluginsDevMode),
                getString(PR.string.MurkaPluginsDevModeInfo)
            ).setChecked(pluginsDevMode).setEnabled(pluginsEngine && !pluginsSafeMode)
        )
        items.add(
            checkItem(PreferenceItem.SAFE_MODE.getId(), getString(PR.string.PluginsSafeMode), null)
                .setChecked(pluginsSafeMode)
        )
        items.add(UItem.asShadow(getString(PR.string.PluginsSafeModeInfo2)))

        items.add(UItem.asHeader(getString(PR.string.PluginSdkComponents)))
        items.add(UItem.asButton(0, R.drawable.msg_plugins, "Python SDK", PythonPluginsEngine.Updater.getVersion()))
        items.add(
            UItem.asButton(PreferenceItem.DOCUMENTATION.getId(), R.drawable.menu_intro, getString(PR.string.PluginsDocumentation))
        )
        if (pluginsDevMode && !pluginsEngine && !PythonPluginsEngine.Updater.isSdkFromApk()) {
            items.add(
                UItem.asButton(
                    PreferenceItem.RESTORE_SDK_FROM_APK.getId(),
                    R.drawable.msg_reset,
                    getString(PR.string.RestoreSdkFromApk)
                ).red()
            )
        }
        items.add(UItem.asShadow(getString(PR.string.MurkaPluginsSdkInfo)))

        items.add(UItem.asHeader(getString(PR.string.MurkaPluginsOrigin)))
        items.add(UItem.asButton(PreferenceItem.EXTERAGRAM.getId(), R.drawable.msg_link2, "exteraGram", "GitHub"))
        items.add(UItem.asButton(PreferenceItem.CHAQUOPY.getId(), R.drawable.msg_link2, "Powered by Chaquopy"))
        items.add(
            UItem.asButton(PreferenceItem.LICENSES.getId(), R.drawable.msg2_policy, getString(PR.string.MurkaPluginsLicenses))
        )
        items.add(UItem.asShadow(getString(PR.string.MurkaPluginsOriginInfo)))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        if (!item.enabled || item.id <= 0 || item.id > PreferenceItem.entries.size) return
        when (PreferenceItem.entries[item.id - 1]) {
            PreferenceItem.DEVELOPER_MODE -> toggleBooleanSettingAndRefresh(item) { value ->
                pluginsDevMode = value
                PluginsController.runOnPluginsQueue { PluginsController.getInstance().checkDevServers() }
                BulletinFactory.of(this)
                    .createSimpleBulletin(
                        if (value) R.raw.contact_check else R.raw.error,
                        getString(if (value) PR.string.PluginsDevServerLaunched else PR.string.PluginsDevServerStopped),
                    )
                    .show()
            }

            PreferenceItem.COMPACT_VIEW -> toggleBooleanSettingAndRefresh(item) { value ->
                pluginsCompactView = value
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.pluginsUpdated)
            }

            PreferenceItem.UNKNOWN_SOURCES -> {
                if (pluginsUnknownSources) {
                    toggleBooleanSettingAndRefresh(item) { pluginsUnknownSources = it }
                } else {
                    UnknownSourcesBottomSheet(this) {
                        pluginsUnknownSources = true
                        updateList(true)
                    }.show()
                }
            }

            PreferenceItem.SAFE_MODE -> toggleBooleanSettingAndRefresh(item) { value ->
                pluginsSafeMode = value
                PluginsController.getInstance().preferences.edit {
                    if (value) {
                        putString("crashed_plugin_id", "manual!")
                    } else {
                        remove("crashed_plugin_id")
                    }
                }
                PluginsController.getInstance().restart(value)
            }

            PreferenceItem.PLUGINS_DISABLE_ART_OPTS -> toggleBooleanSettingAndRefresh(item) { value ->
                pluginsDisableArtOpts = value
                PluginsController.applyArtOpts()
                showRestartBulletin()
            }

            PreferenceItem.RESTORE_SDK_FROM_APK -> {
                PythonPluginsEngine.Updater.restoreSdkFromApk()
                showRestartBulletin()
                updateList(true)
            }

            PreferenceItem.DOCUMENTATION -> Browser.openUrl(parentActivity, "https://plugins.exteragram.app/")
            PreferenceItem.EXTERAGRAM -> Browser.openUrl(parentActivity, "https://github.com/exteraSquad/exteraGram")
            PreferenceItem.CHAQUOPY -> Browser.openUrl(parentActivity, "https://chaquo.com/chaquopy/")
            PreferenceItem.LICENSES -> showLicenses()
        }
    }

    private fun showLicenses() {
        val activity = parentActivity ?: return
        showDialog(
            AlertDialog.Builder(activity, resourceProvider)
                .setTitle(getString(PR.string.MurkaPluginsLicenses))
                .setMessage(LICENSES)
                .setPositiveButton(getString(R.string.OK), null)
                .create()
        )
    }

    companion object {
        private const val LICENSES =
            "exteraGram plugin engine and Python SDK, modified by MurkaGram\nGPL-3.0 with additional terms\ngithub.com/exteraSquad/exteraGram\n\n" +
                "Chaquopy\nMIT\ngithub.com/chaquo/chaquopy\n\n" +
                "Aliuhook\nOSL-3.0\ngithub.com/Aliucord/hook\n\n" +
                "LSPlant\nLGPL-3.0\ngithub.com/LSPosed/LSPlant\n\n" +
                "CPython\nPSF License\npython.org\n\n" +
                "MVEL, dexmaker, OkHttp\nApache-2.0\n\n" +
                "Python packages\nbeautifulsoup4, soupsieve, PyYAML, urllib3, charset-normalizer: MIT\nrequests: Apache-2.0\npackaging: Apache-2.0 or BSD\nidna: BSD\ncertifi: MPL-2.0\ntyping-extensions: PSF"
    }
}
