package org.vng.networkdominator.service.impl

import mu.KotlinLogging
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.vng.networkdominator.dto.response.SearchResultResponse
import org.vng.networkdominator.service.SearchService
import org.vng.networkdominator.util.PathUtils
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.*

@Service
class SearchServiceImpl(
    private val storagePath: Path
) : SearchService {

    private val logger = KotlinLogging.logger {}
    private val searchIndex = ConcurrentHashMap<String, SearchIndexEntry>()
    private val fileNameIndex = ConcurrentHashMap<String, MutableSet<String>>()

    data class SearchIndexEntry(
        val name: String,
        val path: String,
        val isDirectory: Boolean,
        val size: Long?,
        val contentType: String?,
        val folderPath: String
    )

    override fun search(query: String, folder: String): List<SearchResultResponse.SearchResult> {
        val lowerQuery = query.lowercase()
        val results = mutableListOf<SearchResultResponse.SearchResult>()

        searchIndex.values.forEach { entry ->
            if (entry.name.lowercase().contains(lowerQuery)) {
                if (folder.isEmpty() || entry.folderPath.startsWith(folder)) {
                    results.add(
                        SearchResultResponse.SearchResult(
                            name = entry.name,
                            path = entry.path,
                            isDirectory = entry.isDirectory,
                            size = entry.size,
                            contentType = entry.contentType,
                            folderPath = entry.folderPath
                        )
                    )
                }
            }
        }

        return results.sortedBy { it.name.lowercase() }
    }

    override fun getSuggestions(query: String): List<String> {
        val lowerQuery = query.lowercase()
        val suggestions = mutableSetOf<String>()

        searchIndex.values.forEach { entry ->
            val name = entry.name.lowercase()
            if (name.startsWith(lowerQuery) || name.contains(lowerQuery)) {
                suggestions.add(entry.name)
            }
        }

        return suggestions.take(10)
    }

    override fun rebuildIndex() {
        searchIndex.clear()
        fileNameIndex.clear()

        Files.walk(storagePath).use { stream ->
            stream.forEach { path ->
                val relativePath = storagePath.relativize(path).toString().replace("\\", "/")
                if (relativePath.isEmpty()) return@forEach

                val isDirectory = path.isDirectory()
                val name = path.name
                val folderPath = if (isDirectory) relativePath else path.parent?.let { storagePath.relativize(it).toString().replace("\\", "/") } ?: ""

                val entry = SearchIndexEntry(
                    name = name,
                    path = relativePath,
                    isDirectory = isDirectory,
                    size = if (isDirectory) null else path.fileSize(),
                    contentType = if (isDirectory) "application/x-directory" else Files.probeContentType(path) ?: "application/octet-stream",
                    folderPath = folderPath
                )

                searchIndex[relativePath] = entry
                fileNameIndex.getOrPut(name.lowercase()) { mutableSetOf() }.add(relativePath)
            }
        }

        logger.info { "Search index rebuilt with ${searchIndex.size} entries" }
    }

    @Scheduled(fixedDelay = 300000) // Every 5 minutes
    fun scheduledIndexRebuild() {
        rebuildIndex()
    }

    init {
        rebuildIndex()
    }
}