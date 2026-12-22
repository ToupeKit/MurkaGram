package org.telegram.ui;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.GenericProvider;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UiBridge;
import org.telegram.messenger.UiEdition;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.INavigationLayout;

import java.lang.ref.WeakReference;

// MurkaGram: dual UI. Shows one modern screen (News, QR editor, transcription settings, ...) over the classic edition.
// The classic LaunchActivity stays below it in the same task: chats, profiles, links, calls and accounts are opened there and
// the host closes. The first screen lives only in memory, so after a process death the host has nothing to show and finishes.
public class MurkaHostActivity extends LaunchActivity {

    private static final long DOUBLE_TAP_TIME = 1500;

    private static BaseFragment pendingFragment;
    private static long pendingTime;
    private static WeakReference<MurkaHostActivity> currentHost;

    private BaseFragment firstFragment;
    private UiBridge hostBridge;

    // false: the screen was not opened, the caller may open a classic one instead
    public static boolean open(Activity from, BaseFragment fragment) {
        final UiBridge classic = UiEdition.classicBridge();
        if (from == null || from.isFinishing() || fragment == null || classic == null || !UiEdition.isClassic()) {
            return false;
        }
        if (!UserConfig.getInstance(UserConfig.selectedAccount).isClientActivated()) {
            return false;
        }
        final long now = SystemClock.elapsedRealtime();
        if (pendingFragment != null && now - pendingTime < DOUBLE_TAP_TIME) {
            return true; // the previous tap is still being opened
        }
        final MurkaHostActivity previous = currentHost != null ? currentHost.get() : null;
        if (previous != null && previous != from && !previous.isFinishing()) {
            previous.finish();
        }
        try {
            classic.prepareModernScreen(from);
            pendingFragment = fragment;
            pendingTime = now;
            from.startActivity(new Intent(from, MurkaHostActivity.class));
            return true;
        } catch (Throwable e) {
            FileLog.e(e);
            pendingFragment = null;
            return false;
        }
    }

    @Override
    protected boolean isMurkaHost() {
        return true;
    }

    @Override
    protected boolean murkaPrepareHost() {
        final BaseFragment fragment = pendingFragment;
        pendingFragment = null;
        final UiBridge classic = UiEdition.classicBridge();
        if (fragment == null || classic == null || !UiEdition.isClassic() || !UserConfig.getInstance(UserConfig.selectedAccount).isClientActivated()) {
            return false;
        }
        firstFragment = fragment;
        currentHost = new WeakReference<>(this);
        hostBridge = new MurkaHostBridge(this, classic);
        UiEdition.setHostBridge(hostBridge);
        return true;
    }

    @Override
    protected boolean murkaAddHostFragment(INavigationLayout layout) {
        final BaseFragment fragment = firstFragment;
        firstFragment = null;
        try {
            return fragment != null && layout.addFragmentToStack(fragment);
        } catch (Throwable e) {
            FileLog.e(e);
            return false;
        }
    }

    @Override
    protected void onResume() {
        if (hostBridge != null && !isFinishing()) {
            UiEdition.setHostBridge(hostBridge);
        }
        super.onResume();
    }

    @Override
    public void finish() {
        releaseBridge();
        super.finish();
    }

    @Override
    protected void onDestroy() {
        releaseBridge();
        super.onDestroy();
        // the classic edition must not see a dead modern activity; a little later, because the closed screens may still have
        // posted runnables that use it (its stack is already empty, so nothing is shown on it)
        AndroidUtilities.runOnUIThread(() -> {
            if (LaunchActivity.instance == this) {
                LaunchActivity.instance = null;
            }
        }, 500);
        if (currentHost != null && currentHost.get() == this) {
            currentHost = null;
        }
    }

    // before the classic activity takes over: from now on the core talks to the classic edition
    void releaseBridge() {
        UiEdition.clearHostBridge(hostBridge);
    }

    // --- everything the classic edition shows itself

    @Override
    public boolean needPresentFragment(INavigationLayout layout, INavigationLayout.NavigationParams params) {
        final BaseFragment fragment = params.fragment;
        final boolean chat = fragment instanceof ChatActivity;
        final boolean profile = fragment instanceof ProfileActivity;
        final boolean topics = fragment instanceof TopicsFragment;
        final boolean dialogs = fragment instanceof MainTabsActivity || fragment instanceof DialogsActivity && ((DialogsActivity) fragment).isMainDialogList();
        if (chat || profile || topics || dialogs) {
            if (params.preview) {
                return false; // no chat previews over the host
            }
            if (!dialogs) {
                final int type = chat ? UiBridge.OPEN_CHAT : profile ? UiBridge.OPEN_PROFILE : UiBridge.OPEN_TOPICS;
                openInClassic(type, fragment.getCurrentAccount(), fragment.getArguments(), chat ? ((ChatActivity) fragment).getTopicId() : 0);
            } else {
                finish();
            }
            return false;
        }
        if (ArticleViewer.hasInstance() && ArticleViewer.getInstance().isVisible()) {
            ArticleViewer.getInstance().close(false, true);
        }
        return true; // also on tablets: all screens of the host are in the main layout
    }

    @Override
    public boolean needAddFragmentToStack(BaseFragment fragment, INavigationLayout layout) {
        return true;
    }

    void openInClassic(int type, int account, Bundle args, long topicId) {
        final UiBridge classic = UiEdition.classicBridge();
        releaseBridge();
        if (classic != null) {
            classic.openScreen(this, type, account, args, topicId);
        }
        finish();
    }

    // the classic activity is singleTask: it comes to the front and handles the intent, activities above it are closed
    void openIntentInClassic(Intent source) {
        final UiBridge classic = UiEdition.classicBridge();
        if (source != null && classic != null) {
            try {
                final Intent intent = new Intent(source);
                intent.setClass(this, classic.component(UiBridge.COMPONENT_LAUNCH));
                startActivity(intent);
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }
        finish();
    }

    @SuppressLint("MissingSuperCall")
    @Override
    public void onNewIntent(Intent intent) {
        openIntentInClassic(intent);
    }

    @Override
    public void onNewIntent(Intent intent, Browser.Progress progress) {
        if (progress != null) {
            progress.end();
        }
        openIntentInClassic(intent);
    }

    @Override
    public void switchToAccount(int account, boolean removeAll, GenericProvider<Void, MainTabsActivity> dialogsActivityProvider) {
        final UiBridge classic = UiEdition.classicBridge();
        releaseBridge();
        if (classic != null) {
            classic.switchAccount(this, account);
        }
        finish();
    }

    @Override
    public void didReceivedNotification(int id, final int account, Object... args) {
        if (isFinishing()) {
            return;
        }
        if (id == NotificationCenter.appDidLogout) {
            finish(); // the classic activity switches to another account or to the intro
            return;
        }
        if (id == NotificationCenter.needShowAlert && (Integer) args[0] == 4) {
            return; // terms of service, shown by the classic activity
        }
        // some of the other notifications carry objects of the active (classic) edition, the rest are handled by its activity
        final boolean handled =
            id == NotificationCenter.closeOtherAppActivities ||
            id == NotificationCenter.didUpdateConnectionState ||
            id == NotificationCenter.didSetPasscode ||
            id == NotificationCenter.screenStateChanged ||
            id == NotificationCenter.needCheckSystemBarColors ||
            id == NotificationCenter.didSetNewTheme ||
            id == NotificationCenter.reloadInterface;
        final boolean handledOnScreen =
            id == NotificationCenter.needShowAlert ||
            id == NotificationCenter.openArticle ||
            id == NotificationCenter.showBulletin ||
            id == NotificationCenter.billingConfirmPurchaseError ||
            id == NotificationCenter.currentUserShowLimitReachedDialog ||
            id == NotificationCenter.guardBotDecisionResult;
        if (handled || handledOnScreen && getMainFragmentsCount() > 0) {
            super.didReceivedNotification(id, account, args);
        }
    }
}
