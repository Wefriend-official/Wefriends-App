package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeMode
import com.example.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wefriend_prefs")

data class PersistedSettings(
    val isAuthenticated: Boolean = false,
    val authEmail: String = "",
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val profile: UserProfile = UserProfile()
)

class WeFriendPreferences(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val IS_AUTHENTICATED = booleanPreferencesKey("is_authenticated")
        val AUTH_EMAIL = stringPreferencesKey("auth_email")
        val THEME_MODE = stringPreferencesKey("wefriend_theme")
        val USER_PROFILE = stringPreferencesKey("user_profile")
    }

    val settingsFlow: Flow<PersistedSettings> = context.dataStore.data.map { prefs ->
        val theme = if (prefs[Keys.THEME_MODE] == "light") AppThemeMode.LIGHT else AppThemeMode.DARK
        val profileJson = prefs[Keys.USER_PROFILE]
        val profile = if (!profileJson.isNullOrBlank()) {
            runCatching { json.decodeFromString<UserProfile>(profileJson) }.getOrDefault(UserProfile())
        } else {
            UserProfile()
        }
        PersistedSettings(
            isAuthenticated = prefs[Keys.IS_AUTHENTICATED] ?: false,
            authEmail = prefs[Keys.AUTH_EMAIL] ?: "",
            themeMode = theme,
            profile = profile
        )
    }

    suspend fun setAuthSession(authenticated: Boolean, email: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_AUTHENTICATED] = authenticated
            prefs[Keys.AUTH_EMAIL] = email
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = if (mode == AppThemeMode.LIGHT) "light" else "dark"
        }
    }

    suspend fun saveProfile(profile: UserProfile) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_PROFILE] = json.encodeToString(profile)
        }
    }
}
