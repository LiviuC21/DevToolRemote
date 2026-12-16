package com.devtool.remote.model

import com.google.gson.annotations.SerializedName

data class Computer(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val ip: String,
    val port: Int = 8765
)

data class ServerStatus(
    @SerializedName("cpu_temp") val cpuTemp: Float = 0f,
    @SerializedName("active_project") val activeProject: String = "",
    @SerializedName("build_progress") val buildProgress: Int = 0,
    @SerializedName("log_output") val logOutput: String = ""
)

data class FeedbackRequest(
    val feedback: String
)
