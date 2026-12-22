/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.badges

// MurkaGram: exteraGram takes the list of trusted channels from its server. Ours is empty on purpose: the source of every
// plugin is shown as unknown until the user allows unknown sources.
object BadgesController {
    private val TRUSTED_CHANNELS: Set<Long> = emptySet()

    @JvmStatic
    fun isTrusted(channelId: Long): Boolean = channelId in TRUSTED_CHANNELS

    @JvmStatic
    fun isExtera(@Suppress("UNUSED_PARAMETER") channelId: Long): Boolean = false
}
