package com.example.studymate.ai

import com.example.studymate.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Thrown when Gemini cannot be reached or gives a bad answer. The message is safe to show in the chat. */
class LlmException(message: String) : Exception(message)

class LlmClient(
    private val apiKey: String = BuildConfig.GEMINI_API_KEY,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) {

    companion object {
        private const val MODEL = "gemini-3.5-flash-lite"
        private const val URL =
            "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

        private const val SYSTEM_PROMPT = """
You convert a student's request about their study tasks into ONE JSON object.
Reply with JSON only. No extra text.

Format:
{"action": "...", "taskId": positive integer or null, "title": string or null, "description": string or null}

Rules:
- action must be exactly one of: ADD, EDIT, COMPLETE, DELETE, UNKNOWN.
- ADD: put the new task name in title. description is optional.
- EDIT: taskId is required. Fill ONLY the fields the student wants to change. Leave the others null.
- COMPLETE: taskId is required.
- DELETE: taskId is required.
- Never invent a taskId. If the student did not give one, use null.
- If the request is not about adding, editing, completing or deleting a task, use action UNKNOWN.
"""

        /**
         * Turns the model's JSON text into a TaskCommand.
         * Kept separate and without Android classes except org.json, so it is easy to unit test.
         */
        fun parseCommandJson(text: String): TaskCommand {
            val cleaned = text.trim()
                .removePrefix("```json").removePrefix("```")
                .removeSuffix("```").trim()
            try {
                val obj = JSONObject(cleaned)
                val rawTaskId = obj.opt("taskId")

                val taskId = if (obj.isNull("taskId")) {
                    null
                } else {
                    require(rawTaskId is Int)
                    rawTaskId
                }
                val action = obj.optString("action", "UNKNOWN").trim().uppercase()
                return TaskCommand(
                    action = action,
                    taskId = taskId,
                    title = if (obj.isNull("title")) null else obj.getString("title"),
                    description = if (obj.isNull("description")) null else obj.getString("description")
                )
            } catch (e: Exception) {
                throw LlmException("I could not understand the AI answer. Please try again.")
            }
        }
    }

    suspend fun parseCommand(message: String): TaskCommand {
        if (apiKey.isBlank()) {
            throw LlmException("Gemini API key is missing. Add GEMINI_API_KEY to local.properties.")
        }
        val responseText = withContext(Dispatchers.IO) { sendRequest(message) }
        return parseCommandJson(responseText)
    }

    private fun sendRequest(message: String): String {
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts",
                JSONArray().put(JSONObject().put("text", SYSTEM_PROMPT))))
            .put("contents", JSONArray().put(JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", message)))))
            .put("generationConfig", JSONObject()
                .put("responseMimeType", "application/json")
                .put("temperature", 0))

        val request = Request.Builder()
            .url(URL)
            .addHeader("x-goog-api-key", apiKey)
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                when {
                    response.code == 429 ->
                        throw LlmException("Too many requests. Please wait a minute and try again.")
                    response.code == 400 || response.code == 403 ->
                        throw LlmException("The Gemini key or request was rejected (code ${response.code}).")
                    !response.isSuccessful ->
                        throw LlmException("Gemini error (code ${response.code}). Please try again.")
                }
                val json = JSONObject(response.body?.string() ?: "")
                return json.getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts")
                    .getJSONObject(0).getString("text")
            }
        } catch (e: LlmException) {
            throw e
        } catch (e: IOException) {
            throw LlmException("No internet connection. Please check your network.")
        } catch (e: Exception) {
            throw LlmException("Unexpected answer from Gemini. Please try again.")
        }
    }
}