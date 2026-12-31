# Android 12 · API 31 measurements

[简体中文](benchmarks.zh-CN.md) · [Test code](../comparison/src/androidTest/java/io/github/soloong/htmltag/demo/TemplateChecks.kt) · [Log](benchmark-api31.txt)

One run on an arm64 Pixel 4 emulator, Android 12, debug comparison APK consuming the staged 1.0.0 libraries. Each case warms up for 200 iterations, then runs five batches of 1,000 operations. Times are the median batch time divided by 1,000. The simple message contains bold and italic text. The rich message contains a custom status, a badge and an action.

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

¹ Process-wide ART counter deltas over all five batches. Allocations are divided by 5,000 and rounded down. Background work and GC timing affect both counters. Zero is below the measurement resolution.

For this simple input Android's own TextView conversion was faster. The cache test repeatedly looks up one identical input in a 16-entry cache. It excludes rendering and does not predict a real feed's hit rate. The conversion rows exclude layout, drawing and image loading. Rounded Compose badges require the composable renderer.

## Scrolling

[ScrollActivity](../comparison/src/debug/java/io/github/soloong/htmltag/demo/ScrollActivity.kt) advances one 48 dp row per Choreographer callback across 1,000 rows with 32 distinct messages. With and without a 32-entry cache, RecyclerView and LazyColumn all reached row 159. After 40 warm-up callbacks, each recorded 120 intervals with p50 and p95 of 16.666 ms and no interval above 25 ms. This measures callback cadence rather than GPU presentation time. This run showed no measurable scrolling advantage.

## Reproduce on a dedicated emulator

```sh
./gradlew stageCentral
./gradlew -PuseStaging :comparison:assembleDebug :comparison:assembleDebugAndroidTest
adb install -r comparison/build/outputs/apk/debug/comparison-debug.apk
adb install -r comparison/build/outputs/apk/androidTest/debug/comparison-debug-androidTest.apk
adb shell am instrument -w io.github.soloong.htmltag.demo.test/io.github.soloong.htmltag.demo.TemplateChecks
```
