package com.tes.app.core.sync.importer

import com.tes.app.core.data.database.CitationEntity
import com.tes.app.core.data.database.ConceptEntity
import com.tes.app.core.data.database.ConceptRelationEntity
import com.tes.app.core.data.database.ConceptTitleTuple
import com.tes.app.core.data.database.ImportBatchEntity
import com.tes.app.core.data.database.ImportQuarantineEntity
import com.tes.app.core.data.database.SearchLinkEntity
import com.tes.app.core.data.database.TesDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PackImporterTest {

    @Test
    fun importsValidPackAndDeduplicatesIdenticalPaste() = runTest {
        val fakeDao = FakeTesDao()
        val importer = PackImporter(fakeDao)

        val validJson = """
            ```json
            {
              "schema_version": 1,
              "pack_id": "2026-12-12-economia-test",
              "generated_at": "2026-12-12T23:00:00Z",
              "course": "Economia Publica",
              "topic": "Bienes publicos",
              "source_type": "formal",
              "concepts": [
                {
                  "id": "bien-publico-puro",
                  "term": "Bien publico puro",
                  "micro_definition": "Bien no rival y no excluyente en su consumo.",
                  "detailed_explanation": "No admite exclusion ni rivalidad.",
                  "concrete_example": "Alumbrado publico.",
                  "tags": ["microeconomia"],
                  "difficulty": 2,
                  "do_not_confuse_with": [
                    { "term": "Bien comun", "difference": "El bien comun si es rival." }
                  ],
                  "related_concepts": ["free-rider"],
                  "citations": [
                    { "author": "Stiglitz, J.", "year": 2000, "work": "Sector Publico" }
                  ],
                  "search_links": [
                    { "label": "Scholar", "engine": "google_scholar", "query": "public goods" }
                  ],
                  "visual": {
                    "kind": "mermaid",
                    "mermaid_code": "graph TD\nA[No rival] --> B[Bien Publico]"
                  }
                }
              ]
            }
            ```
        """.trimIndent()

        val first = importer.importRawJson("manual-1.json", validJson, nowMillis = 1000L)
        assertTrue(first is ImportOutcome.Imported)
        assertEquals(1, (first as ImportOutcome.Imported).count)
        assertEquals(1, fakeDao.concepts.size)
        assertEquals(1, fakeDao.citations.size)
        assertEquals(1, fakeDao.links.size)
        assertEquals(1, fakeDao.relations.size)

        // Pegar el mismo contenido con otro nombre debe detectarse por SHA-256
        val second = importer.importRawJson("manual-2.json", validJson, nowMillis = 2000L)
        assertTrue(second is ImportOutcome.SkippedUnchanged)
    }

    @Test
    fun quarantinesWhenMicroDefinitionExceeds180Chars() = runTest {
        val fakeDao = FakeTesDao()
        val importer = PackImporter(fakeDao)
        val tooLong = "A".repeat(181)

        val invalidJson = """
            {
              "schema_version": 1,
              "pack_id": "2026-12-12-test-largo",
              "generated_at": "2026-12-12T23:00:00Z",
              "course": "Politica",
              "topic": "Estado",
              "source_type": "class_notes",
              "concepts": [
                {
                  "id": "concepto-largo",
                  "term": "Concepto",
                  "micro_definition": "$tooLong",
                  "detailed_explanation": "Detalle.",
                  "concrete_example": "Ejemplo.",
                  "tags": [],
                  "difficulty": 1,
                  "do_not_confuse_with": [],
                  "related_concepts": [],
                  "citations": [],
                  "search_links": [],
                  "visual": { "kind": "none" }
                }
              ]
            }
        """.trimIndent()

        val outcome = importer.importRawJson("bad.json", invalidJson, nowMillis = 3000L)
        assertTrue(outcome is ImportOutcome.Quarantined)
        assertTrue((outcome as ImportOutcome.Quarantined).reason.contains("180"))
        assertEquals(0, fakeDao.concepts.size)
        assertEquals(1, fakeDao.quarantine.size)
    }

    @Test
    fun upsertPreservesExistingReviewProgressWhenUpdatingConcept() = runTest {
        val fakeDao = FakeTesDao()
        val importer = PackImporter(fakeDao)

        val v1 = """
            {
              "schema_version": 1,
              "pack_id": "2026-12-12-pack-v1",
              "generated_at": "2026-12-12T23:00:00Z",
              "course": "Politica",
              "topic": "Estado",
              "source_type": "class_notes",
              "concepts": [
                {
                  "id": "autonomia-relativa",
                  "term": "Autonomia relativa",
                  "micro_definition": "Version inicial.",
                  "detailed_explanation": "Explicacion 1.",
                  "concrete_example": "Ejemplo 1.",
                  "tags": [],
                  "difficulty": 2,
                  "do_not_confuse_with": [],
                  "related_concepts": [],
                  "citations": [],
                  "search_links": [],
                  "visual": { "kind": "none" }
                }
              ]
            }
        """.trimIndent()

        importer.importRawJson("p1.json", v1, nowMillis = 1000L)
        fakeDao.recordReview("autonomia-relativa", newWeight = 0.55, nowMillis = 1500L, nextDueAt = 9999L)

        val v2 = v1.replace("Version inicial.", "Version mejorada.")
        val result = importer.importRawJson("p1.json", v2, nowMillis = 2000L)

        assertTrue(result is ImportOutcome.Imported)
        val stored = fakeDao.getConceptById("autonomia-relativa")!!
        assertEquals("Version mejorada.", stored.microDefinition)
        assertEquals(1, stored.reviewCount)
        assertEquals(0.55, stored.masteryWeight, 0.0001)
        assertEquals(9999L, stored.nextDueAt)
    }
}

private class FakeTesDao : TesDao {
    val concepts = linkedMapOf<String, ConceptEntity>()
    val citations = mutableListOf<CitationEntity>()
    val links = mutableListOf<SearchLinkEntity>()
    val relations = mutableListOf<ConceptRelationEntity>()
    val batches = linkedMapOf<String, ImportBatchEntity>()
    val quarantine = mutableListOf<ImportQuarantineEntity>()

    override suspend fun findImportBatch(fileName: String): ImportBatchEntity? = batches[fileName]
    override suspend fun findImportBatchByHash(sha256: String): ImportBatchEntity? =
        batches.values.firstOrNull { it.sha256 == sha256 }
    override suspend fun upsertImportBatch(batch: ImportBatchEntity) { batches[batch.fileName] = batch }
    override suspend fun insertQuarantine(entry: ImportQuarantineEntity) { quarantine.add(entry) }
    override fun observeQuarantine(): Flow<List<ImportQuarantineEntity>> = flowOf(quarantine.toList())
    override suspend fun deleteQuarantineEntry(id: Long) { quarantine.removeAll { it.id == id } }
    override suspend fun upsertConcept(concept: ConceptEntity) { concepts[concept.id] = concept }
    override suspend fun getConceptById(id: String): ConceptEntity? = concepts[id]
    override fun observeAllConcepts(): Flow<List<ConceptEntity>> = flowOf(concepts.values.toList())
    override fun observeCourses(): Flow<List<String>> = flowOf(concepts.values.map { it.course }.distinct())
    override suspend fun countConcepts(): Int = concepts.size
    override suspend fun deleteCitationsForConcept(conceptId: String) { citations.removeAll { it.conceptId == conceptId } }
    override suspend fun insertCitations(citations: List<CitationEntity>) { this.citations.addAll(citations) }
    override suspend fun getCitationsForConcept(conceptId: String): List<CitationEntity> =
        citations.filter { it.conceptId == conceptId }
    override suspend fun deleteSearchLinksForConcept(conceptId: String) { links.removeAll { it.conceptId == conceptId } }
    override suspend fun insertSearchLinks(links: List<SearchLinkEntity>) { this.links.addAll(links) }
    override suspend fun getSearchLinksForConcept(conceptId: String): List<SearchLinkEntity> =
        links.filter { it.conceptId == conceptId }
    override suspend fun deleteRelationsForConcept(conceptId: String) {
        relations.removeAll { it.sourceConceptId == conceptId }
    }
    override suspend fun insertRelations(relations: List<ConceptRelationEntity>) {
        relations.forEach { rel -> if (rel !in this.relations) this.relations.add(rel) }
    }
    override suspend fun getRelatedConceptIds(conceptId: String): List<String> =
        relations.filter { it.sourceConceptId == conceptId }.map { it.targetConceptId }
    override suspend fun getConceptTitlesByIds(ids: List<String>): List<ConceptTitleTuple> =
        ids.mapNotNull { id -> concepts[id]?.let { ConceptTitleTuple(it.id, it.term) } }
    override suspend fun updateCachedMediaPath(conceptId: String, path: String?) {
        concepts[conceptId]?.let { concepts[conceptId] = it.copy(cachedMediaPath = path) }
    }
    override suspend fun markAsShown(conceptId: String, nowMillis: Long) {
        concepts[conceptId]?.let { concepts[conceptId] = it.copy(lastShownAt = nowMillis) }
    }
    override suspend fun getDueCandidatePool(nowMillis: Long, courseFilter: String?, poolSize: Int): List<ConceptEntity> =
        concepts.values.filter { (courseFilter == null || it.course == courseFilter) && it.nextDueAt <= nowMillis }.take(poolSize)
    override suspend fun getFallbackCandidatePool(courseFilter: String?, poolSize: Int): List<ConceptEntity> =
        concepts.values.filter { courseFilter == null || it.course == courseFilter }.take(poolSize)
    override suspend fun recordReview(conceptId: String, newWeight: Double, nowMillis: Long, nextDueAt: Long) {
        concepts[conceptId]?.let {
            concepts[conceptId] = it.copy(
                masteryWeight = newWeight,
                reviewCount = it.reviewCount + 1,
                lastShownAt = nowMillis,
                nextDueAt = nextDueAt
            )
        }
    }
}
