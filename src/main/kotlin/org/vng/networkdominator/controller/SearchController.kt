package org.vng.networkdominator.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.vng.networkdominator.dto.response.SearchResultResponse
import org.vng.networkdominator.service.SearchService

@RestController
@RequestMapping("/api/search")
class SearchController(
    private val searchService: SearchService
) {

    @GetMapping
    fun search(
        @RequestParam("query") query: String,
        @RequestParam(value = "folder", defaultValue = "") folder: String
    ): ResponseEntity<SearchResultResponse> {
        val results = searchService.search(query, folder)
        return ResponseEntity.ok(SearchResultResponse(query = query, results = results))
    }

    @GetMapping("/suggest")
    fun getSuggestions(@RequestParam("query") query: String): ResponseEntity<List<String>> {
        val suggestions = searchService.getSuggestions(query)
        return ResponseEntity.ok(suggestions)
    }
}