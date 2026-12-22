/*

 This is the source code of exteraGram for Android.

 We do not and cannot prevent the use of our code,
 but be respectful and credit the original author.

 Copyright @exteraGram, 2022-2026

 Licensed under the GNU GPL v. 3 or later, with the additional terms
 in ADDITIONAL_TERMS.md at the root of the repository.

*/

package com.exteragram.messenger.utils.text;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.text.Html;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ImageSpan;
import android.text.style.URLSpan;
import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LinkifyPort;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.ColoredImageSpan;
import org.telegram.ui.Components.URLSpanNoUnderline;
import org.telegram.ui.Components.URLSpanReplacement;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// MurkaGram: cut down for the plugin engine, only what the engine, its screens and the Python SDK use
public class LocaleUtils {

    private static final Pattern MARKDOWN_LINK_PATTERN = Pattern.compile("\\[([^]]+?)]\\((https?://[^\\s)]+)\\)");

    public static CharSequence formatWithUsernames(CharSequence text) {
        return formatWithUsernames(text, LaunchActivity.getSafeLastFragment());
    }

    public static CharSequence formatWithUsernames(CharSequence text, BaseFragment fragment) {
        return formatWithUsernames(text, fragment, null);
    }

    public static CharSequence formatWithUsernames(CharSequence text, BaseFragment fragment, Runnable onClick) {
        if (TextUtils.isEmpty(text)) {
            return text;
        }
        SpannableStringBuilder stringBuilder = new SpannableStringBuilder(text);
        int start = -1;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '@') {
                start = i;
            } else if (start != -1 && (i + 1 == text.length() ||
                    !(Character.isLetterOrDigit(text.charAt(i + 1)) || text.charAt(i + 1) == '_'))) {
                int end = i + 1;
                if (end - start > 1) {
                    URLSpan[] spans = stringBuilder.getSpans(start, end, URLSpan.class);
                    if (spans != null && spans.length > 0) {
                        start = -1;
                        continue;
                    }
                    String username = text.subSequence(start, end).toString();
                    try {
                        URLSpanNoUnderline urlSpan = new URLSpanNoUnderline(username) {
                            @Override
                            public void onClick(View widget) {
                                if (onClick != null) {
                                    onClick.run();
                                }
                                if (fragment != null && fragment.getMessagesController() != null) {
                                    fragment.getMessagesController().openByUserName(username.substring(1), fragment, 1);
                                }
                            }
                        };
                        stringBuilder.setSpan(urlSpan, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    } catch (Exception e) {
                        FileLog.e(e);
                    }
                }
                start = -1;
            }
        }

        return stringBuilder;
    }

    public static CharSequence formatWithHtmlURLs(CharSequence charSequence) {
        if (TextUtils.isEmpty(charSequence)) {
            return charSequence;
        }
        Spannable spannable = new SpannableString(charSequence);
        URLSpan[] spans = spannable.getSpans(0, charSequence.length(), URLSpan.class);
        SpannableStringBuilder ssb = new SpannableStringBuilder(spannable);

        for (URLSpan urlSpan : spans) {
            int start = ssb.getSpanStart(urlSpan);
            int end = ssb.getSpanEnd(urlSpan);
            String url = urlSpan.getURL();
            ssb.removeSpan(urlSpan);

            URLSpanNoUnderline newSpan = new URLSpanNoUnderline(url) {
                @Override
                public void onClick(View widget) {
                    super.onClick(widget);
                }
            };
            ssb.setSpan(newSpan, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return ssb;
    }

    public static CharSequence formatWithURLs(CharSequence charSequence) {
        if (TextUtils.isEmpty(charSequence)) {
            return charSequence;
        }

        SpannableStringBuilder stringBuilder = new SpannableStringBuilder(charSequence);
        Matcher matcher = LinkifyPort.WEB_URL.matcher(charSequence);

        while (matcher.find()) {
            try {
                URLSpanNoUnderline urlSpan = new URLSpanNoUnderline(ensureUrlHasHttps(matcher.group(0))) {
                    @Override
                    public void onClick(View widget) {
                        super.onClick(widget);
                    }
                };
                stringBuilder.setSpan(urlSpan, matcher.start(), matcher.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } catch (Exception e) {
                FileLog.e(e);
            }
        }

        return stringBuilder;
    }

    public static CharSequence fullyFormatText(CharSequence text) {
        return fullyFormatText(text, null, null);
    }

    public static CharSequence fullyFormatText(CharSequence text, BaseFragment fragment, Runnable onClick) {
        if (TextUtils.isEmpty(text)) {
            return text;
        }

        text = formatWithURLs(text);

        CharSequence[] arr = new CharSequence[]{text};
        parseMarkdownLinks(arr, onClick);
        text = arr[0];

        if (fragment != null && onClick != null) {
            text = formatWithUsernames(text, fragment, onClick);
        } else {
            text = formatWithUsernames(text);
        }

        text = AndroidUtilities.replaceTags(text);

        return text;
    }

    public static CharSequence fromHtml(String text) {
        return new SpannableString(Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY));
    }

    public static void parseMarkdownLinks(CharSequence[] message) {
        parseMarkdownLinks(message, null);
    }

    public static void parseMarkdownLinks(CharSequence[] message, Runnable onClick) {
        if (message == null || message.length == 0 || message[0] == null) {
            return;
        }
        Spannable spannable = message[0] instanceof Spannable ? (Spannable) message[0] : Spannable.Factory.getInstance().newSpannable(message[0].toString());
        Matcher matcher = MARKDOWN_LINK_PATTERN.matcher(spannable);
        ArrayList<String> sources = new ArrayList<>();
        ArrayList<CharSequence> destinations = new ArrayList<>();
        while (matcher.find()) {
            int textStart = matcher.start(1);
            int textEnd = matcher.end(1);
            if (textStart >= 0 && textEnd >= 0 && textStart <= textEnd && textEnd <= spannable.length()) {
                SpannableStringBuilder destination = new SpannableStringBuilder(spannable.subSequence(textStart, textEnd));
                var urlSpan = new URLSpanReplacement(ensureUrlHasHttps(matcher.group(2))) {
                    @Override
                    public void onClick(View widget) {
                        if (onClick != null) {
                            onClick.run();
                        }
                        AlertsCreator.showOpenUrlAlert(widget.getContext(), getURL(), true, true, true, false, 0, null, null);
                    }
                };
                destination.setSpan(urlSpan, 0, destination.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sources.add(matcher.group(0));
                destinations.add(destination);
            }
        }
        if (!sources.isEmpty()) {
            message[0] = TextUtils.replace(message[0],
                    sources.toArray(new String[0]),
                    destinations.toArray(new CharSequence[0])
            );
        }
    }

    public static SpannableStringBuilder replaceArrows(Context context, CharSequence text, @DrawableRes int icon) {
        SpannableStringBuilder builder = new SpannableStringBuilder(text);
        int index = TextUtils.indexOf(builder, "->");
        while (index >= 0) {
            ColoredImageSpan span = new ColoredImageSpan(ContextCompat.getDrawable(context, icon).mutate(), ColoredImageSpan.ALIGN_CENTER);
            if (LocaleController.isRTL) {
                span.rotate(180);
            }
            builder.replace(index, index + 2, ">");
            builder.setSpan(span, index, index + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            index = TextUtils.indexOf(builder, "->", index + 1);
        }
        return builder;
    }

    public static String ensureUrlHasHttps(String text) {
        if (text == null) return null;
        if (LinkifyPort.WEB_URL.matcher(text).matches()) {
            if (!text.startsWith("http://") && !text.startsWith("https://")) {
                if (!text.contains("://")) {
                    return "https://" + text;
                }
            }
        }
        return text;
    }

    public static Spannable createCopySpan(BaseFragment fragment) {
        SpannableString copyText = new SpannableString(" ");
        Drawable copyIcon = ContextCompat.getDrawable(fragment.getParentActivity(), R.drawable.msg_copy).mutate();
        copyIcon.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_undo_cancelColor, fragment.getResourceProvider()), PorterDuff.Mode.SRC_IN));
        copyIcon.setBounds(0, 0, dp(22), dp(22));
        copyText.setSpan(new ImageSpan(copyIcon, ImageSpan.ALIGN_BOTTOM), 0, 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return copyText;
    }
}
