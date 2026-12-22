package org.telegram.classic.ui.ActionBar;

import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;

// MurkaGram: dual UI. Colors of the classic theme (or of a classic chat theme) for modern dialogs shown over the classic UI.
// Color keys are the same ints in both Theme classes; keys that exist only in the modern one are resolved through the modern
// fallback keys, because the classic Theme knows no default for them and answers with red.
public final class ModernThemeAdapter implements org.telegram.ui.ActionBar.Theme.ResourcesProvider {

    private static final int NO_DEFAULT_COLOR = 0xffff0000; // Theme.getDefaultColor() for a key without a default

    private final Theme.ResourcesProvider classic;

    public ModernThemeAdapter(Theme.ResourcesProvider classic) {
        this.classic = classic;
    }

    private static boolean isModernOnly(int key) {
        return !Theme.hasThemeKey(key) && Theme.getDefaultColor(key) == NO_DEFAULT_COLOR && org.telegram.ui.ActionBar.Theme.getDefaultColor(key) != NO_DEFAULT_COLOR;
    }

    @Override
    public int getColor(int key) {
        if (key >= 0 && isModernOnly(key)) {
            final int fallbackKey = org.telegram.ui.ActionBar.Theme.getFallbackKey(key); // 0 — нет запасного ключа
            if (fallbackKey > 0 && !isModernOnly(fallbackKey)) {
                return Theme.getColor(fallbackKey, classic);
            }
            return org.telegram.ui.ActionBar.Theme.getColor(key);
        }
        return Theme.getColor(key, classic);
    }

    @Override
    public void setAnimatedColor(int key, int color) {
        if (classic != null) {
            classic.setAnimatedColor(key, color);
        }
    }

    @Override
    public Drawable getDrawable(String drawableKey) {
        return null; // classic drawables are of classic classes, the modern code casts them to its own ones
    }

    @Override
    public Paint getPaint(String paintKey) {
        return Theme.getThemePaint(paintKey, classic);
    }

    @Override
    public boolean hasGradientService() {
        return classic != null && classic.hasGradientService();
    }

    @Override
    public boolean isDark() {
        return classic != null ? classic.isDark() : Theme.isCurrentThemeDark();
    }

    @Override
    public void applyServiceShaderMatrix(int w, int h, float translationX, float translationY) {
        if (classic != null) {
            classic.applyServiceShaderMatrix(w, h, translationX, translationY);
        } else {
            Theme.applyServiceShaderMatrix(w, h, translationX, translationY);
        }
    }

    @Override
    public ColorFilter getAnimatedEmojiColorFilter() {
        return classic != null ? classic.getAnimatedEmojiColorFilter() : Theme.chat_animatedEmojiTextColorFilter;
    }

    @Override
    public boolean isCompactMode() {
        return false; // the classic UI has no compact mode
    }
}
