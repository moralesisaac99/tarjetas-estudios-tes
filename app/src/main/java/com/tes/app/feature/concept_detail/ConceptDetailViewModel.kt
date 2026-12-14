package com.tes.app.feature.concept_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tes.app.core.data.database.TesDao
import com.tes.app.core.data.preferences.TesPreferences
import com.tes.app.core.domain.model.CitationDto
import com.tes.app.core.domain.model.ContrastNote
import com.tes.app.core.domain.model.SearchEngine
import com.tes.app.core.domain.model.SearchLinkDto
import com.tes.app.core.domain.model.SourceType
import com.tes.app.core.domain.scheduler.ReviewOutcome
import com.tes.app.core.domain.scheduler.ReviewPolicy
import com.tes.app.core.media.VisualResolver
import com.tes.app.designsystem.card_templates.ConceptCardUiModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class ConceptDetailViewModel(
    private val dao: TesDao,
    private val visualResolver: VisualResolver,
    private val preferences: TesPreferences,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : ViewModel() {

    private val _uiState = MutableStateFlow<ConceptDetailUiState>(ConceptDetailUiState.Loading)
    val uiState: StateFlow<ConceptDetailUiState> = _uiState.asStateFlow()

    fun loadConcept(conceptId: String, forceWikiFetch: Boolean = false) {
        viewModelScope.launch {
            _uiState.value = ConceptDetailUiState.Loading
            val state = withContext(Dispatchers.IO) {
                val entity = dao.getConceptById(conceptId)
                    ?: return@withContext ConceptDetailUiState.NotFound(conceptId)

                val citations = dao.getCitationsForConcept(conceptId).map {
                    CitationDto(
                        author = it.author,
                        year = it.year,
                        work = it.work,
                        locator = it.locator,
                        quote = it.quote
                    )
                }

                val links = dao.getSearchLinksForConcept(conceptId).mapNotNull { link ->
                    val engine = runCatching { SearchEngine.valueOf(link.engine) }.getOrNull()
                        ?: return@mapNotNull null
                    SearchLinkDto(label = link.label, engine = engine, query = link.query)
                }

                val relatedIds = dao.getRelatedConceptIds(conceptId)
                val relatedTitles = if (relatedIds.isEmpty()) {
                    emptyMap()
                } else {
                    dao.getConceptTitlesByIds(relatedIds).associate { it.id to it.term }
                }

                val tags = runCatching { json.decodeFromString<List<String>>(entity.tagsJson) }
                    .getOrDefault(emptyList())
                val contrasts = runCatching {
                    json.decodeFromString<List<ContrastNote>>(entity.contrastJson)
                }.getOrDefault(emptyList())
                val sourceType = runCatching { SourceType.valueOf(entity.sourceType) }
                    .getOrDefault(SourceType.FORMAL)

                val visual = visualResolver.resolve(
                    concept = entity,
                    settings = preferences.state.value.toVisualSettings(),
                    forceRemoteFetch = forceWikiFetch
                )

                ConceptDetailUiState.Ready(
                    ConceptCardUiModel(
                        id = entity.id,
                        course = entity.course,
                        topic = entity.topic,
                        sourceType = sourceType,
                        term = entity.term,
                        microDefinition = entity.microDefinition,
                        detailedExplanation = entity.detailedExplanation,
                        concreteExample = entity.concreteExample,
                        difficulty = entity.difficulty,
                        tags = tags,
                        doNotConfuseWith = contrasts,
                        relatedConceptIds = relatedIds,
                        relatedConceptTitles = relatedTitles,
                        citations = citations,
                        searchLinks = links,
                        visual = visual
                    )
                )
            }
            _uiState.value = state
        }
    }

    fun requestWikiDownload(conceptId: String) {
        loadConcept(conceptId = conceptId, forceWikiFetch = true)
    }

    fun discardWikiImage(conceptId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                visualResolver.discardWikiImage(conceptId)
            }
            loadConcept(conceptId = conceptId, forceWikiFetch = false)
        }
    }

    fun recordReview(conceptId: String, outcome: ReviewOutcome, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val concept = dao.getConceptById(conceptId) ?: return@withContext
                val now = System.currentTimeMillis()
                val next = ReviewPolicy.computeNextState(
                    currentWeight = concept.masteryWeight,
                    difficulty = concept.difficulty,
                    outcome = outcome,
                    nowMillis = now
                )
                dao.recordReview(
                    conceptId = concept.id,
                    newWeight = next.masteryWeight,
                    nowMillis = now,
                    nextDueAt = next.nextDueAt
                )
            }
            onComplete()
        }
    }

    class Factory(
        private val dao: TesDao,
        private val visualResolver: VisualResolver,
        private val preferences: TesPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ConceptDetailViewModel(dao, visualResolver, preferences) as T
        }
    }
}
