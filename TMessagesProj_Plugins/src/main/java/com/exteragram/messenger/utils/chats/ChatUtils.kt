/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.utils.chats

import org.telegram.messenger.FileLoader
import org.telegram.messenger.MessageObject
import java.io.File

// MurkaGram: only the path of a message file
class ChatUtils private constructor() {

    fun getPathToMessage(messageObject: MessageObject?): String? {
        val message = messageObject ?: return null
        val loader = FileLoader.getInstance(message.currentAccount)
        val owner = message.messageOwner
        if (owner != null) {
            existing(owner.attachPath)?.let { return it }
            existing(loader.getPathToMessage(owner)?.toString())?.let { return it }
        }
        val document = message.document ?: return null
        existing(loader.getPathToAttach(document, false)?.toString())?.let { return it }
        return existing(loader.getPathToAttach(document, true)?.toString())
    }

    private fun existing(path: String?): String? = path?.takeIf { it.isNotEmpty() && File(it).isFile }

    companion object {
        private val INSTANCE = ChatUtils()

        @JvmStatic
        fun getInstance(): ChatUtils = INSTANCE
    }
}
