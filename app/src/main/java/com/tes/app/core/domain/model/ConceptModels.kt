package com.tes.app.core.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.net.URLEncoder

@Serializable
enum class SourceType {
    @SerialName("formal") FORMAL,
    @SerialName("class_notes") CLASS_NOTES,
    @SerialName("mixed") MIXED
}

@Serializable
enum class SearchEngine {
    @SerialName("google_scholar") GOOGLE_SCHOLAR,
    @SerialName("wikipedia") WIKIPEDIA,
    @SerialName("scielo") SCIELO,
    @SerialName("jstor") JSTOR,
    @SerialName("web") WEB;

    fun buildSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), Charsets.UTF_8.name())
        return when (this) {
            GOOGLE_SCHOLAR -> "https://scholar.google.com/scholar?q=$encoded"
            WIKIPEDIA -> "https://es.wikipedia.org/w/index.php?search=$encoded"
            SCIELO -> "https://search.scielo.org/?q=$encoded"
            JSTOR -> "https://www.jstor.org/action/doBasicSearch?Query=$encoded"
            WEB -> "https://duckduckgo.com/?q=$encoded"
        }
    }
}

@Serializable
enum class VisualKind {
    @SerialName("mermaid") MERMAID,
    @SerialName("wikimedia_query") WIKIMEDIA_QUERY,
    @SerialName("local_media") LOCAL_MEDIA,
    @SerialName("none") NONE
}

@Serializable
data class ConceptPackV1(
    @SerialName("schema_version") val schemaVersion: Int,
    @SerialName("pack_id") val packId: String,
    @SerialName("generated_at") val generatedAt: String,
    val course: String,
    val topic: String,
    @SerialName("source_type") val sourceType: SourceType,
    val concepts: List<ConceptDto>
)

@Serializable
data class ConceptDto(
    val id: String,
    val term: String,
    @SerialName("micro_definition") val microDefinition: String,
    @SerialName("detailed_explanation") val detailedExplanation: String,
    @SerialName("concrete_example") val concreteExample: String,
    val tags: List<String> = emptyList(),
    val difficulty: Int = 2,
    @SerialName("do_not_confuse_with") val doNotConfuseWith: List<ContrastNote> = emptyList(),
    @SerialName("related_concepts") val relatedConcepts: List<String> = emptyList(),
    val citations: List<CitationDto> = emptyList(),
    @SerialName("search_links") val searchLinks: List<SearchLinkDto> = emptyList(),
    val visual: VisualSpecDto
)

@Serializable
data class ContrastNote(
    val term: String,
    val difference: String
)

@Serializable
data class CitationDto(
    val author: String? = null,
    val year: Int? = null,
    val work: String? = null,
    val locator: String? = null,
    val quote: String? = null
)

@Serializable
data class SearchLinkDto(
    val label: String,
    val engine: SearchEngine,
    val query: String
)

@Serializable
data class VisualSpecDto(
    val kind: VisualKind,
    @SerialName("mermaid_code") val mermaidCode: String? = null,
    @SerialName("wikimedia_query") val wikimediaQuery: String? = null,
    @SerialName("local_media_file") val localMediaFile: String? = null,
    val caption: String? = null
) {
    fun validate(): Result<Unit> = when (kind) {
        VisualKind.MERMAID -> if (mermaidCode.isNullOrBlank()) {
            Result.failure(IllegalArgumentException("visual.kind=mermaid requiere mermaid_code"))
        } else {
            Result.success(Unit)
        }
        VisualKind.WIKIMEDIA_QUERY -> if (wikimediaQuery.isNullOrBlank()) {
            Result.failure(IllegalArgumentException("visual.kind=wikimedia_query requiere wikimedia_query"))
        } else {
            Result.success(Unit)
        }
        VisualKind.LOCAL_MEDIA -> if (localMediaFile.isNullOrBlank()) {
            Result.failure(IllegalArgumentException("visual.kind=local_media requiere local_media_file"))
        } else {
            Result.success(Unit)
        }
        VisualKind.NONE -> Result.success(Unit)
    }
}
