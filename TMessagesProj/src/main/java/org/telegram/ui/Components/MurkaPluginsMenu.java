package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.Plugins;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.util.HashMap;
import java.util.List;

// MurkaGram: plugins. The items plugins add to our menus: a page of a swipe back menu, opened with one "Plugins" item (as in
// exteraGram). The keys of the context are used by plugins, do not rename them. The classic UI has its own copy of this class.
public class MurkaPluginsMenu {

    private static final int MAX_PAGE_HEIGHT = 436;

    public static HashMap<String, Object> context(BaseFragment fragment) {
        final HashMap<String, Object> data = new HashMap<>();
        data.put("fragment", fragment);
        data.put("account", fragment.getCurrentAccount());
        put(data, "context", fragment.getParentActivity());
        return data;
    }

    // side menu: as in exteraGram, without a fragment
    public static HashMap<String, Object> drawerContext(int account, Context context) {
        final HashMap<String, Object> data = new HashMap<>();
        data.put("account", account);
        put(data, "context", context);
        putUser(data, UserConfig.getInstance(account).getCurrentUser());
        return data;
    }

    public static void put(HashMap<String, Object> data, String key, Object value) {
        if (value != null) {
            data.put(key, value);
        }
    }

    public static void putUser(HashMap<String, Object> data, TLRPC.User user) {
        if (user != null) {
            data.put("user", user);
            data.put("userId", user.id);
        }
    }

    public static void putChat(HashMap<String, Object> data, TLRPC.Chat chat) {
        if (chat != null) {
            data.put("chat", chat);
            data.put("chatId", chat.id);
        }
    }

    public static LinearLayout createPage(Context context) {
        final LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);
        return page;
    }

    // fills the page again, false: there is nothing to show
    public static boolean fillPage(LinearLayout page, PopupSwipeBackLayout swipeBack, List<Plugins.MenuItem> items, Runnable closeMenu, Theme.ResourcesProvider resourcesProvider) {
        page.removeAllViews();
        if (swipeBack == null || items.isEmpty()) {
            return false;
        }
        final Context context = page.getContext();

        final ActionBarMenuSubItem backCell = new ActionBarMenuSubItem(context, true, false, resourcesProvider);
        backCell.setItemHeight(44);
        backCell.setTextAndIcon(LocaleController.getString(R.string.Back), R.drawable.msg_arrow_back);
        backCell.getTextView().setPadding(LocaleController.isRTL ? 0 : dp(40), 0, LocaleController.isRTL ? dp(40) : 0, 0);
        backCell.setOnClickListener(v -> swipeBack.closeForeground());
        page.addView(backCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        page.addView(new ActionBarPopupWindow.GapView(context, resourcesProvider), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 8));

        final LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < items.size(); i++) {
            final Plugins.MenuItem item = items.get(i);
            final ActionBarMenuSubItem cell = new ActionBarMenuSubItem(context, false, i == items.size() - 1, resourcesProvider);
            cell.setTextAndIcon(item.text, item.iconRes);
            cell.setMinimumWidth(dp(196));
            if (!TextUtils.isEmpty(item.subtext)) {
                cell.setSubtext(item.subtext);
                cell.setItemHeight(56);
            }
            cell.setOnClickListener(v -> {
                closeMenu.run();
                item.onClick.run();
            });
            list.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }
        final ScrollView scrollView = new ScrollView(context) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int height = dp(MAX_PAGE_HEIGHT);
                if (View.MeasureSpec.getMode(heightMeasureSpec) != View.MeasureSpec.UNSPECIFIED) {
                    height = Math.min(height, View.MeasureSpec.getSize(heightMeasureSpec));
                }
                super.onMeasure(widthMeasureSpec, View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.AT_MOST));
            }
        };
        scrollView.addView(list);
        page.addView(scrollView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return true;
    }

    // the same page in a menu made with ItemOptions
    public static void addPage(ItemOptions options, List<Plugins.MenuItem> items) {
        if (items.isEmpty()) {
            return;
        }
        final ItemOptions page = options.makeSwipeback();
        page.add(R.drawable.msg_arrow_back, LocaleController.getString(R.string.Back), options::closeSwipeback);
        page.addGap();
        for (Plugins.MenuItem item : items) {
            page.add(item.iconRes, item.text, item.subtext, () -> {
                options.dismiss();
                item.onClick.run();
            });
        }
        options.add(R.drawable.msg_plugins, LocaleController.getString(R.string.MurkaPlugins), () -> options.openSwipeback(page));
        final ActionBarMenuSubItem last = options.getLast();
        if (last != null) {
            last.setRightIcon(R.drawable.msg_arrowright);
        }
    }
}
