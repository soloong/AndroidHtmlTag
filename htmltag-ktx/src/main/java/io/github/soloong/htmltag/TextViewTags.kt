package io.github.soloong.htmltag

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.text.method.LinkMovementMethod
import android.view.View
import android.widget.TextView
import io.github.soloong.htmltag.ktx.R
import kotlinx.coroutines.*

fun TextView.setHtmlTag(
    html: String,
    template: TagTemplate = TagTemplate(),
    mode: TagTemplate.Mode = TagTemplate.Mode.STRICT,
    components: TextViewRenderer.Components? = null,
    imageLoader: (suspend (String) -> Bitmap?)? = null,
    onAction: ((String) -> Unit)? = null
) = setHtmlTag(template.parse(html, mode), components, imageLoader, onAction)

/** Bind on the main thread. The loader runs on IO. Alt text stays visible until a bitmap arrives. */
fun TextView.setHtmlTag(
    document: TagTemplate.Document,
    components: TextViewRenderer.Components? = null,
    imageLoader: (suspend (String) -> Bitmap?)? = null,
    onAction: ((String) -> Unit)? = null
) {
    (getTag(R.id.htmltag_binding) as? Binding)?.dispose()
    val binding = Binding(this, document, components, imageLoader, onAction)
    setTag(R.id.htmltag_binding, binding)
    binding.bind()
}

private class Binding(
    val view: TextView,
    val document: TagTemplate.Document,
    val components: TextViewRenderer.Components?,
    val loader: (suspend (String) -> Bitmap?)?,
    val onAction: ((String) -> Unit)?
) : View.OnAttachStateChangeListener {
    private var job: Job? = null
    private val images = mutableMapOf<String, Bitmap?>()
    private var rendered: CharSequence? = null

    fun bind() {
        if (onAction != null) view.movementMethod = LinkMovementMethod.getInstance()
        render()
        if (loader != null) {
            view.addOnAttachStateChangeListener(this)
            if (view.windowToken != null) onViewAttachedToWindow(view)
        }
    }

    private fun resolve(src: String): Drawable? = images[src]?.let {
        BitmapDrawable(view.resources, it).apply {
            val size = view.textSize.toInt().coerceAtLeast(1)
            setBounds(0, 0, size, size)
        }
    }

    private fun render() {
        val listener = onAction?.let { TextViewRenderer.OnAction(it) }
        view.text = TextViewRenderer.render(document, listener, ::resolve, components, view.resources)
        rendered = view.text
    }

    override fun onViewAttachedToWindow(v: View) {
        val load = loader ?: return
        if (job?.isActive == true || view.text !== rendered) return
        job = CoroutineScope(Dispatchers.Main.immediate).launch {
            for (src in document.runs.mapNotNull { it.image }.distinct()) {
                if (images.containsKey(src)) continue
                val bitmap = try {
                    withContext(Dispatchers.IO) { load(src) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                if (view.text !== rendered || view.getTag(R.id.htmltag_binding) !== this@Binding) break
                images[src] = bitmap
                if (bitmap != null) render()
            }
        }
    }

    override fun onViewDetachedFromWindow(v: View) {
        job?.cancel()
        job = null
    }

    fun dispose() {
        job?.cancel()
        view.removeOnAttachStateChangeListener(this)
    }
}
