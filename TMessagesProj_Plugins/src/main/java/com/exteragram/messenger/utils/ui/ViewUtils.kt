/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.utils.ui

import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider
import org.telegram.messenger.DocumentObject
import org.telegram.messenger.ImageLocation
import org.telegram.messenger.MediaDataController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.BackupImageView

// MurkaGram: exteraGram keeps these helpers in ViewOutlineProviderImpl and MediaDataController

fun roundRectOutline(radius: Float): ViewOutlineProvider = object : ViewOutlineProvider() {
    override fun getOutline(view: View, outline: Outline) {
        outline.setRoundRect(0, 0, view.width, view.height, radius)
    }
}

// the icon of a plugin is a sticker: name of the set and index in it
fun setStickerByIndex(
    imageView: BackupImageView,
    setName: String?,
    index: Int,
    filter: String,
    resourcesProvider: Theme.ResourcesProvider? = null,
) {
    val tag = "sticker_" + setName + "_" + index
    imageView.tag = tag
    imageView.setImageDrawable(null)
    imageView.setColorFilter(null)
    if (setName.isNullOrEmpty()) {
        return
    }
    val input = TLRPC.TL_inputStickerSetShortName()
    input.short_name = setName
    MediaDataController.getInstance(UserConfig.selectedAccount).getStickerSet(input, 0, false) { set ->
        if (imageView.tag != tag) {
            return@getStickerSet
        }
        val document = set?.documents?.getOrNull(index) ?: return@getStickerSet
        val thumb = DocumentObject.getSvgThumb(document, Theme.key_windowBackgroundWhiteGrayIcon, 0.2f, 1f, null)
        imageView.setColorFilter(
            if (MessageObject.isTextColorEmoji(document)) Theme.getAnimatedEmojiColorFilter(resourcesProvider) else null
        )
        imageView.setImage(ImageLocation.getForDocument(document), filter, thumb, 0, document)
        imageView.invalidate()
    }
}
