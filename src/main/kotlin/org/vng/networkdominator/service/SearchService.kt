package org.vng.networkdominator.service

import org.vng.networkdominator.dto.response.SearchResultResponse

interface SearchService {
    fun search(query: String, folder: String): List<SearchResultResponse.SearchResult>
    fun getSuggestions(query: String): List<String>
    fun rebuildIndex()
}