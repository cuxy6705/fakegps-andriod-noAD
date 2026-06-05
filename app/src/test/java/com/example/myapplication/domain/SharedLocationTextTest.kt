package com.example.myapplication.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedLocationTextTest {
    @Test
    fun combinesShareTitleAndText() {
        val result = SharedLocationText.from(
            title = "Taipei 101",
            text = "https://www.google.com/maps/@25.0330,121.5654,17z",
        )

        assertEquals(
            "Taipei 101\nhttps://www.google.com/maps/@25.0330,121.5654,17z",
            result,
        )
    }

    @Test
    fun ignoresBlankTitle() {
        val result = SharedLocationText.from(
            title = " ",
            text = "25.0330, 121.5654",
        )

        assertEquals("25.0330, 121.5654", result)
    }

    @Test
    fun extractsFirstUrlFromAddressAndShortLink() {
        val result = SharedLocationText.firstUrl(
            """
            Some address
            https://goo.gl/maps/BBaKE4VVseiEaaSc7
            """.trimIndent(),
        )

        assertEquals("https://goo.gl/maps/BBaKE4VVseiEaaSc7", result)
    }

    @Test
    fun returnsNullWhenTextHasNoUrl() {
        assertNull(SharedLocationText.firstUrl("Some address only"))
    }

    @Test
    fun extractsFirstNonUrlLineAsAddressQuery() {
        val result = SharedLocationText.firstAddressQuery(
            """
            八木機械店工場
            https://maps.app.goo.gl/YLMhbGdH62cPkcDR6
            https://www.google.com/maps/place/something
            """.trimIndent(),
        )

        assertEquals("八木機械店工場", result)
    }
}
