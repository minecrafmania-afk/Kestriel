package com.kestriel.download

/** Pure download queue machine — JVM unit tested. */

enum class TaskStatus {
    WAITING, PROCESSING, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELLED
}

data class TaskSnapshot(
    val id: String,
    val url: String,
    val filename: String,
    val status: TaskStatus,
    val bytesDone: Long = 0,
    val bytesTotal: Long? = null,
    val error: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

const val ACTIVE_LIMIT = 2

fun normalizeUrl(url: String): String = url.trim()

fun isOpenDuplicate(tasks: List<TaskSnapshot>, url: String): Boolean {
    val n = normalizeUrl(url)
    return tasks.any {
        normalizeUrl(it.url) == n &&
            it.status != TaskStatus.COMPLETED &&
            it.status != TaskStatus.FAILED &&
            it.status != TaskStatus.CANCELLED
    }
}

fun promote(tasks: List<TaskSnapshot>, now: Long): List<TaskSnapshot> {
    val active = tasks.count {
        it.status == TaskStatus.DOWNLOADING || it.status == TaskStatus.PROCESSING
    }
    if (active >= ACTIVE_LIMIT) return tasks
    val waiting = tasks
        .filter { it.status == TaskStatus.WAITING }
        .sortedBy { it.createdAt }
    if (waiting.isEmpty()) return tasks
    val slots = ACTIVE_LIMIT - active
    val promoteIds = waiting.take(slots).map { it.id }.toSet()
    return tasks.map { task ->
        if (task.id in promoteIds) {
            task.copy(status = TaskStatus.PROCESSING, updatedAt = now)
        } else {
            task
        }
    }
}

fun pauseTask(tasks: List<TaskSnapshot>, id: String, now: Long): List<TaskSnapshot> =
    tasks.map {
        if (it.id == id && (it.status == TaskStatus.DOWNLOADING || it.status == TaskStatus.PROCESSING || it.status == TaskStatus.WAITING)) {
            it.copy(status = TaskStatus.PAUSED, updatedAt = now)
        } else {
            it
        }
    }

fun resumeTask(tasks: List<TaskSnapshot>, id: String, now: Long): List<TaskSnapshot> =
    promote(
        tasks.map {
            if (it.id == id && it.status == TaskStatus.PAUSED) {
                it.copy(status = TaskStatus.WAITING, updatedAt = now)
            } else {
                it
            }
        },
        now,
    )

fun cancelTask(tasks: List<TaskSnapshot>, id: String, now: Long): List<TaskSnapshot> =
    tasks.map {
        if (it.id == id && it.status != TaskStatus.COMPLETED) {
            it.copy(status = TaskStatus.CANCELLED, updatedAt = now)
        } else {
            it
        }
    }

/** Range response handling: 206 append, 200 with prior bytes restart. */
fun resumePlan(bytesDone: Long, responseStatus: Int): String = when {
    bytesDone <= 0L -> "append"
    responseStatus == 206 -> "append"
    responseStatus == 200 -> "restart"
    else -> "restart"
}
