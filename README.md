# AndroidHtmlTag

**English** · [简体中文](README.zh-CN.md)

AndroidHtmlTag lets you register HTML tags and turn their attributes into native Android spans. Pass the resulting `Spanned` directly to a `TextView`.

**Android 4.2 / API 17+** · [Download AAR](https://github.com/soloong/AndroidHtmlTag/releases/download/v0.2.0/androidhtmltag-v0.2.0.aar) · [Download Demo APK](https://github.com/soloong/AndroidHtmlTag/releases/download/v0.2.0/androidhtmltag-demo-v0.2.0.apk) · [All releases](https://github.com/soloong/AndroidHtmlTag/releases)

Use it for styled numbers, status labels and translated message templates in native Android views. A custom tag can read attributes such as a status or color and apply spans to the text it encloses.

For example, a delivery message can highlight the pickup code even when the wording or the length of the code changes. The markup determines the range, so your app never has to count characters.

```html
<html>Your pickup code is <section style="color:#164E63;background-color:#CFFAFE;text-decoration:underline">4829</section>.</html>
```

Only **4829** gets dark teal text, a pale cyan background and an underline.

## Explore the demo

The `:demo` app shows **15 runnable examples** grouped into inline styles, custom tags, and real messages. Open **View HTML** on any example to see its source, or choose **Try this** to edit it in the Playground. The preview is an Android `TextView`.

<img src="docs/images/demo-gallery.png" width="295" alt="Example gallery showing the styled pickup code"> <img src="docs/images/demo-playground.png" width="295" alt="HTML editor and native TextView preview">

| Examples | What to look for |
| --- | --- |
| Pickup code, price drop, Chinese pickup notice and storage quota | Markup applies styles to the specified text even when the value or wording changes. |
| Foreground colors, background highlight and text decoration | Long and short hex colors, a named color, underlines, and strike-through. |
| Order status, status palette and default status | The Demo's custom `<status state="…">` tag reads attributes and maps them to native spans. |
| Single image, two images, missing image | Tap inline images to trigger distinct actions. The images sit on the text baseline and missing images fall back to alt text. |
| Android HTML alongside custom tags, escaped customer text | Standard bold, italics and line breaks work alongside a custom span. Escaped markup stays visible as text. |

Install the [Demo APK](https://github.com/soloong/AndroidHtmlTag/releases/download/v0.2.0/androidhtmltag-demo-v0.2.0.apk) on an Android device to try the examples. To build it yourself, open the **repository root** in Android Studio using JDK 17 and Android SDK Platform 35, then run the `demo` configuration on an API 17+ device or emulator. Or build from the command line:

```sh
./gradlew :htmltag:assembleRelease :demo:assembleDebug
adb install -r demo/build/outputs/apk/debug/demo-debug.apk
```

The Android Library is in [`htmltag/`](htmltag/) and builds to `htmltag/build/outputs/aar/htmltag-release.aar`. The sample app is in [`demo/`](demo/). Run the example-and-span checks with `./gradlew :demo:connectedDebugAndroidTest` on a connected test device or emulator.

## Add the library

Download [`androidhtmltag-v0.2.0.aar`](https://github.com/soloong/AndroidHtmlTag/releases/download/v0.2.0/androidhtmltag-v0.2.0.aar) and put it in your app's `libs/` directory:

```groovy
dependencies {
    implementation files('libs/androidhtmltag-v0.2.0.aar')
}
```

This release includes `ClickableImageTag` and `BaselineImageSpan`. For a locally built AAR, use `htmltag-release.aar` as the filename in your dependency.

To use the source instead, point a project in your app's `settings.gradle` at the checkout's `htmltag/` directory, then depend on `project(':htmltag')`. The library supports **API 17+**. Its Android namespace is `com.apptest.cmcn.htmltext`, and the Java API is under `com.apptest.htmltext`.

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

## Clickable inline images

Register the library’s `ClickableImageTag` for `img`. Resolve images from app resources or a memory cache using `Html.ImageGetter`, and handle the `action` in the click listener. In this example, the app supplies `parcelDrawable` and `openParcelDetails`.

```java
import android.graphics.drawable.Drawable;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import com.apptest.htmltext.HtmlTagHandler;
import com.apptest.htmltext.tags.ClickableImageTag;

HtmlTagHandler handler = new HtmlTagHandler();
handler.registerTag("img", new ClickableImageTag(
        textView.getContext(),
        source -> "parcel".equals(source) ? parcelDrawable : null,
        (view, source, action) -> openParcelDetails(action)));
textView.setText(Html.fromHtml(
        "<html>Delivery <img src='parcel' alt='Parcel' action='open-parcel'></html>",
        null, handler));
textView.setMovementMethod(LinkMovementMethod.getInstance());
```

A resolved image with an `action` receives a click callback. If an image cannot be resolved, the tag displays `alt` when provided. The application owns image loading and click actions.

<img src="docs/images/demo-inline-images.png" width="295" alt="An image in the Demo after the tap callback runs">

The AAR also exposes [BaselineImageSpan](htmltag/src/main/java/com/apptest/htmltext/span/BaselineImageSpan.java). It aligns the drawable’s bottom edge to the text baseline while preserving the text descent. For direct use in a `Spannable`, give the drawable non-empty bounds first. The clickable image handler uses the same span.

## How it works

1. Android’s `Html.TagHandler` callback gives you an `XMLReader` but omits the tag attributes. At `<html>`, [HtmlTagHandler](htmltag/src/main/java/com/apptest/htmltext/HtmlTagHandler.java) saves the original SAX `ContentHandler` and temporarily takes its place.
2. At each registered opening tag, `startHandleTag` receives the attributes and the shared `Editable`. [SpanTag](htmltag/src/main/java/com/apptest/htmltext/tags/SpanTag.java) reads `style` and marks the current position. Android continues appending text to the same buffer.
3. At the closing tag, `endHandleTag` replaces the marker with a span over the completed range. The outer `</html>` restores the original handler.

The [original walkthrough on Juejin](https://juejin.cn/post/7314233955371991075) (Chinese) calls its example handler `SectionTag`. This repository ships it as [SpanTag](htmltag/src/main/java/com/apptest/htmltext/tags/SpanTag.java).

## License

[MIT](LICENSE)
