package com.kestriel.cobalt

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CobaltClientTest {
    @Test
    fun parsesTunnelPickerError() {
        val tunnel = CobaltClient.parseCobalt("""{"status":"tunnel","url":"https://cdn/x","filename":"a.mp4"}""")
        assertThat(tunnel).isInstanceOf(CobaltResult.Tunnel::class.java)

        val picker = CobaltClient.parseCobalt(
            """{"status":"picker","picker":[{"type":"video","url":"https://a"},{"type":"video","url":"https://b"}]}""",
        )
        assertThat(picker).isInstanceOf(CobaltResult.Picker::class.java)
        assertThat((picker as CobaltResult.Picker).items).hasSize(2)

        val err = CobaltClient.parseCobalt("""{"status":"error","error":{"code":"error.api.fetch.empty"}}""")
        assertThat(err).isInstanceOf(CobaltResult.Error::class.java)
    }
}
