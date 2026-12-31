package io.github.soloong.androidhtmltag.demo;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Html;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.BackgroundColorSpan;
import android.text.style.ClickableSpan;
import android.text.style.ImageSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import com.apptest.htmltext.HtmlTagHandler;
import com.apptest.htmltext.span.BaselineImageSpan;
import com.apptest.htmltext.span.CenteredImageSpan;
import com.apptest.htmltext.span.TextFontSpan;
import com.apptest.htmltext.tags.ClickableImageTag;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.concurrent.atomic.AtomicReference;

public final class RenderingSmokeTest extends Instrumentation {
    @Override public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override public void onStart() {
        Bundle report = new Bundle();
        Bundle test = new Bundle();
        test.putString("id", "AndroidHtmlTag");
        test.putString("class", getClass().getName());
        test.putString("test", "renderingAndSpanRanges");
        test.putInt("current", 1);
        test.putInt("numtests", 1);
        sendStatus(1, test);
        try {
            verifyExamples(getTargetContext());
            verifyImageBaseline(getTargetContext());
            verifyDemoControls();
            report.putString("stream", "\nOK: " + Examples.ALL.size()
                    + " demo examples, image clicks, baseline, vertical centering and Demo controls on API " + Build.VERSION.SDK_INT + "\n");
            sendStatus(0, test);
            finish(Activity.RESULT_OK, report);
        } catch (RuntimeException | AssertionError failure) {
            StringWriter trace = new StringWriter();
            failure.printStackTrace(new PrintWriter(trace));
            test.putString("stack", trace.toString());
            sendStatus(-2, test);
            report.putString("stream", "\nFAIL: " + trace + "\n");
            finish(Activity.RESULT_CANCELED, report);
        }
    }

    private void verifyExamples(Context context) {
        for (Examples.Example example : Examples.ALL) {
            Spanned rendered = DemoRenderer.render(context, example.html);
            check(rendered.length() > 0, example.title + " rendered empty text");
            check(!rendered.toString().contains("<section") && !rendered.toString().contains("<status"),
                    example.title + " leaked markup into the TextView");
        }

        Spanned styled = DemoRenderer.render(context,
                "<html><section style='font-weight:bold'>Bold</section> <section style='font-size:32px'>Size</section></html>");
        TextPaint styledPaint = new TextPaint();
        spanOn(styled, "Bold", TextFontSpan.class).updateDrawState(styledPaint);
        check(styledPaint.isFakeBoldText(), "Standalone font weight failed");
        spanOn(styled, "Size", TextFontSpan.class).updateMeasureState(styledPaint);
        check(styledPaint.getTextSize() == 32f, "Standalone size failed");

        Spanned pickup = DemoRenderer.render(context, Examples.ALL.get(0).html);
        check(pickup.toString().equals("Your pickup code is 4829."), "Pickup text mismatch");
        ForegroundColorSpan codeColor = spanOn(pickup, "4829", ForegroundColorSpan.class);
        check(codeColor.getForegroundColor() == 0xFF164E63, "Pickup color mismatch");
        BackgroundColorSpan codeBackground = spanOn(pickup, "4829", BackgroundColorSpan.class);
        check(codeBackground.getBackgroundColor() == 0xFFCFFAFE, "Pickup background mismatch");
        TextPaint underline = new TextPaint();
        spanOn(pickup, "4829", TextFontSpan.class).updateDrawState(underline);
        check(underline.isUnderlineText(), "Pickup code should be underlined");

        Spanned price = DemoRenderer.render(context, Examples.ALL.get(2).html);
        TextPaint strike = new TextPaint();
        spanOn(price, "$49", TextFontSpan.class).updateDrawState(strike);
        check(strike.isStrikeThruText(), "Old price should be struck through");
        spanOn(price, "$32", ForegroundColorSpan.class);

        Spanned colors = DemoRenderer.render(context, Examples.ALL.get(3).html);
        check(spanOn(colors, "Steel blue", ForegroundColorSpan.class).getForegroundColor() == 0xFF336699,
                "Short hex expansion mismatch");

        Spanned statuses = DemoRenderer.render(context, Examples.ALL.get(6).html);
        check(spanOn(statuses, "Ready", BackgroundColorSpan.class).getBackgroundColor() == 0xFFD1FAE5,
                "Ready attribute did not select its style");
        check(spanOn(statuses, "Failed", BackgroundColorSpan.class).getBackgroundColor() == 0xFFFFE4E6,
                "Failed attribute did not select its style");
        spanOn(statuses, "Waiting", StyleSpan.class);

        Spanned localized = DemoRenderer.render(context, Examples.ALL.get(8).html);
        spanOn(localized, "A-4829", ForegroundColorSpan.class);
        Spanned nativeHtml = DemoRenderer.render(context, Examples.ALL.get(10).html);
        spanOn(nativeHtml, "Delivery update", StyleSpan.class);
        check(nativeHtml.toString().contains("Delivery update\nArrives tomorrow"), "Native line break missing");
        Spanned escaped = DemoRenderer.render(context, Examples.ALL.get(11).html);
        check(escaped.toString().contains("R&D <North>"), "Escaped user text did not round trip");
        spanOn(escaped, "R&D <North>", ForegroundColorSpan.class);
    }

    @SuppressWarnings("deprecation")
    private static void verifyImageBaseline(Context context) {
        HtmlTagHandler handler = new HtmlTagHandler();
        handler.registerTag("img", new ClickableImageTag(context, source -> {
            ColorDrawable image = new ColorDrawable(Color.MAGENTA);
            image.setBounds(5, 7, 26, 53);
            return image;
        }, null));
        Spanned text = Html.fromHtml("<html>Ag <img src='test' alt='icon'> py</html>", null, handler);
        BaselineImageSpan image = spanOn(text, "icon", BaselineImageSpan.class);
        check(text.getSpans(0, text.length(), ClickableSpan.class).length == 0,
                "Decorative image should not be clickable");

        verifyImagePixels(text, image);

        // Direct users of the library span get the same alignment without registering an HTML tag.
        ColorDrawable drawable = new ColorDrawable(Color.MAGENTA);
        drawable.setBounds(5, 7, 26, 53);
        BaselineImageSpan directImage = new BaselineImageSpan(drawable);
        SpannableString direct = new SpannableString("Ag icon py");
        direct.setSpan(directImage, 3, 7, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        verifyImagePixels(direct, directImage);

        Spanned centered = Html.fromHtml("<html>Ag <img src='large' align='center' alt='big'>"
                + " and <img src='small' align='center' alt='tiny'> py</html>", null, handler);
        CenteredImageSpan big = spanOn(centered, "big", CenteredImageSpan.class);
        CenteredImageSpan tiny = spanOn(centered, "tiny", CenteredImageSpan.class);
        tiny.getDrawable().setBounds(3, 5, 16, 18);
        TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(22);
        StaticLayout layout = new StaticLayout(centered, paint, 320, Layout.Alignment.ALIGN_NORMAL, 1, 0, false);
        Bitmap bitmap = Bitmap.createBitmap(320, layout.getHeight(), Bitmap.Config.ARGB_8888);
        layout.draw(new Canvas(bitmap));
        Paint.FontMetricsInt font = paint.getFontMetricsInt();
        int centerTwice = 2 * layout.getLineBaseline(0) + font.ascent + font.descent;
        for (CenteredImageSpan span : new CenteredImageSpan[]{big, tiny}) {
            int x = (int) layout.getPrimaryHorizontal(centered.getSpanStart(span)) + 5;
            int first = bitmap.getHeight();
            int last = -1;
            for (int y = 0; y < bitmap.getHeight(); y++) {
                if (bitmap.getPixel(x, y) == Color.MAGENTA) {
                    first = Math.min(first, y);
                    last = y;
                }
            }
            check(last - first + 1 == span.getDrawable().getBounds().height(), "Centered image clipped");
            check(Math.abs(first + last + 1 - centerTwice) <= 1, "Image center differs from font center");
        }
        bitmap.recycle();
    }

    @SuppressWarnings("deprecation")
    private static void verifyImagePixels(Spanned text, BaselineImageSpan image) {
        TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.BLACK);
        paint.setTextSize(22);
        Paint.FontMetricsInt line = new Paint.FontMetricsInt();
        int start = text.getSpanStart(image);
        check(image.getSize(paint, text, start, text.getSpanEnd(image), line) == 21, "Image width ignores its bounds");
        check(line.ascent <= -46 && line.descent == paint.getFontMetricsInt().descent,
                "Image did not reserve its height while preserving text descent");

        StaticLayout layout = new StaticLayout(text, paint, 240, Layout.Alignment.ALIGN_NORMAL, 1, 0, false);
        Bitmap bitmap = Bitmap.createBitmap(layout.getWidth(), layout.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Color.WHITE);
        layout.draw(canvas);
        int x = (int) layout.getPrimaryHorizontal(start) + 10;
        int baseline = layout.getLineBaseline(0);
        check(bitmap.getPixel(x, baseline - 46) == Color.MAGENTA, "Image top is off its expected row");
        check(bitmap.getPixel(x, baseline - 1) == Color.MAGENTA, "Image bottom does not touch the baseline");
        check(bitmap.getPixel(x, baseline) == Color.WHITE, "Image extends below the baseline");
        bitmap.recycle();
    }

    private static void tapImage(TextView view, Spanned text, String label) {
        ImageSpan image = spanOn(text, label, ImageSpan.class);
        check(view.getMovementMethod() == LinkMovementMethod.getInstance(), "Preview has no link movement method");
        int width = View.MeasureSpec.makeMeasureSpec(500, View.MeasureSpec.EXACTLY);
        int height = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        view.measure(width, height);
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        Layout layout = view.getLayout();
        int start = text.getSpanStart(image);
        int end = text.getSpanEnd(image);
        float x = view.getTotalPaddingLeft() + (layout.getPrimaryHorizontal(start) + layout.getPrimaryHorizontal(end)) / 2;
        float y = view.getTotalPaddingTop() + layout.getLineBaseline(0) - 3;
        long time = android.os.SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(time, time, MotionEvent.ACTION_DOWN, x, y, 0);
        MotionEvent up = MotionEvent.obtain(time, time, MotionEvent.ACTION_UP, x, y, 0);
        try {
            view.onTouchEvent(down);
            view.onTouchEvent(up);
        } finally {
            down.recycle();
            up.recycle();
        }
    }

    private void verifyDemoControls() {
        Intent intent = new Intent(getTargetContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity = startActivitySync(intent);
        AtomicReference<AssertionError> failure = new AtomicReference<>();
        runOnMainSync(() -> {
            try {
                View root = activity.findViewById(android.R.id.content);
                visibleLabel(root, "View HTML").performClick();
                visibleLabel(root, Examples.ALL.get(0).html);
                visibleLabel(root, "Try this").performClick();
                View editorView = activity.getWindow().getDecorView().findViewWithTag("markup-editor");
                check(editorView instanceof EditText, "Playground editor not found");
                EditText editor = (EditText) editorView;
                check(editor.getText().toString().equals(Examples.ALL.get(0).html), "Try this lost its sample markup");

                editor.setText("<html>Order <status state='ready'>Shipped</status></html>");
                visibleLabel(root, "Render").performClick();
                TextView output = visibleLabel(root, "Order Shipped");
                check(output.getText() instanceof Spanned, "TextView preview lost the parsed spans");
                spanOn((Spanned) output.getText(), "Shipped", BackgroundColorSpan.class);
                editor.setText("<html><img src='parcel' alt='Parcel' action='open-parcel'>"
                        + " &nbsp; <img src='details' alt='Details' action='open-details'>"
                        + " · <img src='missing' alt='Not available' action='missing'></html>");
                visibleLabel(root, "Render").performClick();
                TextView images = visibleLabel(root, "Parcel   Details · Not available");
                Spanned imageText = (Spanned) images.getText();
                check(imageText.getSpans(0, imageText.length(), ImageSpan.class).length == 2,
                        "Only resolved images should produce ImageSpans");
                check(imageText.getSpans(0, imageText.length(), ClickableSpan.class).length == 2,
                        "Missing images should fall back to non-clickable alt text");
                tapImage(images, imageText, "Parcel");
                visibleLabel(root, "Image action: open-parcel");
                tapImage(images, imageText, "Details");
                visibleLabel(root, "Image action: open-details");
                visibleLabel(root, "Reset").performClick();
                visibleLabel(root, "Your pickup code is 4829.");

                visibleLabel(root, "Examples").performClick();
                visibleLabel(root, "Custom").performClick();
                visibleLabel(root, "Order status");
                check(findLabel(root, "Pickup code") == null, "Custom filter still includes the pickup example");
            } catch (AssertionError problem) {
                failure.set(problem);
            } finally {
                activity.finish();
            }
        });
        if (failure.get() != null) throw failure.get();
    }

    private static TextView visibleLabel(View root, String expected) {
        TextView found = findLabel(root, expected);
        check(found != null, "Expected UI text was missing: " + expected);
        return found;
    }

    private static TextView findLabel(View view, String expected) {
        if (view.getVisibility() != View.VISIBLE) return null;
        if (view instanceof TextView && expected.contentEquals(((TextView) view).getText())) {
            return (TextView) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int index = 0; index < group.getChildCount(); index++) {
                TextView found = findLabel(group.getChildAt(index), expected);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static <T> T spanOn(Spanned text, String expected, Class<T> type) {
        int start = text.toString().indexOf(expected);
        check(start >= 0, "Missing text: " + expected);
        int end = start + expected.length();
        for (T span : text.getSpans(start, end, type)) {
            String covered = text.subSequence(text.getSpanStart(span), text.getSpanEnd(span)).toString();
            if (covered.trim().equals(expected)) return span;
        }
        throw new AssertionError("Missing " + type.getSimpleName() + " on " + expected);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
