package com.devtool.remote.network

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.devtool.remote.model.ServerStatus
import java.io.IOException

class ApiClient(private val client: OkHttpClient = OkHttpClient()) {

    private val gson = Gson()

    fun fetchStatus(ip: String, port: Int, callback: (Result<ServerStatus>) -> Unit) {
        val url = "http://$ip:$port/status"
        val request = Request.Builder()
            .url(url)
            .build()

        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                callback(Result.failure(e))
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                if (response.isSuccessful) {
                    val responseBody = response.body?.string()
                    val serverStatusType = object : TypeToken<ServerStatus>() {}.type
                    val serverStatus = gson.fromJson<ServerStatus>(responseBody, serverStatusType)
                    callback(Result.success(serverStatus))
                } else {
                    callback(Result.failure(Exception("Failed to fetch status: ${response.code()}")))
                }
            }
        })
    }

    fun sendFeedback(ip: String, port: Int, text: String, callback: (Result<Boolean>) -> Unit) {
        val url = "http://$ip:$port/feedback"
        val jsonBody = gson.toJson(mapOf("feedback" to text))
        val requestBody = jsonBody.toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                callback(Result.failure(e))
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                if (response.isSuccessful) {
                    callback(Result.success(true))
                } else {
                    callback(Result.failure(Exception("Failed to send feedback: ${response.code()}")))
                }
            }
        })
    }
}
