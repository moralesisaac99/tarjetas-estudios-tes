package com.tes.app.core.media.open_image_fetcher

import com.tes.app.core.media.local_store.LocalMediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class WikimediaImageFetcher(
    private val mediaStore: LocalMediaStore,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    private val allowedMimes = mapOf(
        "image/jpeg" to "jpg",
        "image/png" to "png",
        "image/webp" to "webp"
    )

    suspend fun fetchAndCache(conceptId: String, searchQuery: String): File? =
        withContext(Dispatchers.IO) {
            mediaStore.findWikiCache(conceptId)?.let { return@withContext it }

            val candidate = findBestImageCandidate(searchQuery) ?: return@withContext null
            downloadToCache(conceptId, candidate.url, candidate.extension)
        }

    private fun findBestImageCandidate(searchQuery: String): ImageCandidate? {
        val encoded = URLEncoder.encode(searchQuery.trim(), Charsets.UTF_8.name())
        val endpoint =
            "https://commons.wikimedia.org/w/api.php" +
                "?action=query&format=json&generator=search&gsrnamespace=6&gsrlimit=6" +
                "&gsrsearch=$encoded&prop=imageinfo&iiprop=url|mime&iiurlwidth=1080"

        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", USER_AGENT)
        }

        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val root = json.parseToJsonElement(body).jsonObject
            val pages = root["query"]?.jsonObject?.get("pages")?.jsonObject ?: return null

            // Ordenar por el campo 'index' de MediaWiki para respetar relevancia real
            val sortedPages = pages.values
                .map { it.jsonObject }
                .sortedBy { it["index"]?.jsonPrimitive?.intOrNull ?: Int.MAX_VALUE }

            sortedPages.firstNotNullOfOrNull { pageObj ->
                val info = pageObj["imageinfo"]
                    ?.jsonArray
                    ?.firstOrNull()
                    ?.jsonObject ?: return@firstNotNullOfOrNull null

                val mime = info["mime"]?.jsonPrimitive?.content ?: return@firstNotNullOfOrNull null
                val ext = allowedMimes[mime] ?: return@firstNotNullOfOrNull null
                val url = info["thumburl"]?.jsonPrimitive?.content
                    ?: info["url"]?.jsonPrimitive?.content
                    ?: return@firstNotNullOfOrNull null

                ImageCandidate(url = url, extension = ext)
            }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun downloadToCache(
        conceptId: String,
        imageUrl: String,
        extension: String
    ): File? {
        val connection = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", USER_AGENT)
        }

        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            connection.inputStream.use { stream ->
                mediaStore.saveWikiCache(conceptId, extension, stream)
            }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private data class ImageCandidate(val url: String, val extension: String)

    companion object {
        private const val USER_AGENT = "TES-Android/1.0 (Tarjetas de estudios - Local Study App)"
    }
}
