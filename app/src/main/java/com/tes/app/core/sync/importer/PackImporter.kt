package com.tes.app.core.sync.importer

import com.tes.app.core.data.database.CitationEntity
import com.tes.app.core.data.database.ConceptEntity
import com.tes.app.core.data.database.ConceptRelationEntity
import com.tes.app.core.data.database.ImportBatchEntity
import com.tes.app.core.data.database.ImportQuarantineEntity
import com.tes.app.core.data.database.SearchLinkEntity
import com.tes.app.core.data.database.TesDao
import com.tes.app.core.domain.model.ConceptPackV1
import com.tes.app.core.domain.model.VisualKind
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest

sealed interface ImportOutcome {
    data class Imported(val packId: String, val count: Int) : ImportOutcome
    data class SkippedUnchanged(val fileName: String) : ImportOutcome
    data class Quarantined(val fileName: String, val reason: String) : ImportOutcome
}

@OptIn(ExperimentalSerializationApi::class)
class PackImporter(
    private val dao: TesDao,
    private val json: Json = Json {
        ignoreUnknownKeys = false
        explicitNulls = false
    }
) {
    private val slugRegex = Regex("^[a-z0-9-]+$")

    suspend fun importRawJson(
        fileName: String,
        rawJson: String,
        nowMillis: Long = System.currentTimeMillis()
    ): ImportOutcome {
        val cleanedJson = stripOptionalCodeFences(rawJson)
        val hash = sha256Hex(cleanedJson)

        val previousByName = dao.findImportBatch(fileName)
        if (previousByName != null && previousByName.sha256 == hash) {
            return ImportOutcome.SkippedUnchanged(fileName)
        }
        val previousByHash = dao.findImportBatchByHash(hash)
        if (previousByHash != null) {
            return ImportOutcome.SkippedUnchanged(fileName)
        }

        val pack = runCatching { json.decodeFromString<ConceptPackV1>(cleanedJson) }
            .getOrElse { err ->
                return quarantine(fileName, "JSON invalido: ${err.message}", cleanedJson, nowMillis)
            }

        val validationError = validatePack(pack)
        if (validationError != null) {
            return quarantine(fileName, validationError, cleanedJson, nowMillis)
        }

        pack.concepts.forEach { dto ->
            val payload = when (dto.visual.kind) {
                VisualKind.MERMAID -> dto.visual.mermaidCode
                VisualKind.WIKIMEDIA_QUERY -> dto.visual.wikimediaQuery
                VisualKind.LOCAL_MEDIA -> dto.visual.localMediaFile
                VisualKind.NONE -> null
            }

            val entity = ConceptEntity(
                id = dto.id,
                packId = pack.packId,
                course = pack.course.trim(),
                topic = pack.topic.trim(),
                sourceType = pack.sourceType.name,
                term = dto.term.trim(),
                microDefinition = dto.microDefinition.trim(),
                detailedExplanation = dto.detailedExplanation.trim(),
                concreteExample = dto.concreteExample.trim(),
                tagsJson = json.encodeToString(dto.tags),
                contrastJson = json.encodeToString(dto.doNotConfuseWith),
                difficulty = dto.difficulty,
                visualKind = dto.visual.kind.name,
                visualPayload = payload?.trim(),
                visualCaption = dto.visual.caption?.trim(),
                updatedAt = nowMillis
            )

            val citations = dto.citations.map {
                CitationEntity(
                    conceptId = dto.id,
                    author = it.author?.trim(),
                    year = it.year,
                    work = it.work?.trim(),
                    locator = it.locator?.trim(),
                    quote = it.quote?.trim()
                )
            }

            val links = dto.searchLinks.map {
                SearchLinkEntity(
                    conceptId = dto.id,
                    label = it.label.trim(),
                    engine = it.engine.name,
                    query = it.query.trim()
                )
            }

            val relations = dto.relatedConcepts
                .filter { it != dto.id && slugRegex.matches(it) }
                .distinct()
                .map { targetId ->
                    ConceptRelationEntity(sourceConceptId = dto.id, targetConceptId = targetId)
                }

            dao.upsertConceptAggregate(entity, citations, links, relations)
        }

        dao.upsertImportBatch(
            ImportBatchEntity(
                fileName = fileName,
                sha256 = hash,
                packId = pack.packId,
                conceptCount = pack.concepts.size,
                importedAt = nowMillis
            )
        )

        return ImportOutcome.Imported(pack.packId, pack.concepts.size)
    }

    private fun stripOptionalCodeFences(input: String): String {
        val trimmed = input.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val lines = trimmed.lines()
        if (lines.size < 2) return trimmed
        val body = lines.drop(1).dropLastWhile { it.trim().startsWith("```") }
        return body.joinToString("\n").trim()
    }

    private fun validatePack(pack: ConceptPackV1): String? {
        if (pack.schemaVersion != 1) return "schema_version no soportada: ${pack.schemaVersion}"
        if (!slugRegex.matches(pack.packId)) return "pack_id invalido: ${pack.packId}"
        if (pack.course.isBlank()) return "course no puede estar vacio"
        if (pack.topic.isBlank()) return "topic no puede estar vacio"
        if (pack.concepts.isEmpty()) return "El paquete no contiene conceptos"

        val seenIds = HashSet<String>(pack.concepts.size)
        for (concept in pack.concepts) {
            if (!slugRegex.matches(concept.id)) return "id de concepto invalido: ${concept.id}"
            if (!seenIds.add(concept.id)) return "id de concepto duplicado en el paquete: ${concept.id}"
            if (concept.term.isBlank()) return "term vacio en '${concept.id}'"
            if (concept.microDefinition.isBlank()) return "micro_definition vacia en '${concept.id}'"
            if (concept.microDefinition.length > 180) {
                return "micro_definition supera 180 caracteres en '${concept.id}'"
            }
            if (concept.difficulty !in 1..3) return "difficulty fuera de rango (1..3) en '${concept.id}'"
            val visualCheck = concept.visual.validate()
            if (visualCheck.isFailure) return visualCheck.exceptionOrNull()?.message
        }
        return null
    }

    private suspend fun quarantine(
        fileName: String,
        reason: String,
        rawJson: String,
        nowMillis: Long
    ): ImportOutcome.Quarantined {
        dao.insertQuarantine(
            ImportQuarantineEntity(
                fileName = fileName,
                errorMessage = reason,
                rawSnippet = rawJson.take(400),
                failedAt = nowMillis
            )
        )
        return ImportOutcome.Quarantined(fileName, reason)
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
