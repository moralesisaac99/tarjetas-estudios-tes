package com.tes.app.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tes.app.core.data.database.ConceptEntity
import com.tes.app.designsystem.components.MetaBadge
import com.tes.app.designsystem.theme.TesDesign

@Composable
fun LibraryScreen(
    concepts: List<ConceptEntity>,
    courses: List<String>,
    onSelectConcept: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = TesDesign.tokens
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCourse by rememberSaveable { mutableStateOf<String?>(null) }

    val filtered = remember(concepts, searchQuery, selectedCourse) {
        val q = searchQuery.trim()
        concepts.filter { item ->
            val matchesCourse = selectedCourse == null || item.course == selectedCourse
            val matchesText = q.isEmpty() ||
                item.term.contains(q, ignoreCase = true) ||
                item.microDefinition.contains(q, ignoreCase = true) ||
                item.topic.contains(q, ignoreCase = true) ||
                item.tagsJson.contains(q, ignoreCase = true)
            matchesCourse && matchesText
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = tokens.spacing.md, vertical = tokens.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Buscar concepto, tema o etiqueta...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (courses.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
            ) {
                CourseFilterChip(
                    label = "Todas (${concepts.size})",
                    selected = selectedCourse == null,
                    onClick = { selectedCourse = null }
                )
                courses.forEach { course ->
                    CourseFilterChip(
                        label = course,
                        selected = selectedCourse == course,
                        onClick = {
                            selectedCourse = if (selectedCourse == course) null else course
                        }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                color = tokens.colors.surface,
                shape = tokens.shapes.card,
                border = BorderStroke(1.dp, tokens.colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = tokens.spacing.md)
            ) {
                Text(
                    text = if (concepts.isEmpty()) {
                        "Aun no tienes tarjetas en TES. Ve a Sincronizar para elegir tu carpeta local o pegar un paquete JSON."
                    } else {
                        "Ninguna tarjeta coincide con ese filtro."
                    },
                    style = tokens.typography.body,
                    color = tokens.colors.mutedText,
                    modifier = Modifier.padding(tokens.spacing.md)
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = tokens.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(tokens.spacing.sm)
            ) {
                items(filtered, key = { it.id }) { concept ->
                    Surface(
                        color = tokens.colors.surface,
                        shape = tokens.shapes.card,
                        border = BorderStroke(1.dp, tokens.colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectConcept(concept.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(tokens.spacing.md),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${concept.course} · ${concept.topic}",
                                    style = tokens.typography.caption,
                                    color = tokens.colors.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                MetaBadge("N${concept.difficulty} · ${concept.reviewCount} rep")
                            }
                            Text(
                                text = concept.term,
                                style = tokens.typography.microDefinition.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = tokens.colors.onSurface
                            )
                            Text(
                                text = concept.microDefinition,
                                style = tokens.typography.body,
                                color = tokens.colors.mutedText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = TesDesign.tokens
    Surface(
        color = if (selected) tokens.colors.primary else tokens.colors.surface,
        shape = tokens.shapes.chip,
        border = BorderStroke(1.dp, if (selected) tokens.colors.primary else tokens.colors.border),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = tokens.typography.caption.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) tokens.colors.onPrimary else tokens.colors.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
