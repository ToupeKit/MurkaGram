package org.telegram.messenger;

import android.os.Build;

import org.telegram.messenger.regular.BuildConfig;

public class ApplicationLoaderImpl extends ApplicationLoader {
    @Override
    protected String onGetApplicationId() {
        return BuildConfig.APPLICATION_ID;
    }

    // MurkaGram: dual UI, this app ships the classic 12.2.10 UI too (TMessagesProj_Classic); register it before anything
    // starts. Which edition is used is decided by UiEdition (prefs, read once per process).
    @Override
    public void onCreate() {
        UiEdition.registerClassic(new org.telegram.classic.ui.ClassicUiBridge());
        // MurkaGram: plugins. Python works from Android 7, but the engine needs java.nio.file and InMemoryDexClassLoader (Android 8)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Plugins.isDeviceSupported()) {
            PluginsRegistration.register();
        }
        super.onCreate();
    }

    // a separate class: on older Android the classes of the plugins module are never loaded or verified
    private static class PluginsRegistration {
        static void register() {
            Plugins.register(new com.exteragram.messenger.plugins.MurkaPluginsBridge());
        }
    }
}
