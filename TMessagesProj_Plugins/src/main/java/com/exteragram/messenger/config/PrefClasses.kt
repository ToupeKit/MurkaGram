/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.config

import com.exteragram.messenger.preferences as exteraPreferences
import kotlin.reflect.KProperty

// MurkaGram: without the settings backup of exteraGram
class BooleanPref(private val def: Boolean) {
    @Volatile
    private var cache: Boolean? = null

    operator fun getValue(thisRef: Any?, property: KProperty<*>): Boolean =
        cache ?: exteraPreferences.getBoolean(property.name, def).also { cache = it }

    operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) {
        cache = value
        exteraPreferences.edit().putBoolean(property.name, value).apply()
    }
}

class StringSetPref(private val def: Set<String>) {
    @Volatile
    private var cache: Set<String>? = null

    operator fun getValue(thisRef: Any?, property: KProperty<*>): Set<String> =
        cache ?: HashSet(exteraPreferences.getStringSet(property.name, def) ?: def).also { cache = it }

    operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Set<String>) {
        cache = HashSet(value)
        exteraPreferences.edit().putStringSet(property.name, HashSet(value)).apply()
    }
}
