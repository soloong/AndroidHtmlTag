package io.github.soloong.androidhtmltag.demo;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.CharacterStyle;
import android.text.style.ClickableSpan;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private static final int INK = 0xFF242547;
    private static final int MUTED = 0xFF555875;
    private static final int ACCENT = 0xFF5146B3;
    private static final int LAVENDER = 0xFFECE9FA;
    private static final int SURFACE = 0xFFFFFFFF;
    private static final int CANVAS = 0xFFF4F5F8;
    private static final int OUTLINE = 0xFFE2E3EF;
    private static final int ERROR = 0xFF9F1239;

    private static final String ALL = "All examples";
    private String filter = ALL;
    private String draft = Examples.ALL.get(0).html;
    private boolean editing;
    private EditText editor;
    private LinearLayout page;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            filter = savedInstanceState.getString("filter", ALL);
            draft = savedInstanceState.getString("draft", draft);
            editing = savedInstanceState.getBoolean("editing");
        }
        showPage();
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        rememberDraft();
        outState.putString("filter", filter);
        outState.putString("draft", draft);
        outState.putBoolean("editing", editing);
    }

    private void showPage() {
        editor = null;
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(CANVAS);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        page = column();
        page.setPadding(dp(20), dp(20), dp(20), dp(28));
        int width = Math.min(getResources().getDisplayMetrics().widthPixels, dp(690));
        scroll.addView(page, new ScrollView.LayoutParams(width, ScrollView.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        setContentView(scroll);
        addHeader();
        if (editing) {
            addPlayground();
        } else {
            addGallery();
        }
    }

    private void addHeader() {
        LinearLayout header = column();
        header.setPadding(dp(20), dp(19), dp(20), dp(15));
        header.setBackground(shape(INK, 19, 0));
        TextView title = text("AndroidHtmlTag", 27, SURFACE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title);
        TextView subtitle = text("HTML attributes rendered as native Android spans", 14, 0xFFE2E2FF);
        addBelow(header, subtitle, 6);

        LinearLayout pages = row();
        TextView examples = control("Examples", !editing, true);
        examples.setOnClickListener(view -> {
            if (!editing) return;
            rememberDraft();
            editing = false;
            showPage();
        });
        pages.addView(examples, weighted());
        TextView playground = control("Playground", editing, true);
        playground.setOnClickListener(view -> {
            if (editing) return;
            editing = true;
            showPage();
        });
        LinearLayout.LayoutParams tabParams = weighted();
        tabParams.leftMargin = dp(10);
        pages.addView(playground, tabParams);
        addBelow(header, pages, 15);
        page.addView(header);
    }

    private void addGallery() {
        LinearLayout options = row();
        String[] labels = {"All", "Styles", "Custom", "Messages"};
        String[] groups = {ALL, Examples.STYLES, Examples.CUSTOM, Examples.CONTENT};
        for (int i = 0; i < labels.length; i++) {
            String group = groups[i];
            TextView item = control(labels[i], filter.equals(group), false);
            item.setContentDescription(group);
            item.setOnClickListener(view -> {
                if (filter.equals(group)) return;
                filter = group;
                showPage();
            });
            LinearLayout.LayoutParams lp = weighted();
            if (i > 0) lp.leftMargin = dp(6);
            options.addView(item, lp);
        }
        addBelow(page, options, 14);
        for (Examples.Example example : Examples.ALL) {
            if (filter.equals(ALL) || filter.equals(example.group)) addExample(example);
        }
    }

    private void addExample(Examples.Example example) {
        LinearLayout card = card();
        TextView title = text(example.title, 19, INK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(title);
        addBelow(card, text(example.detail, 14, MUTED), 4);
        TextView rendered = preview();
        TextView imageFeedback = text("", 13, ACCENT);
        imageFeedback.setVisibility(View.GONE);
        setPreviewText(rendered, DemoRenderer.render(this, example.html, (view, source, action) -> {
            imageFeedback.setText("Image action: " + action);
            imageFeedback.setVisibility(View.VISIBLE);
        }));
        addBelow(card, rendered, 12);
        addBelow(card, imageFeedback, 6);

        LinearLayout actions = row();
        TextView source = control("View HTML", false, false);
        TextView tryExample = control("Try this", false, false);
        actions.addView(source);
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        actionParams.leftMargin = dp(8);
        actions.addView(tryExample, actionParams);
        addBelow(card, actions, 9);

        TextView code = text(example.html, 13, INK);
        code.setTypeface(Typeface.MONOSPACE);
        code.setTextIsSelectable(true);
        code.setPadding(dp(12), dp(10), dp(12), dp(10));
        code.setBackground(shape(CANVAS, 10, 0));
        code.setVisibility(View.GONE);
        addBelow(card, code, 6);
        source.setOnClickListener(view -> {
            boolean show = code.getVisibility() != View.VISIBLE;
            code.setVisibility(show ? View.VISIBLE : View.GONE);
            source.setText(show ? "Hide HTML" : "View HTML");
        });
        tryExample.setOnClickListener(view -> {
            draft = example.html;
            editing = true;
            showPage();
        });
        addBelow(page, card, 12);
    }

    private void addPlayground() {
        LinearLayout card = card();
        TextView title = text("Edit HTML", 19, INK);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(title);
        addBelow(card, text("Keep the outer <html> tag. Try <section>, <status>, or <img> in the editor.", 14, MUTED), 5);

        editor = new EditText(this);
        editor.setText(draft);
        editor.setHint("HTML source");
        editor.setTag("markup-editor");
        editor.setContentDescription("HTML source");
        editor.setTextColor(INK);
        editor.setTextSize(14);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setGravity(Gravity.TOP | Gravity.START);
        editor.setPadding(dp(12), dp(12), dp(12), dp(12));
        editor.setMinLines(5);
        editor.setBackground(shape(CANVAS, 10, OUTLINE));
        addBelow(card, editor, 12);

        LinearLayout actions = row();
        TextView render = control("Render", true, false);
        actions.addView(render);
        TextView reset = control("Reset", false, false);
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        resetParams.leftMargin = dp(8);
        actions.addView(reset, resetParams);
        addBelow(card, actions, 10);

        TextView outputLabel = text("TextView preview", 15, INK);
        outputLabel.setTypeface(Typeface.DEFAULT_BOLD);
        addBelow(card, outputLabel, 14);
        TextView output = preview();
        addBelow(card, output, 7);
        TextView status = text("", 13, MUTED);
        addBelow(card, status, 8);
        render.setOnClickListener(view -> {
            rememberDraft();
            updatePreview(output, status);
            InputMethodManager keyboard = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (keyboard != null) keyboard.hideSoftInputFromWindow(editor.getWindowToken(), 0);
        });
        reset.setOnClickListener(view -> {
            draft = Examples.ALL.get(0).html;
            editor.setText(draft);
            updatePreview(output, status);
        });
        updatePreview(output, status);
        addBelow(page, card, 15);
    }

    private void updatePreview(TextView output, TextView status) {
        try {
            Spanned rendered = DemoRenderer.render(this, draft, (view, source, action) -> {
                status.setTextColor(ACCENT);
                status.setText("Image action: " + action);
            });
            setPreviewText(output, rendered);
            int count = rendered.getSpans(0, rendered.length(), CharacterStyle.class).length;
            status.setTextColor(MUTED);
            status.setText(count == 1 ? "1 character span" : count + " character spans");
        } catch (IllegalArgumentException | NullPointerException invalidStyle) {
            output.setText("");
            status.setTextColor(ERROR);
            status.setText("Unable to render this style. Check the color and style values.");
        }
    }

    private void setPreviewText(TextView view, Spanned text) {
        view.setText(text);
        boolean hasLinks = text.getSpans(0, text.length(), ClickableSpan.class).length > 0;
        view.setMovementMethod(hasLinks ? LinkMovementMethod.getInstance() : null);
    }

    private void rememberDraft() {
        if (editor != null) draft = editor.getText().toString();
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private LinearLayout row() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.HORIZONTAL);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private LinearLayout card() {
        LinearLayout view = column();
        view.setBackground(shape(SURFACE, 16, OUTLINE));
        view.setPadding(dp(16), dp(15), dp(16), dp(12));
        return view;
    }

    private TextView preview() {
        TextView view = text("", 19, INK);
        view.setLineSpacing(dp(4), 1);
        view.setPadding(dp(12), dp(12), dp(12), dp(12));
        view.setBackground(shape(0xFFF8F7FC, 10, 0));
        return view;
    }

    private TextView text(CharSequence value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private TextView control(String name, boolean selected, boolean dark) {
        int background = dark ? (selected ? SURFACE : 0xFF363960) : (selected ? ACCENT : LAVENDER);
        int foreground = dark ? (selected ? INK : SURFACE) : (selected ? SURFACE : 0xFF3D3288);
        Button view = new Button(this);
        view.setText(name);
        view.setTextSize(13);
        view.setTextColor(ColorStateList.valueOf(foreground));
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setAllCaps(false);
        view.setMinHeight(dp(48));
        view.setMinWidth(dp(0));
        view.setPadding(dp(8), dp(5), dp(8), dp(5));
        StateListDrawable state = new StateListDrawable();
        int active = dark ? (selected ? 0xFFDEDFFA : 0xFF4E527F) : (selected ? 0xFF3D3288 : 0xFFDBD3FA);
        state.addState(new int[]{android.R.attr.state_focused}, shape(active, 10, ACCENT));
        state.addState(new int[]{android.R.attr.state_pressed}, shape(active, 10, 0));
        state.addState(new int[]{}, shape(background, 10, 0));
        view.setBackground(state);
        view.setSelected(selected);
        return view;
    }

    private GradientDrawable shape(int fill, int corners, int border) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(corners));
        if (border != 0) drawable.setStroke(dp(1), border);
        return drawable;
    }

    private LinearLayout.LayoutParams weighted() {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
    }

    private void addBelow(LinearLayout parent, View view, int topMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(topMargin);
        parent.addView(view, params);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
