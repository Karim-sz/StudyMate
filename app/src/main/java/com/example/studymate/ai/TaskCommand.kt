package com.example.studymate.ai

data class TaskCommand(
    val action: String,
    val taskId: Int? = null,
    val title: String? = null,
    val description: String? = null
)