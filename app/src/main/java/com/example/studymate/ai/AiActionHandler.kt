
package com.example.studymate.ai

class AiActionHandler(
    private val executor: AiTaskExecutor
) {

    private var pendingDeleteCommand: TaskCommand? = null

    fun handle(
        command: TaskCommand,
        onResult: (AiResult) -> Unit
    ) {

        when (val action = command.action.trim().uppercase()) {

            "ADD" -> {
                if (command.title.isNullOrBlank()) {
                    onResult(
                        AiResult(
                            AiResultStatus.ERROR,
                            "Task title is required."
                        )
                    )
                    return
                }

                executor.execute(command.copy(action = action), onResult)
            }

            "EDIT" -> {
                if (command.taskId == null || command.taskId <= 0) {
                    onResult(
                        AiResult(
                            AiResultStatus.ERROR,
                            "Task ID is required for editing."
                        )
                    )
                    return
                }

                if (command.title.isNullOrBlank() &&
                    command.description.isNullOrBlank()
                ) {
                    onResult(
                        AiResult(
                            AiResultStatus.ERROR,
                            "Provide a new title or description."
                        )
                    )
                    return
                }

                executor.execute(command.copy(action = action), onResult)
            }

            "COMPLETE" -> {
                if (command.taskId == null || command.taskId <= 0) {
                    onResult(
                        AiResult(
                            AiResultStatus.ERROR,
                            "Task ID is required."
                        )
                    )
                    return
                }

                executor.execute(command.copy(action = action), onResult)
            }

            "DELETE" -> {
                if (command.taskId == null || command.taskId <= 0) {
                    onResult(
                        AiResult(
                            AiResultStatus.ERROR,
                            "Task ID is required for deletion."
                        )
                    )
                    return
                }

                if (pendingDeleteCommand != null) {
                    onResult(
                        AiResult(
                            AiResultStatus.ERROR,
                            "Another delete confirmation is already pending."
                        )
                    )
                    return
                }

                pendingDeleteCommand = command.copy(action = action)

                onResult(
                    AiResult(
                        AiResultStatus.CONFIRMATION_REQUIRED,
                        "Are you sure you want to delete this task?"
                    )
                )
            }

            else -> {
                onResult(
                    AiResult(
                        AiResultStatus.ERROR,
                        "Unsupported action: $action"
                    )
                )
            }
        }
    }

    fun confirmDelete(
        onResult: (AiResult) -> Unit
    ) {
        val command = pendingDeleteCommand

        if (command == null) {
            onResult(
                AiResult(
                    AiResultStatus.ERROR,
                    "There is no pending delete request."
                )
            )
            return
        }

        pendingDeleteCommand = null
        executor.execute(command, onResult)
    }

    fun cancelDelete(
        onResult: (AiResult) -> Unit
    ) {
        if (pendingDeleteCommand == null) {
            onResult(
                AiResult(
                    AiResultStatus.ERROR,
                    "There is no pending delete request."
                )
            )
            return
        }

        pendingDeleteCommand = null

        onResult(
            AiResult(
                AiResultStatus.SUCCESS,
                "Delete request cancelled."
            )
        )
    }
}
