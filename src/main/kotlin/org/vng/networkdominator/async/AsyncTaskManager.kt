package org.vng.networkdominator.async

import mu.KotlinLogging
import org.springframework.stereotype.Component
import java.util.concurrent.ConcurrentHashMap

@Component
class AsyncTaskManager {

    private val logger = KotlinLogging.logger {}
    private val tasks = ConcurrentHashMap<String, AsyncTask>()

    data class AsyncTask(
        val taskId: String,
        val type: String,
        var status: TaskStatus,
        var progress: Int = 0,
        var totalItems: Int = 0,
        var processedItems: Int = 0,
        val startTime: Long = System.currentTimeMillis(),
        var endTime: Long? = null,
        var error: String? = null
    )

    enum class TaskStatus {
        PENDING, RUNNING, COMPLETED, FAILED, CANCELLED
    }

    fun createTask(type: String, totalItems: Int = 0): String {
        val taskId = generateTaskId()
        tasks[taskId] = AsyncTask(
            taskId = taskId,
            type = type,
            status = TaskStatus.PENDING,
            totalItems = totalItems
        )
        logger.info { "Created async task: $taskId ($type)" }
        return taskId
    }

    fun startTask(taskId: String) {
        tasks[taskId]?.let {
            tasks[taskId] = it.copy(status = TaskStatus.RUNNING)
            logger.debug { "Started task: $taskId" }
        }
    }

    fun updateProgress(taskId: String, processedItems: Int) {
        tasks[taskId]?.let { task ->
            val progress = if (task.totalItems > 0) {
                (processedItems * 100) / task.totalItems
            } else {
                0
            }
            tasks[taskId] = task.copy(
                processedItems = processedItems,
                progress = progress
            )
        }
    }

    fun completeTask(taskId: String) {
        tasks[taskId]?.let {
            tasks[taskId] = it.copy(
                status = TaskStatus.COMPLETED,
                endTime = System.currentTimeMillis(),
                progress = 100,
                processedItems = it.totalItems
            )
            logger.info { "Completed task: $taskId" }
        }
    }

    fun failTask(taskId: String, error: String) {
        tasks[taskId]?.let {
            tasks[taskId] = it.copy(
                status = TaskStatus.FAILED,
                endTime = System.currentTimeMillis(),
                error = error
            )
            logger.error { "Failed task: $taskId - $error" }
        }
    }

    fun cancelTask(taskId: String) {
        tasks[taskId]?.let {
            tasks[taskId] = it.copy(
                status = TaskStatus.CANCELLED,
                endTime = System.currentTimeMillis()
            )
            logger.info { "Cancelled task: $taskId" }
        }
    }

    fun getTask(taskId: String): AsyncTask? = tasks[taskId]

    fun getAllTasks(): List<AsyncTask> = tasks.values.toList()

    fun cleanupOldTasks(maxAgeMs: Long = 3600000) {
        val cutoff = System.currentTimeMillis() - maxAgeMs
        tasks.entries.removeIf { (_, task) ->
            (task.endTime ?: task.startTime) < cutoff
        }
    }

    private fun generateTaskId(): String {
        return "${System.currentTimeMillis()}-${(Math.random() * 10000).toInt()}"
    }
}