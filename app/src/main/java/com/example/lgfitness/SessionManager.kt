package com.example.lgfitness

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_session")

/**
 * Persists JWT session via Jetpack DataStore.
 * Survives app close, process kill, and device restart until explicit logout.
 */
class SessionManager(private val context: Context) {

    companion object {
        val KEY_TOKEN = stringPreferencesKey("token")
        val KEY_USER_ID = stringPreferencesKey("user_id")
        val KEY_ROLE = stringPreferencesKey("role")
        val KEY_IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val KEY_FIREBASE_UID = stringPreferencesKey("firebase_uid")

        fun normalizeRole(role: String?): String? {
            val normalized = role?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            return if (normalized == "coach") "trainer" else normalized
        }
    }

    suspend fun saveSession(
        token: String,
        userId: String,
        role: String,
        firebaseUid: String? = null
    ) {
        val normalizedRole = normalizeRole(role) ?: role
        context.dataStore.edit { preferences ->
            preferences[KEY_TOKEN] = token
            preferences[KEY_USER_ID] = userId
            preferences[KEY_ROLE] = normalizedRole
            preferences[KEY_IS_LOGGED_IN] = true
            if (!firebaseUid.isNullOrBlank()) {
                preferences[KEY_FIREBASE_UID] = firebaseUid
            } else {
                preferences.remove(KEY_FIREBASE_UID)
            }
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }

    val tokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_TOKEN] }

    val userIdFlow: Flow<String?> = context.dataStore.data.map { it[KEY_USER_ID] }

    val roleFlow: Flow<String?> = context.dataStore.data.map { it[KEY_ROLE] }

    val isLoggedInFlow: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_IS_LOGGED_IN] ?: false
    }

    suspend fun isLoggedIn(): Boolean =
        context.dataStore.data.first()[KEY_IS_LOGGED_IN] ?: false

    suspend fun getToken(): String? =
        context.dataStore.data.first()[KEY_TOKEN]

    suspend fun getUserId(): String? =
        context.dataStore.data.first()[KEY_USER_ID]

    suspend fun getRole(): String? =
        context.dataStore.data.first()[KEY_ROLE]

    suspend fun getFirebaseUid(): String? =
        context.dataStore.data.first()[KEY_FIREBASE_UID]
}
