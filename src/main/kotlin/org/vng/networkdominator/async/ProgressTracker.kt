package org.vng.networkdominator.async

import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentHashMap

@Component
class ProgressTracker {

    private val operations = ConcurrentHashMap<String, OperationProgress>()

    data class OperationProgress(
        val operationId: String,
        val type: String,
        var status: Status,
        var current: Long = 0,
        var total: Long = 0,
        var currentItem: String? = null,
        val startTime: Long = System.currentTimeMillis(),
        var endTime: Long? = null
    ) {
        enum class Status {
            PENDING, RUNNING, COMPLETED, FAILED
        }

        val percentage: Int
            get() = if (total > 0) ((current * 100) / total).toInt() else 0

        val duration: Long
            get() = (endTime ?: System.currentTimeMillis()) - startTime
    }

    fun startOperation(type: String, total: Long = 0): String {
        val operationId = generateOperationId()
        operations[operationId] = OperationProgress(
            operationId = operationId,
            type = type,
            status = OperationProgress.Status.RUNNING,
            total = total
        )
        return operationId
    }

    fun updateProgress(operationId: String, current: Long, currentItem: String? = null) {
        operations[operationId]?.let {
            operations[operationId] = it.copy(
                current = current,
                currentItem = currentItem
            )
        }
    }

    fun incrementProgress(operationId: String, delta: Long = 1, currentItem: String? = null) {
        operations[operationId]?.let {
            operations[operationId] = it.copy(
                current = it.current + delta,
                currentItem = currentItem
            )
        }
    }

    fun completeOperation(operationId: String) {
        operations[operationId]?.let {
            operations[operationId] = it.copy(
                status = OperationProgress.Status.COMPLETED,
                endTime = System.currentTimeMillis(),
                current = it.total
            )
        }
    }

    fun failOperation(operationId: String) {
        operations[operationId]?.let {
            operations[operationId] = it.copy(
                status = OperationProgress.Status.FAILED,
                endTime = System.currentTimeMillis()
            )
        }
    }

    fun getProgress(operationId: String): OperationProgress? = operations[operationId]

    fun getAllProgress(): List<OperationProgress> = operations.values.toList()

    fun removeOperation(operationId: String) {
        operations.remove(operationId)
    }

    fun cleanupCompleted(maxAgeMs: Long = 300000) {
        val cutoff = System.currentTimeMillis() - maxAgeMs
        operations.entries.removeIf { (_, op) ->
            op.status in setOf(OperationProgress.Status.COMPLETED, OperationProgress.Status.FAILED) &&
                    (op.endTime ?: 0) < cutoff
        }
    }

    private fun generateOperationId(): String {
        return "op-${System.currentTimeMillis()}-${(Math.random() * 10000).toInt()}"
    }
}