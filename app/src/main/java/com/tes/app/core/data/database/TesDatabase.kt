package com.tes.app.core.data.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "concepts",
    indices = [
        Index("course"),
        Index("next_due_at"),
        Index("mastery_weight"),
        Index("updated_at")
    ]
)
data class ConceptEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "pack_id") val packId: String,
    val course: String,
    val topic: String,
    @ColumnInfo(name = "source_type") val sourceType: String,
    val term: String,
    @ColumnInfo(name = "micro_definition") val microDefinition: String,
    @ColumnInfo(name = "detailed_explanation") val detailedExplanation: String,
    @ColumnInfo(name = "concrete_example") val concreteExample: String,
    @ColumnInfo(name = "tags_json") val tagsJson: String,
    @ColumnInfo(name = "contrast_json") val contrastJson: String,
    val difficulty: Int,
    @ColumnInfo(name = "visual_kind") val visualKind: String,
    @ColumnInfo(name = "visual_payload") val visualPayload: String?,
    @ColumnInfo(name = "visual_caption") val visualCaption: String?,
    @ColumnInfo(name = "cached_media_path") val cachedMediaPath: String? = null,
    @ColumnInfo(name = "mastery_weight") val masteryWeight: Double = 1.0,
    @ColumnInfo(name = "review_count") val reviewCount: Int = 0,
    @ColumnInfo(name = "last_shown_at") val lastShownAt: Long = 0L,
    @ColumnInfo(name = "next_due_at") val nextDueAt: Long = 0L,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(
    tableName = "citations",
    foreignKeys = [
        ForeignKey(
            entity = ConceptEntity::class,
            parentColumns = ["id"],
            childColumns = ["concept_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("concept_id")]
)
data class CitationEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "row_id") val rowId: Long = 0,
    @ColumnInfo(name = "concept_id") val conceptId: String,
    val author: String?,
    val year: Int?,
    val work: String?,
    val locator: String?,
    val quote: String?
)

@Entity(
    tableName = "search_links",
    foreignKeys = [
        ForeignKey(
            entity = ConceptEntity::class,
            parentColumns = ["id"],
            childColumns = ["concept_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("concept_id")]
)
data class SearchLinkEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "row_id") val rowId: Long = 0,
    @ColumnInfo(name = "concept_id") val conceptId: String,
    val label: String,
    val engine: String,
    val query: String
)

@Entity(
    tableName = "concept_relations",
    primaryKeys = ["source_concept_id", "target_concept_id"],
    foreignKeys = [
        ForeignKey(
            entity = ConceptEntity::class,
            parentColumns = ["id"],
            childColumns = ["source_concept_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("target_concept_id")]
)
data class ConceptRelationEntity(
    @ColumnInfo(name = "source_concept_id") val sourceConceptId: String,
    @ColumnInfo(name = "target_concept_id") val targetConceptId: String
)

@Entity(
    tableName = "import_batches",
    indices = [Index("sha256")]
)
data class ImportBatchEntity(
    @PrimaryKey
    @ColumnInfo(name = "file_name") val fileName: String,
    val sha256: String,
    @ColumnInfo(name = "pack_id") val packId: String,
    @ColumnInfo(name = "concept_count") val conceptCount: Int,
    @ColumnInfo(name = "imported_at") val importedAt: Long
)

@Entity(tableName = "import_quarantine")
data class ImportQuarantineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "error_message") val errorMessage: String,
    @ColumnInfo(name = "raw_snippet") val rawSnippet: String,
    @ColumnInfo(name = "failed_at") val failedAt: Long
)

data class ConceptTitleTuple(
    val id: String,
    val term: String
)

@Dao
interface TesDao {
    @Query("SELECT * FROM import_batches WHERE file_name = :fileName LIMIT 1")
    suspend fun findImportBatch(fileName: String): ImportBatchEntity?

    @Query("SELECT * FROM import_batches WHERE sha256 = :sha256 LIMIT 1")
    suspend fun findImportBatchByHash(sha256: String): ImportBatchEntity?

    @Upsert
    suspend fun upsertImportBatch(batch: ImportBatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuarantine(entry: ImportQuarantineEntity)

    @Query("SELECT * FROM import_quarantine ORDER BY failed_at DESC")
    fun observeQuarantine(): Flow<List<ImportQuarantineEntity>>

    @Query("DELETE FROM import_quarantine WHERE id = :id")
    suspend fun deleteQuarantineEntry(id: Long)

    @Upsert
    suspend fun upsertConcept(concept: ConceptEntity)

    @Query("SELECT * FROM concepts WHERE id = :id LIMIT 1")
    suspend fun getConceptById(id: String): ConceptEntity?

    @Query("SELECT * FROM concepts ORDER BY updated_at DESC")
    fun observeAllConcepts(): Flow<List<ConceptEntity>>

    @Query("SELECT DISTINCT course FROM concepts ORDER BY course ASC")
    fun observeCourses(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM concepts")
    suspend fun countConcepts(): Int

    @Query("DELETE FROM citations WHERE concept_id = :conceptId")
    suspend fun deleteCitationsForConcept(conceptId: String)

    @Insert
    suspend fun insertCitations(citations: List<CitationEntity>)

    @Query("SELECT * FROM citations WHERE concept_id = :conceptId")
    suspend fun getCitationsForConcept(conceptId: String): List<CitationEntity>

    @Query("DELETE FROM search_links WHERE concept_id = :conceptId")
    suspend fun deleteSearchLinksForConcept(conceptId: String)

    @Insert
    suspend fun insertSearchLinks(links: List<SearchLinkEntity>)

    @Query("SELECT * FROM search_links WHERE concept_id = :conceptId")
    suspend fun getSearchLinksForConcept(conceptId: String): List<SearchLinkEntity>

    @Query("DELETE FROM concept_relations WHERE source_concept_id = :conceptId")
    suspend fun deleteRelationsForConcept(conceptId: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRelations(relations: List<ConceptRelationEntity>)

    @Query("SELECT target_concept_id FROM concept_relations WHERE source_concept_id = :conceptId")
    suspend fun getRelatedConceptIds(conceptId: String): List<String>

    @Query("SELECT id, term FROM concepts WHERE id IN (:ids)")
    suspend fun getConceptTitlesByIds(ids: List<String>): List<ConceptTitleTuple>

    @Query("UPDATE concepts SET cached_media_path = :path WHERE id = :conceptId")
    suspend fun updateCachedMediaPath(conceptId: String, path: String?)

    @Query("UPDATE concepts SET last_shown_at = :nowMillis WHERE id = :conceptId")
    suspend fun markAsShown(conceptId: String, nowMillis: Long)

    @Transaction
    suspend fun upsertConceptAggregate(
        concept: ConceptEntity,
        citations: List<CitationEntity>,
        links: List<SearchLinkEntity>,
        relations: List<ConceptRelationEntity>
    ) {
        val existing = getConceptById(concept.id)
        val merged = if (existing != null) {
            concept.copy(
                cachedMediaPath = concept.cachedMediaPath ?: existing.cachedMediaPath,
                masteryWeight = existing.masteryWeight,
                reviewCount = existing.reviewCount,
                lastShownAt = existing.lastShownAt,
                nextDueAt = existing.nextDueAt
            )
        } else {
            concept
        }
        upsertConcept(merged)
        deleteCitationsForConcept(merged.id)
        insertCitations(citations)
        deleteSearchLinksForConcept(merged.id)
        insertSearchLinks(links)
        deleteRelationsForConcept(merged.id)
        insertRelations(relations)
    }

    @Query(
        """
        SELECT * FROM concepts
        WHERE (:courseFilter IS NULL OR course = :courseFilter)
          AND next_due_at <= :nowMillis
        ORDER BY (mastery_weight * difficulty) DESC, last_shown_at ASC
        LIMIT :poolSize
        """
    )
    suspend fun getDueCandidatePool(
        nowMillis: Long,
        courseFilter: String?,
        poolSize: Int = 10
    ): List<ConceptEntity>

    @Query(
        """
        SELECT * FROM concepts
        WHERE (:courseFilter IS NULL OR course = :courseFilter)
        ORDER BY last_shown_at ASC, (mastery_weight * difficulty) DESC
        LIMIT :poolSize
        """
    )
    suspend fun getFallbackCandidatePool(
        courseFilter: String?,
        poolSize: Int = 6
    ): List<ConceptEntity>

    @Query(
        """
        UPDATE concepts
        SET mastery_weight = :newWeight,
            review_count = review_count + 1,
            last_shown_at = :nowMillis,
            next_due_at = :nextDueAt
        WHERE id = :conceptId
        """
    )
    suspend fun recordReview(
        conceptId: String,
        newWeight: Double,
        nowMillis: Long,
        nextDueAt: Long
    )
}

@Database(
    entities = [
        ConceptEntity::class,
        CitationEntity::class,
        SearchLinkEntity::class,
        ConceptRelationEntity::class,
        ImportBatchEntity::class,
        ImportQuarantineEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class TesDatabase : RoomDatabase() {
    abstract fun tesDao(): TesDao
}
