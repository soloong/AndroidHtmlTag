# AndroidHtmlTag

**English** · [简体中文](README.zh-CN.md) · [Maven Central · 1.0.0](https://central.sonatype.com/artifact/io.github.soloong/htmltag/1.0.0)

## One message, two renderers

A checkout screen may still use TextView while the order history has moved to Compose. Keep one translated message and one set of tag rules for both. The parser stores the text, ranges and attributes. TextView creates Android spans, and Compose uses native text and inline composables.

[Integration guide](docs/guide.md) · [API 31 measurements](docs/benchmarks.md) · [Release checks](docs/release.md)

### Maven Central

Choose the 1.0.0 modules for your UI. This example uses both Kotlin TextView and Compose. Keep only the dependencies you need.

| Module | Use |
| --- | --- |
| [htmltag](https://central.sonatype.com/artifact/io.github.soloong/htmltag/1.0.0) | TextView for Java or Kotlin (API 17+) |
| [htmltag-ktx](https://central.sonatype.com/artifact/io.github.soloong/htmltag-ktx/1.0.0) | TextView `setHtmlTag` extension and async images, includes `htmltag` |
| [htmltag-compose](https://central.sonatype.com/artifact/io.github.soloong/htmltag-compose/1.0.0) | Jetpack Compose `HtmlTagText` (API 21+) |
| [htmltag-core](https://central.sonatype.com/artifact/io.github.soloong/htmltag-core/1.0.0) | Standalone Java parser, included transitively by the renderers |

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
```

```kotlin
// app/build.gradle.kts
dependencies {
    implementation("io.github.soloong:htmltag-ktx:1.0.0")
    implementation("io.github.soloong:htmltag-compose:1.0.0")
}
```

Remove any local v0.2.0 AAR or duplicate source-module dependency before switching to Maven Central.

```kotlin
val html = "<badge>Ready</badge>  <s>$29</s>  <span size='20sp' color='#00735E'>$19</span>"

textView.setHtmlTag(html)
composeView.setContent { HtmlTagText(html) }
```

Import `io.github.soloong.htmltag.setHtmlTag` and `io.github.soloong.htmltag.compose.HtmlTagText` for these shortcuts. Java apps can use `io.github.soloong:htmltag:1.0.0` without Kotlin or Compose.

## Shared templates · source checkout

Open the repository in Android Studio with JDK 17 and Android SDK Platform 35. Run the [comparison app](comparison/src/main/java/io/github/soloong/htmltag/demo/ComparisonActivity.kt) on API 21+ or build its APK with `./gradlew :comparison:assembleDebug`. Run the parser tests with `./gradlew :core:test`.

On an Android 12 emulator (API 31), both cards displayed the same parcel icon, order status and highlighted pickup code. Tapping **Get directions** and then **View order** returned `directions` and `details` in both cards. All 15 original TextView examples passed their regression checks.

<img src="docs/images/shared-template-api31.png" width="320" alt="TextView and Compose after tapping both links on Android 12 (API 31)">

### Add the source modules

For an app next to an `AndroidHtmlTag` checkout, add the following to the app project's `settings.gradle`. Keep `:core` and the renderers you use. The Compose renderer requires the Kotlin Android and Compose compiler plugins (both 2.1.21 in this checkout).

```groovy
include ':core', ':htmltag', ':htmltag-ktx', ':htmltag-compose'
['core', 'htmltag', 'htmltag-compose'].each { module ->
    project(":$module").projectDir = file("../AndroidHtmlTag/$module")
}
```

```groovy
// app/build.gradle
dependencies {
    implementation project(':htmltag-ktx')
    implementation project(':htmltag-compose')
}
```

Use `:htmltag` for TextView (API 17+) or `:htmltag-compose` for Compose (API 21+). Both expose the Java `:core` module. Import `io.github.soloong.htmltag.TagTemplate`, `io.github.soloong.htmltag.TextViewRenderer` and `io.github.soloong.htmltag.compose.HtmlTagText` as needed.

```kotlin
val template = TagTemplate().register("status") { style, attrs ->
    style.bold = true
    if (attrs["state"] == "ready") style.color = 0xFF00735E.toInt()
}
val doc = template.parse(
    "<status state='ready'>Ready</status> · <action id='details'>View order</action>"
)

textView.movementMethod = LinkMovementMethod.getInstance()
textView.text = TextViewRenderer.render(doc) { id -> handleAction(id) }

composeView.setContent {
    HtmlTagText(doc) { id -> handleAction(id) }
}
```

Use well-formed, case-sensitive XML fragments. Quote attributes, escape `&` as `&amp;` and close empty tags. Built-ins include `b/strong`, `i/em`, `u`, `s/del`, `span`, `badge`, `br/`, `action` and `img`. Supply bounded drawables or Compose inline content keyed by `src` for images. Missing images display the supplied `alt`. Unknown tags keep their contents. Invalid markup throws `IllegalArgumentException`. Allowlist action IDs in the app.

## Existing TextView API · v0.2.0

The downloads below contain the original TextView API. Existing `HtmlTagHandler` and custom span implementations still work. Port custom rules to `TagTemplate` to share them with Compose.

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
| Single image, two images, missing image | Tap inline images to trigger distinct actions. The source demo centers icons vertically and shows alt text for missing images. |
| Android HTML alongside custom tags, escaped customer text | Standard bold, italics and line breaks work alongside a custom span. Escaped markup stays visible as text. |

Install the [Demo APK](https://github.com/soloong/AndroidHtmlTag/releases/download/v0.2.0/androidhtmltag-demo-v0.2.0.apk) on an Android device to try the examples. To build it yourself, open the **repository root** in Android Studio using JDK 17 and Android SDK Platform 35, then run the `demo` configuration on an API 17+ device or emulator. Or build from the command line:

```sh
./gradlew :htmltag:assembleRelease :demo:assembleDebug
adb install -r demo/build/outputs/apk/debug/demo-debug.apk
```

The Android Library is in [`htmltag/`](htmltag/) and builds to `htmltag/build/outputs/aar/htmltag-release.aar`. The sample app is in [`demo/`](demo/). Run the example-and-span checks with `./gradlew :demo:connectedDebugAndroidTest` on a connected test device or emulator.

## Legacy v0.2.0 AAR (optional)

Download [`androidhtmltag-v0.2.0.aar`](https://github.com/soloong/AndroidHtmlTag/releases/download/v0.2.0/androidhtmltag-v0.2.0.aar) and put it in your app's `libs/` directory:

```groovy
dependencies {
    implementation files('libs/androidhtmltag-v0.2.0.aar')
}
```

The v0.2.0 AAR includes `ClickableImageTag` and `BaselineImageSpan`. For shared templates, use the 1.0.0 Maven Central dependencies above. A standalone AAR built from this checkout does not bundle `core/build/libs/core.jar` or other dependencies.

The original Java API remains under `com.apptest.htmltext` with the Android namespace `com.apptest.cmcn.htmltext`. TextView-only apps can omit the Compose module.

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

Use flat markup and valid opaque colors with v0.2.0. The 1.0.0 legacy handler fixes `font-size` and standalone `font-weight`. Use shared templates for nested styles.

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
        "<html>Delivery <img src='parcel' alt='Parcel' align='center' action='open-parcel'></html>",
        null, handler));
textView.setMovementMethod(LinkMovementMethod.getInstance());
```

A resolved image with an `action` receives a click callback. If an image cannot be resolved, the tag displays `alt` when provided. The application owns image loading and click actions.

In 1.0.0, add `align="center"` to an `img` handled by `ClickableImageTag` to center its bounds between the font’s ascent and descent. Icons of different heights share a center. Omitting the attribute keeps the original baseline alignment. The v0.2.0 download only supports baseline alignment.

<img src="docs/images/demo-inline-images.png" width="295" alt="An image in the Demo after the tap callback runs">

The AAR also exposes [BaselineImageSpan](htmltag/src/main/java/com/apptest/htmltext/span/BaselineImageSpan.java). It aligns the drawable’s bottom edge to the text baseline while preserving the text descent. For direct use in a `Spannable`, give the drawable non-empty bounds first. The clickable image handler uses the same span.

## How it works

1. Android’s `Html.TagHandler` callback gives you an `XMLReader` but omits the tag attributes. At `<html>`, [HtmlTagHandler](htmltag/src/main/java/com/apptest/htmltext/HtmlTagHandler.java) saves the original SAX `ContentHandler` and temporarily takes its place.
2. At each registered opening tag, `startHandleTag` receives the attributes and the shared `Editable`. [SpanTag](htmltag/src/main/java/com/apptest/htmltext/tags/SpanTag.java) reads `style` and marks the current position. Android continues appending text to the same buffer.
3. At the closing tag, `endHandleTag` replaces the marker with a span over the completed range. The outer `</html>` restores the original handler.

The [original walkthrough on Juejin](https://juejin.cn/post/7314233955371991075) (Chinese) calls its example handler `SectionTag`. This repository ships it as [SpanTag](htmltag/src/main/java/com/apptest/htmltext/tags/SpanTag.java).

## License

[MIT](LICENSE)
