package org.telegram.messenger;

import android.app.Activity;
import android.content.Context;
import android.graphics.SurfaceTexture;
import android.os.Bundle;

import org.telegram.messenger.browser.Browser;
import org.telegram.messenger.utils.tlutils.AmountUtils;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.VideoPlayer;

import java.util.ArrayList;

// MurkaGram: dual UI. Everything the core needs from the ACTIVE UI (activity, current screen, viewers, calls, ...).
// Implementations: org.telegram.ui.ModernUiBridge (the code that was inline in the core, moved 1:1) and
// org.telegram.classic.ui.ClassicUiBridge (TMessagesProj_Classic). Get it with UiEdition.bridge().
public interface UiBridge {

    int COMPONENT_LAUNCH = 0;
    int COMPONENT_BUBBLE = 1;
    int COMPONENT_POPUP = 2;
    int COMPONENT_SHARE = 3;
    int COMPONENT_EXTERNAL = 4;

    // --- activity / screens
    Activity activity();                                   // LaunchActivity.instance

    Activity bubbleActivity();                             // BubbleActivity.instance

    Class<? extends Activity> component(int which);        // COMPONENT_* activity classes

    UiHost lastFragment();                                 // LaunchActivity.getLastFragment()

    UiHost safeLastFragment();                             // LaunchActivity.getSafeLastFragment()

    void clearFragments();                                 // logout of the current account

    void openChat(UiHost host, Bundle args);               // host.presentFragment(new ChatActivity(args))

    void openLoginWithCode(int account, String phone, TLRPC.auth_SentCode sentCode);

    // --- bulletins / sheets / alerts on a screen
    void showErrorBulletin(UiHost host, CharSequence text);

    void showSimpleBulletin(UiHost host, int rawRes, CharSequence text);

    void showSummaryLimitBulletin(UiHost host);

    void showTonNeededSheet(UiHost host, AmountUtils.Amount amount, Runnable onTopUp);

    boolean isKeyboardVisible(UiHost host);

    // --- bots
    void showBotLaunchAlert(UiHost host, TLRPC.User bot, Runnable onConfirm, Runnable onCancel);

    void openGuardBotWebApp(UiHost parentFragment, int currentAccount, long dialogId, long guardBotId, long queryId);

    // --- links
    boolean openAsInternalIntent(Context context, String url, boolean forceNotInternalForApps, boolean forceRequest, Browser.Progress progress);

    boolean openInTelegramBrowser(Context context, String url, Browser.Progress progress);

    // --- calls
    void showVoIP(Activity activity, int account);

    void voipOnStateChanged(int state);

    void voipOnScreenCastStart();

    void voipFinish();

    void voipMoveToBackIfLaunchedInBackground();

    void openGroupCall(AccountInstance accountInstance);    // GroupCallActivity.create(LaunchActivity.instance, ...)

    void joinConference(Activity activity, int account, TLRPC.InputGroupCall inputGroupCall, boolean videoCall, TLRPC.GroupCall preloadedCall);

    void showCallRestrictedSheet(UiHost host, int account, ArrayList<TLRPC.User> users, ArrayList<Long> premiumBlockedUsers, ArrayList<Long> premiumInviteBlockedUsers, String link);

    void showConferenceClosedBulletin(UiHost host);

    boolean isGroupCallLandscape();

    // --- media viewers
    boolean photoViewerVisible();                          // PhotoViewer.getInstance().isVisible()

    boolean photoViewerInjecting();

    void photoViewerInjectPlayer(VideoPlayer player);

    void photoViewerInjectSurface(SurfaceTexture surfaceTexture);

    float savedVideoProgress(MessageObject messageObject, boolean fast);

    void showChromecastBulletin(String host, String deviceName);

    boolean secretViewerVisible();

    MessageObject secretViewerMessage();

    void secretViewerSetOnClose(Runnable onClose);

    // MurkaGram: dual UI. Both Theme classes keep the theme list/accents in the same "themeconfig" prefs; the core must
    // talk to the Theme of the active edition, otherwise the modern one rewrites them with its stale in-memory state
    // (saveOtherThemes -> saveThemeAccents) and the classic theme/accent is lost after a restart.
    default void loadRemoteThemes(int account) {
        org.telegram.ui.ActionBar.Theme.loadRemoteThemes(account, false);
        org.telegram.ui.ActionBar.Theme.checkCurrentRemoteTheme(false);
    }

    default void themeUpdated(TLRPC.TL_theme theme, int account) {
        org.telegram.ui.ActionBar.Theme.setThemeUploadInfo(null, null, theme, account, true);
    }

    // MessagesController.updateTimerProc, once a minute: scheduled night theme of the active edition
    default void checkScheduledNightTheme() {
        if (org.telegram.ui.ActionBar.Theme.selectedAutoNightType == org.telegram.ui.ActionBar.Theme.AUTO_NIGHT_TYPE_SCHEDULED) {
            org.telegram.ui.ActionBar.Theme.checkAutoNightThemeConditions();
        }
    }

    // --- MurkaGram: dual UI, modern screens over the classic edition (org.telegram.ui.MurkaHostActivity).
    // Implemented only by the classic bridge.

    int OPEN_CHAT = 0;
    int OPEN_PROFILE = 1;
    int OPEN_TOPICS = 2;

    // the colors of the classic theme go to the modern Theme
    default void prepareModernScreen(Context context) {
    }

    // opens a chat/profile/topics list on the classic activity; `from` is the host, it finishes itself afterwards
    default void openScreen(Activity from, int type, int account, Bundle args, long topicId) {
    }

    default void switchAccount(Activity from, int account) {
    }

    // runs the action on the classic activity: now, or after it is started again when the system has destroyed it
    default void runOnActivity(Activity from, Runnable action) {
        action.run();
    }
}
