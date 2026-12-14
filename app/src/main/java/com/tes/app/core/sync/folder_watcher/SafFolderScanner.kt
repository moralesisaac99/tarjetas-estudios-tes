package com.tes.app.core.sync.folder_watcher

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.tes.app.core.media.local_store.LocalMediaStore
import com.tes.app.core.sync.importer.ImportOutcome
import com.tes.app.core.sync.importer.PackImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SyncReport(
    val importedPacks: Int,
    val importedConcepts: Int,
    val skippedUnchanged: Int,
    val quarantinedPacks: Int,
    val syncedMediaFiles: Int,
    val errors: List<String>
)

class SafFolderScanner(
    private val context: Context,
    private val packImporter: PackImporter,
    private val mediaStore: LocalMediaStore
) {
    private val allowedImageExtensions = setOf("png", "jpg", "jpeg", "webp")

    suspend fun scanRootFolder(treeUri: Uri): SyncReport = withContext(Dispatchers.IO) {
        val rootDir = DocumentFile.fromTreeUri(context, treeUri)
            ?: return@withContext SyncReport(
                importedPacks = 0,
                importedConcepts = 0,
                skippedUnchanged = 0,
                quarantinedPacks = 0,
                syncedMediaFiles = 0,
                errors = listOf("No se pudo abrir la carpeta seleccionada (permiso SAF revocado).")
            )

        val errors = mutableListOf<String>()
        var syncedMedia = 0

        // 1. Sincronizar carpeta media/ (Capa 3)
        val mediaDir = rootDir.findFile("media")?.takeIf { it.isDirectory }
        mediaDir?.listFiles()?.forEach { doc ->
            val name = doc.name ?: return@forEach
            val ext = name.substringAfterLast('.', "").lowercase()
            if (!doc.isFile || ext !in allowedImageExtensions) return@forEach

            val existing = mediaStore.findUserMediaByName(name)
            val needsCopy = existing == null || existing.length() != doc.length()
            if (needsCopy) {
                runCatching {
                    context.contentResolver.openInputStream(doc.uri)?.use { stream ->
                        if (mediaStore.saveUserMedia(name, stream) != null) {
                            syncedMedia++
                        }
                    }
                }.onFailure { err ->
                    errors.add("Media '$name': ${err.message}")
                }
            }
        }

        // 2. Recolectar archivos JSON en inbox/ (o en la raiz si inbox/ no existe)
        val inboxDir = rootDir.findFile("inbox")?.takeIf { it.isDirectory } ?: rootDir
        val jsonFiles = inboxDir.listFiles()
            .filter { it.isFile && (it.name?.endsWith(".json", ignoreCase = true) == true) }
            .sortedBy { it.name }

        var importedPacks = 0
        var importedConcepts = 0
        var skippedUnchanged = 0
        var quarantined = 0

        for (doc in jsonFiles) {
            val fileName = doc.name ?: continue
            val rawJsonResult = runCatching {
                context.contentResolver.openInputStream(doc.uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
            }
            if (rawJsonResult.isFailure) {
                errors.add("Lectura '$fileName': ${rawJsonResult.exceptionOrNull()?.message}")
                continue
            }
            val rawJson = rawJsonResult.getOrNull()

            if (rawJson.isNullOrBlank()) {
                errors.add("Archivo vacio: '$fileName'")
                continue
            }

            when (val outcome = packImporter.importRawJson(fileName = fileName, rawJson = rawJson)) {
                is ImportOutcome.Imported -> {
                    importedPacks++
                    importedConcepts += outcome.count
                }
                is ImportOutcome.SkippedUnchanged -> skippedUnchanged++
                is ImportOutcome.Quarantined -> {
                    quarantined++
                    errors.add("Cuarentena '$fileName': ${outcome.reason}")
                }
            }
        }

        SyncReport(
            importedPacks = importedPacks,
            importedConcepts = importedConcepts,
            skippedUnchanged = skippedUnchanged,
            quarantinedPacks = quarantined,
            syncedMediaFiles = syncedMedia,
            errors = errors
        )
    }
}
