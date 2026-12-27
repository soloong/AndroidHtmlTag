package com.apptest.htmltext.span;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.style.ImageSpan;

/**
 * Draws the bottom of a drawable on the text baseline and preserves the text's descent.
 * Set non-empty drawable bounds before creating the span.
 */
public final class BaselineImageSpan extends ImageSpan {
    public BaselineImageSpan(Drawable image) {
        this(image, null);
    }

    public BaselineImageSpan(Drawable image, String source) {
        super(image, source, ImageSpan.ALIGN_BASELINE);
    }

    @Override public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt metrics) {
        Rect bounds = getDrawable().getBounds();
        if (metrics != null) {
            // Reserve image height above the baseline and preserve the line's text descent.
            paint.getFontMetricsInt(metrics);
            metrics.ascent = Math.min(metrics.ascent, -bounds.height());
            metrics.top = Math.min(metrics.top, metrics.ascent);
        }
        return bounds.width();
    }

    @Override public void draw(Canvas canvas, CharSequence text, int start, int end, float x,
                               int top, int y, int bottom, Paint paint) {
        Drawable drawable = getDrawable();
        Rect bounds = drawable.getBounds();
        // y is the baseline supplied by Layout. The drawable may have a nonzero origin.
        int saved = canvas.save();
        canvas.translate(x - bounds.left, y - bounds.bottom);
        drawable.draw(canvas);
        canvas.restoreToCount(saved);
    }
}
