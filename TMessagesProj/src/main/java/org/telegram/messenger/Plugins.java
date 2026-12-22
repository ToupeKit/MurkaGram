package org.telegram.messenger;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;

import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Map;

// MurkaGram: plugins. Null-safe entry to the plugin engine for the core and both interfaces. Without a registered bridge,
// on Android below 8 or on a CPU without native libraries every call is a no-op that returns its input unchanged.
public final class Plugins {

    public static final String FILE_EXT = ".plugin";

    // names from the plugin SDK, do not change
    public static final String EVENT_START = "app_start";
    public static final String EVENT_STOP = "app_stop";
    public static final String EVENT_PAUSE = "app_pause";
    public static final String EVENT_RESUME = "app_resume";

    // intent action of the launcher shortcut "safe mode" (MediaDataController.buildShortcuts), see handleIntent
    public static final String ACTION_SAFE_MODE = "com.exteragram.plugins.safemode";

    public static final String MENU_MESSAGE = "message_context_menu";
    public static final String MENU_DRAWER = "drawer_menu";
    public static final String MENU_CHAT = "chat_action_menu";
    public static final String MENU_PROFILE = "profile_action_menu";

    public static final class PostRequest {
        public final TLObject response;
        public final TLRPC.TL_error error;

        public PostRequest(TLObject response, TLRPC.TL_error error) {
            this.response = response;
            this.error = error;
        }
    }

    public static final class MenuItem {
        public final String pluginId;
        public final String itemId;
        public final CharSequence text;
        public final CharSequence subtext;   // may be null
        public final int iconRes;            // 0: no icon
        public final Runnable onClick;       // already bound to the context

        public MenuItem(String pluginId, String itemId, CharSequence text, CharSequence subtext, int iconRes, Runnable onClick) {
            this.pluginId = pluginId;
            this.itemId = itemId;
            this.text = text;
            this.subtext = subtext;
            this.iconRes = iconRes;
            this.onClick = onClick;
        }
    }

    private static volatile PluginsBridge bridge;

    private Plugins() {
    }

    // called by the app module (ApplicationLoaderImpl) before any UI starts
    public static void register(PluginsBridge b) {
        bridge = isDeviceSupported() ? b : null;
    }

    public static boolean isDeviceSupported() {
        if (Build.VERSION.SDK_INT < 26) {
            return false; // the plugin SDK needs java.nio.file and InMemoryDexClassLoader (Android 8)
        }
        for (String abi : Build.SUPPORTED_ABIS) {
            if ("arm64-v8a".equals(abi) || "armeabi-v7a".equals(abi)) {
                return true;
            }
        }
        return false;
    }

    // the plugin engine is bundled and can work here: show its menu items
    public static boolean isSupported() {
        return bridge != null;
    }

    public static boolean isEngineEnabled() {
        final PluginsBridge b = bridge;
        return b != null && b.isEngineEnabled();
    }

    public static boolean isRunning() {
        final PluginsBridge b = bridge;
        return b != null && b.isEngineRunning();
    }

    private static PluginsBridge running() {
        final PluginsBridge b = bridge;
        return b != null && b.isEngineRunning() ? b : null;
    }

    public static void onApplicationCreate() {
        final PluginsBridge b = bridge;
        if (b != null) b.onApplicationCreate();
    }

    public static void onUiStart(Activity activity) {
        final PluginsBridge b = bridge;
        if (b != null) b.onUiStart(activity);
    }

    public static void onAppEvent(String event) {
        final PluginsBridge b = running();
        if (b != null) b.onAppEvent(event);
    }

    public static void onAccountChanged(int account) {
        final PluginsBridge b = running();
        if (b != null) b.onAccountChanged(account);
    }

    public static boolean handleIntent(Activity activity, Intent intent) {
        final PluginsBridge b = bridge;
        return b != null && intent != null && b.handleIntent(activity, intent);
    }

    public static TLObject preRequest(String name, int account, TLObject request) {
        final PluginsBridge b = running();
        return b == null ? request : b.preRequest(name, account, request);
    }

    // null: nothing was changed, no allocation on the hot path
    public static PostRequest postRequest(String name, int account, TLObject response, TLRPC.TL_error error) {
        final PluginsBridge b = running();
        return b == null ? null : b.postRequest(name, account, response, error);
    }

    public static TLRPC.Update onUpdate(String name, int account, TLRPC.Update update) {
        final PluginsBridge b = running();
        return b == null ? update : b.onUpdate(name, account, update);
    }

    public static TLRPC.Updates onUpdates(String name, int account, TLRPC.Updates updates) {
        final PluginsBridge b = running();
        return b == null ? updates : b.onUpdates(name, account, updates);
    }

    public static SendMessagesHelper.SendMessageParams onSendMessage(int account, SendMessagesHelper.SendMessageParams params) {
        final PluginsBridge b = running();
        return b == null ? params : b.onSendMessage(account, params);
    }

    public static List<MenuItem> menuItems(String location, Map<String, Object> context) {
        final PluginsBridge b = running();
        final List<MenuItem> items = b == null ? null : b.menuItems(location, context);
        return items == null ? Collections.emptyList() : items;
    }

    public static boolean isPluginFile(File file, MessageObject message) {
        final PluginsBridge b = bridge;
        return b != null && b.isPluginFile(file, message);
    }

    // the downloaded plugin file of the message, null: not a plugin or not downloaded yet
    public static File getPluginFile(MessageObject message) {
        if (bridge == null || message == null || message.messageOwner == null || message.getDocument() == null) {
            return null;
        }
        File file = null;
        if (message.messageOwner.attachPath != null && message.messageOwner.attachPath.length() != 0) {
            file = new File(message.messageOwner.attachPath);
        }
        if (file == null || !file.exists()) {
            file = FileLoader.getInstance(message.currentAccount).getPathToMessage(message.messageOwner);
        }
        return file != null && file.exists() && isPluginFile(file, message) ? file : null;
    }

    public static void showInstallDialog(Activity activity, File file, MessageObject message) {
        final PluginsBridge b = bridge;
        if (b != null && activity != null) b.showInstallDialog(activity, file, message);
    }

    public static void openPluginsScreen(Activity activity) {
        final PluginsBridge b = bridge;
        if (b != null && activity != null) b.openPluginsScreen(activity);
    }

    public static void openPluginSettings(Activity activity, String pluginId) {
        final PluginsBridge b = bridge;
        if (b != null && activity != null) b.openPluginSettings(activity, pluginId);
    }
}
