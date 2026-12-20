package com.example.studymate

import com.example.studymate.ai.LlmClient
import com.example.studymate.ai.LlmException
import com.example.studymate.ai.TaskCommand
import kotlinx.coroutines.runBlocking
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.verifyNoInteractions
import org.mockito.kotlin.whenever
import java.io.IOException

class LlmClientTest {

    private lateinit var mockClient: OkHttpClient
    private lateinit var mockCall: Call
    private lateinit var llmClient: LlmClient

    @Before
    fun setUp() {
        mockClient = mock()
        mockCall = mock()
        llmClient = LlmClient(apiKey = "fake-test-key", client = mockClient)
    }

    // --- JSON parsing tests ---

    @Test
    fun parseCommandJson_validAddCommand_returnsTaskCommand() {
        val json = """{"action":"ADD","taskId":null,"title":"Study Kotlin","description":"Loops"}"""

        val result = LlmClient.parseCommandJson(json)

        assertEquals(
            TaskCommand(
                action = "ADD",
                taskId = null,
                title = "Study Kotlin",
                description = "Loops"
            ),
            result
        )
    }

    @Test
    fun parseCommandJson_validEditCommand_preservesNullDescription() {
        val json = """{"action":"EDIT","taskId":3,"title":"Study Android","description":null}"""

        val result = LlmClient.parseCommandJson(json)

        assertEquals(
            TaskCommand(
                action = "EDIT",
                taskId = 3,
                title = "Study Android",
                description = null
            ),
            result
        )
    }

    @Test
    fun parseCommandJson_validCompleteCommand_returnsTaskCommand() {
        val json = """{"action":"COMPLETE","taskId":3,"title":null,"description":null}"""

        val result = LlmClient.parseCommandJson(json)

        assertEquals(TaskCommand(action = "COMPLETE", taskId = 3), result)
    }

    @Test
    fun parseCommandJson_validDeleteCommand_returnsTaskCommand() {
        val json = """{"action":"DELETE","taskId":3,"title":null,"description":null}"""

        val result = LlmClient.parseCommandJson(json)

        assertEquals(TaskCommand(action = "DELETE", taskId = 3), result)
    }

    @Test
    fun parseCommandJson_lowercaseActionWithSpaces_normalizesToUppercase() {
        val json = """{"action":"  add ","taskId":null,"title":"Read notes","description":null}"""

        val result = LlmClient.parseCommandJson(json)

        assertEquals("ADD", result.action)
        assertEquals("Read notes", result.title)
    }

    @Test
    fun parseCommandJson_wrappedInMarkdownFence_parsesSafely() {
        val fenced = "```json\n{\"action\":\"COMPLETE\",\"taskId\":2,\"title\":null,\"description\":null}\n```"

        val result = LlmClient.parseCommandJson(fenced)

        assertEquals(TaskCommand(action = "COMPLETE", taskId = 2), result)
    }

    @Test
    fun parseCommandJson_missingAction_defaultsToUnknown() {
        val json = """{"taskId":null,"title":null,"description":null}"""

        val result = LlmClient.parseCommandJson(json)

        assertEquals("UNKNOWN", result.action)
    }

    @Test
    fun parseCommandJson_invalidJson_throwsLlmException() {
        assertThrowsLlmException {
            LlmClient.parseCommandJson("not valid json")
        }
    }

    @Test
    fun parseCommandJson_nonNumericTaskId_throwsLlmException() {
        val json = """{"action":"DELETE","taskId":"three","title":null,"description":null}"""

        assertThrowsLlmException {
            LlmClient.parseCommandJson(json)
        }
    }

    // --- Mocked HTTP tests (no real Gemini API calls) ---

    @Test
    fun parseCommand_blankApiKey_throwsLlmExceptionWithoutCallingNetwork() {
        runBlocking {
            val clientWithoutKey = LlmClient(apiKey = "   ", client = mockClient)

            val error = assertThrowsLlmExceptionAsync {
                clientWithoutKey.parseCommand("Add a task called Study Kotlin")
            }

            assertTrue(error.message!!.contains("missing", ignoreCase = true))
            verifyNoInteractions(mockClient)
        }
    }

    @Test
    fun parseCommand_successfulResponse_returnsParsedCommand() {
        runBlocking {
            val modelJson = """{"action":"ADD","taskId":null,"title":"Study Kotlin","description":null}"""
            val responseBody = wrapGeminiResponse(modelJson)
            whenever(mockClient.newCall(any())).thenReturn(mockCall)
            whenever(mockCall.execute()).thenReturn(fakeResponse(200, responseBody))

            val result = llmClient.parseCommand("Add a task called Study Kotlin")

            assertEquals(TaskCommand(action = "ADD", title = "Study Kotlin"), result)
            verify(mockClient).newCall(any())
            verify(mockCall).execute()
        }
    }

    @Test
    fun parseCommand_rateLimit429_throwsFriendlyLlmException() {
        runBlocking {
            whenever(mockClient.newCall(any())).thenReturn(mockCall)
            whenever(mockCall.execute()).thenReturn(fakeResponse(429, "{}"))

            val error = assertThrowsLlmExceptionAsync {
                llmClient.parseCommand("Complete task 3")
            }

            assertTrue(error.message!!.contains("Too many requests", ignoreCase = true))
        }
    }

    @Test
    fun parseCommand_rejectedKey403_throwsLlmExceptionWithCode() {
        runBlocking {
            whenever(mockClient.newCall(any())).thenReturn(mockCall)
            whenever(mockCall.execute()).thenReturn(fakeResponse(403, "{}"))

            val error = assertThrowsLlmExceptionAsync {
                llmClient.parseCommand("Delete task 3")
            }

            assertTrue(error.message!!.contains("403"))
        }
    }

    @Test
    fun parseCommand_serverError500_throwsLlmExceptionWithCode() {
        runBlocking {
            whenever(mockClient.newCall(any())).thenReturn(mockCall)
            whenever(mockCall.execute()).thenReturn(fakeResponse(500, "{}"))

            val error = assertThrowsLlmExceptionAsync {
                llmClient.parseCommand("Add a task called Test")
            }

            assertTrue(error.message!!.contains("500"))
        }
    }

    @Test
    fun parseCommand_networkFailure_throwsFriendlyLlmException() {
        runBlocking {
            whenever(mockClient.newCall(any())).thenReturn(mockCall)
            whenever(mockCall.execute()).thenThrow(IOException("No route to host"))

            val error = assertThrowsLlmExceptionAsync {
                llmClient.parseCommand("Add a task called Study Kotlin")
            }

            assertTrue(error.message!!.contains("No internet", ignoreCase = true))
        }
    }

    @Test
    fun parseCommand_emptyResponseBody_throwsLlmException() {
        runBlocking {
            whenever(mockClient.newCall(any())).thenReturn(mockCall)
            whenever(mockCall.execute()).thenReturn(fakeResponse(200, ""))

            assertThrowsLlmExceptionAsync {
                llmClient.parseCommand("Add a task called Study Kotlin")
            }
        }
    }

    private fun wrapGeminiResponse(modelText: String): String {
        return JSONObject()
            .put(
                "candidates",
                JSONArray().put(
                    JSONObject().put(
                        "content",
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", modelText))
                        )
                    )
                )
            )
            .toString()
    }

    private fun fakeResponse(code: Int, body: String): Response {
        return Response.Builder()
            .request(Request.Builder().url("https://example.com/mock").build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("HTTP $code")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }

    private fun assertThrowsLlmException(block: () -> Unit): LlmException {
        try {
            block()
            fail("Expected LlmException to be thrown")
        } catch (e: LlmException) {
            return e
        }
        throw AssertionError("Unreachable")
    }

    private suspend fun assertThrowsLlmExceptionAsync(block: suspend () -> Unit): LlmException {
        try {
            block()
            fail("Expected LlmException to be thrown")
        } catch (e: LlmException) {
            return e
        }
        throw AssertionError("Unreachable")
    }
}
