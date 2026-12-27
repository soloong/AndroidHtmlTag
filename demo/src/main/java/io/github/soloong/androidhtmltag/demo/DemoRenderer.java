package io.github.soloong.androidhtmltag.demo;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.Html;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;

import com.apptest.htmltext.HtmlTagHandler;
import com.apptest.htmltext.itag.HtmlTag;
import com.apptest.htmltext.tags.ClickableImageTag;
import com.apptest.htmltext.tags.SpanTag;

import org.xml.sax.Attributes;

final class DemoRenderer {
    private DemoRenderer() {}

    static Spanned render(Context context, String html) {
        return render(context, html, null);
    }

    @SuppressWarnings("deprecation")
    static Spanned render(Context context, String html, ClickableImageTag.OnImageClickListener onImageClick) {
        HtmlTagHandler handler = new HtmlTagHandler();
        handler.registerTag("section", new SpanTag(context));
        handler.registerTag("status", new StatusTag(context));
        handler.registerTag("img", new ClickableImageTag(context, source -> DemoImages.resolve(context, source), onImageClick));
        return Html.fromHtml(html, null, handler);
    }

    private static final class StatusTag extends HtmlTag {
        private static final class Marker {
            final String state;

            Marker(String state) {
                this.state = state;
            }
        }

        StatusTag(Context context) {
            super(context);
        }

        @Override public void startHandleTag(Editable text, Attributes attributes) {
            int start = text.length();
            String state = attributes.getValue("", "state");
            text.setSpan(new Marker(state), start, start, Spanned.SPAN_MARK_MARK);
        }

        @Override public void endHandleTag(Editable text) {
            Marker marker = getLast(text, Marker.class);
            if (marker == null) return;
            int start = text.getSpanStart(marker);
            text.removeSpan(marker);
            if (start < 0 || start >= text.length()) return;

            int foreground = Color.rgb(49, 46, 129);
            int background = Color.rgb(224, 231, 255);
            if ("ready".equals(marker.state)) {
                foreground = Color.rgb(6, 95, 70);
                background = Color.rgb(209, 250, 229);
            } else if ("waiting".equals(marker.state)) {
                foreground = Color.rgb(146, 64, 14);
                background = Color.rgb(254, 243, 199);
            } else if ("failed".equals(marker.state)) {
                foreground = Color.rgb(159, 18, 57);
                background = Color.rgb(255, 228, 230);
            }

            int flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
            text.setSpan(new ForegroundColorSpan(foreground), start, text.length(), flags);
            text.setSpan(new BackgroundColorSpan(background), start, text.length(), flags);
            text.setSpan(new StyleSpan(Typeface.BOLD), start, text.length(), flags);
        }
    }
}
