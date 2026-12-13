package com.ghostmode.app.support

import android.util.Log
import com.ghostmode.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

sealed interface SendResult {
    data class Sent(val id: String) : SendResult
    data object RateLimited : SendResult
    data object Failed : SendResult
}

/** Posts a [BugReport] to the report worker (server/report-worker). Called only from the Send button. */
object ReportSender {

    private const val TAG = "GhostReport"
    private const val TIMEOUT_MS = 30_000
    private const val HTTP_TOO_MANY_REQUESTS = 429

    suspend fun send(json: String, url: String = BuildConfig.REPORT_URL): SendResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val body = json.toByteArray(Charsets.UTF_8)
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                doOutput = true
                setFixedLengthStreamingMode(body.size)
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("User-Agent", "GhostMode/${BuildConfig.VERSION_NAME}")
            }
            connection.outputStream.use { it.write(body) }
            when (val code = connection.responseCode) {
                HttpURLConnection.HTTP_CREATED, HttpURLConnection.HTTP_OK -> {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    BugReport.parseReportId(response)?.let { SendResult.Sent(it) } ?: SendResult.Failed
                }
                HTTP_TOO_MANY_REQUESTS -> SendResult.RateLimited
                else -> {
                    Log.w(TAG, "Report rejected: HTTP $code")
                    SendResult.Failed
                }
            }
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Report failed", error)
            SendResult.Failed
        } finally {
            connection?.disconnect()
        }
    }
}
