# AndroidHtmlTag

**English** · [简体中文](README.zh-CN.md)

AndroidHtmlTag lets you register HTML tags and turn their attributes into native Android spans. Pass the resulting `Spanned` directly to a `TextView`.

**Android 4.2 / API 17+** · [Download AAR](https://github.com/soloong/AndroidHtmlTag/releases/latest)

Use it for styled numbers, status labels and translated message templates in native Android views. A custom tag can read attributes such as a status or color and apply spans to the text it encloses.

For example, a delivery message can highlight the pickup code even when the wording or the length of the code changes. The markup determines the range, so your app never has to count characters.

```html
<html>Your pickup code is <section style="color:#164E63;background-color:#CFFAFE;text-decoration:underline">4829</section>.</html>
```

Only **4829** gets dark teal text, a pale cyan background and an underline.

## Add the library

For the quickest setup, put the release AAR in your app's `libs/` directory and add `implementation files("libs/androidhtmltag-v0.1.0.aar")` to the app dependencies.

To build from source, clone the library into the root of an existing Android project. The module requires **API 17+**.

```sh
git clone https://github.com/soloong/AndroidHtmlTag.git
```

Include the module in `settings.gradle` and add it to your app dependencies (Groovy).

```groovy
// settings.gradle
include ':AndroidHtmlTag'
```

```groovy
// app/build.gradle
dependencies {
    implementation project(':AndroidHtmlTag')
}
```

The module targets SDK 29. If your build requires a `namespace`, use `com.apptest.cmcn.htmltext` from the manifest. The Java classes use `com.apptest.htmltext`.

## Render a message

Register the bundled `SpanTag` for `section`. Keep the outer **`<html>…</html>`** wrapper. It activates the custom handler.

```java
import android.text.Html;
import android.text.Spanned;
import android.widget.TextView;
import com.apptest.htmltext.HtmlTagHandler;
import com.apptest.htmltext.tags.SpanTag;

class PickupMessage {
    @SuppressWarnings("deprecation")
    static void show(TextView view, String code) {
        HtmlTagHandler handler = new HtmlTagHandler();
        handler.registerTag("section", new SpanTag(view.getContext()));

        String html = "<html>Your pickup code is "
                + "<section style='color:#164E63;background-color:#CFFAFE;"
                + "text-decoration:underline'>"
                + Html.escapeHtml(code)
                + "</section>.</html>";
        Spanned message = Html.fromHtml(html, null, handler);
        view.setText(message);
    }
}
```

Call `PickupMessage.show(textView, "4829")`. The three-argument overload works on API 17. On API 24+ you can also use `Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY, null, handler)`.

### Inline styles in SpanTag

| Property | Example values | Effect |
| --- | --- | --- |
| `color`, `text-color` | `#164E63`, `#369`, `red` | Text color |
| `background-color` | `#CFFAFE` | Background behind the text |
| `text-decoration` | `underline`, `line-through`, `none` | Underline, strike through or clear both |

Use flat markup and valid, opaque colors. The current implementation ignores `font-size`, and `font-weight` alone can throw an exception. Avoid relying on nested styles or automatic handling of unregistered tags.

## Define a custom tag

If you control the markup, let the app choose the visual style. For example, `<pickup>4829</pickup>` can always use bold text without repeating CSS in every message.

```java
import android.content.Context;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.Spanned;
import android.text.style.StyleSpan;
import com.apptest.htmltext.itag.HtmlTag;
import org.xml.sax.Attributes;

final class PickupTag extends HtmlTag {
    private static final class Mark {}

    PickupTag(Context context) {
        super(context);
    }

    @Override public void startHandleTag(Editable text, Attributes attributes) {
        int start = text.length();
        text.setSpan(new Mark(), start, start, Spanned.SPAN_MARK_MARK);
    }

    @Override public void endHandleTag(Editable text) {
        Mark mark = getLast(text, Mark.class);
        if (mark == null) return;
        int start = text.getSpanStart(mark);
        text.removeSpan(mark);
        if (start >= 0 && start < text.length()) {
            text.setSpan(new StyleSpan(Typeface.BOLD), start, text.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }
}
```

In `show()`, replace the registration and the `html` assignment with these lines.

```java
handler.registerTag("pickup", new PickupTag(view.getContext()));
String html = "<html>Your pickup code is <pickup>" + Html.escapeHtml(code) + "</pickup>.</html>";
```

## How it works

1. Android’s `Html.TagHandler` callback gives you an `XMLReader` but omits the tag attributes. At `<html>`, [HtmlTagHandler](src/main/java/com/apptest/htmltext/HtmlTagHandler.java) saves the original SAX `ContentHandler` and temporarily takes its place.
2. At each registered opening tag, `startHandleTag` receives the attributes and the shared `Editable`. [SpanTag](src/main/java/com/apptest/htmltext/tags/SpanTag.java) reads `style` and marks the current position. Android continues appending text to the same buffer.
3. At the closing tag, `endHandleTag` replaces the marker with a span over the completed range. The outer `</html>` restores the original handler.

The [original walkthrough on Juejin](https://juejin.cn/post/7314233955371991075) (Chinese) calls its example handler `SectionTag`. This repository ships it as [SpanTag](src/main/java/com/apptest/htmltext/tags/SpanTag.java).

## License

[MIT](LICENSE)
