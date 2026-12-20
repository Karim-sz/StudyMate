package com.example.studymate.ai

enum class AiResultStatus {
    SUCCESS,
    ERROR,
    CONFIRMATION_REQUIRED
}

data class AiResult(
    val status: AiResultStatus,
    val message: String
)
