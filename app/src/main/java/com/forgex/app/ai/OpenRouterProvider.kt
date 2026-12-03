package com.forgex.app.ai

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class OpenRouterProvider : AiProvider {
    override val id: String = "openrouter"

    override suspend fun discoverModels(): List<ProviderModel> = withContext(Dispatchers.IO) {
        val connection = URL("$BASE_URL/models").openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = CONNECT_TIMEOUT_MS
        connection.readTimeout = READ_TIMEOUT_MS
        try {
            val status = connection.responseCode
            if (status !in 200..299) throw responseError(connection, status)
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val data = JSONObject(response).getJSONArray("data")
            buildList {
                for (index in 0 until data.length()) {
                    val model = data.getJSONObject(index)
                    val id = model.optString("id")
                    if (id.isBlank()) continue
                    val pricing = model.optJSONObject("pricing")
                    add(
                        ProviderModel(
                            id = id,
                            name = model.optString("name").ifBlank { id },
                            isFree = isFreeModel(
                                id,
                                pricing?.optString("prompt"),
                                pricing?.optString("completion"),
                            ),
                        ),
                    )
                }
            }.sortedWith(compareByDescending<ProviderModel> { it.isFree }.thenBy { it.name })
        } finally {
            connection.disconnect()
        }
    }

    @OptIn(InternalCoroutinesApi::class)
    override fun stream(
        apiKey: String,
        model: String,
        conversation: List<ChatTurn>,
    ): Flow<String> = flow {
        require(apiKey.isNotBlank()) { "Add an OpenRouter API key in Settings." }
        require(model.isNotBlank()) { "Select a model before sending a message." }
        require(conversation.isNotEmpty()) { "A message is required." }

        val connection = URL("$BASE_URL/chat/completions").openConnection() as HttpURLConnection
        currentCoroutineContext()[kotlinx.coroutines.Job]?.invokeOnCompletion(
            onCancelling = true,
            invokeImmediately = true,
        ) { cause ->
            if (cause is kotlinx.coroutines.CancellationException) connection.disconnect()
        }
        connection.requestMethod = "POST"
        connection.connectTimeout = CONNECT_TIMEOUT_MS
        connection.readTimeout = READ_TIMEOUT_MS
        connection.doOutput = true
        connection.setRequestProperty("Authorization", "Bearer $apiKey")
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Accept", "text/event-stream")
        try {
            val body = JSONObject()
                .put("model", model)
                .put("stream", true)
                .put(
                    "messages",
                    JSONArray().apply {
                        conversation.forEach { turn ->
                            put(JSONObject().put("role", turn.role).put("content", turn.content))
                        }
                    },
                )
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body.toString()) }

            val status = connection.responseCode
            if (status !in 200..299) throw responseError(connection, status)
            var streamCompleted = false
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = reader.readLine() ?: break
                    val payload = parseSseData(line) ?: continue
                    if (payload == "[DONE]") {
                        streamCompleted = true
                        break
                    }
                    val response = JSONObject(payload)
                    val choices = response.optJSONArray("choices") ?: continue
                    val delta = choices.optJSONObject(0)?.optJSONObject("delta")
                    val content = delta?.optString("content").orEmpty()
                    if (content.isNotEmpty()) emit(content)
                }
            }
            if (!streamCompleted) throw IOException("OpenRouter stream ended before completion.")
        } finally {
            connection.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    private fun responseError(connection: HttpURLConnection, status: Int): IOException {
        val message = runCatching {
            val stream = connection.errorStream ?: return@runCatching null
            val text = stream.bufferedReader().use { it.readText() }
            JSONObject(text).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf(String::isNotBlank)
        return IOException(message ?: "OpenRouter request failed (HTTP $status).")
    }

    private companion object {
        const val BASE_URL = "https://openrouter.ai/api/v1"
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 60_000
    }
}

internal fun parseSseData(line: String): String? =
    line.takeIf { it.startsWith("data:") }?.substringAfter("data:")?.trim()

internal fun isFreeModel(id: String, promptPrice: String?, completionPrice: String?): Boolean {
    if (id.endsWith(":free")) return true
    return promptPrice?.toDoubleOrNull() == 0.0 &&
        completionPrice?.toDoubleOrNull() == 0.0
}
