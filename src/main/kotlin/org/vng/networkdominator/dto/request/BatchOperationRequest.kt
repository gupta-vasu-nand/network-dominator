package org.vng.networkdominator.dto.request

data class BatchOperationRequest(
    val paths: List<String>,
    val destinationPath: String? = null,
    val isDirectory: Boolean? = null
)