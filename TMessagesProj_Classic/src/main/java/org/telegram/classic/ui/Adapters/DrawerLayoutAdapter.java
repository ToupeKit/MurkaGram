/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.classic.ui.Adapters;

import android.content.Context;
import android.content.pm.PackageManager;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.Keep;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MurkaConfig; // MurkaGram
import org.telegram.messenger.Plugins;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.classic.ui.ActionBar.DrawerLayoutContainer;
import org.telegram.classic.ui.ActionBar.Theme;
import org.telegram.classic.ui.Cells.DividerCell;
import org.telegram.classic.ui.Cells.DrawerActionCell;
import org.telegram.classic.ui.Cells.DrawerAddCell;
import org.telegram.classic.ui.Cells.DrawerProfileCell;
import org.telegram.classic.ui.Cells.DrawerUserCell;
import org.telegram.classic.ui.Cells.EmptyCell;
import org.telegram.classic.ui.Components.MurkaPluginsMenu;
import org.telegram.classic.ui.Components.RecyclerListView;
import org.telegram.classic.ui.Components.SideMenultItemAnimator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DrawerLayoutAdapter extends RecyclerListView.SelectionAdapter {

    public static final int ID_MURKA_NEWS = 1001; // MurkaGram: «Новости» (13.4), открываются в MurkaHostActivity
    public static final int ID_MURKA_PLUGINS = 1002; // MurkaGram: plugins, their screen
    public static final int ID_MURKA_PLUGIN_ITEM = 1003; // MurkaGram: plugins, an item added by a plugin
    public static final int ID_MURKA_GHOST = 1000; // MurkaGram: пункт «Включить/Выключить режим призрака»

    private Context mContext;
    private DrawerLayoutContainer mDrawerLayoutContainer;
    private ArrayList<Item> items = new ArrayList<>(11);
    private ArrayList<Integer> accountNumbers = new ArrayList<>();
    private boolean accountsShown;
    public DrawerProfileCell profileCell;
    private SideMenultItemAnimator itemAnimator;

    public DrawerLayoutAdapter(Context context, SideMenultItemAnimator animator, DrawerLayoutContainer drawerLayoutContainer) {
        mContext = context;
        mDrawerLayoutContainer = drawerLayoutContainer;
        itemAnimator = animator;
        accountsShown = UserConfig.getActivatedAccountsCount() > 1 && MessagesController.getGlobalMainSettings().getBoolean("accountsShown", true);
        Theme.createCommonDialogResources(context);
        resetItems();
    }

    private int getAccountRowsCount() {
        int count = accountNumbers.size() + 1;
        if (accountNumbers.size() < UserConfig.MAX_ACCOUNT_COUNT) {
            count++;
        }
        return count;
    }

    @Override
    public int getItemCount() {
        int count = items.size() + 2;
        if (accountsShown) {
            count += getAccountRowsCount();
        }
        return count;
    }

    public void setAccountsShown(boolean value, boolean animated) {
        if (accountsShown == value || itemAnimator.isRunning()) {
            return;
        }
        accountsShown = value;
        if (profileCell != null) {
            profileCell.setAccountsShown(accountsShown, animated);
        }
        MessagesController.getGlobalMainSettings().edit().putBoolean("accountsShown", accountsShown).commit();
        if (animated) {
            itemAnimator.setShouldClipChildren(false);
            if (accountsShown) {
                notifyItemRangeInserted(2, getAccountRowsCount());
            } else {
                notifyItemRangeRemoved(2, getAccountRowsCount());
            }
        } else {
            notifyDataSetChanged();
        }
    }

    public boolean isAccountsShown() {
        return accountsShown;
    }

    private View.OnClickListener onPremiumDrawableClick;
    public void setOnPremiumDrawableClick(View.OnClickListener listener) {
        onPremiumDrawableClick = listener;
    }

    @Override
    public void notifyDataSetChanged() {
        resetItems();
        super.notifyDataSetChanged();
    }

    @Override
    public boolean isEnabled(RecyclerView.ViewHolder holder) {
        int itemType = holder.getItemViewType();
        return itemType == 3 || itemType == 4 || itemType == 5 || itemType == 6;
    }

    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view;
        switch (viewType) {
            case 0:
                view = profileCell = new DrawerProfileCell(mContext, mDrawerLayoutContainer) {
                    @Override
                    protected void onPremiumClick() {
                        if (onPremiumDrawableClick != null) {
                            onPremiumDrawableClick.onClick(this);
                        }
                    }
                };
                break;
            case 2:
                view = new DividerCell(mContext);
                ((DividerCell) view).setMurkaHideInMD3(true); // MurkaGram: MD3
                break;
            case 3:
                view = new DrawerActionCell(mContext);
                break;
            case 4:
                view = new DrawerUserCell(mContext);
                break;
            case 5:
                view = new DrawerAddCell(mContext);
                break;
            case 1:
            default:
                view = new EmptyCell(mContext, AndroidUtilities.dp(8));
                break;
        }
        view.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return new RecyclerListView.Holder(view);
    }

    @Override
    public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
        switch (holder.getItemViewType()) {
            case 0: {
                DrawerProfileCell profileCell = (DrawerProfileCell) holder.itemView;
                profileCell.setUser(MessagesController.getInstance(UserConfig.selectedAccount).getUser(UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId()), accountsShown);
                break;
            }
            case 3: {
                DrawerActionCell drawerActionCell = (DrawerActionCell) holder.itemView;
                position -= 2;
                if (accountsShown) {
                    position -= getAccountRowsCount();
                }
                items.get(position).bind(drawerActionCell);
                drawerActionCell.setPadding(0, 0, 0, 0);
                break;
            }
            case 4: {
                DrawerUserCell drawerUserCell = (DrawerUserCell) holder.itemView;
                drawerUserCell.setAccount(accountNumbers.get(position - 2));
                break;
            }
        }
    }

    @Override
    public int getItemViewType(int i) {
        if (i == 0) {
            return 0;
        } else if (i == 1) {
            return 1;
        }
        i -= 2;
        if (accountsShown) {
            if (i < accountNumbers.size()) {
                return 4;
            } else {
                if (accountNumbers.size() < UserConfig.MAX_ACCOUNT_COUNT) {
                    if (i == accountNumbers.size()){
                        return 5;
                    } else if (i == accountNumbers.size() + 1) {
                        return 2;
                    }
                } else {
                    if (i == accountNumbers.size()) {
                        return 2;
                    }
                }
            }
            i -= getAccountRowsCount();
        }
        if (i < 0 || i >= items.size() || items.get(i) == null) {
            return 2;
        }
        return 3;
    }

    public void swapElements(int fromIndex, int toIndex) {
        int idx1 = fromIndex - 2;
        int idx2 = toIndex - 2;
        if (idx1 < 0 || idx2 < 0 || idx1 >= accountNumbers.size() || idx2 >= accountNumbers.size()) {
            return;
        }
        final UserConfig userConfig1 = UserConfig.getInstance(accountNumbers.get(idx1));
        final UserConfig userConfig2 = UserConfig.getInstance(accountNumbers.get(idx2));
        final int tempLoginTime = userConfig1.loginTime;
        userConfig1.loginTime = userConfig2.loginTime;
        userConfig2.loginTime = tempLoginTime;
        userConfig1.saveConfig(false);
        userConfig2.saveConfig(false);
        Collections.swap(accountNumbers, idx1, idx2);
        notifyItemMoved(fromIndex, toIndex);
    }

    private void resetItems() {
        accountNumbers.clear();
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated()) {
                accountNumbers.add(a);
            }
        }
        Collections.sort(accountNumbers, (o1, o2) -> {
            long l1 = UserConfig.getInstance(o1).loginTime;
            long l2 = UserConfig.getInstance(o2).loginTime;
            if (l1 > l2) {
                return 1;
            } else if (l1 < l2) {
                return -1;
            }
            return 0;
        });

        items.clear();
        if (!UserConfig.getInstance(UserConfig.selectedAccount).isClientActivated()) {
            return;
        }
        int eventType = Theme.getEventType();
        int newGroupIcon;
        int newSecretIcon;
        int newChannelIcon;
        int contactsIcon;
        int callsIcon;
        int savedIcon;
        int settingsIcon;
        int inviteIcon;
        int helpIcon;
        if (eventType == 0) {
            newGroupIcon = R.drawable.classic_msg_groups_ny;
            //newSecretIcon = R.drawable.classic_msg_secret_ny;
            //newChannelIcon = R.drawable.msg_channel_ny;
            contactsIcon = R.drawable.classic_msg_contacts_ny;
            callsIcon = R.drawable.classic_msg_calls_ny;
            savedIcon = R.drawable.classic_msg_saved_ny;
            settingsIcon = R.drawable.classic_msg_settings_ny;
            inviteIcon = R.drawable.classic_msg_invite_ny;
            helpIcon = R.drawable.classic_msg_help_ny;
        } else if (eventType == 1) {
            newGroupIcon = R.drawable.classic_msg_groups_14;
            //newSecretIcon = R.drawable.msg_secret_14;
            //newChannelIcon = R.drawable.msg_channel_14;
            contactsIcon = R.drawable.classic_msg_contacts_14;
            callsIcon = R.drawable.classic_msg_calls_14;
            savedIcon = R.drawable.classic_msg_saved_14;
            settingsIcon = R.drawable.classic_msg_settings_14;
            inviteIcon = R.drawable.classic_msg_secret_ny;
            helpIcon = R.drawable.classic_msg_help;
        } else if (eventType == 2) {
            newGroupIcon = R.drawable.classic_msg_groups_hw;
            //newSecretIcon = R.drawable.msg_secret_hw;
            //newChannelIcon = R.drawable.msg_channel_hw;
            contactsIcon = R.drawable.classic_msg_contacts_hw;
            callsIcon = R.drawable.classic_msg_calls_hw;
            savedIcon = R.drawable.classic_msg_saved_hw;
            settingsIcon = R.drawable.classic_msg_settings_hw;
            inviteIcon = R.drawable.classic_msg_invite_hw;
            helpIcon = R.drawable.classic_msg_help_hw;
        } else {
            newGroupIcon = R.drawable.classic_msg_groups;
            //newSecretIcon = R.drawable.classic_msg_secret;
            //newChannelIcon = R.drawable.classic_msg_channel;
            contactsIcon = R.drawable.classic_msg_contacts;
            callsIcon = R.drawable.classic_msg_calls;
            savedIcon = R.drawable.classic_msg_saved;
            settingsIcon = R.drawable.classic_msg_settings_old;
            inviteIcon = R.drawable.msg_invite;
            helpIcon = R.drawable.classic_msg_help;
        }
        UserConfig me = UserConfig.getInstance(UserConfig.selectedAccount);
        // MurkaGram: «Настройки бокового меню» — пункты в порядке пользователя (MurkaConfig.drawerItems).
        // Premium-статус, extendDrawer и боты, как в стоке, идут сразу после «Мой профиль».
        ArrayList<Item> extra = new ArrayList<>();
        Item statusItem = null; // MurkaGram: эмодзи-статус — отдельный пункт "status"
        if (me != null && me.isPremium()) {
            if (me.getEmojiStatus() != null) {
                statusItem = new Item(15, LocaleController.getString(R.string.ChangeEmojiStatus), R.drawable.msg_status_edit);
            } else {
                statusItem = new Item(15, LocaleController.getString(R.string.SetEmojiStatus), R.drawable.msg_status_set);
            }
        }
        if (ApplicationLoader.applicationLoaderInstance != null) {
            // MurkaGram: dual UI, ApplicationLoader.extendDrawer (flavor hook with a classic UI type) is not in the core
        }
        TLRPC.TL_attachMenuBots menuBots = MediaDataController.getInstance(UserConfig.selectedAccount).getAttachMenuBots();
        if (menuBots != null && menuBots.bots != null) {
            for (int i = 0; i < menuBots.bots.size(); i++) {
                TLRPC.TL_attachMenuBot bot = menuBots.bots.get(i);
                if (bot.show_in_side_menu) {
                    extra.add(new Item(bot));
                }
            }
        }
        boolean extraAdded = false;
        boolean extraPending = false; // MurkaGram: «profile,status» — extendDrawer и боты после статуса, как в стоке
        boolean newsHidden = false; // MurkaGram: «Новости» недоступны аккаунту — не оставлять после них лишний разделитель
        ArrayList<String> drawerKeys = MurkaConfig.getDrawerItems();
        for (int k = 0; k < drawerKeys.size(); k++) {
            String key = drawerKeys.get(k);
            switch (key) {
                case "div":
                    if (newsHidden && (items.isEmpty() || items.get(items.size() - 1) == null)) { // MurkaGram
                        newsHidden = false;
                        break;
                    }
                    items.add(null); // divider
                    break;
                case "news": // MurkaGram
                    if (MessagesController.getInstance(UserConfig.selectedAccount).newsFeedAllowed()) {
                        items.add(new Item(ID_MURKA_NEWS, LocaleController.getString(R.string.MurkaDrawerNews), R.drawable.tabs_news_24));
                    } else {
                        newsHidden = true;
                    }
                    break;
                case "plugins": // MurkaGram
                    if (Plugins.isSupported()) {
                        items.add(new Item(ID_MURKA_PLUGINS, LocaleController.getString(R.string.MurkaPlugins), R.drawable.msg_plugins));
                    } else {
                        newsHidden = true;
                    }
                    break;
                case "profile":
                    items.add(new Item(16, LocaleController.getString(R.string.MyProfile), R.drawable.classic_left_status_profile));
                    if (!extraAdded) {
                        if (k + 1 < drawerKeys.size() && "status".equals(drawerKeys.get(k + 1))) {
                            extraPending = true;
                        } else {
                            items.addAll(extra);
                        }
                        extraAdded = true;
                    }
                    break;
                case "status": // MurkaGram
                    if (statusItem != null) {
                        items.add(statusItem);
                    }
                    if (extraPending) {
                        items.addAll(extra);
                        extraPending = false;
                    }
                    break;
                case "newgroup":
                    items.add(new Item(2, LocaleController.getString(R.string.NewGroup), newGroupIcon));
                    break;
                case "secret":
                    items.add(new Item(3, LocaleController.getString(R.string.NewSecretChat), R.drawable.classic_msg_secret));
                    break;
                case "channel":
                    items.add(new Item(4, LocaleController.getString(R.string.NewChannel), R.drawable.classic_msg_channel));
                    break;
                case "contacts":
                    items.add(new Item(6, LocaleController.getString(R.string.Contacts), contactsIcon));
                    break;
                case "calls":
                    items.add(new Item(10, LocaleController.getString(R.string.Calls), callsIcon));
                    break;
                case "saved":
                    items.add(new Item(11, LocaleController.getString(R.string.SavedMessages), savedIcon));
                    break;
                case "settings":
                    items.add(new Item(8, LocaleController.getString(R.string.Settings), settingsIcon));
                    break;
                case "invite":
                    items.add(new Item(7, LocaleController.getString(R.string.InviteFriends), inviteIcon));
                    break;
                case "features":
                    items.add(new Item(13, LocaleController.getString(R.string.TelegramFeatures), helpIcon));
                    break;
                case "ghost":
                    items.add(new Item(ID_MURKA_GHOST, LocaleController.getString(MurkaConfig.ghostMode ? R.string.MurkaDrawerGhostOff : R.string.MurkaDrawerGhostOn), R.drawable.msg_murka_ghost));
                    break;
            }
        }
        if (!extraAdded && !extra.isEmpty()) { // «Мой профиль» убран: статус и боты ставим в начало
            items.addAll(0, extra);
        }
        if (Plugins.isRunning()) { // MurkaGram: items added by plugins, always last
            final List<Plugins.MenuItem> pluginItems = Plugins.menuItems(Plugins.MENU_DRAWER, MurkaPluginsMenu.drawerContext(UserConfig.selectedAccount, mContext));
            if (!pluginItems.isEmpty() && !items.isEmpty() && items.get(items.size() - 1) != null) {
                items.add(null); // divider
            }
            for (Plugins.MenuItem pluginItem : pluginItems) {
                items.add(new Item(ID_MURKA_PLUGIN_ITEM, pluginItem.text, pluginItem.iconRes != 0 ? pluginItem.iconRes : R.drawable.msg_plugins).onClick(v -> pluginItem.onClick.run()));
            }
        }
    }

    public boolean click(View view, int position) {
        position -= 2;
        if (accountsShown) {
            position -= getAccountRowsCount();
        }
        if (position < 0 || position >= items.size()) {
            return false;
        }
        Item item = items.get(position);
        if (item != null && item.listener != null) {
            item.listener.onClick(view);
            return true;
        }
        return false;
    }

    public int getId(int position) {
        position -= 2;
        if (accountsShown) {
            position -= getAccountRowsCount();
        }
        if (position < 0 || position >= items.size()) {
            return -1;
        }
        Item item = items.get(position);
        return item != null ? item.id : -1;
    }

    public int getFirstAccountPosition() {
        if (!accountsShown) {
            return RecyclerView.NO_POSITION;
        }
        return 2;
    }

    public int getLastAccountPosition() {
        if (!accountsShown) {
            return RecyclerView.NO_POSITION;
        }
        return 1 + accountNumbers.size();
    }

    public TLRPC.TL_attachMenuBot getAttachMenuBot(int position) {
        position -= 2;
        if (accountsShown) {
            position -= getAccountRowsCount();
        }
        if (position < 0 || position >= items.size()) {
            return null;
        }
        Item item = items.get(position);
        return item != null ? item.bot : null;
    }

    public static class Item {
        public int icon;
        public CharSequence text;
        public int id;
        TLRPC.TL_attachMenuBot bot;
        View.OnClickListener listener;
        public boolean error;

        public Item(int id, CharSequence text, int icon) {
            this.icon = icon;
            this.id = id;
            this.text = text;
        }

        public Item(TLRPC.TL_attachMenuBot bot) {
            this.bot = bot;
            this.id = (int) (100 + (bot.bot_id >> 16));
        }

        public void bind(DrawerActionCell actionCell) {
            if (this.bot != null) {
                actionCell.setBot(bot);
            } else {
                actionCell.setTextAndIcon(id, text, icon);
            }
            actionCell.setError(error);
        }

        @Keep
        public Item onClick(View.OnClickListener listener) {
            this.listener = listener;
            return this;
        }

        @Keep
        public Item withError() {
            this.error = true;
            return this;
        }
    }
}
