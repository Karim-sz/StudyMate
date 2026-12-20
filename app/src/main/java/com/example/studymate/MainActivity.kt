
package com.example.studymate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import com.example.studymate.data.Task
import com.example.studymate.data.TaskDataController
import com.example.studymate.ui.TaskListScreen
import android.widget.Toast

class MainActivity : ComponentActivity() {

    private lateinit var taskController: TaskDataController

    private val tasks = mutableStateOf<List<Task>>(emptyList())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        taskController = TaskDataController(this, lifecycleScope)

        setContent {
            Column {
                Button(
                    onClick = {
                        val intent = Intent(this@MainActivity, AiAssistantActivity::class.java)
                        startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open AI Assistant")
                }

                Button(
                    onClick = {
                        val intent = packageManager.getLaunchIntentForPackage(
                            "com.example.studymate_pomodoro"
                        )

                        if (intent != null) {
                            startActivity(intent)
                        } else {
                            Toast.makeText(
                                this@MainActivity,
                                "Pomodoro app is not installed",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Pomodoro")
                }

                Box(modifier = Modifier.weight(1f)) {
                    TaskListScreen(
                        tasks = tasks.value,

                        onAdd = {
                            val intent = Intent(this@MainActivity, TaskFormActivity::class.java)
                            startActivity(intent)
                        },

                        onEdit = { taskId ->
                            val intent = Intent(this@MainActivity, TaskFormActivity::class.java)
                            intent.putExtra("TASK_ID", taskId)
                            startActivity(intent)
                        },

                        onDelete = { task ->
                            taskController.deleteTask(task) {
                                loadTasks()
                            }
                        },

                        onToggleComplete = { task ->
                            taskController.toggleComplete(task) {
                                loadTasks()
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()

        if (::taskController.isInitialized) {
            loadTasks()
        }
    }

    private fun loadTasks() {
        taskController.loadTasks { taskList ->
            tasks.value = taskList
        }
    }
}
