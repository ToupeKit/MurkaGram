/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

@file:JvmName("ExteraConfig")

package com.exteragram.messenger

import android.app.Activity
import android.content.SharedPreferences
import com.exteragram.messenger.config.BooleanPref
import com.exteragram.messenger.config.StringSetPref
import org.telegram.messenger.ApplicationLoader

// MurkaGram: only the plugin settings. The names are used by the Python SDK. Everything is off by default.
// lazy: the bridge is registered before ApplicationLoader.applicationContext is set
val preferences: SharedPreferences by lazy {
    ApplicationLoader.applicationContext.getSharedPreferences("murka_plugins", Activity.MODE_PRIVATE)
}

val editor: SharedPreferences.Editor
    get() = preferences.edit()

var pluginsEngine by BooleanPref(false)
var pluginsDevMode by BooleanPref(false)
var pluginsSafeMode by BooleanPref(false)
var pluginsCompactView by BooleanPref(false)
var pluginsDisableArtOpts by BooleanPref(false)
var pluginsUnknownSources by BooleanPref(false)
var pinnedPlugins by StringSetPref(emptySet())

// the red warning was accepted, see EngineWarningBottomSheet
var pluginsEngineWarningAccepted by BooleanPref(false)

fun getSectionRadiusDp(): Int = 16
