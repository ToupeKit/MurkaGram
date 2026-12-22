/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.preferences

import android.content.Context
import android.content.Intent
import android.view.View
import com.exteragram.messenger.preferences.utils.SettingsRegistry
import org.telegram.messenger.AndroidUtilities.dp
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalFragment
import com.exteragram.messenger.R as PR

// MurkaGram: rewritten on top of UniversalFragment, like the other MurkaGram screens (exteraGram has its own glass header)
abstract class BasePreferencesActivity : UniversalFragment() {

    override fun createView(context: Context): View {
        val view = super.createView(context)
        listView.setSections()
        listView.setSectionsDrawBackground(true)
        return view
    }

    override fun onResume() {
        super.onResume()
        updateList(false)
    }

    protected fun updateList(animated: Boolean) {
        listView?.adapter?.update(animated)
    }

    override fun onLongClick(item: UItem, view: View, position: Int, x: Float, y: Float): Boolean = false

    fun scrollToItem(itemId: Int) {
        val list = listView ?: return
        val position = list.findPositionByItemId(itemId)
        if (position >= 0) {
            list.layoutManager.scrollToPositionWithOffset(position, dp(80f))
            list.highlightRow { list.findPositionByItemId(itemId) }
        } else {
            SettingsRegistry.getInstance().onSettingNotFound(this)
        }
    }

    protected fun toggleBooleanSettingAndRefresh(item: UItem, stateSetter: (Boolean) -> Unit) {
        stateSetter(!item.checked)
        updateList(true)
    }

    protected fun showRestartBulletin() {
        val activity = parentActivity ?: return
        BulletinFactory.of(this).createSimpleBulletin(
            R.raw.info,
            getString(PR.string.RestartRequired),
            getString(PR.string.RestartNow)
        ) {
            val launch = activity.packageManager.getLaunchIntentForPackage(activity.packageName)
            if (launch != null) {
                activity.startActivity(Intent.makeRestartActivityTask(launch.component).setPackage(activity.packageName))
                Runtime.getRuntime().exit(0)
            }
        }.show()
    }
}
