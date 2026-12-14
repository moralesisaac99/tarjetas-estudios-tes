package com.tes.app.designsystem.card_templates

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tes.app.core.domain.model.CitationDto
import com.tes.app.core.domain.model.ContrastNote
import com.tes.app.core.domain.model.SearchLinkDto
import com.tes.app.core.domain.model.SourceType
import com.tes.app.core.media.ResolvedVisual
import com.tes.app.designsystem.components.CitationsBlock
import com.tes.app.designsystem.components.ContrastAlertBox
import com.tes.app.designsystem.components.MetaBadge
import com.tes.app.designsystem.components.RelatedConceptsBlock
import com.tes.app.designsystem.components.SearchLinksBlock
import com.tes.app.designsystem.components.SectionHeading
import com.tes.app.designsystem.components.VisualBlock
import com.tes.app.designsystem.theme.TesDesign

enum class CardTemplateStyle(val displayName: String) {
    EDITORIAL("Editorial"),
    ACADEMIC_DENSE("Academica Densa")
}

data class ConceptCardUiModel(
    val id: String,
    val course: String,
    val topic: String,
    val sourceType: SourceType,
    val term: String,
    val microDefinition: String,
    val detailedExplanation: String,
    val concreteExample: String,
    val difficulty: Int,
    val tags: List<String>,
    val doNotConfuseWith: List<ContrastNote>,
    val relatedConceptIds: List<String>,
    val relatedConceptTitles: Map<String, String>,
    val citations: List<CitationDto>,
    val searchLinks: List<SearchLinkDto>,
    val visual: ResolvedVisual
)

data class ConceptCardActions(
    val onOpenSearchUrl: (String) -> Unit,
    val onSelectRelatedConcept: (String) -> Unit,
    val onRequestWikiDownload: () -> Unit,
    val onDiscardWikiImage: () -> Unit
)

@Composable
fun ConceptCardRenderer(
    style: CardTemplateStyle,
    data: ConceptCardUiModel,
    actions: ConceptCardActions,
    modifier: Modifier = Modifier
) {
    when (style) {
        CardTemplateStyle.EDITORIAL -> EditorialConceptCard(data, actions, modifier)
        CardTemplateStyle.ACADEMIC_DENSE -> AcademicDenseConceptCard(data, actions, modifier)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorialConceptCard(
    data: ConceptCardUiModel,
    actions: ConceptCardActions,
    modifier: Modifier = Modifier
) {
    val tokens = TesDesign.tokens

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.lg)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.xs)) {
            Text(
                text = "${data.course} / ${data.topic}",
                style = tokens.typography.sectionLabel,
                color = tokens.colors.primary
            )
            Text(
                text = data.term,
                style = tokens.typography.displayTerm,
                color = tokens.colors.onBackground
            )
        }

        Surface(
            color = tokens.colors.surface,
            shape = tokens.shapes.card,
            border = BorderStroke(1.dp, tokens.colors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = data.microDefinition,
                style = tokens.typography.microDefinition,
                color = tokens.colors.onSurface,
                modifier = Modifier.padding(tokens.spacing.md)
            )
        }

        VisualBlock(
            visual = data.visual,
            onRequestWikiDownload = actions.onRequestWikiDownload,
            onDiscardWikiImage = actions.onDiscardWikiImage
        )

        Column(verticalArrangement = Arrangement.spacedBy(tokens.spacing.xs)) {
            SectionHeading("Desarrollo")
            Text(
                text = data.detailedExplanation,
                style = tokens.typography.body,
                color = tokens.colors.onBackground
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(tokens.shapes.block)
                .background(tokens.colors.surfaceVariant)
                .padding(tokens.spacing.md),
            verticalArrangement = Arrangement.spacedBy(tokens.spacing.xs)
        ) {
            SectionHeading("Ejemplo aplicado")
            Text(
                text = data.concreteExample,
                style = tokens.typography.body,
                color = tokens.colors.onSurface
            )
        }

        ContrastAlertBox(notes = data.doNotConfuseWith)
        CitationsBlock(citations = data.citations)
        RelatedConceptsBlock(
            relatedIds = data.relatedConceptIds,
            resolvedTitles = data.relatedConceptTitles,
            onSelectConcept = actions.onSelectRelatedConcept
        )
        SearchLinksBlock(
            links = data.searchLinks,
            onOpenUrl = actions.onOpenSearchUrl
        )

        if (data.tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                data.tags.forEach { tag -> MetaBadge("#$tag") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AcademicDenseConceptCard(
    data: ConceptCardUiModel,
    actions: ConceptCardActions,
    modifier: Modifier = Modifier
) {
    val tokens = TesDesign.tokens

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(tokens.shapes.card)
            .background(tokens.colors.surface)
            .border(1.dp, tokens.colors.border, tokens.shapes.card)
            .padding(tokens.spacing.md),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.md)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MetaBadge(data.course)
            MetaBadge(data.topic)
            MetaBadge("Nivel ${data.difficulty}/3")
            MetaBadge(data.sourceType.name.lowercase())
        }

        Text(
            text = data.term,
            style = tokens.typography.displayTerm.copy(fontSize = 22.sp, lineHeight = 27.sp),
            color = tokens.colors.onSurface
        )

        Text(
            text = data.microDefinition,
            style = tokens.typography.body.copy(fontWeight = FontWeight.SemiBold),
            color = tokens.colors.primary
        )

        HorizontalDivider(color = tokens.colors.border)

        CitationsBlock(citations = data.citations)
        ContrastAlertBox(notes = data.doNotConfuseWith)

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionHeading("Analisis")
            Text(
                text = data.detailedExplanation,
                style = tokens.typography.body.copy(fontSize = 14.sp, lineHeight = 21.sp),
                color = tokens.colors.onSurface
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionHeading("Caso empirico / ejemplo")
            Text(
                text = data.concreteExample,
                style = tokens.typography.body.copy(fontSize = 14.sp, lineHeight = 21.sp),
                color = tokens.colors.mutedText
            )
        }

        VisualBlock(
            visual = data.visual,
            onRequestWikiDownload = actions.onRequestWikiDownload,
            onDiscardWikiImage = actions.onDiscardWikiImage
        )

        HorizontalDivider(color = tokens.colors.border)

        Row(modifier = Modifier.fillMaxWidth()) {
            RelatedConceptsBlock(
                relatedIds = data.relatedConceptIds,
                resolvedTitles = data.relatedConceptTitles,
                onSelectConcept = actions.onSelectRelatedConcept
            )
        }

        SearchLinksBlock(
            links = data.searchLinks,
            onOpenUrl = actions.onOpenSearchUrl
        )
    }
}
