package org.telegram.messenger;

import android.app.Activity;
import android.content.Intent;

import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.util.List;
import java.util.Map;

// MurkaGram: plugins. Everything the core and both interfaces need from the plugin engine (module TMessagesProj_Plugins,
// ported from exteraGram: https://github.com/exteraSquad/exteraGram). The core can not see that module, so the app module
// registers the implementation with Plugins.register(). Do not call this interface directly, use the null-safe Plugins class.
public interface PluginsBridge {

    // --- lifecycle
    void onApplicationCreate();                              // ApplicationLoader.onCreate, main process, before any UI

    void onUiStart(Activity activity);                       // onCreate of the main activity (both interfaces): starts the engine if it is enabled

    void onAppEvent(String event);                           // Plugins.EVENT_*

    void onAccountChanged(int account);

    boolean handleIntent(Activity activity, Intent intent);  // safe mode shortcut, .plugin file opened from outside; true: handled

    // --- state
    boolean isEngineEnabled();                               // the user has turned the engine on

    boolean isEngineRunning();                               // hooks below are called only while this is true

    // --- hooks. Called on the thread of the caller; never throw
    TLObject preRequest(String name, int account, TLObject request);                      // null: cancel the request

    Plugins.PostRequest postRequest(String name, int account, TLObject response, TLRPC.TL_error error);

    TLRPC.Update onUpdate(String name, int account, TLRPC.Update update);                 // null: drop the update

    TLRPC.Updates onUpdates(String name, int account, TLRPC.Updates updates);             // null: drop the container

    SendMessagesHelper.SendMessageParams onSendMessage(int account, SendMessagesHelper.SendMessageParams params); // null: cancel

    // --- menus: location is Plugins.MENU_*, context holds the keys used by the plugin SDK (account, dialog_id, message, user, chat, ...)
    List<Plugins.MenuItem> menuItems(String location, Map<String, Object> context);

    // --- files and screens
    boolean isPluginFile(File file, MessageObject message);

    void showInstallDialog(Activity activity, File file, MessageObject message); // message may be null (file opened from outside)

    void openPluginsScreen(Activity activity);               // own activity with the modern ActionBarLayout, works over both interfaces

    void openPluginSettings(Activity activity, String pluginId);
}
