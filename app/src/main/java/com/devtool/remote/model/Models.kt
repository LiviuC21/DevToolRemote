package com.devtool.remote.model

import com.google.gson.annotations.SerializedName

data class Computer(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val ip: String,
    val port: Int = 8765
)

/**
 * Răspunsul GET /api/status de la serverul AutoDev (remote_api.py).
 * Câmpurile de hardware pot fi null dacă laptopul nu le poate citi.
 */
data class ServerStatus(
    @SerializedName("running") val running: Boolean = false,
    @SerializedName("project_dir") val projectDir: String = "",
    @SerializedName("project_type") val projectType: String = "",
    @SerializedName("ollama_model") val ollamaModel: String = "",
    @SerializedName("gemini_model") val geminiModel: String = "",
    @SerializedName("can_resume") val canResume: Boolean = false,
    @SerializedName("progress_done") val progressDone: Int = 0,
    @SerializedName("progress_total") val progressTotal: Int = 0,
    @SerializedName("current_file") val currentFile: String = "",
    @SerializedName("cpu_temp") val cpuTemp: Float? = null,
    @SerializedName("cpu_fan_rpm") val cpuFanRpm: Int? = null,
    @SerializedName("gpu_fan_rpm") val gpuFanRpm: Int? = null
)

/** Răspunsul GET /api/logs: ultimele linii din jurnalul agentului și din consolă. */
data class LogsResponse(
    @SerializedName("agent") val agent: List<String> = emptyList(),
    @SerializedName("console") val console: List<String> = emptyList()
)

/** Corpul POST /api/feedback — serverul cere câmpul "message". */
data class FeedbackRequest(
    @SerializedName("message") val message: String
)

/** Răspunsul POST-urilor: {"ok": true/false, "action"/"error": ...}. */
data class ActionResponse(
    @SerializedName("ok") val ok: Boolean = false,
    @SerializedName("action") val action: String? = null,
    @SerializedName("error") val error: String? = null
)
