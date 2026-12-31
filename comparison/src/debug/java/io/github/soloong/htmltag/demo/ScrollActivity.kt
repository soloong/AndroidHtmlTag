package io.github.soloong.htmltag.demo

import android.os.Bundle
import android.view.Choreographer
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.github.soloong.htmltag.TagTemplate
import io.github.soloong.htmltag.TextViewRenderer
import io.github.soloong.htmltag.compose.HtmlTagText
import java.util.concurrent.CountDownLatch
import kotlin.math.roundToInt

/** Identical 1,000-row data set and fixed scroll distances for both debug renderers. */
class ScrollActivity : ComponentActivity() {
    val finished = CountDownLatch(1)
    val intervals = LongArray(120)
    var reached = 0
    private val parser = TagTemplate()
    private fun row(index: Int) = parser.parse("Order <b>#${index % 32}</b> · <i>Ready</i>")

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        parser.cacheSize(if (intent.getBooleanExtra("cache", false)) 32 else 0)
        val distance = (resources.displayMetrics.density * 48).roundToInt()
        if (intent.getBooleanExtra("compose", false)) {
            val list = LazyListState()
            val view = ComposeView(this)
            view.setContent {
                LazyColumn(state = list) {
                    items(1000) { i ->
                        val doc = androidx.compose.runtime.remember(i) { row(i) }
                        HtmlTagText(doc, Modifier.height(48.dp), TextStyle(fontSize = 16.sp))
                    }
                }
            }
            setContentView(view)
            measure { list.dispatchRawDelta(distance.toFloat()); list.firstVisibleItemIndex }
        } else {
            val list = RecyclerView(this)
            val manager = LinearLayoutManager(this)
            list.layoutManager = manager
            list.adapter = object : RecyclerView.Adapter<Holder>() {
                override fun getItemCount() = 1000
                override fun onCreateViewHolder(parent: ViewGroup, type: Int) =
                    Holder(TextView(parent.context).apply {
                        textSize = 16f
                        layoutParams = RecyclerView.LayoutParams(-1, distance)
                    })
                override fun onBindViewHolder(holder: Holder, index: Int) {
                    holder.label.text = TextViewRenderer.render(row(index), null)
                }
            }
            setContentView(list)
            measure { list.scrollBy(0, distance); manager.findFirstVisibleItemPosition() }
        }
    }

    private class Holder(val label: TextView) : RecyclerView.ViewHolder(label)

    private fun measure(step: () -> Int) {
        val choreographer = Choreographer.getInstance()
        choreographer.postFrameCallback(object : Choreographer.FrameCallback {
            var index = -40
            var last = 0L
            override fun doFrame(now: Long) {
                if (isFinishing || isDestroyed) return
                if (index >= 0) intervals[index] = now - last
                last = now
                reached = step()
                index++
                if (index < intervals.size) choreographer.postFrameCallback(this)
                else finished.countDown()
            }
        })
    }
}
