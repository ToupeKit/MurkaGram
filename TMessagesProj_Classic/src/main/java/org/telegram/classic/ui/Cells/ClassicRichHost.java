package org.telegram.classic.ui.Cells;

import android.graphics.RectF;
import android.text.TextUtils;
import android.text.style.CharacterStyle;
import android.view.View;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.RichMessageHost;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.utils.tlutils.TLKeyboardHelper;
import org.telegram.classic.ui.ActionBar.ModernThemeAdapter;
import org.telegram.classic.ui.ActionBar.Theme;
import org.telegram.classic.ui.ChatActivity;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_iv;
import org.telegram.tgnet.tl.TL_keyboard;
import org.telegram.ui.Components.AnimatedEmojiSpan;

// MurkaGram: dual UI. The classic message cell for the shared RichMessageLayout (articles and widgets, 13.4).
final class ClassicRichHost implements RichMessageHost {

    private final ChatMessageCell cell;
    private Theme.ResourcesProvider classicTheme;
    private ModernThemeAdapter modernTheme;

    ClassicRichHost(ChatMessageCell cell) {
        this.cell = cell;
    }

    @Override
    public View getView() {
        return cell;
    }

    @Override
    public boolean isPinnedTop() {
        return cell.isPinnedTop();
    }

    @Override
    public int getNamesOffset() {
        return cell.namesOffset;
    }

    @Override
    public int getTextX() {
        return cell.textX;
    }

    @Override
    public int getTextY() {
        return cell.textY;
    }

    @Override
    public int getChildPosition() {
        return cell.childPosition;
    }

    @Override
    public int getVisibleHeight() {
        return cell.visibleHeight;
    }

    @Override
    public boolean drawButtonProgress(TL_keyboard.KeyboardButtonProto button) {
        final MessageObject messageObject = cell.getMessageObject();
        if (messageObject == null) {
            return false;
        }
        if (TLKeyboardHelper.isType(button, TL_keyboard.TL_inlineButtonTypeCallback.class) ||
                TLKeyboardHelper.isType(button, TL_keyboard.TL_inlineButtonTypeGame.class) ||
                TLKeyboardHelper.isType(button, TL_keyboard.TL_inlineButtonTypeBuy.class) ||
                TLKeyboardHelper.isType(button, TL_keyboard.TL_inlineButtonTypeUrlAuth.class)) {
            return SendMessagesHelper.getInstance(messageObject.currentAccount).isSendingCallback(messageObject, button);
        }
        final TL_keyboard.TL_inlineButtonTypeUrl url = TLKeyboardHelper.getType(button, TL_keyboard.TL_inlineButtonTypeUrl.class);
        return url != null && hasDelegate() &&
            cell.getDelegate().isProgressLoading(cell, ChatActivity.PROGRESS_BOT_BUTTON) &&
            TextUtils.equals(cell.getDelegate().getProgressLoadingBotButtonUrl(cell), url.url);
    }

    // the layout draws with modern color keys
    @Override
    public ModernThemeAdapter getResourcesProvider() {
        if (modernTheme == null || classicTheme != cell.getResourcesProvider()) {
            classicTheme = cell.getResourcesProvider();
            modernTheme = new ModernThemeAdapter(classicTheme);
        }
        return modernTheme;
    }

    @Override
    public Transition getTransition() {
        return cell.transitionParams;
    }

    @Override
    public void onWidgetHold() {
        cell.onWidgetHold();
    }

    @Override
    public boolean hasDelegate() {
        return cell.getDelegate() != null;
    }

    @Override
    public void forceUpdate(boolean anchorScroll, boolean scrollByTop) {
        cell.getDelegate().forceUpdate(cell, anchorScroll, scrollByTop, true);
    }

    @Override
    public void forceUpdateNoAnimation(boolean anchorScroll, boolean scrollByTop) {
        cell.getDelegate().forceUpdate(cell, anchorScroll, scrollByTop, false);
    }

    @Override
    public boolean isFullArticleLoading() {
        return cell.getDelegate().isProgressLoading(cell, ChatActivity.PROGRESS_FULL_ARTICLE);
    }

    @Override
    public void didPressShowMore() {
        cell.getDelegate().didPressShowMore(cell);
    }

    @Override
    public void didPressAnimatedEmoji(AnimatedEmojiSpan span) {
        cell.getDelegate().didPressAnimatedEmoji(cell, span);
    }

    @Override
    public void didPressUrl(CharacterStyle url, boolean longPress) {
        cell.getDelegate().didPressUrl(cell, url, longPress);
    }

    @Override
    public void didPressAppUpdateButton() {
        cell.getDelegate().didPressAppUpdateButton();
    }

    @Override
    public void didPressBotButton(TL_keyboard.KeyboardButtonProto button) {
        cell.getDelegate().didPressBotButton(cell, button);
    }

    @Override
    public void didLongPressBotButton(TL_keyboard.KeyboardButtonProto button) {
        cell.getDelegate().didLongPressBotButton(cell, button);
    }

    @Override
    public void didPressRichCodeCopy(String code, String language) {
        cell.getDelegate().didPressRichCodeCopy(cell, code, language);
    }

    @Override
    public void openArticlePhoto(TL_iv.PageBlock block) {
        cell.getDelegate().openArticlePhoto(cell, block);
    }

    @Override
    public boolean canSaveRichDocument() {
        return cell.getDelegate().canSaveRichDocument(cell);
    }

    @Override
    public void didPressRichDocumentOptions(TLRPC.Document document, RectF blockBounds) {
        cell.getDelegate().didPressRichDocumentOptions(cell, document, blockBounds);
    }

    @Override
    public boolean canToggleRichMessageCheckbox() {
        return cell.getDelegate().canToggleRichMessageCheckbox(cell);
    }

    @Override
    public void didToggleRichMessageCheckbox(boolean checked, Runnable revertOnError) {
        cell.getDelegate().didToggleRichMessageCheckbox(cell, checked, revertOnError);
    }
}
