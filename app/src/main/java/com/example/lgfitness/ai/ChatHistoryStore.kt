package com.example.lgfitness.ai

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.first

private val Context.aiChatDataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_coach_chat")

class ChatHistoryStore(private val context: Context) {

    private val gson = Gson()

    private fun keyForUser(userId: String) = stringPreferencesKey("chat_history_$userId")

    suspend fun load(userId: String): List<ChatMessage> {
        val json = context.aiChatDataStore.data.first()[keyForUser(userId)] ?: return emptyList()
        return try {
            val type = object : TypeToken<List<ChatMessage>>() {}.type
            (gson.fromJson<List<ChatMessage>>(json, type) ?: emptyList())
                .map { msg ->
                    if (msg.isError && msg.text.length > 240) {
                        msg.copy(text = GeminiErrorMapper.toUserMessage(Exception(msg.text)))
                    } else {
                        msg
                    }
                }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun save(userId: String, messages: List<ChatMessage>) {
        val persistable = messages
            .filter { !it.isLoading }
            .map { msg ->
                if (msg.isError && msg.text.length > 240) {
                    msg.copy(text = msg.text.take(240) + "…")
                } else {
                    msg
                }
            }
        context.aiChatDataStore.edit { prefs ->
            prefs[keyForUser(userId)] = gson.toJson(persistable)
        }
    }

    suspend fun clear(userId: String) {
        context.aiChatDataStore.edit { prefs ->
            prefs.remove(keyForUser(userId))
        }
    }
}
