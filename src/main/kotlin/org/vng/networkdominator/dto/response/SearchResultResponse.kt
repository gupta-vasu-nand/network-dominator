package org.vng.networkdominator.dto.response

data class SearchResultResponse(
    val query: String,
    val results: List<SearchResult>
) {
    data class SearchResult(
        val name: String,
        val path: String,
        val isDirectory: Boolean,
        val size: Long?,
        val contentType: String?,
        val folderPath: String
    )
}