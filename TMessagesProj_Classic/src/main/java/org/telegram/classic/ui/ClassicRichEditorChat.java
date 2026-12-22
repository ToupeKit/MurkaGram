package org.telegram.classic.ui;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.SendMessageChatArguments;
import org.telegram.messenger.UiHost;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.iv.RichEditor;

// MurkaGram: dual UI. The classic chat for the modern full-screen editor (opened in MurkaHostActivity over the classic activity).
// The editor may outlive the chat's views, their methods called from here check it.
public final class ClassicRichEditorChat implements RichEditor.Chat {

    private final ChatActivity chatActivity;

    public ClassicRichEditorChat(ChatActivity chatActivity) {
        this.chatActivity = chatActivity;
    }

    @Override
    public UiHost getHost() {
        return chatActivity;
    }

    @Override
    public long getDialogId() {
        return chatActivity.getDialogId();
    }

    @Override
    public long getDraftThreadId() {
        return chatActivity.getDraftThreadId();
    }

    @Override
    public MessageObject getReplyMessage() {
        return chatActivity.getReplyMessage();
    }

    @Override
    public MessageObject getThreadMessage() {
        return chatActivity.getThreadMessage();
    }

    @Override
    public org.telegram.ui.ChatActivity.ReplyQuote getReplyingQuote() {
        return chatActivity.getReplyQuote();
    }

    @Override
    public long getSendMonoForumPeerId() {
        return chatActivity.getSendMonoForumPeerId();
    }

    @Override
    public SendMessageChatArguments getMessageChatSendParams() {
        return chatActivity.getMessageChatSendParams();
    }

    @Override
    public TLRPC.User getCurrentUser() {
        return chatActivity.getCurrentUser();
    }

    @Override
    public boolean canScheduleMessage() {
        return chatActivity.canScheduleMessage();
    }

    @Override
    public boolean isInScheduleMode() {
        return chatActivity.isInScheduleMode();
    }

    @Override
    public Input getInput() {
        return chatActivity.getChatActivityEnterView();
    }
}
