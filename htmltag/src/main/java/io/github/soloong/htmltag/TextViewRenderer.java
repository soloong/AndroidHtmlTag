package io.github.soloong.htmltag;

import android.graphics.Typeface;
import android.content.res.Resources;
import android.util.TypedValue;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.ReplacementSpan;
import android.text.style.StrikethroughSpan;
import com.apptest.htmltext.span.CenteredImageSpan;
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

    public interface Components { ReplacementSpan resolve(TagTemplate.Run run); }

    private TextViewRenderer() {}

    public static Spanned render(TagTemplate.Document document, OnAction listener) {
        return render(document, listener, null);
    }

    /** Set LinkMovementMethod on the TextView for clicks. Supply drawables with bounds. */
    public static Spanned render(TagTemplate.Document document, OnAction listener, Images images) {
        return render(document, listener, images, null, Resources.getSystem());
    }

    /** Use the target view's resources for display-specific density and font scale. */
    public static Spanned render(TagTemplate.Document document, OnAction listener, Images images,
                                 Components components, Resources resources) {
        SpannableString text = new SpannableString(document.text);
        for (TagTemplate.Run run : document.runs) {
            if (run.color != null) apply(text, run, new ForegroundColorSpan(run.color));
            if (run.sizeSp > 0) {
                float px = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,
                        run.sizeSp * run.scale, resources.getDisplayMetrics());
                apply(text, run, new AbsoluteSizeSpan(Math.round(px)));
            } else if (run.scale != 1) apply(text, run, new RelativeSizeSpan(run.scale));
            if (run.strike) apply(text, run, new StrikethroughSpan());
            if (run.background != null) {
                if ((run.radiusDp > 0 || run.paddingDp > 0) && run.image == null && run.component == null) {
                    apply(text, run, new BadgeSpan(run, resources.getDisplayMetrics().density));
                } else apply(text, run, new BackgroundColorSpan(run.background));
            }
            if (run.underline) apply(text, run, new UnderlineSpan());
            if (run.bold || run.italic) {
                int type = (run.bold ? Typeface.BOLD : 0) | (run.italic ? Typeface.ITALIC : 0);
                apply(text, run, new StyleSpan(type));
            }
            if (run.image != null && images != null) {
                Drawable image = images.resolve(run.image);
                if (image != null) apply(text, run, run.centered
                        ? new CenteredImageSpan(image, run.image) : new BaselineImageSpan(image, run.image));
            }
            if (run.component != null && components != null) {
                ReplacementSpan span = components.resolve(run);
                if (span != null) apply(text, run, span);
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
