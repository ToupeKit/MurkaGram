/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.preferences.utils

import org.telegram.messenger.LocaleController
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.BulletinFactory
import com.exteragram.messenger.R as PR

// MurkaGram: no search in the settings and no t.me/exteraSettings links, they belong to exteraGram
class SettingsRegistry private constructor() {

    fun onSettingNotFound(fragment: BaseFragment?) {
        if (fragment == null) {
            return
        }
        BulletinFactory.of(fragment)
            .createSimpleBulletin(R.raw.error, LocaleController.getString(PR.string.NoSuchSetting))
            .show()
    }

    companion object {
        private val INSTANCE = SettingsRegistry()

        @JvmStatic
        fun getInstance(): SettingsRegistry = INSTANCE
    }
}
