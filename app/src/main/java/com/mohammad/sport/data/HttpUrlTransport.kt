package com.mohammad.sport.data

import com.mohammad.sport.domain.HttpTransport
import com.mohammad.sport.domain.NetworkBlockReason
import com.mohammad.sport.domain.NetworkDecision
import com.mohammad.sport.domain.NetworkGate
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** أي مكالمة منعت [NetworkGate] بترمي دي، عشان السبب يوصل للواجهة بدل ما يبان فشل شبكة غامض. */
class NetworkBlockedException(val reason: NetworkBlockReason) : IOException("network blocked: $reason")

/**
 * أصغر نقل HTTP ممكن: HttpURLConnection، مفيش مكتبة زيادة.
 * بيتنادى من Dispatchers.IO في [com.mohammad.sport.data.OffSearchRepository]، وبيقطع بعد 8 ثواني
 * عشان البحث ما يعلّقش لو الشبكة وحشة.
 *
 * ده **المكان الوحيد** في التطبيق اللي بيفتح اتصال شبكة، وده اللي [com.mohammad.sport.NetworkPolicyTest]
 * بيتأكد منه. أي اتصال جديد لازم يمر من هنا ومن [NetworkGate].
 */
class HttpUrlTransport(
    private val timeoutMs: Int = 8_000,
    private val gate: NetworkGate = NetworkGate.shared,
    private val key: String = NetworkGate.KEY_OFF_SEARCH,
) : HttpTransport {
    override fun get(url: String, userAgent: String): Pair<Int, String> {
        when (val decision = gate.check(key)) {
            is NetworkDecision.Blocked -> throw NetworkBlockedException(decision.reason)
            NetworkDecision.Allowed -> gate.recordCall(key)
        }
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
            if (status in 200..299) gate.recordSuccess(key) else gate.recordFailure(key)
            status to body
        } catch (error: IOException) {
            gate.recordFailure(key)
            throw error
        } finally {
            connection.disconnect()
        }
    }
}
