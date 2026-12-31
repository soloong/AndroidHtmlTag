package io.github.soloong.htmltag.demo

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.text.Html
import android.text.Spanned
import android.text.style.ImageSpan
import android.text.style.StrikethroughSpan
import android.widget.TextView
import android.widget.LinearLayout
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import io.github.soloong.htmltag.TagTemplate
import io.github.soloong.htmltag.TextViewRenderer
import io.github.soloong.htmltag.setHtmlTag
import io.github.soloong.htmltag.compose.toAnnotatedString
import kotlinx.coroutines.delay
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** On-device regression checks and a repeatable microbenchmark. No network input. */
class TemplateChecks : Instrumentation() {
    @Volatile private var sink: Any? = null
    private val report = StringBuilder()

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        var result = Activity.RESULT_OK
        try {
            verify()
            benchmark()
            for (compose in listOf(false, true)) for (cache in listOf(false, true)) {
                val screen = startActivitySync(Intent(targetContext, ScrollActivity::class.java)
                    .putExtra("compose", compose).putExtra("cache", cache)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as ScrollActivity
                try {
                    check(screen.finished.await(30, TimeUnit.SECONDS))
                    check(screen.reached >= 150) { "Scroll stopped at ${screen.reached}" }
                    val times = screen.intervals.sorted()
                    report.appendLine("compose=$compose cache=$cache row=${screen.reached} p50us=${times[59]/1000} p95us=${times[113]/1000} over25ms=${times.count { it > 25_000_000 }}")
                } finally {
                    runOnMainSync { screen.finish() }
                }
            }
            report.appendLine("PASS on API ${Build.VERSION.SDK_INT}")
        } catch (failure: Throwable) {
            result = Activity.RESULT_CANCELED
            report.appendLine(failure.stackTraceToString())
        }
        finish(result, Bundle().apply { putString("stream", "\n$report") })
    }

    private fun verify() {
        val doc = TagTemplate().parse("<s>Old</s><span size='20sp'>新</span><badge>VIP</badge>")
        val tv = TextViewRenderer.render(doc, null)
        val compose = doc.toAnnotatedString()
        check(tv.toString() == compose.text && compose.text == "Old新VIP")
        check(tv.getSpans(0, 3, StrikethroughSpan::class.java).size == 1)
        check(compose.spanStyles.first().item.textDecoration != null)
        val activity = startActivitySync(Intent(targetContext, ComparisonActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        val started = CountDownLatch(1)
        val view = TextView(activity)
        val success = TextView(activity)
        val failed = TextView(activity)
        val image = "<img src='box' alt='loading'/>"
        try {
            runOnMainSync {
                activity.addContentView(LinearLayout(activity).apply {
                    addView(view)
                    addView(success)
                    addView(failed)
                }, LinearLayout.LayoutParams(1, 1))
                view.setHtmlTag(image, imageLoader = {
                    started.countDown()
                    delay(300)
                    Bitmap.createBitmap(5, 5, Bitmap.Config.ARGB_8888)
                })
                success.setHtmlTag(image, imageLoader = {
                    Bitmap.createBitmap(5, 5, Bitmap.Config.ARGB_8888)
                })
                failed.setHtmlTag(image, imageLoader = { error("unavailable") })
            }
            check(started.await(3, TimeUnit.SECONDS))
            runOnMainSync { view.setHtmlTag("reused") }
            Thread.sleep(650)
            var valid = false
            runOnMainSync {
                val text = success.text as? Spanned
                valid = view.text.toString() == "reused" && failed.text.toString() == "loading" &&
                    text?.getSpans(0, text.length, ImageSpan::class.java)?.size == 1
            }
            check(valid) { "Async image, fallback or recycled view failed" }
        } finally {
            runOnMainSync { activity.finish() }
        }
        report.appendLine("PASS styles, async load, failed load and recycled TextView")
    }

    @Suppress("DEPRECATION")
    private fun benchmark() {
        val simple = "Order <b>8042</b> · <i>Ready</i>"
        val rich = "<status state='ok'>Ready</status> <badge>482 916</badge> <action id='view'>Details</action>"
        val parser = TagTemplate().register("status") { style, _ -> style.bold = true }
        val cached = TagTemplate().register("status") { style, _ -> style.bold = true }.cacheSize(16)
        val doc = cached.parse(rich)
        check(cached.parse(rich) === doc)
        val cases = linkedMapOf<String, () -> Any>(
            "simple-android" to { Html.fromHtml(simple) },
            "simple-compose" to { AnnotatedString.fromHtml(simple) },
            "simple-view" to { TextViewRenderer.render(parser.parse(simple), null) },
            "simple-annotated" to { parser.parse(simple).toAnnotatedString() },
            "rich-parse" to { parser.parse(rich) },
            "rich-cache" to { cached.parse(rich) },
            "rich-view" to { TextViewRenderer.render(doc) {} },
            "rich-annotated" to { doc.toAnnotatedString {} }
        )
        fun stat(key: String) = if (Build.VERSION.SDK_INT >= 23)
            Debug.getRuntimeStat("art.gc.$key")?.toLongOrNull() ?: 0L else 0L
        for ((name, task) in cases) {
            repeat(200) { sink = task() }
            val gc = stat("gc-count")
            val bytes = stat("bytes-allocated")
            val times = LongArray(5) {
                val start = System.nanoTime()
                repeat(1000) { sink = task() }
                System.nanoTime() - start
            }
            val allocation = stat("bytes-allocated") - bytes
            report.appendLine("$name medianNsPerOp=${times.sorted()[2] / 1000} bytesPerOp=${allocation / 5000} gc=${stat("gc-count") - gc}")
        }
    }
}
