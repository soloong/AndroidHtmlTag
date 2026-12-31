# 共享模板接入指南

[English](guide.md) · [接入步骤](../README.zh-CN.md) · [ComparisonActivity](../comparison/src/main/java/io/github/soloong/htmltag/demo/ComparisonActivity.kt)

四个模块的 group 都是 `io.github.soloong`，可按需选用。

| 模块 | 运行环境 | 入口 |
|---|---|---|
| htmltag-core | Java 8 | TagTemplate、Document、Run |
| htmltag | Android API 17 起 | TextViewRenderer.render、旧版 HtmlTagHandler |
| htmltag-ktx | Android API 17 起 | TextView.setHtmlTag，自动引入 htmltag |
| htmltag-compose | Android API 21 起 | HtmlTagText、Document.toAnnotatedString |

## 只解析一次

每套业务规则创建一个解析器。文档由互不重叠的 UTF-16 区间组成，解析后不可变。子节点继承父节点的样式副本。注册自定义空标签后，每次出现的属性和替代文字都会保留。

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

## 自定义行内组件和异步图片

示例中的 `makeStarSpan` 由应用提供，每次返回新的 ReplacementSpan。`makeStarContent` 返回带尺寸占位符的 InlineTextContent。应用自行实现 `loadParcelBitmap` 和 `openOrder`。可运行的对照示例使用本地资源。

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

加载器在 Dispatchers.IO 中运行，建议复用同一实例并支持取消。库本身不发起网络请求。加载中和失败时显示 alt，异步图片默认占用一个基础字号大小的正方形。同一次绑定中相同来源共用一次请求。TextView 重新绑定或离开窗口时取消任务，Compose 离开组合时取消加载。组件工厂按每次出现的位置分别调用，自定义占位符自行指定对齐方式。建议提供非空、本地化的 alt。

Java 可调用 `TextViewRenderer.render(document, listener, images, components, textView.getResources())`。点击需设置 `LinkMovementMethod.getInstance()`，同步图片需指定非空边界。Compose 原有的 inlineContent 映射按图片来源索引。单独使用 `toAnnotatedString()` 时，徽章呈矩形底色，行内组件保留替代文本。完整效果请用 HtmlTagText。

## 标签速查

| 标签 | 行为 |
|---|---|
| b、strong、i、em、u、s、del | 加粗、斜体、下划线、删除线 |
| br/ | 显式换行 |
| span | color、background 接受 #RRGGBB 或 #AARRGGBB，size 支持 sp 或 em |
| badge | 单行短标签，radius 和水平 padding 按 dp 计算，支持 span 的属性 |
| action | 将 id 交给应用回调 |
| img/ | src、alt、可选 action 和 align="center"，默认基线对齐 |
| 已注册的自定义空标签 | 保留属性、alt 和可选 action，由应用提供内容 |

徽章应保持简短且样式统一，每段样式独立布局。两端各自使用原生字体度量。应用需校验动作 ID 和图片来源，动态文本应先转义。未知标签保留子内容。模板不执行脚本，不解析 CSS。

## 容错和缓存

默认 `parse(html)` 严格解析区分大小写的 XML 片段，属性需加引号。`parse(html, TagTemplate.Mode.LENIENT)` 可修复裸 &、&amp;nbsp;、未闭合的 br 和 img、文末缺失的结束标签。无法修复时整段显示为无点击行为的原文。严格模式语法异常抛出 IllegalArgumentException。两种模式都限制输入长度为 65,536 个 UTF-16 单元、嵌套 64 层、最多 4,096 个输出区间。超限与自定义规则抛出的异常会继续传递给调用者。

默认关闭缓存。`cacheSize(32)` 启用按最近访问顺序淘汰的缓存，最多 256 项。超过 8,192 个单元的输入不缓存。不同模式不会错误复用文档，注册规则时自动清空。规则应无副作用，主题或语言变化后应清理缓存或更换解析器。Compose 根据解析器实例、模式和输入记忆结果，配置改变后请传入新解析器或文档。长模板建议在后台解析。[查看实测](benchmarks.zh-CN.md)。
