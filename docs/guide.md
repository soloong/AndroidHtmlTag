# Shared templates

[简体中文](guide.zh-CN.md) · [Setup](../README.md) · [ComparisonActivity](../comparison/src/main/java/io/github/soloong/htmltag/demo/ComparisonActivity.kt)

Choose only the renderers you need. All four modules use the group `io.github.soloong`.

| Module | Platform | Entry point |
|---|---|---|
| htmltag-core | Java 8 | TagTemplate, Document, Run |
| htmltag | Android API 17+ | TextViewRenderer.render, legacy HtmlTagHandler |
| htmltag-ktx | Android API 17+ | TextView.setHtmlTag, includes htmltag |
| htmltag-compose | Android API 21+ | HtmlTagText, Document.toAnnotatedString |

## Parse once

Create a parser per set of business rules. Its output is an immutable sequence of non-overlapping UTF-16 ranges. Each child inherits a copy of the surrounding style. Declare empty components explicitly to preserve their attributes and alt text.

```kotlin
import io.github.soloong.htmltag.TagTemplate
import io.github.soloong.htmltag.setHtmlTag
import io.github.soloong.htmltag.compose.HtmlTagText
import io.github.soloong.htmltag.compose.InlineOptions

val template = TagTemplate().cacheSize(32)
    .registerInline("star")
    .register("status") { style, attrs ->
        style.bold = true
        if (attrs["state"] == "ready") style.color = 0xFF00735E.toInt()
    }

val message = template.parse(
    "<star rank='gold' alt='Gold'/> <status state='ready'>Ready</status>" +
    "<br/><img src='box' align='center' alt='Parcel'/> <action id='details'>View order</action>"
)
```

## Render custom content

The example uses app-provided functions. Return a fresh Android ReplacementSpan from `makeStarSpan` and a Compose InlineTextContent with a sized placeholder from `makeStarContent`. Implement `loadParcelBitmap` and `openOrder` in your app. The runnable sample uses local drawables.

```kotlin
val load: suspend (String) -> android.graphics.Bitmap? = { src ->
    if (src == "box") loadParcelBitmap() else null
}
val handle: (String) -> Unit = { id -> if (id == "details") openOrder() }

textView.setHtmlTag(message, components = { run ->
    if (run.component == "star") makeStarSpan(run.attributes["rank"]) else null
}, imageLoader = load, onAction = handle)

val options = InlineOptions(
    components = mapOf("star" to { run -> makeStarContent(run.attributes["rank"]) }),
    imageLoader = load
)
composeView.setContent { HtmlTagText(message, options, onAction = handle) }
```

The loader runs on Dispatchers.IO. Supply a stable loader instance and use cancellation-aware calls. The library starts no network requests on its own. Alt text remains visible while loading and on failure. The default async image occupies one base text em. Duplicate sources share a request within one binding. Rebinding or detaching cancels View work, and Compose cancels effects when content leaves composition. A component factory receives each occurrence separately. Custom placeholders control their own alignment. Use a nonempty, localized alt label for accessibility.

For Java callers use `TextViewRenderer.render(document, listener, images, components, textView.getResources())` and set `LinkMovementMethod.getInstance()` for clicks. Images are resolved synchronously with nonempty bounds. In Compose the existing inlineContent map is keyed by image source. Plain `toAnnotatedString()` represents badges with rectangular backgrounds and keeps alt labels. Use HtmlTagText for full inline layout.

## Markup reference

| Tag | Behavior |
|---|---|
| b, strong, i, em, u, s, del | Bold, italic, underline and strike-through |
| br/ | Explicit line break |
| span | color and background as #RRGGBB or #AARRGGBB, size in sp or em |
| badge | Short single-line label, radius and horizontal padding in dp, plus span attributes |
| action | id delivered to the host callback |
| img/ | src, alt, optional action and align="center". Defaults to baseline |
| Registered empty component | Attributes, alt, optional action and app-supplied content |

Use a short, uniformly styled badge. Each style run is laid out separately. TextView and Compose use their own font metrics. Always allowlist IDs and image sources. Escape dynamic text before insertion. Unsupported elements retain their children. Templates do not run scripts or evaluate CSS.

## Parsing and caching

`parse(html)` uses strict, case-sensitive XML fragments with quoted attributes. `parse(html, TagTemplate.Mode.LENIENT)` repairs bare ampersands, &amp;nbsp;, unclosed br/img elements and missing end tags at the end of a fragment. Unrecoverable syntax becomes the entire literal input without actions. Strict failures throw IllegalArgumentException. Both modes reject excess input (65,536 UTF-16 units), depth (64) or output ranges (4,096). Limits and application rule exceptions are never silently swallowed.

Caching is disabled by default. `cacheSize(32)` enables an access-ordered cache, capped at 256 entries. Inputs longer than 8,192 units bypass it. A mode change cannot reuse an incompatible result. Registering rules invalidates entries. Use pure rules, and clear the cache or replace the parser when a palette or locale changes. Compose remembers a document by parser instance, mode and input. Pass a new parser or document after configuration changes. Keep parsing large templates off the UI thread. See [measurements](benchmarks.md).
