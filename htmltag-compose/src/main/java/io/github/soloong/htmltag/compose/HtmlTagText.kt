package io.github.soloong.htmltag.compose

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import io.github.soloong.htmltag.TagTemplate

fun TagTemplate.Document.toAnnotatedString(
    onAction: ((String) -> Unit)? = null
): AnnotatedString = buildAnnotatedString {
    for (run in runs) {
        val content = this@toAnnotatedString.text.substring(run.start, run.end)
        val source = run.image
        if (source == null) append(content) else appendInlineContent(source, content)
        addStyle(
            SpanStyle(
                color = run.color?.let { Color(it) } ?: Color.Unspecified,
                background = run.background?.let { Color(it) } ?: Color.Unspecified,
                fontWeight = if (run.bold) FontWeight.Bold else null,
                fontStyle = if (run.italic) FontStyle.Italic else null,
                textDecoration = if (run.underline) TextDecoration.Underline else null
            ), run.start, run.end
        )
        val id = run.action
        if (id != null && onAction != null) {
            addLink(LinkAnnotation.Clickable(id) { onAction(id) }, run.start, run.end)
        }
    }
}

@Composable
fun HtmlTagText(
    document: TagTemplate.Document,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    onAction: ((String) -> Unit)? = null
) {
    val current = rememberUpdatedState(onAction)
    val text = remember(document, onAction != null) {
        document.toAnnotatedString(if (onAction == null) null else { id -> current.value?.invoke(id) })
    }
    BasicText(text, modifier = modifier, style = style, inlineContent = inlineContent)
}
