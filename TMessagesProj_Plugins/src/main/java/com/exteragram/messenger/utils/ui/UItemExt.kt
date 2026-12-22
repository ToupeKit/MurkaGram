/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.utils.ui

import com.exteragram.messenger.plugins.models.SettingItem
import org.telegram.ui.Components.UItem
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap

// MurkaGram: fields and methods that exteraGram adds to UItem itself, ours is not changed

private val settingItems = Collections.synchronizedMap(WeakHashMap<UItem, WeakReference<SettingItem>>())

// weak on both sides: a custom setting keeps its own UItem
var UItem.settingItem: SettingItem?
    get() = settingItems[this]?.get()
    set(value) {
        if (value == null) {
            settingItems.remove(this)
        } else {
            settingItems[this] = WeakReference(value)
        }
    }

fun UItem.setValue(value: CharSequence?): UItem {
    textValue = value
    return this
}

// the check cell of the core has no second line, the one with a subtext is another cell
fun checkItem(id: Int, text: CharSequence?, subtext: CharSequence?): UItem =
    if (subtext.isNullOrEmpty()) UItem.asCheck(id, text) else UItem.asButtonCheck(id, text, subtext)
