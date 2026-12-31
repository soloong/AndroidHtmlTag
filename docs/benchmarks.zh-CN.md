# Android 12 · API 31 实测

[English](benchmarks.md) · [测试代码](../comparison/src/androidTest/java/io/github/soloong/htmltag/demo/TemplateChecks.kt) · [Log](benchmark-api31.txt)

在 arm64 Pixel 4 模拟器上运行一次，使用依赖 1.0.0 本地发布产物的 Debug 对照应用。每项预热 200 次，再跑 5 组，每组 1,000 次。取每组总时间的中位数除以 1,000。简单模板包含加粗和斜体，业务模板包含自定义状态、徽章和点击动作。

| Case | µs/op | B/op¹ | GC¹ |
|---|---:|---:|---:|
| Simple · Android Html.fromHtml | 21.141 | 28,432 | 2 |
| Simple · Compose AnnotatedString.fromHtml | 32.575 | 29,881 | 5 |
| Simple · parse + TextViewRenderer | 38.347 | 10,534 | 8 |
| Simple · parse + toAnnotatedString | 20.458 | 11,442 | 11 |
| Rich · parse | 27.405 | 10,974 | 12 |
| Rich · warm cache hit | 0.129 | 0 | 0 |
| Rich · document → Spanned | 1.307 | 317 | 0 |
| Rich · document → AnnotatedString | 4.595 | 1,540 | 2 |

¹ 分配量和 GC 次数取自 5 组测试期间 ART 进程级计数器的增量。分配字节数除以 5,000 后向下取整，零表示低于测量精度。后台任务和 GC 触发时机会影响结果。

这条简单文案用系统 TextView 转换更快。缓存项只测在 16 项缓存中反复读取同一份模板，不包含渲染，也无法预测真实列表的命中率。转换项不包含排版、绘制和加载图片。Compose 圆角徽章需要使用完整组件渲染。

## 列表滚动

[ScrollActivity](../comparison/src/debug/java/io/github/soloong/htmltag/demo/ScrollActivity.kt) 使用 1,000 行数据、32 种文案，每个 Choreographer 回调滚动一行 48 dp。RecyclerView 和 LazyColumn 各自关闭缓存和开启 32 项缓存，四组都滚动到第 159 行。每组预热 40 帧，再统计 120 个回调间隔，p50 和 p95 均为 16.666 毫秒，均无超过 25 毫秒的间隔。这个指标反映回调节奏，不代表 GPU 实际呈现时间。本次未测出滚动流畅度差异。

## 在专用模拟器上复现

```sh
./gradlew stageCentral
./gradlew -PuseStaging :comparison:assembleDebug :comparison:assembleDebugAndroidTest
adb install -r comparison/build/outputs/apk/debug/comparison-debug.apk
adb install -r comparison/build/outputs/apk/androidTest/debug/comparison-debug-androidTest.apk
adb shell am instrument -w io.github.soloong.htmltag.demo.test/io.github.soloong.htmltag.demo.TemplateChecks
```
