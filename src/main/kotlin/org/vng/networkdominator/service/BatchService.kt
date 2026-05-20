package org.vng.networkdominator.service

import org.vng.networkdominator.dto.request.BatchOperationRequest
import org.vng.networkdominator.dto.response.BatchOperationResponse
import java.io.OutputStream

interface BatchService {
    fun batchDelete(request: BatchOperationRequest, clientIp: String): BatchOperationResponse
    fun batchMove(request: BatchOperationRequest, clientIp: String): BatchOperationResponse
    fun batchCopy(request: BatchOperationRequest, clientIp: String): BatchOperationResponse
    fun batchDownload(paths: List<String>, outputStream: OutputStream)
}