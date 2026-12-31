package com.apptest.htmltext.span;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.text.style.ImageSpan;

/** Centers drawable bounds on the surrounding font, independent of line spacing or other images. */
public final class CenteredImageSpan extends ImageSpan {
    public CenteredImageSpan(Drawable image, String source) {
        super(image, source);
    }

    private static int topOffset(Paint.FontMetricsInt font, int height) {
        return Math.round((font.ascent + font.descent - height) / 2f);
    }

    @Override public int getSize(Paint paint, CharSequence text, int start, int end,
                                 Paint.FontMetricsInt metrics) {
        Rect bounds = getDrawable().getBounds();
        if (metrics != null) {
            paint.getFontMetricsInt(metrics);
            int top = topOffset(metrics, bounds.height());
            int bottom = top + bounds.height();
            metrics.ascent = Math.min(metrics.ascent, top);
            metrics.top = Math.min(metrics.top, top);
            metrics.descent = Math.max(metrics.descent, bottom);
            metrics.bottom = Math.max(metrics.bottom, bottom);
        }
        return bounds.width();
    }

    @Override public void draw(Canvas canvas, CharSequence text, int start, int end, float x,
                               int top, int y, int bottom, Paint paint) {
        Drawable drawable = getDrawable();
        Rect bounds = drawable.getBounds();
        int offset = topOffset(paint.getFontMetricsInt(), bounds.height());
        int saved = canvas.save();
        canvas.translate(x - bounds.left, y + offset - bounds.top);
        drawable.draw(canvas);
        canvas.restoreToCount(saved);
    }
}
