package com.mohammad.sport.data

import com.mohammad.sport.domain.HttpTransport
import java.net.HttpURLConnection
import java.net.URL

/**
 * أصغر نقل HTTP ممكن: HttpURLConnection، مفيش مكتبة زيادة.
 * بيتنادى من Dispatchers.IO في [OffSearchRepository]، وبيقطع بعد 8 ثواني
 * عشان البحث ما يعلّقش لو الشبكة وحشة.
 */
class HttpUrlTransport(private val timeoutMs: Int = 8_000) : HttpTransport {
    override fun get(url: String, userAgent: String): Pair<Int, String> {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            status to body
        } finally {
            connection.disconnect()
        }
    }
}
