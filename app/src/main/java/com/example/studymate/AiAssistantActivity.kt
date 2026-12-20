package com.example.studymate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.studymate.ai.*
import com.example.studymate.data.TaskDataController
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
class AiAssistantActivity : ComponentActivity() {

    private val llmClient = LlmClient()

    private lateinit var actionHandler: AiActionHandler

    private val messages = mutableStateOf<List<AiChatMessage>>(emptyList())

    private val isLoading = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val errorHandler = CoroutineExceptionHandler { _, _ ->
            lifecycleScope.launch {
                showResult(
                    AiResult(
                        AiResultStatus.ERROR,
                        "Database operation failed. Please try again."
                    )
                )
            }
        }

        val databaseScope = CoroutineScope(
            lifecycleScope.coroutineContext + errorHandler
        )

        val controller = TaskDataController(this, databaseScope)
        val executor = AiTaskExecutor(controller)
        actionHandler = AiActionHandler(executor)

        setContent {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
            ) {
                Button(
                    onClick = { finish() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text("Back to Tasks")
                }

                Box(modifier = Modifier.weight(1f)) {
                    AiChatScreen(
                        messages = messages.value,
                        isLoading = isLoading.value,
                        onSend = { message ->
                            sendMessage(message)
                        },
                        onConfirmDelete = {
                            isLoading.value = true
                            actionHandler.confirmDelete {
                                showResult(it)
                            }
                        },
                        onCancelDelete = {
                            actionHandler.cancelDelete {
                                showResult(it)
                            }
                        }
                    )
                }
            }
        }
    }

    private fun sendMessage(message: String) {
        if (isLoading.value ||
            messages.value.lastOrNull()?.requiresDeleteConfirmation == true
        ) {
            return
        }

        messages.value = messages.value + AiChatMessage(
            AiMessageSender.USER,
            message
        )

        isLoading.value = true

        lifecycleScope.launch {
            try {
                val command = llmClient.parseCommand(message)

                actionHandler.handle(command) { result ->
                    showResult(result)
                }
            } catch (e: LlmException) {
                showResult(
                    AiResult(
                        AiResultStatus.ERROR,
                        e.message ?: "Something went wrong."
                    )
                )
            }
        }
    }

    private fun showResult(result: AiResult) {
        messages.value = messages.value + AiChatMessage(
            sender = AiMessageSender.ASSISTANT,
            text = result.message,
            requiresDeleteConfirmation =
                result.status == AiResultStatus.CONFIRMATION_REQUIRED
        )

        isLoading.value = false
    }
}