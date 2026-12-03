package com.example.data.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "aims_session_prefs")

enum class PortalRole {
    NONE,
    STUDENT,
    ADMIN
}

data class UserSession(
    val role: PortalRole = PortalRole.NONE,
    val accountId: String = "",
    val adminAutoLoginEnabled: Boolean = true,
    val authenticatedAtEpochMs: Long = 0L
) {
    val isAuthenticated: Boolean
        get() = role != PortalRole.NONE && accountId.isNotBlank()
}

class SessionManager(private val context: Context) {
    private object Keys {
        val ROLE = stringPreferencesKey("active_portal_role")
        val ACCOUNT_ID = stringPreferencesKey("active_account_id")
        val ADMIN_AUTO_LOGIN = booleanPreferencesKey("admin_auto_login_enabled")
        val AUTH_TIMESTAMP = longPreferencesKey("authenticated_at_epoch_ms")
    }

    val sessionFlow: Flow<UserSession> = context.sessionDataStore.data.map { prefs ->
        val roleRaw = prefs[Keys.ROLE] ?: PortalRole.NONE.name
        val role = PortalRole.entries.firstOrNull { it.name == roleRaw } ?: PortalRole.NONE
        val accountId = prefs[Keys.ACCOUNT_ID].orEmpty()
        val adminAutoLogin = prefs[Keys.ADMIN_AUTO_LOGIN] ?: true
        val authTs = prefs[Keys.AUTH_TIMESTAMP] ?: 0L
        UserSession(
            role = role,
            accountId = accountId,
            adminAutoLoginEnabled = adminAutoLogin,
            authenticatedAtEpochMs = authTs
        )
    }

    suspend fun saveStudentSession(studentNo: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ROLE] = PortalRole.STUDENT.name
            prefs[Keys.ACCOUNT_ID] = studentNo
            prefs[Keys.AUTH_TIMESTAMP] = System.currentTimeMillis()
        }
    }

    suspend fun saveAdminSession(username: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ROLE] = PortalRole.ADMIN.name
            prefs[Keys.ACCOUNT_ID] = username
            prefs[Keys.AUTH_TIMESTAMP] = System.currentTimeMillis()
        }
    }

    suspend fun setAdminAutoLoginEnabled(enabled: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ADMIN_AUTO_LOGIN] = enabled
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs[Keys.ROLE] = PortalRole.NONE.name
            prefs[Keys.ACCOUNT_ID] = ""
            prefs[Keys.AUTH_TIMESTAMP] = 0L
        }
    }
}
