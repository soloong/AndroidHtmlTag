# AndroidHtmlTag

[English](README.md) · **简体中文** · [Maven Central · 1.0.0](https://central.sonatype.com/artifact/io.github.soloong/htmltag/1.0.0)

## 一份业务文案，两套原生界面

比如订单详情还在用 TextView，订单列表已经迁移到 Compose。两边可以共用一份翻译文案和一套标签规则。解析层只保存文本、范围和属性。TextView 根据这些数据生成 Span，Compose 使用原生文本和行内组件渲染。

[接入指南](docs/guide.zh-CN.md) · [API 31 实测](docs/benchmarks.zh-CN.md) · [发布检查](docs/release.md)

### Maven Central

按界面类型选择 1.0.0 模块。下例同时使用 Kotlin TextView 和 Compose，只用一种界面时保留对应的一行即可。

| 模块 | 用途 |
| --- | --- |
| [htmltag](https://central.sonatype.com/artifact/io.github.soloong/htmltag/1.0.0) | Java 或 Kotlin 使用 TextView（API 17 起） |
| [htmltag-ktx](https://central.sonatype.com/artifact/io.github.soloong/htmltag-ktx/1.0.0) | TextView 的 `setHtmlTag` 扩展和异步图片，已包含 `htmltag` |
| [htmltag-compose](https://central.sonatype.com/artifact/io.github.soloong/htmltag-compose/1.0.0) | Jetpack Compose 的 `HtmlTagText`（API 21 起） |
| [htmltag-core](https://central.sonatype.com/artifact/io.github.soloong/htmltag-core/1.0.0) | 只需 Java 解析器时单独引入，以上模块均已传递依赖它 |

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

如果以前手动引入过 v0.2.0 AAR 或同名源码模块，请先移除旧依赖，避免重复类。

```kotlin
val html = "<badge>Ready</badge>  <s>$29</s>  <span size='20sp' color='#00735E'>$19</span>"

textView.setHtmlTag(html)
composeView.setContent { HtmlTagText(html) }
```

使用 Kotlin 扩展需导入 `io.github.soloong.htmltag.setHtmlTag` 和 `io.github.soloong.htmltag.compose.HtmlTagText`。纯 Java 项目只需 `io.github.soloong:htmltag:1.0.0`，无需引入 Kotlin 或 Compose。

## 共享模板 · 源码版

用 Android Studio 打开仓库根目录，配置 JDK 17 和 Android SDK Platform 35。在 API 21 及以上设备运行[对照示例](comparison/src/main/java/io/github/soloong/htmltag/demo/ComparisonActivity.kt)，也可以用 `./gradlew :comparison:assembleDebug` 构建 APK。运行 `./gradlew :core:test` 可验证解析层。

在 Android 12（API 31）模拟器上，两张卡片显示了相同的包裹图标、订单状态和高亮取件码。依次点击 **Get directions** 和 **View order**，两端都返回了 `directions` 和 `details`。原有 15 个 TextView 示例均通过回归测试。

<img src="docs/images/shared-template-api31.png" width="320" alt="Android 12（API 31）模拟器中两端各点击两个链接后的效果">

### 接入源码模块

假设应用工程与 `AndroidHtmlTag` 仓库位于同一父目录，在应用工程的 `settings.gradle` 中加入以下配置。保留 `:core` 和需要的渲染模块即可。Compose 模块需要 Kotlin Android 和 Compose 编译器插件，本仓库均使用 2.1.21。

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

TextView 使用 `:htmltag`（API 17 起），Compose 使用 `:htmltag-compose`（API 21 起）。两个模块都引入纯 Java 的 `:core`。按需导入 `io.github.soloong.htmltag.TagTemplate`、`io.github.soloong.htmltag.TextViewRenderer` 和 `io.github.soloong.htmltag.compose.HtmlTagText`。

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

模板采用区分大小写的 XML 片段。属性值需加引号，`&` 写成 `&amp;`，空标签需闭合。内置标签包括 `b/strong`、`i/em`、`u`、`s/del`、`span`、`badge`、`br/`、`action` 和 `img`。按 `src` 提供设置好边界的 Drawable 或 Compose 行内内容，缺图时显示传入的 `alt`。未知标签保留内部内容，格式错误抛出 `IllegalArgumentException`。应用应只处理允许的动作 ID。

## 现有 TextView 接口 · v0.2.0

下方下载对应旧版 TextView 接口。原有 `HtmlTagHandler` 和自定义 Span 仍可使用。需要两端共用的规则请在 `TagTemplate` 中定义。

AndroidHtmlTag 让你为 HTML 标签注册处理器，把标签属性转换成 Android 原生 Span。解析得到的 `Spanned` 可以直接交给 `TextView` 显示。

比如取件通知里只需要突出取件码。即使文案或取件码长度变了，标签仍然标明了要高亮的范围，客户端无需计算字符下标。

```html
<html>请凭取件码「<section style="color:#164E63;background-color:#CFFAFE;text-decoration:underline">4829</section>」取件。</html>
```

只有 **4829** 会显示为深青色文字，带浅青色背景和下划线。

**Android 4.2 / API 17 起** · [下载 AAR](https://github.com/soloong/AndroidHtmlTag/releases/download/v0.2.0/androidhtmltag-v0.2.0.aar) · [下载 Demo APK](https://github.com/soloong/AndroidHtmlTag/releases/download/v0.2.0/androidhtmltag-demo-v0.2.0.apk) · [全部版本](https://github.com/soloong/AndroidHtmlTag/releases)

适合用原生 TextView 展示订单状态、价格、验证码等模板文字。把变化的部分包在自定义标签里，标签处理器就能读到属性，并给这段文字添加样式。翻译调整了语序，也无需重新计算字符位置。

## 运行 Demo

`:demo` 内置 **15 个可运行示例**，分为行内样式、自定义标签和真实文案。点击 **View HTML** 展开原始代码，点击 **Try this** 将示例载入 Playground，可以编辑 HTML 并在原生 `TextView` 中查看结果。

<img src="docs/images/demo-gallery.png" width="295" alt="示例列表中的取件码富文本效果"> <img src="docs/images/demo-playground.png" width="295" alt="HTML 编辑器与原生 TextView 预览">

| 示例 | 展示内容 |
| --- | --- |
| 取件码、折扣价格、中文取件通知、用量比例 | 数字或句子变化时，样式仍跟随标签包住的范围 |
| 文字颜色、背景高亮、文字装饰 | 长短十六进制颜色、命名颜色、下划线和删除线 |
| 订单状态、多种状态、默认状态 | Demo 自定义标签 `<status state="…">` 读取属性并生成原生 Span |
| 单图点击、双图点击、缺失图片 | 源码示例中图标与文字垂直居中，点击各自触发回调，缺图时显示替代文字 |
| 原生 HTML 混排、用户文本转义 | 粗体、斜体和换行可以和自定义样式一起显示；转义后的文本原样显示 |

可直接在 Android 设备上安装 [Demo APK](https://github.com/soloong/AndroidHtmlTag/releases/download/v0.2.0/androidhtmltag-demo-v0.2.0.apk) 体验示例。从源码构建时，用 Android Studio 打开**仓库根目录**，配置 JDK 17 和 Android SDK Platform 35，选择 `demo` 在 API 17 以上的设备或模拟器运行。也可以用命令行构建：

```sh
./gradlew :htmltag:assembleRelease :demo:assembleDebug
adb install -r demo/build/outputs/apk/debug/demo-debug.apk
```

Android Library 位于 [`htmltag/`](htmltag/)，产物是 `htmltag/build/outputs/aar/htmltag-release.aar`。示例应用在 [`demo/`](demo/)。连接测试设备或模拟器后，可以运行 `./gradlew :demo:connectedDebugAndroidTest` 核对示例及 Span 范围。

## 可选的旧版 v0.2.0 AAR

下载 [`androidhtmltag-v0.2.0.aar`](https://github.com/soloong/AndroidHtmlTag/releases/download/v0.2.0/androidhtmltag-v0.2.0.aar)，放入应用模块的 `libs/` 目录：

```groovy
dependencies {
    implementation files('libs/androidhtmltag-v0.2.0.aar')
}
```

v0.2.0 的 AAR 包含 `ClickableImageTag` 和 `BaselineImageSpan`。使用共享模板时请按上文引入 Maven Central 1.0.0 依赖。当前源码单独构建的 AAR 不包含 `core/build/libs/core.jar` 和其他依赖。

原有 Java API 包名仍为 `com.apptest.htmltext`，Android namespace 为 `com.apptest.cmcn.htmltext`。只用 TextView 的项目可以省略 Compose 模块。

## 在 TextView 中显示取件码

把库里的 `SpanTag` 注册给 `section`。请保留最外层的 **`<html>…</html>`**，它是启用自定义处理器的入口。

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

        String html = "<html>请凭取件码「"
                + "<section style='color:#164E63;background-color:#CFFAFE;"
                + "text-decoration:underline'>"
                + Html.escapeHtml(code)
                + "</section>」取件。</html>";
        Spanned message = Html.fromHtml(html, null, handler);
        view.setText(message);
    }
}
```

调用 `PickupMessage.show(textView, "4829")` 即可。示例用三参数重载兼容 API 17。API 24 及以上也可以使用 `Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY, null, handler)`。

### SpanTag 的行内样式

| 属性 | 示例值 | 效果 |
| --- | --- | --- |
| `color`, `text-color` | `#164E63`, `#369`, `red` | 文字颜色 |
| `background-color` | `#CFFAFE` | 文字背景色 |
| `text-decoration` | `underline`, `line-through`, `none` | 下划线、删除线或清除两者 |

v0.2.0 请使用平铺标签和有效不透明颜色。1.0.0 的旧版处理器已修复 `font-size` 和单独使用 `font-weight` 的问题。嵌套样式建议使用共享模板。

## 自定义标签

如果可以约定文案格式，可以只下发 `<pickup>4829</pickup>`，由客户端统一加粗取件码，省去每条通知里重复的 CSS。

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

在上面的 `show()` 中，把标签注册和 `html` 赋值替换为下面两行。

```java
handler.registerTag("pickup", new PickupTag(view.getContext()));
String html = "<html>请凭取件码「<pickup>" + Html.escapeHtml(code) + "</pickup>」取件。</html>";
```

## 可点击的内联图片

Library 提供 `ClickableImageTag`。把它注册到 `img`，用 `Html.ImageGetter` 返回本地资源或已缓存的 `Drawable`，通过 `action` 区分点击行为。下面的 `parcelDrawable` 和 `openParcelDetails` 由应用提供。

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

图片能解析且有 `action` 时才添加点击回调。找不到图片时显示 `alt`，没有 `alt` 时省略图片。应用负责加载图片和处理点击，库本身不负责下载或打开链接。

在 1.0.0 中，给 `ClickableImageTag` 处理的 `img` 加上 `align="center"`，图标就会以字体上升线和下降线的中点为中心。不同高度的图标也能对齐。省略该属性时沿用基线对齐。v0.2.0 下载版仅支持基线对齐。

<img src="docs/images/demo-inline-images.png" width="295" alt="Demo 点击内联图片后的回调结果">

[BaselineImageSpan](htmltag/src/main/java/com/apptest/htmltext/span/BaselineImageSpan.java) 也随 AAR 提供。它把绘制边界的底部贴到文字基线，保留文字下伸部分的行高。直接用于 `Spannable` 时，先给 Drawable 设置非空 bounds。可点击图片默认使用同一个 Span。

## 实现原理

1. Android 的 `Html.TagHandler` 回调能拿到 `XMLReader`，却没有直接提供标签属性。[HtmlTagHandler](htmltag/src/main/java/com/apptest/htmltext/HtmlTagHandler.java) 在遇到 `<html>` 时保存原有的 SAX `ContentHandler`，临时接收解析事件。
2. 遇到已注册的开始标签时，`startHandleTag` 会收到标签属性和共享的 `Editable`。[SpanTag](htmltag/src/main/java/com/apptest/htmltext/tags/SpanTag.java) 读取 `style` 并标记当前位置。随后 Android 继续向同一缓冲区追加文字。
3. 遇到结束标签时，`endHandleTag` 把临时标记替换为覆盖这段文字的 Span。最外层 `</html>` 闭合后恢复原处理器。

[掘金原文《Android 实现 HTML CSS 富文本解析引擎》](https://juejin.cn/post/7314233955371991075) 用 `SectionTag` 演示扩展方式。仓库中对应的示例类是 [SpanTag](htmltag/src/main/java/com/apptest/htmltext/tags/SpanTag.java)。

## 许可证

[MIT](LICENSE)
