package org.vng.networkdominator.dto.request

data class SearchRequest(
    val query: String,
    val folder: String? = null,
    val fileTypes: List<String>? = null,
    val maxResults: Int = 100
)