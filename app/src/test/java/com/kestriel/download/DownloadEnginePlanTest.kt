package com.kestriel.download

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** Engine uses pure resumePlan — keep regression coverage at JVM layer. */
class DownloadEnginePlanTest {
    @Test
    fun rangeSemantics() {
        assertThat(resumePlan(0, 200)).isEqualTo("append")
        assertThat(resumePlan(500, 206)).isEqualTo("append")
        assertThat(resumePlan(500, 200)).isEqualTo("restart")
        assertThat(resumePlan(500, 416)).isEqualTo("restart")
    }
}
