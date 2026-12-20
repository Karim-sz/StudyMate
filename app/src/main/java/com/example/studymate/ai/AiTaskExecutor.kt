package com.example.studymate.ai

import com.example.studymate.data.TaskDataController
import com.example.studymate.util.TaskValidation

/**
 * Runs a validated task command against the existing database.
 * Confirmation for delete is handled before this class is called.
 */
class AiTaskExecutor(
    private val controller: TaskDataController
) {

    fun execute(command: TaskCommand, onResult: (AiResult) -> Unit) {
        when (command.action.trim().uppercase()) {
            "ADD" -> addTask(command, onResult)
            "EDIT" -> editTask(command, onResult)
            "COMPLETE" -> completeTask(command, onResult)
            "DELETE" -> deleteTask(command, onResult)
            else -> onResult(
                error("I can only add, edit, complete, or delete a task.")
            )
        }
    }

    private fun addTask(command: TaskCommand, onResult: (AiResult) -> Unit) {
        val title = command.title?.trim().orEmpty()
        if (!TaskValidation.isValidTitle(title)) {
            onResult(error("A task needs a title. Nothing was saved."))
            return
        }

        val description = command.description?.trim().orEmpty()
        controller.addTask(title, description, isCompleted = false) {
            onResult(success("Added task: $title"))
        }
    }

    private fun editTask(command: TaskCommand, onResult: (AiResult) -> Unit) {
        val taskId = command.taskId
        if (taskId == null || taskId <= 0) {
            onResult(error("Edit needs a task id. Nothing was changed."))
            return
        }
        if (command.title == null && command.description == null) {
            onResult(error("Say which field to change. Nothing was changed."))
            return
        }
        if (command.title != null && !TaskValidation.isValidTitle(command.title)) {
            onResult(error("The new title cannot be blank. Nothing was changed."))
            return
        }

        controller.loadTask(taskId) { existing ->
            if (existing == null) {
                onResult(error("No task with id $taskId. Nothing was changed."))
                return@loadTask
            }

            val updated = existing.copy(
                title = command.title?.trim() ?: existing.title,
                description = command.description ?: existing.description
            )
            controller.updateTask(updated) {
                onResult(success("Updated task $taskId: ${updated.title}"))
            }
        }
    }

    private fun completeTask(command: TaskCommand, onResult: (AiResult) -> Unit) {
        val taskId = command.taskId
        if (taskId == null || taskId <= 0) {
            onResult(error("Complete needs a task id. Nothing was changed."))
            return
        }

        controller.loadTask(taskId) { existing ->
            if (existing == null) {
                onResult(error("No task with id $taskId. Nothing was changed."))
                return@loadTask
            }
            if (existing.isCompleted) {
                onResult(success("Task $taskId is already completed."))
                return@loadTask
            }

            // update, not toggle: toggle would mark a completed task as pending
            controller.updateTask(existing.copy(isCompleted = true)) {
                onResult(success("Completed task $taskId: ${existing.title}"))
            }
        }
    }

    private fun deleteTask(command: TaskCommand, onResult: (AiResult) -> Unit) {
        val taskId = command.taskId
        if (taskId == null || taskId <= 0) {
            onResult(error("Delete needs a task id. Nothing was deleted."))
            return
        }

        controller.loadTask(taskId) { existing ->
            if (existing == null) {
                onResult(error("No task with id $taskId. Nothing was deleted."))
                return@loadTask
            }

            controller.deleteTask(existing) {
                onResult(success("Deleted task $taskId: ${existing.title}"))
            }
        }
    }

    private fun success(message: String): AiResult {
        return AiResult(AiResultStatus.SUCCESS, message)
    }

    private fun error(message: String): AiResult {
        return AiResult(AiResultStatus.ERROR, message)
    }
}
