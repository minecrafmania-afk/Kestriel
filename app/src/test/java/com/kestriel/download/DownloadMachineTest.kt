package com.kestriel.download

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DownloadMachineTest {
    private fun task(id: String, status: TaskStatus, created: Long = id.toLong()) =
        TaskSnapshot(id, "https://example.com/$id", "$id.bin", status, createdAt = created, updatedAt = created)

    @Test
    fun rejectsOpenDuplicateAndPromotesWaiting() {
        val open = listOf(task("1", TaskStatus.DOWNLOADING))
        assertThat(isOpenDuplicate(open, "https://example.com/1")).isTrue()
        assertThat(isOpenDuplicate(open, "https://example.com/2")).isFalse()

        val queue = listOf(
            task("1", TaskStatus.DOWNLOADING, 1),
            task("2", TaskStatus.WAITING, 2),
            task("3", TaskStatus.WAITING, 3),
            task("4", TaskStatus.WAITING, 4),
        )
        val next = promote(queue, 99)
        assertThat(next.count { it.status == TaskStatus.PROCESSING }).isEqualTo(1)
        assertThat(next.first { it.id == "2" }.status).isEqualTo(TaskStatus.PROCESSING)
    }

    @Test
    fun resumePlan() {
        assertThat(resumePlan(0, 200)).isEqualTo("append")
        assertThat(resumePlan(100, 206)).isEqualTo("append")
        assertThat(resumePlan(100, 200)).isEqualTo("restart")
    }
}
