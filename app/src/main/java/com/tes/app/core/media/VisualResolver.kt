package com.tes.app.core.media

import com.tes.app.core.data.database.ConceptEntity
import com.tes.app.core.data.database.TesDao
import com.tes.app.core.domain.model.VisualKind
import com.tes.app.core.media.local_store.LocalMediaStore
import com.tes.app.core.media.open_image_fetcher.WikimediaImageFetcher
import java.io.File

data class VisualSettings(
    val allowWikimediaAutoFetch: Boolean = true
)

sealed interface ResolvedVisual {
    data class LocalImage(
        val file: File,
        val caption: String?,
        val isFromWikiCache: Boolean
    ) : ResolvedVisual

    data class MermaidDiagram(
        val mermaidCode: String,
        val caption: String?
    ) : ResolvedVisual

    data class WikimediaAvailableOnDemand(
        val query: String,
        val caption: String?
    ) : ResolvedVisual

    data object None : ResolvedVisual
}

class VisualResolver(
    private val mediaStore: LocalMediaStore,
    private val wikiFetcher: WikimediaImageFetcher,
    private val dao: TesDao
) {
    suspend fun resolve(
        concept: ConceptEntity,
        settings: VisualSettings,
        forceRemoteFetch: Boolean = false
    ): ResolvedVisual {
        // Prioridad 1: Sobrescritura manual en media/<concept-id>.ext o archivo local declarado
        mediaStore.findManualOverrideForConcept(concept.id)?.let { manualFile ->
            return ResolvedVisual.LocalImage(
                file = manualFile,
                caption = concept.visualCaption,
                isFromWikiCache = false
            )
        }

        val kind = runCatching { VisualKind.valueOf(concept.visualKind) }
            .getOrDefault(VisualKind.NONE)
        val payload = concept.visualPayload?.trim()

        if (kind == VisualKind.LOCAL_MEDIA) {
            val localFile = mediaStore.findUserMediaByName(payload)
            return if (localFile != null) {
                ResolvedVisual.LocalImage(
                    file = localFile,
                    caption = concept.visualCaption,
                    isFromWikiCache = false
                )
            } else {
                ResolvedVisual.None
            }
        }

        // Prioridad 2: Diagrama Mermaid 100 % offline
        if (kind == VisualKind.MERMAID && !payload.isNullOrBlank()) {
            return ResolvedVisual.MermaidDiagram(
                mermaidCode = payload,
                caption = concept.visualCaption
            )
        }

        // Prioridad 3: Imagen real de Wikimedia (cache local o descarga opcional)
        if (kind == VisualKind.WIKIMEDIA_QUERY && !payload.isNullOrBlank()) {
            val cached = concept.cachedMediaPath
                ?.let { File(it) }
                ?.takeIf { it.exists() && it.length() > 0L }
                ?: mediaStore.findWikiCache(concept.id)

            if (cached != null) {
                return ResolvedVisual.LocalImage(
                    file = cached,
                    caption = concept.visualCaption,
                    isFromWikiCache = true
                )
            }

            if (settings.allowWikimediaAutoFetch || forceRemoteFetch) {
                val downloaded = wikiFetcher.fetchAndCache(concept.id, payload)
                if (downloaded != null) {
                    dao.updateCachedMediaPath(concept.id, downloaded.absolutePath)
                    return ResolvedVisual.LocalImage(
                        file = downloaded,
                        caption = concept.visualCaption,
                        isFromWikiCache = true
                    )
                }
            } else {
                return ResolvedVisual.WikimediaAvailableOnDemand(
                    query = payload,
                    caption = concept.visualCaption
                )
            }
        }

        return ResolvedVisual.None
    }

    suspend fun discardWikiImage(conceptId: String) {
        mediaStore.clearWikiCacheForConcept(conceptId)
        dao.updateCachedMediaPath(conceptId, null)
    }
}
