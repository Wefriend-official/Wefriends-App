package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wefriend_prefs")

class WeFriendPreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("wefriend_theme")
    }

    val themeFlow: Flow<AppThemeMode> = context.dataStore.data.map { prefs ->
        if (prefs[Keys.THEME_MODE] == "light") AppThemeMode.LIGHT else AppThemeMode.DARK
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = if (mode == AppThemeMode.LIGHT) "light" else "dark"
        }
    }
}
