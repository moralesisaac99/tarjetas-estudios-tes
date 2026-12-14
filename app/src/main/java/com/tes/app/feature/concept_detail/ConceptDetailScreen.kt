package com.tes.app.feature.concept_detail

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.tes.app.designsystem.card_templates.CardTemplateStyle
import com.tes.app.designsystem.card_templates.ConceptCardActions
import com.tes.app.designsystem.card_templates.ConceptCardRenderer
import com.tes.app.designsystem.card_templates.ConceptCardUiModel
import com.tes.app.designsystem.theme.TesDesign

sealed interface ConceptDetailUiState {
    data object Loading : ConceptDetailUiState
    data class NotFound(val conceptId: String) : ConceptDetailUiState
    data class Ready(val card: ConceptCardUiModel) : ConceptDetailUiState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConceptDetailScreen(
    uiState: ConceptDetailUiState,
    templateStyle: CardTemplateStyle,
    onToggleTemplate: (CardTemplateStyle) -> Unit,
    onBack: () -> Unit,
    onSelectRelatedConcept: (String) -> Unit,
    onRequestWikiDownload: (String) -> Unit,
    onDiscardWikiImage: (String) -> Unit,
    onMarkMastered: (String) -> Unit,
    onRepeatSoon: (String) -> Unit
) {
    val tokens = TesDesign.tokens
    val context = LocalContext.current

    val nextTemplate = if (templateStyle == CardTemplateStyle.EDITORIAL) {
        CardTemplateStyle.ACADEMIC_DENSE
    } else {
        CardTemplateStyle.EDITORIAL
    }

    Scaffold(
        containerColor = tokens.colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "TES · Tarjeta",
                        style = tokens.typography.microDefinition,
                        color = tokens.colors.onSurface
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Volver", color = tokens.colors.primary)
                    }
                },
                actions = {
                    TextButton(onClick = { onToggleTemplate(nextTemplate) }) {
                        Text(
                            text = "Vista: ${templateStyle.displayName}",
                            style = tokens.typography.caption,
                            color = tokens.colors.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.colors.surface
                )
            )
        },
        bottomBar = {
            if (uiState is ConceptDetailUiState.Ready) {
                val conceptId = uiState.card.id
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.colors.surface)
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = tokens.colors.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = tokens.spacing.md, vertical = tokens.spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
                    ) {
                        OutlinedButton(
                            onClick = { onRepeatSoon(conceptId) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Repetir pronto", color = tokens.colors.warning)
                        }
                        Button(
                            onClick = { onMarkMastered(conceptId) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.colors.primary,
                                contentColor = tokens.colors.onPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Ya lo domino")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        when (uiState) {
            is ConceptDetailUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = tokens.colors.primary)
                }
            }

            is ConceptDetailUiState.NotFound -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(tokens.spacing.lg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No se encontro el concepto '${uiState.conceptId}' en la base local.",
                        style = tokens.typography.body,
                        color = tokens.colors.mutedText
                    )
                }
            }

            is ConceptDetailUiState.Ready -> {
                val card = uiState.card
                val actions = ConceptCardActions(
                    onOpenSearchUrl = { url ->
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        runCatching { context.startActivity(intent) }
                    },
                    onSelectRelatedConcept = onSelectRelatedConcept,
                    onRequestWikiDownload = { onRequestWikiDownload(card.id) },
                    onDiscardWikiImage = { onDiscardWikiImage(card.id) }
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(tokens.spacing.md)
                ) {
                    ConceptCardRenderer(
                        style = templateStyle,
                        data = card,
                        actions = actions
                    )
                }
            }
        }
    }
}
