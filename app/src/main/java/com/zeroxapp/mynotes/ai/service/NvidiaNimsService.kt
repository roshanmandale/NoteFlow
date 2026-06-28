package com.zeroxapp.mynotes.ai.service

import com.zeroxapp.mynotes.ai.model.AIMessage
import com.zeroxapp.mynotes.ai.model.AIRole
import com.zeroxapp.mynotes.ai.storage.AIKeyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NvidiaNimsService @Inject constructor(
    private val keyManager: AIKeyManager
) : AIProvider {

    companion object {
        private const val BASE_URL = "https://integrate.api.nvidia.com/v1"
        private const val CHAT_ENDPOINT = "$BASE_URL/chat/completions"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    override fun streamChat(
        messages: List<AIMessage>,
        model: String,
        temperature: Float,
        maxTokens: Int
    ): Flow<String> = callbackFlow {
        val apiKey = keyManager.getApiKey()

        val messagesArray = JSONArray()
        messages.forEach { msg ->
            val roleStr = when (msg.role) {
                AIRole.USER -> "user"
                AIRole.ASSISTANT -> "assistant"
                AIRole.SYSTEM -> "system"
            }
            messagesArray.put(JSONObject().apply {
                put("role", roleStr)
                put("content", msg.content)
            })
        }

        val body = JSONObject().apply {
            put("model", model)
            put("messages", messagesArray)
            put("temperature", temperature)
            put("max_tokens", maxTokens)
            put("stream", true)
        }.toString()

        val request = Request.Builder()
            .url(CHAT_ENDPOINT)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "text/event-stream")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        val call = client.newCall(request)

        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                trySend("[ERROR:${e.message}]")
                close(e)
            }

            override fun onResponse(call: Call, response: Response) {
                if (!response.isSuccessful) {
                    val code = response.code
                    trySend(
                        when (code) {
                            429 -> "[ERROR:RATE_LIMIT]"
                            401 -> "[ERROR:INVALID_KEY]"
                            else -> "[ERROR:API_$code]"
                        }
                    )
                    close()
                    return
                }

                val body = response.body ?: run {
                    close()
                    return
                }

                try {
                    val reader = BufferedReader(InputStreamReader(body.byteStream()))
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val trimmed = line!!.trim()
                        if (trimmed.startsWith("data:")) {
                            val data = trimmed.removePrefix("data:").trim()
                            if (data == "[DONE]") {
                                close()
                                return
                            }
                            try {
                                val json = JSONObject(data)
                                val choices = json.optJSONArray("choices")
                                if (choices != null && choices.length() > 0) {
                                    val delta = choices.getJSONObject(0).optJSONObject("delta")
                                    val content = delta?.optString("content", "") ?: ""
                                    if (content.isNotEmpty()) {
                                        trySend(content)
                                    }
                                }
                            } catch (e: Exception) {
                                // Ignore malformed SSE frames
                            }
                        }
                    }
                    close()
                } catch (e: Exception) {
                    trySend("[ERROR:${e.message}]")
                    close(e)
                }
            }
        })

        awaitClose { call.cancel() }
    }

    override suspend fun complete(
        prompt: String,
        model: String,
        temperature: Float,
        maxTokens: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = keyManager.getApiKey()

        val body = JSONObject().apply {
            put("model", model)
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            })
            put("temperature", temperature)
            put("max_tokens", maxTokens)
            put("stream", false)
        }.toString()

        val request = Request.Builder()
            .url(CHAT_ENDPOINT)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()

        return@withContext try {
            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                Result.failure(Exception("API error: ${response.code}"))
            } else {
                val responseBody = response.body?.string() ?: ""
                val json = JSONObject(responseBody)
                val content = json.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                Result.success(content.trim())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun providerName(): String = "NVIDIA NIMs"
}
