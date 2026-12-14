package com.tes.app.designsystem.components

import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.tes.app.core.domain.model.CitationDto
import com.tes.app.core.domain.model.ContrastNote
import com.tes.app.core.domain.model.SearchLinkDto
import com.tes.app.core.media.ResolvedVisual
import com.tes.app.core.media.diagram_renderer.MermaidHtmlBuilder
import com.tes.app.designsystem.theme.TesDesign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    val tokens = TesDesign.tokens
    Text(
        text = text.uppercase(),
        style = tokens.typography.sectionLabel,
        color = tokens.colors.mutedText,
        modifier = modifier
    )
}

@Composable
fun MetaBadge(text: String, modifier: Modifier = Modifier) {
    val tokens = TesDesign.tokens
    Surface(
        color = tokens.colors.surfaceVariant,
        shape = tokens.shapes.chip,
        border = BorderStroke(1.dp, tokens.colors.border),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = tokens.typography.monoMeta,
            color = tokens.colors.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun VisualBlock(
    visual: ResolvedVisual,
    onRequestWikiDownload: () -> Unit,
    onDiscardWikiImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = TesDesign.tokens

    when (visual) {
        is ResolvedVisual.None -> Unit

        is ResolvedVisual.MermaidDiagram -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(tokens.shapes.block)
                    .background(tokens.colors.surface)
                    .border(1.dp, tokens.colors.border, tokens.shapes.block)
                    .padding(tokens.spacing.sm)
            ) {
                MermaidDiagramWebView(
                    mermaidCode = visual.mermaidCode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp, max = 360.dp)
                )
                if (!visual.caption.isNullOrBlank()) {
                    Spacer(Modifier.height(tokens.spacing.xs))
                    Text(
                        text = visual.caption,
                        style = tokens.typography.caption,
                        color = tokens.colors.mutedText,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        is ResolvedVisual.LocalImage -> {
            val bitmap by produceState<ImageBitmap?>(initialValue = null, visual.file.absolutePath) {
                value = loadDownsampledBitmapSafe(visual.file, maxDimensionPx = 1080)
            }
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(tokens.shapes.block)
                    .background(tokens.colors.surface)
                    .border(1.dp, tokens.colors.border, tokens.shapes.block)
                    .padding(tokens.spacing.sm)
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!,
                        contentDescription = visual.caption ?: "Visual del concepto",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 280.dp)
                            .clip(tokens.shapes.chip)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cargando imagen local...",
                            style = tokens.typography.caption,
                            color = tokens.colors.mutedText
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = tokens.spacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = visual.caption ?: if (visual.isFromWikiCache) {
                            "Imagen en cache (Wikimedia Commons)"
                        } else {
                            "Imagen local"
                        },
                        style = tokens.typography.caption,
                        color = tokens.colors.mutedText,
                        modifier = Modifier.weight(1f)
                    )
                    if (visual.isFromWikiCache) {
                        TextButton(onClick = onDiscardWikiImage) {
                            Text(
                                text = "Quitar",
                                style = tokens.typography.caption,
                                color = tokens.colors.warning
                            )
                        }
                    }
                }
            }
        }

        is ResolvedVisual.WikimediaAvailableOnDemand -> {
            Surface(
                color = tokens.colors.surfaceVariant,
                shape = tokens.shapes.block,
                border = BorderStroke(1.dp, tokens.colors.border),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(tokens.spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Imagen de referencia disponible",
                            style = tokens.typography.body.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.colors.onSurface
                        )
                        Text(
                            text = visual.caption ?: visual.query,
                            style = tokens.typography.caption,
                            color = tokens.colors.mutedText
                        )
                    }
                    OutlinedButton(onClick = onRequestWikiDownload) {
                        Text("Descargar")
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MermaidDiagramWebView(
    mermaidCode: String,
    modifier: Modifier = Modifier
) {
    val palette = TesDesign.tokens.toDiagramPalette()
    val html = remember(mermaidCode, palette) {
        MermaidHtmlBuilder.buildOfflineHtml(mermaidCode, palette)
    }

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                settings.javaScriptEnabled = true
                settings.allowFileAccess = true
                settings.allowContentAccess = false
                settings.builtInZoomControls = false
                settings.displayZoomControls = false
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
        },
        update = { webView ->
            if (webView.tag != html) {
                webView.tag = html
                webView.loadDataWithBaseURL(
                    "file:///android_asset/",
                    html,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.loadUrl("about:blank")
            webView.clearHistory()
            webView.destroy()
        }
    )
}

@Composable
fun ContrastAlertBox(
    notes: List<ContrastNote>,
    modifier: Modifier = Modifier
) {
    if (notes.isEmpty()) return
    val tokens = TesDesign.tokens

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(tokens.shapes.block)
            .background(tokens.colors.accentContrastBg)
            .border(1.dp, tokens.colors.accentContrastBorder, tokens.shapes.block)
            .padding(tokens.spacing.md),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
    ) {
        Text(
            text = "NO CONFUNDIR CON",
            style = tokens.typography.sectionLabel,
            color = tokens.colors.accentContrastText
        )
        notes.forEach { item ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.term,
                    style = tokens.typography.body.copy(fontWeight = FontWeight.Bold),
                    color = tokens.colors.accentContrastText
                )
                Text(
                    text = item.difference,
                    style = tokens.typography.body,
                    color = tokens.colors.onSurface
                )
            }
        }
    }
}

@Composable
fun CitationsBlock(
    citations: List<CitationDto>,
    modifier: Modifier = Modifier
) {
    if (citations.isEmpty()) return
    val tokens = TesDesign.tokens

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
    ) {
        SectionHeading("Fuentes y citas")
        citations.forEach { citation ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(tokens.shapes.block)
                    .background(tokens.colors.citationBg)
                    .border(1.dp, tokens.colors.border, tokens.shapes.block)
                    .padding(tokens.spacing.md),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val referenceLine = buildString {
                    citation.author?.let { append(it) }
                    citation.year?.let {
                        if (isNotEmpty()) append(" ($it)") else append("$it")
                    }
                    citation.work?.let {
                        if (isNotEmpty()) append(". ")
                        append(it)
                    }
                    citation.locator?.let {
                        if (isNotEmpty()) append(" - ")
                        append(it)
                    }
                }.ifBlank { "Referencia de clase sin metadatos bibliograficos" }

                Text(
                    text = referenceLine,
                    style = tokens.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.colors.onSurface
                )
                if (!citation.quote.isNullOrBlank()) {
                    Text(
                        text = "\"${citation.quote}\"",
                        style = tokens.typography.body.copy(fontStyle = FontStyle.Italic),
                        color = tokens.colors.mutedText
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchLinksBlock(
    links: List<SearchLinkDto>,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (links.isEmpty()) return
    val tokens = TesDesign.tokens

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
    ) {
        SectionHeading("Profundizar en")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
        ) {
            links.forEach { link ->
                Surface(
                    color = tokens.colors.surface,
                    shape = tokens.shapes.chip,
                    border = BorderStroke(1.dp, tokens.colors.primary),
                    modifier = Modifier.clickable {
                        onOpenUrl(link.engine.buildSearchUrl(link.query))
                    }
                ) {
                    Text(
                        text = link.label,
                        style = tokens.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.colors.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelatedConceptsBlock(
    relatedIds: List<String>,
    resolvedTitles: Map<String, String>,
    onSelectConcept: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (relatedIds.isEmpty()) return
    val tokens = TesDesign.tokens

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
    ) {
        SectionHeading("Conceptos relacionados")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
        ) {
            relatedIds.forEach { targetId ->
                val existsLocally = resolvedTitles.containsKey(targetId)
                val label = resolvedTitles[targetId] ?: targetId.replace('-', ' ')
                Surface(
                    color = if (existsLocally) tokens.colors.surfaceVariant else tokens.colors.background,
                    shape = tokens.shapes.chip,
                    border = BorderStroke(
                        1.dp,
                        if (existsLocally) tokens.colors.primary else tokens.colors.border
                    ),
                    modifier = Modifier.clickable(enabled = existsLocally) {
                        onSelectConcept(targetId)
                    }
                ) {
                    Text(
                        text = if (existsLocally) label else "$label (pendiente)",
                        style = tokens.typography.caption,
                        color = if (existsLocally) tokens.colors.onSurface else tokens.colors.mutedText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/**
 * Decodificacion en dos pasadas con inSampleSize para evitar OutOfMemoryError
 * cuando el usuario agrega imagenes o capturas de alta resolucion en media/.
 */
private suspend fun loadDownsampledBitmapSafe(
    file: File,
    maxDimensionPx: Int
): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        var sampleSize = 1
        while (
            (bounds.outWidth / sampleSize) > maxDimensionPx ||
            (bounds.outHeight / sampleSize) > maxDimensionPx
        ) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        BitmapFactory.decodeFile(file.absolutePath, decodeOptions)?.asImageBitmap()
    }.getOrNull()
}
