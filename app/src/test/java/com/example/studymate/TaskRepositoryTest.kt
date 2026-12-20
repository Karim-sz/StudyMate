package com.example.studymate

import com.example.studymate.data.Task
import com.example.studymate.data.TaskDao
import com.example.studymate.data.TaskRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

class TaskRepositoryTest {

    private lateinit var taskDao: TaskDao
    private lateinit var repository: TaskRepository

    @Before
    fun setUp() {
        taskDao = mock()
        repository = TaskRepository(taskDao)
    }

    @Test
    fun getAllTasks_returnsTasksFromDao() {
        runBlocking {
            val expected = listOf(
                Task(id = 1, title = "Study Kotlin", description = "Chapter 1"),
                Task(id = 2, title = "Review Room", description = "DAOs", isCompleted = true)
            )
            whenever(taskDao.getAll()).thenReturn(expected)

            val result = repository.getAllTasks()

            assertEquals(expected, result)
            verify(taskDao).getAll()
        }
    }

    @Test
    fun getTaskById_existingId_returnsTask() {
        runBlocking {
            val task = Task(id = 3, title = "Study Android", description = "Activities")
            whenever(taskDao.getById(3)).thenReturn(task)

            val result = repository.getTaskById(3)

            assertEquals(task, result)
            verify(taskDao).getById(3)
        }
    }

    @Test
    fun getTaskById_missingId_returnsNull() {
        runBlocking {
            whenever(taskDao.getById(99)).thenReturn(null)

            val result = repository.getTaskById(99)

            assertNull(result)
            verify(taskDao).getById(99)
        }
    }

    @Test
    fun insertTask_callsDaoInsert() {
        runBlocking {
            val task = Task(title = "Write unit tests", description = "Use Mockito")

            repository.insertTask(task)

            verify(taskDao).insert(task)
        }
    }

    @Test
    fun updateTask_callsDaoUpdate() {
        runBlocking {
            val updated = Task(id = 3, title = "Updated title", description = "Keep description")

            repository.updateTask(updated)

            verify(taskDao).update(updated)
        }
    }

    @Test
    fun deleteTask_callsDaoDelete() {
        runBlocking {
            val task = Task(id = 3, title = "Old task", description = "Remove me")

            repository.deleteTask(task)

            verify(taskDao).delete(task)
        }
    }

    @Test
    fun toggleComplete_incompleteTask_marksCompletedAndKeepsOtherFields() {
        runBlocking {
            val task = Task(id = 5, title = "Lab 6", description = "Testing", isCompleted = false)

            repository.toggleComplete(task)

            verify(taskDao).update(task.copy(isCompleted = true))
        }
    }

    @Test
    fun toggleComplete_completedTask_marksIncomplete() {
        // Confirms why AI COMPLETE must check isCompleted instead of blindly calling toggleComplete.
        runBlocking {
            val task = Task(id = 5, title = "Lab 6", description = "Testing", isCompleted = true)

            repository.toggleComplete(task)

            verify(taskDao).update(task.copy(isCompleted = false))
        }
    }
}
