package com.devtool.remote.network

import com.devtool.remote.model.ActionResponse
import com.devtool.remote.model.FeedbackRequest
import com.devtool.remote.model.LogsResponse
import com.devtool.remote.model.ServerStatus
import com.google.gson.Gson
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Client HTTP pentru serverul AutoDev (remote_api.py, port implicit 8765).
 * Endpoint-uri: GET /api/status, GET /api/logs, POST /api/stop,
 * POST /api/resume, POST /api/feedback.
 * Callback-urile sosesc pe un thread de rețea OkHttp — apelantul
 * trebuie să treacă pe thread-ul UI (runOnUiThread) înainte să atingă view-uri.
 */
class ApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
) {

    private val gson = Gson()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun fetchStatus(ip: String, port: Int, callback: (Result<ServerStatus>) -> Unit) {
        val request = Request.Builder()
            .url(baseUrl(ip, port) + "/api/status")
            .get()
            .build()
        client.newCall(request).enqueue(jsonCallback(callback) { body ->
            gson.fromJson(body, ServerStatus::class.java)
        })
    }

    fun fetchLogs(ip: String, port: Int, callback: (Result<LogsResponse>) -> Unit) {
        val request = Request.Builder()
            .url(baseUrl(ip, port) + "/api/logs")
            .get()
            .build()
        client.newCall(request).enqueue(jsonCallback(callback) { body ->
            gson.fromJson(body, LogsResponse::class.java)
        })
    }

    fun sendStop(ip: String, port: Int, callback: (Result<Boolean>) -> Unit) {
        postAction(ip, port, "/api/stop", "{}", callback)
    }

    fun sendResume(ip: String, port: Int, callback: (Result<Boolean>) -> Unit) {
        postAction(ip, port, "/api/resume", "{}", callback)
    }

    fun sendFeedback(ip: String, port: Int, text: String, callback: (Result<Boolean>) -> Unit) {
        val body = gson.toJson(FeedbackRequest(text))
        postAction(ip, port, "/api/feedback", body, callback)
    }

    private fun postAction(
        ip: String,
        port: Int,
        path: String,
        jsonBody: String,
        callback: (Result<Boolean>) -> Unit
    ) {
        val request = Request.Builder()
            .url(baseUrl(ip, port) + path)
            .post(jsonBody.toRequestBody(jsonMediaType))
            .build()
        client.newCall(request).enqueue(jsonCallback(callback) { body ->
            val action = gson.fromJson(body, ActionResponse::class.java)
            if (action != null && action.ok) {
                true
            } else {
                throw IOException(action?.error ?: "Serverul a refuzat acțiunea")
            }
        })
    }

    private fun baseUrl(ip: String, port: Int): String = "http://${ip.trim()}:$port"

    /** Callback OkHttp comun: citește corpul, îl parsează și livrează un Result. */
    private fun <T> jsonCallback(
        callback: (Result<T>) -> Unit,
        parse: (String) -> T
    ): Callback = object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            callback(Result.failure(e))
        }

        override fun onResponse(call: Call, response: Response) {
            response.use {
                val body = it.body?.string()
                if (!it.isSuccessful || body.isNullOrBlank()) {
                    callback(Result.failure(IOException("Răspuns HTTP ${it.code} de la server")))
                    return
                }
                try {
                    val parsed = parse(body)
                    if (parsed == null) {
                        callback(Result.failure(IOException("Răspuns gol de la server")))
                    } else {
                        callback(Result.success(parsed))
                    }
                } catch (e: Exception) {
                    callback(Result.failure(e))
                }
            }
        }
    }
}
