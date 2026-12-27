# AndroidHtmlTag

[English](README.md) · **简体中文**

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
| 单图点击、双图点击、缺失图片 | 图片跟随文字基线，各自触发对应回调；缺图时显示替代文字 |
| 原生 HTML 混排、用户文本转义 | 粗体、斜体和换行可以和自定义样式一起显示；转义后的文本原样显示 |

可直接在 Android 设备上安装 [Demo APK](https://github.com/soloong/AndroidHtmlTag/releases/download/v0.2.0/androidhtmltag-demo-v0.2.0.apk) 体验示例。从源码构建时，用 Android Studio 打开**仓库根目录**，配置 JDK 17 和 Android SDK Platform 35，选择 `demo` 在 API 17 以上的设备或模拟器运行。也可以用命令行构建：

```sh
./gradlew :htmltag:assembleRelease :demo:assembleDebug
adb install -r demo/build/outputs/apk/debug/demo-debug.apk
```

Android Library 位于 [`htmltag/`](htmltag/)，产物是 `htmltag/build/outputs/aar/htmltag-release.aar`。示例应用在 [`demo/`](demo/)。连接测试设备或模拟器后，可以运行 `./gradlew :demo:connectedDebugAndroidTest` 核对示例及 Span 范围。

## 接入项目

下载 [`androidhtmltag-v0.2.0.aar`](https://github.com/soloong/AndroidHtmlTag/releases/download/v0.2.0/androidhtmltag-v0.2.0.aar)，放入应用模块的 `libs/` 目录：

```groovy
dependencies {
    implementation files('libs/androidhtmltag-v0.2.0.aar')
}
```

此版本已包含 `ClickableImageTag` 和 `BaselineImageSpan`。使用本地构建的 AAR 时，将依赖中的文件名改成 `htmltag-release.aar`。

从源码接入时，在应用工程的 `settings.gradle` 中将模块目录指向此仓库的 `htmltag/`，然后添加 `implementation project(':htmltag')`。库最低支持 **API 17**，Android namespace 为 `com.apptest.cmcn.htmltext`，Java API 包名仍为 `com.apptest.htmltext`。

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

建议使用平铺标签和有效的不透明颜色值。当前实现中 `font-size` 不生效，单独设置 `font-weight` 可能抛出异常。请避免依赖嵌套样式或未注册标签的自动处理。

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
        "<html>Delivery <img src='parcel' alt='Parcel' action='open-parcel'></html>",
        null, handler));
textView.setMovementMethod(LinkMovementMethod.getInstance());
```

图片能解析且有 `action` 时才添加点击回调。找不到图片时显示 `alt`，没有 `alt` 时省略图片。应用负责加载图片和处理点击，库本身不负责下载或打开链接。

<img src="docs/images/demo-inline-images.png" width="295" alt="Demo 点击内联图片后的回调结果">

[BaselineImageSpan](htmltag/src/main/java/com/apptest/htmltext/span/BaselineImageSpan.java) 也随 AAR 提供。它把绘制边界的底部贴到文字基线，保留文字下伸部分的行高。直接用于 `Spannable` 时，先给 Drawable 设置非空 bounds。可点击图片默认使用同一个 Span。

## 实现原理

1. Android 的 `Html.TagHandler` 回调能拿到 `XMLReader`，却没有直接提供标签属性。[HtmlTagHandler](htmltag/src/main/java/com/apptest/htmltext/HtmlTagHandler.java) 在遇到 `<html>` 时保存原有的 SAX `ContentHandler`，临时接收解析事件。
2. 遇到已注册的开始标签时，`startHandleTag` 会收到标签属性和共享的 `Editable`。[SpanTag](htmltag/src/main/java/com/apptest/htmltext/tags/SpanTag.java) 读取 `style` 并标记当前位置。随后 Android 继续向同一缓冲区追加文字。
3. 遇到结束标签时，`endHandleTag` 把临时标记替换为覆盖这段文字的 Span。最外层 `</html>` 闭合后恢复原处理器。

[掘金原文《Android 实现 HTML CSS 富文本解析引擎》](https://juejin.cn/post/7314233955371991075) 用 `SectionTag` 演示扩展方式。仓库中对应的示例类是 [SpanTag](htmltag/src/main/java/com/apptest/htmltext/tags/SpanTag.java)。

## 许可证

[MIT](LICENSE)
