package io.github.soloong.androidhtmltag.demo;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

final class DemoImages {
    private DemoImages() {}

    static Drawable resolve(Context context, String source) {
        boolean parcel = "parcel".equals(source);
        if (!parcel && !"details".equals(source)) return null;

        int size = Math.round((parcel ? 42 : 30) * context.getResources().getDisplayMetrics().density);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.scale(size / 42f, size / 42f);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(parcel ? 0xFFDBF5ED : 0xFFECE9FA);
        canvas.drawRoundRect(new RectF(0, 0, 42, 42), 10, 10, paint);
        paint.setColor(parcel ? 0xFF065F46 : 0xFF3D3288);
        paint.setStrokeWidth(2);
        paint.setStyle(Paint.Style.STROKE);
        if (parcel) {
            canvas.drawRoundRect(new RectF(10, 14, 32, 30), 2, 2, paint);
            canvas.drawLine(10, 18, 32, 18, paint);
            canvas.drawLine(21, 18, 21, 23, paint);
        } else {
            canvas.drawCircle(21, 21, 11, paint);
            canvas.drawLine(21, 19, 21, 27, paint);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(21, 15.5f, 1.25f, paint);
        }

        BitmapDrawable drawable = new BitmapDrawable(context.getResources(), bitmap);
        drawable.setBounds(0, 0, size, size);
        return drawable;
    }
}
