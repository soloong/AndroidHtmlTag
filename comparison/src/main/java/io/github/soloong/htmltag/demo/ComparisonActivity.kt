package io.github.soloong.htmltag.demo

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.Canvas
import com.apptest.htmltext.span.CenteredImageSpan
import kotlinx.coroutines.delay
import io.github.soloong.htmltag.setHtmlTag
import io.github.soloong.htmltag.compose.InlineOptions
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
import io.github.soloong.htmltag.compose.HtmlTagText
import kotlin.math.roundToInt

private const val TEMPLATE = "<img src='box' align='center' alt='Parcel'/>  Order <b>#8042</b>  ·  " +
    "<status state='ready'><b>Ready</b></status><br/>" +
    "Pickup code  <badge background='#FFECB4' padding='6'><b>482 916</b></badge><br/>" +
    "<star rank='gold' alt='Gold'/>  <s>$29</s>   <span color='#00735E' size='20sp'><b>$19</b></span><br/>" +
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
            .registerInline("star")
            .register("action") { style, attrs ->
                style.action = attrs["id"]
                style.underline = true
                style.color = 0xFF2756C8.toInt()
            }
            .parse(TEMPLATE)

        val loader: suspend (String) -> Bitmap? = { src ->
            delay(900) // Simulate a slow cache without network access.
            if (src != "box") null else Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).also {
                getDrawable(R.drawable.box)!!.apply {
                    setBounds(0, 0, 96, 96)
                    draw(Canvas(it))
                }
            }
        }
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
                setHtmlTag(document, components = { run ->
                    if (run.component == "star" && run.attributes["rank"] == "gold") {
                        val size = textSize.roundToInt()
                        CenteredImageSpan(getDrawable(R.drawable.star)!!.apply {
                            setBounds(0, 0, size, size)
                        }, run.component)
                    } else null
                }, imageLoader = loader, onAction = onAction)
            }
        }, spaced(22))
        column.addView(card("Jetpack Compose") { onAction ->
            ComposeView(this).apply {
                setContent {
                    val options = InlineOptions(mapOf("star" to { run ->
                        InlineTextContent(Placeholder(18.sp, 18.sp, PlaceholderVerticalAlign.TextCenter)) {
                            Image(painterResource(R.drawable.star), run.attributes["rank"])
                        }
                    }), imageLoader = loader)
                    HtmlTagText(
                        document,
                        style = TextStyle(color = Color(ink), fontSize = 18.sp),
                        options = options,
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
