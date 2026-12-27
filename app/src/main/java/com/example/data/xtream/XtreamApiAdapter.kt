package com.example.data.xtream

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.InetAddress
import java.util.concurrent.TimeUnit

data class XtreamTestResult(
    val success: Boolean,
    val message: String,
    val accountStatus: String = "",
    val liveCategoriesCount: Int = 0,
    val liveStreamsCount: Int = 0,
    val vodCategoriesCount: Int = 0,
    val vodStreamsCount: Int = 0,
    val seriesCategoriesCount: Int = 0,
    val seriesCount: Int = 0,
    val sampleChannels: List<XtreamLivePreview> = emptyList(),
)

data class XtreamLivePreview(
    val streamId: String,
    val name: String,
    val categoryId: String,
    val hasArchive: Boolean,
    val archiveDays: Int,
)

/**
 * Modular Xtream Codes API adapter.
 * Credentials are passed strictly in-memory for testing/admin verification
 * and are NEVER hardcoded, persisted to SharedPreferences, or written to logs.
 */
class XtreamApiAdapter(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()
) {
    suspend fun testConnection(
        rawServerUrl: String,
        username: String,
        password: String
    ): XtreamTestResult = withContext(Dispatchers.IO) {
        val baseUrl = rawServerUrl.trim().trimEnd('/')
        val user = username.trim()
        val pass = password.trim()

        if (baseUrl.isEmpty() || user.isEmpty() || pass.isEmpty()) {
            return@withContext XtreamTestResult(
                success = false,
                message = "Server manzili, login va parolni kiriting."
            )
        }

        val parsed = baseUrl.toHttpUrlOrNull()
        if (parsed == null || parsed.scheme != "https") {
            return@withContext XtreamTestResult(
                success = false,
                message = "Xavfsizlik uchun faqat https:// bilan boshlanuvchi server manzili qabul qilinadi."
            )
        }

        if (isDisallowedHost(parsed.host)) {
            return@withContext XtreamTestResult(
                success = false,
                message = "Ichki yoki lokal tarmoq manzillariga so‘rov yuborish taqiqlangan."
            )
        }

        try {
            val authBody = fetchAction(parsed.toString(), user, pass, action = null)
            val authJson = JSONObject(authBody)
            val userInfo = authJson.optJSONObject("user_info")
                ?: return@withContext XtreamTestResult(
                    success = false,
                    message = "Javobda user_info topilmadi. Server Xtream Codes API bilan mos emas."
                )

            val status = userInfo.optString("status", "Unknown")
            val authFlag = userInfo.optInt("auth", 0)
            if (authFlag != 1) {
                return@withContext XtreamTestResult(
                    success = false,
                    message = "Autentifikatsiya rad etildi (status: $status)."
                )
            }

            val liveCats = parseArraySize(safeFetch(parsed.toString(), user, pass, "get_live_categories"))
            val liveRaw = safeFetch(parsed.toString(), user, pass, "get_live_streams")
            val liveStreams = parseLiveStreams(liveRaw)
            val vodCats = parseArraySize(safeFetch(parsed.toString(), user, pass, "get_vod_categories"))
            val vodStreams = parseArraySize(safeFetch(parsed.toString(), user, pass, "get_vod_streams"))
            val seriesCats = parseArraySize(safeFetch(parsed.toString(), user, pass, "get_series_categories"))
            val seriesCount = parseArraySize(safeFetch(parsed.toString(), user, pass, "get_series"))

            XtreamTestResult(
                success = true,
                message = "Xtream API muvaffaqiyatli ulandi ($status).",
                accountStatus = status,
                liveCategoriesCount = liveCats,
                liveStreamsCount = liveStreams.first,
                vodCategoriesCount = vodCats,
                vodStreamsCount = vodStreams,
                seriesCategoriesCount = seriesCats,
                seriesCount = seriesCount,
                sampleChannels = liveStreams.second
            )
        } catch (e: Exception) {
            XtreamTestResult(
                success = false,
                message = "Ulanish xatosi: ${e.localizedMessage ?: "Server javob bermadi"}"
            )
        }
    }

    private fun safeFetch(baseUrl: String, user: String, pass: String, action: String): String? =
        try {
            fetchAction(baseUrl, user, pass, action)
        } catch (_: Exception) {
            null
        }

    private fun fetchAction(baseUrl: String, user: String, pass: String, action: String?): String {
        val urlBuilder = "${baseUrl.trimEnd('/')}/player_api.php"
            .toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("username", user)
            ?.addQueryParameter("password", pass)
            ?: throw IllegalArgumentException("Noto‘g‘ri server URL")

        if (!action.isNullOrBlank()) {
            urlBuilder.addQueryParameter("action", action)
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .get()
            .header("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}")
            }
            return response.body?.string() ?: ""
        }
    }

    private fun parseArraySize(json: String?): Int {
        if (json.isNullOrBlank()) return 0
        return try {
            JSONArray(json).length()
        } catch (_: Exception) {
            0
        }
    }

    private fun parseLiveStreams(json: String?): Pair<Int, List<XtreamLivePreview>> {
        if (json.isNullOrBlank()) return 0 to emptyList()
        return try {
            val arr = JSONArray(json)
            val previews = mutableListOf<XtreamLivePreview>()
            val limit = minOf(arr.length(), 10)
            for (i in 0 until limit) {
                val obj = arr.optJSONObject(i) ?: continue
                previews += XtreamLivePreview(
                    streamId = obj.optString("stream_id", "xt_$i"),
                    name = obj.optString("name", "Kanal ${i + 1}"),
                    categoryId = obj.optString("category_id", "0"),
                    hasArchive = obj.optInt("tv_archive", 0) == 1,
                    archiveDays = obj.optInt("tv_archive_duration", 0),
                )
            }
            arr.length() to previews
        } catch (_: Exception) {
            0 to emptyList()
        }
    }

    private fun isDisallowedHost(host: String): Boolean {
        val lower = host.lowercase()
        if (lower == "localhost" || lower == "127.0.0.1" || lower == "::1" || lower.endsWith(".local")) {
            return true
        }
        return try {
            val addr = InetAddress.getByName(host)
            addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress || addr.isAnyLocalAddress
        } catch (_: Exception) {
            false
        }
    }
}
