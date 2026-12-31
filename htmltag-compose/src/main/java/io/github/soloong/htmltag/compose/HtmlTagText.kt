package io.github.soloong.htmltag.compose

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.*
import io.github.soloong.htmltag.TagTemplate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A factory is called once per occurrence, so repeated components can use different attributes. */
class InlineOptions(
    val components: Map<String, (TagTemplate.Run) -> InlineTextContent> = emptyMap(),
    val imageLoader: (suspend (String) -> Bitmap?)? = null,
    val images: Map<String, InlineTextContent> = emptyMap()
)

private fun TagTemplate.Run.style() = SpanStyle(
    color = color?.let { Color(it) } ?: Color.Unspecified,
    background = background?.let { Color(it) } ?: Color.Unspecified,
    fontSize = when {
        sizeSp > 0 -> (sizeSp * scale).sp
        scale != 1f -> scale.em
        else -> TextUnit.Unspecified
    },
    fontWeight = if (bold) FontWeight.Bold else null,
    fontStyle = if (italic) FontStyle.Italic else null,
    textDecoration = when {
        strike && underline -> TextDecoration.combine(listOf(TextDecoration.LineThrough, TextDecoration.Underline))
        strike -> TextDecoration.LineThrough
        underline -> TextDecoration.Underline
        else -> null
    }
)

fun TagTemplate.Document.toAnnotatedString(
    onAction: ((String) -> Unit)? = null
): AnnotatedString = annotate(emptySet(), onAction)

private fun TagTemplate.Document.annotate(
    slots: Set<Int>, onAction: ((String) -> Unit)?
): AnnotatedString = buildAnnotatedString {
    for (run in runs) {
        val content = this@annotate.text.substring(run.start, run.end)
        val slot = run.start in slots
        val source = if (slot) "htmltag:${run.start}" else run.image
        if (source == null) append(content) else appendInlineContent(source, content)
        if (!slot) addStyle(run.style(), run.start, run.end)
        val id = run.action
        if (id != null && onAction != null) {
            addLink(LinkAnnotation.Clickable(id) { onAction(id) }, run.start, run.end)
        }
    }
}

@Composable
fun HtmlTagText(
    html: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    template: TagTemplate = remember { TagTemplate() },
    mode: TagTemplate.Mode = TagTemplate.Mode.STRICT,
    options: InlineOptions = remember { InlineOptions() },
    onAction: ((String) -> Unit)? = null
) {
    val doc = remember(template, html, mode) { template.parse(html, mode) }
    HtmlTagText(doc, options, modifier, style, onAction)
}

@Composable
fun HtmlTagText(
    document: TagTemplate.Document,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    onAction: ((String) -> Unit)? = null
) {
    val options = remember(inlineContent) { InlineOptions(images = inlineContent) }
    HtmlTagText(document, options, modifier, style, onAction)
}

@Composable
fun HtmlTagText(
    document: TagTemplate.Document,
    options: InlineOptions,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    onAction: ((String) -> Unit)? = null
) {
    val current = rememberUpdatedState(onAction)
    val content = options.images.toMutableMap()
    val slots = mutableSetOf<Int>()
    val loader = options.imageLoader
    val loaded = mutableMapOf<String, Bitmap?>()
    for (run in document.runs) {
        val src = run.image
        val component = run.component
        val inline = when {
            component != null -> options.components[component]?.invoke(run)
            src != null && src in options.images -> null
            src != null && loader != null -> {
                if (src !in loaded) loaded[src] = key(src, loader) { loadBitmap(src, loader) }
                loaded[src]?.let { bitmap ->
                    val align = if (run.centered) PlaceholderVerticalAlign.TextCenter
                        else PlaceholderVerticalAlign.AboveBaseline
                    InlineTextContent(Placeholder(1.em, 1.em, align)) { alt ->
                        Image(bitmap.asImageBitmap(), alt, Modifier.fillMaxSize())
                    }
                }
            }
            src == null && run.background != null && (run.radiusDp > 0 || run.paddingDp > 0) ->
                badge(document.text.substring(run.start, run.end), run, style)
            else -> null
        }
        if (inline != null) {
            slots.add(run.start)
            content["htmltag:${run.start}"] = inline
        }
    }
    val text = remember(document, slots, onAction != null) {
        document.annotate(slots, if (onAction == null) null else { id -> current.value?.invoke(id) })
    }
    BasicText(text, modifier = modifier, style = style, inlineContent = content)
}

@Composable
private fun loadBitmap(src: String, loader: suspend (String) -> Bitmap?): Bitmap? {
    var bitmap by remember(src, loader) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(src, loader) {
        bitmap = try {
            withContext(Dispatchers.IO) { loader(src) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
    return bitmap
}

@Composable
private fun badge(label: String, run: TagTemplate.Run, base: TextStyle): InlineTextContent {
    val span = run.style()
    val size = if (span.fontSize.isEm) {
        (if (base.fontSize.isSp) base.fontSize.value else 14f).times(run.scale).sp
    } else span.fontSize
    val style = base.merge(span.copy(background = Color.Unspecified, fontSize = size))
    val measured = rememberTextMeasurer().measure(label, style, maxLines = 1).size
    val placeholder = with(LocalDensity.current) {
        Placeholder((measured.width + 2 * run.paddingDp.dp.toPx() + 1).toSp(),
            measured.height.toFloat().toSp(), PlaceholderVerticalAlign.TextCenter)
    }
    return InlineTextContent(placeholder) {
        Box(Modifier.fillMaxSize().background(Color(run.background), RoundedCornerShape(run.radiusDp.dp)),
            contentAlignment = Alignment.Center) {
            BasicText(label, style = style, maxLines = 1, softWrap = false)
        }
    }
}
