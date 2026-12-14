package com.tes.app.core.media.local_store

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

class LocalMediaStore(context: Context) {

    private val userMediaDir = File(context.filesDir, "user_media").apply { mkdirs() }
    private val wikiCacheDir = File(context.filesDir, "wiki_cache").apply { mkdirs() }
    private val safeNameRegex = Regex("^[a-zA-Z0-9._-]+$")
    private val supportedExtensions = listOf("png", "jpg", "jpeg", "webp")

    fun sanitizeFileName(rawName: String): String? {
        val base = File(rawName.trim()).name
        if (base.isBlank() || !safeNameRegex.matches(base)) return null
        return base
    }

    suspend fun saveUserMedia(rawName: String, input: InputStream): File? = withContext(Dispatchers.IO) {
        val safeName = sanitizeFileName(rawName) ?: return@withContext null
        val target = File(userMediaDir, safeName)
        input.use { stream ->
            target.outputStream().use { out -> stream.copyTo(out) }
        }
        target
    }

    fun findUserMediaByName(rawName: String?): File? {
        if (rawName.isNullOrBlank()) return null
        val safeName = sanitizeFileName(rawName) ?: return null
        val file = File(userMediaDir, safeName)
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    fun findManualOverrideForConcept(conceptId: String): File? {
        val safeId = sanitizeFileName(conceptId) ?: return null
        for (ext in supportedExtensions) {
            val candidate = File(userMediaDir, "$safeId.$ext")
            if (candidate.exists() && candidate.length() > 0L) return candidate
        }
        return null
    }

    suspend fun saveWikiCache(conceptId: String, extension: String, input: InputStream): File? =
        withContext(Dispatchers.IO) {
            val safeId = sanitizeFileName(conceptId) ?: return@withContext null
            val cleanExt = extension.lowercase().takeIf { it in supportedExtensions } ?: "jpg"
            val target = File(wikiCacheDir, "$safeId.$cleanExt")
            input.use { stream ->
                target.outputStream().use { out -> stream.copyTo(out) }
            }
            target
        }

    fun findWikiCache(conceptId: String): File? {
        val safeId = sanitizeFileName(conceptId) ?: return null
        for (ext in supportedExtensions) {
            val candidate = File(wikiCacheDir, "$safeId.$ext")
            if (candidate.exists() && candidate.length() > 0L) return candidate
        }
        return null
    }

    suspend fun clearWikiCacheForConcept(conceptId: String) = withContext(Dispatchers.IO) {
        val safeId = sanitizeFileName(conceptId) ?: return@withContext
        supportedExtensions.forEach { ext ->
            File(wikiCacheDir, "$safeId.$ext").delete()
        }
    }
}
