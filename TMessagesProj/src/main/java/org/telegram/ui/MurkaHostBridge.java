package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.SurfaceTexture;
import android.net.Uri;
import android.os.Bundle;

import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.UiBridge;
import org.telegram.messenger.UiHost;
import org.telegram.messenger.browser.Browser;
import org.telegram.messenger.utils.tlutils.AmountUtils;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.VideoPlayer;

import java.util.ArrayList;

// MurkaGram: dual UI. The active UiBridge while MurkaHostActivity is on top of the classic edition: the current screen, its
// bulletins and viewers are modern; chats, links, calls, themes and accounts stay classic (the host closes for them).
// Methods with a UiHost go to the bridge of that host's edition, both bridges cast it to their own BaseFragment.
final class MurkaHostBridge implements UiBridge {

    private final MurkaHostActivity host;
    private final UiBridge classic;
    private final UiBridge modern = ModernUiBridge.getInstance();

    MurkaHostBridge(MurkaHostActivity host, UiBridge classic) {
        this.host = host;
        this.classic = classic;
    }

    private UiBridge of(UiHost uiHost) {
        return uiHost == null || uiHost instanceof BaseFragment ? modern : classic;
    }

    // the classic activity comes to the front, then the action runs on it
    private void onClassic(Runnable action) {
        host.releaseBridge();
        classic.runOnActivity(host, action);
        host.finish();
    }

    // --- activity / screens

    @Override
    public Activity activity() {
        return host;
    }

    @Override
    public Activity bubbleActivity() {
        return classic.bubbleActivity();
    }

    @Override
    public Class<? extends Activity> component(int which) {
        return classic.component(which);
    }

    @Override
    public UiHost lastFragment() {
        return modern.lastFragment();
    }

    @Override
    public UiHost safeLastFragment() {
        return modern.safeLastFragment();
    }

    @Override
    public void clearFragments() {
        classic.clearFragments();
        host.finish();
    }

    @Override
    public void openChat(UiHost uiHost, Bundle args) {
        if (uiHost instanceof BaseFragment) {
            host.openInClassic(OPEN_CHAT, uiHost.getCurrentAccount(), args, 0);
        } else if (uiHost != null) {
            classic.openChat(uiHost, args);
        }
    }

    @Override
    public void openLoginWithCode(int account, String phone, TLRPC.auth_SentCode sentCode) {
        onClassic(() -> classic.openLoginWithCode(account, phone, sentCode));
    }

    // --- bulletins / sheets / alerts

    @Override
    public void showErrorBulletin(UiHost uiHost, CharSequence text) {
        of(uiHost).showErrorBulletin(uiHost, text);
    }

    @Override
    public void showSimpleBulletin(UiHost uiHost, int rawRes, CharSequence text) {
        of(uiHost).showSimpleBulletin(uiHost, rawRes, text);
    }

    @Override
    public void showSummaryLimitBulletin(UiHost uiHost) {
        of(uiHost).showSummaryLimitBulletin(uiHost);
    }

    @Override
    public void showTonNeededSheet(UiHost uiHost, AmountUtils.Amount amount, Runnable onTopUp) {
        of(uiHost).showTonNeededSheet(uiHost, amount, onTopUp);
    }

    @Override
    public boolean isKeyboardVisible(UiHost uiHost) {
        return of(uiHost).isKeyboardVisible(uiHost);
    }

    // --- bots

    @Override
    public void showBotLaunchAlert(UiHost uiHost, TLRPC.User bot, Runnable onConfirm, Runnable onCancel) {
        of(uiHost).showBotLaunchAlert(uiHost, bot, onConfirm, onCancel);
    }

    @Override
    public void openGuardBotWebApp(UiHost uiHost, int currentAccount, long dialogId, long guardBotId, long queryId) {
        of(uiHost).openGuardBotWebApp(uiHost, currentAccount, dialogId, guardBotId, queryId);
    }

    // --- links

    @Override
    public boolean openAsInternalIntent(Context context, String url, boolean forceNotInternalForApps, boolean forceRequest, Browser.Progress progress) {
        if (url == null) {
            return false;
        }
        final Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        intent.putExtra(android.provider.Browser.EXTRA_CREATE_NEW_TAB, true);
        intent.putExtra(android.provider.Browser.EXTRA_APPLICATION_ID, host.getPackageName());
        intent.putExtra(LaunchActivity.EXTRA_FORCE_NOT_INTERNAL_APPS, forceNotInternalForApps);
        intent.putExtra(LaunchActivity.EXTRA_FORCE_REQUEST, forceRequest);
        host.onNewIntent(intent, progress);
        return true;
    }

    @Override
    public boolean openInTelegramBrowser(Context context, String url, Browser.Progress progress) {
        return modern.openInTelegramBrowser(context, url, progress);
    }

    // --- calls: only the classic edition shows them

    @Override
    public void showVoIP(Activity activity, int account) {
        onClassic(() -> {
            if (classic.activity() != null) {
                classic.showVoIP(classic.activity(), account);
            }
        });
    }

    @Override
    public void voipOnStateChanged(int state) {
        classic.voipOnStateChanged(state);
    }

    @Override
    public void voipOnScreenCastStart() {
        classic.voipOnScreenCastStart();
    }

    @Override
    public void voipFinish() {
        classic.voipFinish();
    }

    @Override
    public void voipMoveToBackIfLaunchedInBackground() {
        classic.voipMoveToBackIfLaunchedInBackground();
    }

    @Override
    public void openGroupCall(AccountInstance accountInstance) {
        onClassic(() -> classic.openGroupCall(accountInstance));
    }

    @Override
    public void joinConference(Activity activity, int account, TLRPC.InputGroupCall inputGroupCall, boolean videoCall, TLRPC.GroupCall preloadedCall) {
        onClassic(() -> {
            if (classic.activity() != null) {
                classic.joinConference(classic.activity(), account, inputGroupCall, videoCall, preloadedCall);
            }
        });
    }

    @Override
    public void showCallRestrictedSheet(UiHost uiHost, int account, ArrayList<TLRPC.User> users, ArrayList<Long> premiumBlockedUsers, ArrayList<Long> premiumInviteBlockedUsers, String link) {
        of(uiHost).showCallRestrictedSheet(uiHost, account, users, premiumBlockedUsers, premiumInviteBlockedUsers, link);
    }

    @Override
    public void showConferenceClosedBulletin(UiHost uiHost) {
        of(uiHost).showConferenceClosedBulletin(uiHost);
    }

    @Override
    public boolean isGroupCallLandscape() {
        return classic.isGroupCallLandscape();
    }

    // --- media viewers

    private boolean modernPhotoViewerVisible() {
        return PhotoViewer.hasInstance() && PhotoViewer.getInstance().isVisible();
    }

    @Override
    public boolean photoViewerVisible() {
        return modernPhotoViewerVisible() || classic.photoViewerVisible();
    }

    @Override
    public boolean photoViewerInjecting() {
        return modern.photoViewerInjecting() || classic.photoViewerInjecting();
    }

    @Override
    public void photoViewerInjectPlayer(VideoPlayer player) {
        modern.photoViewerInjectPlayer(player); // only an opening viewer of the host asks for the player here
    }

    @Override
    public void photoViewerInjectSurface(SurfaceTexture surfaceTexture) {
        (modern.photoViewerInjecting() ? modern : classic).photoViewerInjectSurface(surfaceTexture);
    }

    @Override
    public float savedVideoProgress(MessageObject messageObject, boolean fast) {
        return modern.savedVideoProgress(messageObject, fast);
    }

    @Override
    public void showChromecastBulletin(String castHost, String deviceName) {
        (modernPhotoViewerVisible() ? modern : classic).showChromecastBulletin(castHost, deviceName);
    }

    @Override
    public boolean secretViewerVisible() {
        return modern.secretViewerVisible() || classic.secretViewerVisible();
    }

    @Override
    public MessageObject secretViewerMessage() {
        return (modern.secretViewerVisible() ? modern : classic).secretViewerMessage();
    }

    @Override
    public void secretViewerSetOnClose(Runnable onClose) {
        (modern.secretViewerVisible() ? modern : classic).secretViewerSetOnClose(onClose);
    }

    // --- themes

    @Override
    public void loadRemoteThemes(int account) {
        classic.loadRemoteThemes(account);
    }

    @Override
    public void themeUpdated(TLRPC.TL_theme theme, int account) {
        classic.themeUpdated(theme, account);
    }

    @Override
    public void checkScheduledNightTheme() {
        classic.checkScheduledNightTheme();
    }
}
