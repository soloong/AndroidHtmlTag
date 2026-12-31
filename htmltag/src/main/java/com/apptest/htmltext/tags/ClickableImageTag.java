package com.apptest.htmltext.tags;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.Editable;
import android.text.Html;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.ClickableSpan;
import android.text.style.ImageSpan;
import android.view.View;

import com.apptest.htmltext.itag.HtmlTag;
import com.apptest.htmltext.span.BaselineImageSpan;
import com.apptest.htmltext.span.CenteredImageSpan;

import org.xml.sax.Attributes;

/**
 * Renders a registered <code>img</code> tag in a TextView with an optional click action.
 * Resolve the image synchronously, for example from app resources or a memory cache.
 */
public final class ClickableImageTag extends HtmlTag {
    public interface OnImageClickListener {
        void onImageClick(View view, String source, String action);
    }

    private final Html.ImageGetter images;
    private final OnImageClickListener listener;

    /** A null listener renders images without attaching click actions. */
    public ClickableImageTag(Context context, Html.ImageGetter images, OnImageClickListener listener) {
        super(context);
        if (images == null) throw new IllegalArgumentException("An image resolver is required");
        this.images = images;
        this.listener = listener;
    }

    @Override public void startHandleTag(Editable text, Attributes attributes) {
        String source = attributes.getValue("", "src");
        String alt = attributes.getValue("", "alt");
        String action = attributes.getValue("", "action");
        Drawable image = TextUtils.isEmpty(source) ? null : images.getDrawable(source);
        if (image == null) {
            if (!TextUtils.isEmpty(alt)) text.append(alt);
            return;
        }
        if (image.getBounds().isEmpty()) {
            int fallback = Math.round(24 * getContext().getResources().getDisplayMetrics().density);
            int width = image.getIntrinsicWidth() > 0 ? image.getIntrinsicWidth() : fallback;
            int height = image.getIntrinsicHeight() > 0 ? image.getIntrinsicHeight() : fallback;
            image.setBounds(0, 0, width, height);
        }

        int start = text.length();
        text.append(TextUtils.isEmpty(alt) ? "\uFFFC" : alt);
        int end = text.length();
        int flags = Spanned.SPAN_EXCLUSIVE_EXCLUSIVE;
        ImageSpan span = "center".equalsIgnoreCase(attributes.getValue("", "align"))
                ? new CenteredImageSpan(image, source)
                : new BaselineImageSpan(image, source);
        if (Build.VERSION.SDK_INT >= 30 && !TextUtils.isEmpty(alt)) {
            span.setContentDescription(alt);
        }
        text.setSpan(span, start, end, flags);
        if (listener != null && !TextUtils.isEmpty(action)) {
            text.setSpan(new ClickableSpan() {
                @Override public void onClick(View view) {
                    listener.onImageClick(view, source, action);
                }

                @Override public void updateDrawState(TextPaint paint) {
                    // The drawable supplies its own appearance.
                }
            }, start, end, flags);
        }
    }

    @Override public void endHandleTag(Editable text) {
        // An img tag has no child text.
    }

}
