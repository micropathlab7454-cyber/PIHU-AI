package com.example.data.repository

import com.example.data.database.ChatMessageDao
import com.example.data.database.ChatMessageEntity
import com.example.data.database.PreferenceDao
import com.example.data.database.PreferenceEntity
import com.example.data.database.TodoDao
import com.example.data.database.TodoEntity
import kotlinx.coroutines.flow.Flow

class AssistantRepository(
    private val chatMessageDao: ChatMessageDao,
    private val preferenceDao: PreferenceDao,
    private val todoDao: TodoDao
) {
    // Chat History
    val allMessagesFlow: Flow<List<ChatMessageEntity>> = chatMessageDao.getAllMessagesFlow()

    suspend fun getAllMessages(): List<ChatMessageEntity> {
        return chatMessageDao.getAllMessages()
    }

    suspend fun insertMessage(sender: String, text: String, imageUrl: String? = null) {
        chatMessageDao.insertMessage(
            ChatMessageEntity(
                sender = sender,
                text = text,
                imageUrl = imageUrl
            )
        )
    }

    suspend fun clearChatHistory() {
        chatMessageDao.deleteAllMessages()
    }

    // Preferences
    val allPreferencesFlow: Flow<List<PreferenceEntity>> = preferenceDao.getAllPreferencesFlow()

    suspend fun getPreference(key: String, defaultValue: String): String {
        return preferenceDao.getPreference(key) ?: defaultValue
    }

    suspend fun savePreference(key: String, value: String) {
        preferenceDao.insertPreference(PreferenceEntity(key, value))
    }

    suspend fun deletePreference(key: String) {
        preferenceDao.deletePreference(key)
    }

    suspend fun clearAllPreferences() {
        preferenceDao.clearAllPreferences()
    }

    // To-dos
    val allTodosFlow: Flow<List<TodoEntity>> = todoDao.getAllTodosFlow()

    suspend fun insertTodo(title: String) {
        todoDao.insertTodo(TodoEntity(title = title))
    }

    suspend fun updateTodoStatus(id: Long, completed: Boolean) {
        todoDao.updateTodoStatus(id, completed)
    }

    suspend fun deleteTodo(id: Long) {
        todoDao.deleteTodo(id)
    }

    suspend fun clearAllTodos() {
        todoDao.clearAllTodos()
    }
}
