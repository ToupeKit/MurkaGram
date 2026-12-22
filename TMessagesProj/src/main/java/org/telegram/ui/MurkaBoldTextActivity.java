/*
 * MurkaGram: экран «Жирный текст» — в каких местах интерфейса использовать жирный шрифт.
 */

package org.telegram.ui;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MurkaConfig;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.SimpleTextView;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

public class MurkaBoldTextActivity extends UniversalFragment {

    private static final int ID_ALL = 1;
    private static final int ID_CATEGORY_BASE = 100;

    // порядок строк на экране
    private static final int[] CATEGORIES = {
        AndroidUtilities.BOLD_CHAT_LIST,
        AndroidUtilities.BOLD_TITLES,
        AndroidUtilities.BOLD_SENDERS,
        AndroidUtilities.BOLD_MESSAGES,
        AndroidUtilities.BOLD_BUTTONS,
        AndroidUtilities.BOLD_HEADERS,
        AndroidUtilities.BOLD_OTHER
    };

    @Override
    public View createView(Context context) {
        View view = super.createView(context);
        // MurkaGram: ui-13 — нативные карточки секций 13.2.2 (MD3-настройки применяет RecyclerListView)
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        return view;
    }

    @Override
    protected CharSequence getTitle() {
        return LocaleController.getString(R.string.MurkaBoldText);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asButton(ID_ALL, LocaleController.getString(MurkaConfig.boldDisabled == 0 ? R.string.MurkaBoldTextDisableAll : R.string.MurkaBoldTextEnableAll)));
        items.add(UItem.asShadow(null));
        items.add(UItem.asHeader(LocaleController.getString(R.string.MurkaBoldTextWhere)));
        for (int category : CATEGORIES) {
            items.add(UItem.asCheck(ID_CATEGORY_BASE + category, getName(category)).setChecked(MurkaConfig.isBoldEnabled(category)));
        }
        items.add(UItem.asShadow(LocaleController.getString(R.string.MurkaBoldTextInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_ALL) {
            MurkaConfig.setBoldDisabled(MurkaConfig.boldDisabled == 0 ? MurkaConfig.BOLD_ALL_MASK : 0);
        } else if (item.id >= ID_CATEGORY_BASE) {
            final int category = item.id - ID_CATEGORY_BASE;
            MurkaConfig.setBoldDisabled(MurkaConfig.boldDisabled ^ (1 << category));
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(MurkaConfig.isBoldEnabled(category));
            }
        } else {
            return;
        }
        apply();
    }

    private void apply() {
        Theme.murkaUpdateBoldPaints();
        listView.adapter.update(true);
        // остальные экраны пересоздаются, этот остаётся — обновляем его шапку и заголовок списка
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.reloadInterface);
        final SimpleTextView titleView = simpleActionBar != null ? simpleActionBar.getTitleTextView() : actionBar != null ? actionBar.getTitleTextView() : null;
        if (titleView != null) {
            titleView.setTypeface(AndroidUtilities.bold(AndroidUtilities.BOLD_TITLES));
            titleView.setText(titleView.getText(), true);
        }
        for (int i = 0; i < listView.getChildCount(); i++) {
            final View child = listView.getChildAt(i);
            if (child instanceof HeaderCell && ((HeaderCell) child).getTextView() != null) {
                ((HeaderCell) child).getTextView().setTypeface(AndroidUtilities.bold(AndroidUtilities.BOLD_HEADERS));
            }
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private static String getName(int category) {
        switch (category) {
            case AndroidUtilities.BOLD_CHAT_LIST: return LocaleController.getString(R.string.MurkaBoldTextChatList);
            case AndroidUtilities.BOLD_TITLES: return LocaleController.getString(R.string.MurkaBoldTextTitles);
            case AndroidUtilities.BOLD_SENDERS: return LocaleController.getString(R.string.MurkaBoldTextSenders);
            case AndroidUtilities.BOLD_MESSAGES: return LocaleController.getString(R.string.MurkaBoldTextMessages);
            case AndroidUtilities.BOLD_BUTTONS: return LocaleController.getString(R.string.MurkaBoldTextButtons);
            case AndroidUtilities.BOLD_HEADERS: return LocaleController.getString(R.string.MurkaBoldTextHeaders);
            default: return LocaleController.getString(R.string.MurkaBoldTextOther);
        }
    }

    // значение для строки в разделе «Дизайн»
    static String getStateName() {
        return LocaleController.getString(MurkaConfig.boldDisabled == 0 ? R.string.MurkaBoldTextOn : MurkaConfig.boldDisabled == MurkaConfig.BOLD_ALL_MASK ? R.string.MurkaBoldTextOff : R.string.MurkaBoldTextPartly);
    }
}
