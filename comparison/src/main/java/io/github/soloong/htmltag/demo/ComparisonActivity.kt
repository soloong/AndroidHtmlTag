package io.github.soloong.htmltag.demo

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.method.LinkMovementMethod
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.github.soloong.htmltag.TagTemplate
import io.github.soloong.htmltag.TextViewRenderer
import io.github.soloong.htmltag.compose.HtmlTagText
import kotlin.math.roundToInt

private const val TEMPLATE = "<img src='box' alt='Parcel'/>  Order <b>#8042</b>  ·  " +
    "<status state='ready'><b>Ready</b></status><br/>" +
    "Pickup code  <code> 482 916 </code><br/>" +
    "<action id='directions'>Get directions</action>     <action id='details'>View order</action>"

class ComparisonActivity : ComponentActivity() {
    private val ink = 0xFF172844.toInt()
    private val teal = 0xFF00735E.toInt()
    private val muted = 0xFF586980.toInt()
    private val Int.dp get() = (this * resources.displayMetrics.density).roundToInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val document = TagTemplate()
            .register("status") { style, attrs ->
                style.color = if (attrs["state"] == "ready") teal else muted
            }
            .register("code") { style, _ ->
                style.bold = true
                style.background = 0xFFFFE7A8.toInt()
            }
            .register("action") { style, attrs ->
                style.action = attrs["id"]
                style.underline = true
                style.color = 0xFF2756C8.toInt()
            }
            .parse(TEMPLATE)

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dp, 28.dp, 20.dp, 20.dp)
            addView(label("ANDROID HTML TAG", 12, teal, true))
            addView(label("One template, two views", 25, ink, true), spaced(6))
            addView(label("Tap either link to compare the action IDs.", 14, muted), spaced(6))
        }
        column.addView(card("TextView") { onAction ->
            TextView(this).apply {
                textSize = 18f
                setTextColor(ink)
                includeFontPadding = false
                movementMethod = LinkMovementMethod.getInstance()
                text = TextViewRenderer.render(document, { onAction(it) }) { src ->
                    val size = textSize.roundToInt()
                    if (src == "box") getDrawable(R.drawable.box)?.apply {
                        setBounds(0, 0, size, size)
                    } else null
                }
            }
        }, spaced(22))
        column.addView(card("Jetpack Compose") { onAction ->
            ComposeView(this).apply {
                setContent {
                    val box = InlineTextContent(
                        Placeholder(18.sp, 18.sp, PlaceholderVerticalAlign.AboveBaseline)
                    ) { alt -> Image(painterResource(R.drawable.box), alt) }
                    HtmlTagText(
                        document,
                        style = TextStyle(color = Color(ink), fontSize = 18.sp),
                        inlineContent = mapOf("box" to box),
                        onAction = onAction
                    )
                }
            }
        }, spaced(16))
        column.addView(label("SHARED TEMPLATE", 12, muted, true), spaced(24))
        column.addView(label(TEMPLATE.replace("<br/>", "<br/>\n"), 13, ink).apply { typeface = Typeface.MONOSPACE }, spaced(8))
        val scroll = ScrollView(this).apply {
            setBackgroundColor(0xFFF2F5FA.toInt())
            addView(column)
        }
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        setContentView(scroll)
    }

    private fun card(title: String, render: ((String) -> Unit) -> View): LinearLayout {
        val result = label("Waiting for a tap", 13, muted)
        var count = 0
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18.dp, 16.dp, 18.dp, 16.dp)
            background = GradientDrawable().apply {
                cornerRadius = 16.dp.toFloat()
                setColor(android.graphics.Color.WHITE)
            }
            addView(label(title, 14, muted, true))
            addView(render { id ->
                count++
                result.text = "$title  ·  $id  ·  $count"
                result.setTextColor(teal)
            }, spaced(12))
            addView(result, spaced(12))
        }
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun spaced(top: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = top.dp }
}
