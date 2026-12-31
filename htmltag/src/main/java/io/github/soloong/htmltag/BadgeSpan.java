package io.github.soloong.htmltag;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.style.ReplacementSpan;

/** A short, single-line label. Padding is horizontal, in density-independent pixels. */
final class BadgeSpan extends ReplacementSpan {
    private final int color;
    private final float radius, padding;

    BadgeSpan(TagTemplate.Run run, float density) {
        color = run.background;
        radius = run.radiusDp * density;
        padding = run.paddingDp * density;
    }

    @Override public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
        if (fm != null) paint.getFontMetricsInt(fm);
        return (int) Math.ceil(paint.measureText(text, start, end) + 2 * padding);
    }

    @Override public void draw(Canvas canvas, CharSequence text, int start, int end, float x,
                               int top, int y, int bottom, Paint paint) {
        int original = paint.getColor();
        paint.setColor(color);
        float width = paint.measureText(text, start, end) + 2 * padding;
        canvas.drawRoundRect(new RectF(x, y + paint.ascent(), x + width, y + paint.descent()),
                radius, radius, paint);
        paint.setColor(original);
        canvas.drawText(text, start, end, x + padding, y, paint);
    }
}
