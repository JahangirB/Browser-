package com.waypoint.nav.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** One shared HTTP client. Every call runs off the main thread and throws IOException on failure. */
object Http {
    private const val USER_AGENT = "Waypoint/0.1 (Android navigation app)"
    private val json = "application/json".toMediaType()

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): String = send(url, headers, null)

    suspend fun postJson(url: String, body: String, headers: Map<String, String> = emptyMap()): String =
        send(url, headers, body.toRequestBody(json))

    suspend fun postForm(url: String, fields: Map<String, String>): String =
        send(url, emptyMap(), FormBody.Builder().apply { fields.forEach { (k, v) -> add(k, v) } }.build())

    private suspend fun send(url: String, headers: Map<String, String>, body: RequestBody?): String =
        withContext(Dispatchers.IO) {
            val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).apply {
                headers.forEach { (k, v) -> header(k, v) }
                if (body != null) post(body)
            }.build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code} from ${req.url.host}")
                text
            }
        }
}
