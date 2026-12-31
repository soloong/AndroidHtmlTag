package io.github.soloong.htmltag;

import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.BackgroundColorSpan;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.text.style.UnderlineSpan;
import android.view.View;

import com.apptest.htmltext.span.BaselineImageSpan;

public final class TextViewRenderer {
    public interface OnAction { void onAction(String id); }
    public interface Images { Drawable resolve(String source); }

    private TextViewRenderer() {}

    public static Spanned render(TagTemplate.Document document, OnAction listener) {
        return render(document, listener, null);
    }

    /** Set LinkMovementMethod on the TextView for clicks. Supply drawables with bounds. */
    public static Spanned render(TagTemplate.Document document, OnAction listener, Images images) {
        SpannableString text = new SpannableString(document.text);
        for (TagTemplate.Run run : document.runs) {
            if (run.color != null) apply(text, run, new ForegroundColorSpan(run.color));
            if (run.background != null) apply(text, run, new BackgroundColorSpan(run.background));
            if (run.underline) apply(text, run, new UnderlineSpan());
            if (run.bold || run.italic) {
                int type = (run.bold ? Typeface.BOLD : 0) | (run.italic ? Typeface.ITALIC : 0);
                apply(text, run, new StyleSpan(type));
            }
            if (run.image != null && images != null) {
                Drawable image = images.resolve(run.image);
                if (image != null) apply(text, run, new BaselineImageSpan(image, run.image));
            }
            if (run.action != null && listener != null) {
                apply(text, run, new ClickableSpan() {
                    @Override public void onClick(View view) { listener.onAction(run.action); }
                    @Override public void updateDrawState(TextPaint paint) {
                        // Keep the template's color and underline, just like Compose.
                    }
                });
            }
        }
        return text;
    }

    private static void apply(SpannableString text, TagTemplate.Run run, Object span) {
        text.setSpan(span, run.start, run.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
}
