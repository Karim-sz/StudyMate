
package com.example.studymate.ai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.systemBarsPadding

// Identifies the sender of each chat message.
enum class AiMessageSender {
    USER,
    ASSISTANT
}

// Represents one message in the conversation.
data class AiChatMessage(
    val sender: AiMessageSender,
    val text: String,
    val requiresDeleteConfirmation: Boolean = false
)

@Composable
fun AiChatScreen(
    messages: List<AiChatMessage>,
    isLoading: Boolean,
    onSend: (String) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit
) {
    var messageText by rememberSaveable {
        mutableStateOf("")
    }

    val showDeleteConfirmation =
        messages.lastOrNull()?.requiresDeleteConfirmation == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .padding(16.dp)
    ) {

        // Conversation messages.
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { message ->

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        if (message.sender == AiMessageSender.USER) {
                            Arrangement.End
                        } else {
                            Arrangement.Start
                        }
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color =
                            if (message.sender == AiMessageSender.USER) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                    ) {
                        Text(
                            text = message.text,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Show loading while the assistant is processing.
            if (isLoading) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text("Assistant is thinking...")
                    }
                }
            }
        }

        // Delete confirmation controls.
        if (showDeleteConfirmation) {
            Text(
                text = "Please confirm before deleting this task.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConfirmDelete,
                    enabled = !isLoading,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Confirm Delete")
                }

                OutlinedButton(
                    onClick = onCancelDelete,
                    enabled = !isLoading,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
            }
        }

        Spacer(modifier = Modifier.size(12.dp))

        // Message input and Send button.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text("Ask me to manage your tasks...")
                },
                enabled = !isLoading && !showDeleteConfirmation,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        val message = messageText.trim()

                        if (message.isNotEmpty() && !isLoading && !showDeleteConfirmation) {
                            onSend(message)
                            messageText = ""
                        }
                    }
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = {
                    val message = messageText.trim()

                    if (message.isNotEmpty() && !isLoading && !showDeleteConfirmation) {
                        onSend(message)
                        messageText = ""
                    }
                },
                enabled = messageText.isNotBlank() && !isLoading && !showDeleteConfirmation
            ) {
                Text("Send")
            }
        }
    }
}
