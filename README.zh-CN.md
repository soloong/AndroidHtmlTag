# AndroidHtmlTag

[English](README.md) · **简体中文**

AndroidHtmlTag 让你为 HTML 标签注册处理器，把标签属性转换成 Android 原生 Span。解析得到的 `Spanned` 可以直接交给 `TextView` 显示。

比如取件通知里只需要突出取件码。即使文案或取件码长度变了，标签仍然标明了要高亮的范围，客户端无需计算字符下标。

```html
<html>请凭取件码「<section style="color:#164E63;background-color:#CFFAFE;text-decoration:underline">4829</section>」取件。</html>
```

只有 **4829** 会显示为深青色文字，带浅青色背景和下划线。

**Android 4.2 / API 17 起** · [下载 AAR](https://github.com/soloong/AndroidHtmlTag/releases/latest)

适合用原生 TextView 展示订单状态、价格、验证码等模板文字。把变化的部分包在自定义标签里，标签处理器就能读到属性，并给这段文字添加样式。翻译调整了语序，也无需重新计算字符位置。

## 接入项目

可直接将 Release 的 AAR 放入应用的 `libs/`，并在应用依赖中添加 `implementation files("libs/androidhtmltag-v0.1.0.aar")`。

如果希望从源码接入，在已有 Android 工程的根目录下克隆这个库。模块最低支持 **API 17**。

```sh
git clone https://github.com/soloong/AndroidHtmlTag.git
```

在 `settings.gradle` 中引入模块，再给应用添加依赖。下面使用 Groovy 写法。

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

模块当前使用 SDK 29。如果构建工具要求声明 `namespace`，可使用清单中的 `com.apptest.cmcn.htmltext`。Java 类的包名是 `com.apptest.htmltext`。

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

## 实现原理

1. Android 的 `Html.TagHandler` 回调能拿到 `XMLReader`，却没有直接提供标签属性。[HtmlTagHandler](src/main/java/com/apptest/htmltext/HtmlTagHandler.java) 在遇到 `<html>` 时保存原有的 SAX `ContentHandler`，临时接收解析事件。
2. 遇到已注册的开始标签时，`startHandleTag` 会收到标签属性和共享的 `Editable`。[SpanTag](src/main/java/com/apptest/htmltext/tags/SpanTag.java) 读取 `style` 并标记当前位置。随后 Android 继续向同一缓冲区追加文字。
3. 遇到结束标签时，`endHandleTag` 把临时标记替换为覆盖这段文字的 Span。最外层 `</html>` 闭合后恢复原处理器。

[掘金原文《Android 实现 HTML CSS 富文本解析引擎》](https://juejin.cn/post/7314233955371991075) 用 `SectionTag` 演示扩展方式。仓库中对应的示例类是 [SpanTag](src/main/java/com/apptest/htmltext/tags/SpanTag.java)。

## 许可证

[MIT](LICENSE)
