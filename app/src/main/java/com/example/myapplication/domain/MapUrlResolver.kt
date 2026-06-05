package com.example.myapplication.domain

import java.net.HttpURLConnection
import java.net.URL

object MapUrlResolver {
    fun resolve(url: String, maxRedirects: Int = 6): Result<String> = runCatching {
        var current = url
        repeat(maxRedirects) {
            val connection = (URL(current).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 5_000
                readTimeout = 5_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "FakeGpsNoAd/1.0")
            }
            connection.use {
                val location = it.getHeaderField("Location")
                if (location.isNullOrBlank()) {
                    return@runCatching current
                }
                current = URL(URL(current), location).toString()
            }
        }
        current
    }

    private inline fun <T : HttpURLConnection, R> T.use(block: (T) -> R): R {
        try {
            return block(this)
        } finally {
            disconnect()
        }
    }
}
