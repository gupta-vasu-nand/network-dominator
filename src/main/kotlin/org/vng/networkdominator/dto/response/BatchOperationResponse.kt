package org.vng.networkdominator.dto.response

data class BatchOperationResponse(
    val success: Boolean,
    val results: List<OperationResult>,
    val message: String
) {
    data class OperationResult(
        val path: String,
        val success: Boolean,
        val message: String
    )
}