package org.telegram.messenger;

import android.graphics.RectF;
import android.text.style.CharacterStyle;
import android.view.View;

import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_iv;
import org.telegram.tgnet.tl.TL_keyboard;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedEmojiSpan;

// MurkaGram: dual UI. The message cell that shows a RichMessageLayout, together with its delegate (the chat).
// Implemented by the modern and by the classic ChatMessageCell: both editions draw articles with the same layout.
public interface RichMessageHost {

    /** ChatMessageTransitionParams of the edition: what the layout needs to animate its height. */
    interface Transition {
        float getChangeProgress();

        boolean isBackgroundBoundsAnimating();

        float getDeltaTop();

        float getDeltaBottom();
    }

    // --- the cell
    View getView();

    boolean isPinnedTop();

    int getNamesOffset();

    int getTextX();

    int getTextY();

    int getChildPosition();

    int getVisibleHeight();

    boolean drawButtonProgress(TL_keyboard.KeyboardButtonProto button);

    Theme.ResourcesProvider getResourcesProvider();

    Transition getTransition();

    void onWidgetHold();

    // --- its delegate; the methods below are called only when there is one
    boolean hasDelegate();

    void forceUpdate(boolean anchorScroll, boolean scrollByTop);

    void forceUpdateNoAnimation(boolean anchorScroll, boolean scrollByTop);

    boolean isFullArticleLoading();

    void didPressShowMore();

    void didPressAnimatedEmoji(AnimatedEmojiSpan span);

    void didPressUrl(CharacterStyle url, boolean longPress);

    void didPressAppUpdateButton();

    void didPressBotButton(TL_keyboard.KeyboardButtonProto button);

    void didLongPressBotButton(TL_keyboard.KeyboardButtonProto button);

    void didPressRichCodeCopy(String code, String language);

    void openArticlePhoto(TL_iv.PageBlock block);

    boolean canSaveRichDocument();

    void didPressRichDocumentOptions(TLRPC.Document document, RectF blockBounds);

    boolean canToggleRichMessageCheckbox();

    void didToggleRichMessageCheckbox(boolean checked, Runnable revertOnError);
}
