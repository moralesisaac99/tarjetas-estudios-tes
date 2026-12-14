package com.tes.app.core.data.export

import com.tes.app.core.data.database.TesDao
import com.tes.app.core.domain.model.ContrastNote
import com.tes.app.core.domain.model.VisualKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class MarkdownExporter(
    private val dao: TesDao,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    suspend fun exportAllToMarkdown(): String = withContext(Dispatchers.IO) {
        val concepts = dao.observeAllConcepts().first()
        if (concepts.isEmpty()) {
            return@withContext "# Tarjetas de estudios (TES)\n\nSin conceptos registrados.\n"
        }

        val grouped = concepts.groupBy { it.course }
        buildString {
            appendLine("# Tarjetas de estudios (TES)")
            appendLine()
            grouped.forEach { (course, items) ->
                appendLine("## $course")
                appendLine()
                items.forEach { concept ->
                    appendLine("### ${concept.term}")
                    appendLine()
                    appendLine("- **ID:** `${concept.id}`")
                    appendLine("- **Tema:** ${concept.topic}")
                    appendLine("- **Dificultad:** ${concept.difficulty}/3 | **Repasos:** ${concept.reviewCount}")
                    appendLine()
                    appendLine("> ${concept.microDefinition}")
                    appendLine()
                    appendLine(concept.detailedExplanation)
                    appendLine()
                    appendLine("**Ejemplo aplicado:** ${concept.concreteExample}")
                    appendLine()

                    val contrasts = runCatching {
                        json.decodeFromString<List<ContrastNote>>(concept.contrastJson)
                    }.getOrDefault(emptyList())
                    if (contrasts.isNotEmpty()) {
                        appendLine("**No confundir con:**")
                        contrasts.forEach { note ->
                            appendLine("- **${note.term}:** ${note.difference}")
                        }
                        appendLine()
                    }

                    if (concept.visualKind == VisualKind.MERMAID.name && !concept.visualPayload.isNullOrBlank()) {
                        appendLine("```mermaid")
                        appendLine(concept.visualPayload.trim())
                        appendLine("```")
                        appendLine()
                    }

                    val citations = dao.getCitationsForConcept(concept.id)
                    if (citations.isNotEmpty()) {
                        appendLine("**Citas:**")
                        citations.forEach { c ->
                            val line = listOfNotNull(
                                c.author,
                                c.year?.let { "($it)" },
                                c.work,
                                c.locator
                            ).joinToString(" ")
                            appendLine("- ${line.ifBlank { "Referencia de clase" }}")
                        }
                        appendLine()
                    }

                    val related = dao.getRelatedConceptIds(concept.id)
                    if (related.isNotEmpty()) {
                        appendLine("**Relacionados:** ${related.joinToString(", ") { "`$it`" }}")
                        appendLine()
                    }

                    appendLine("---")
                    appendLine()
                }
            }
        }
    }
}
