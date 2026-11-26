package org.lenny.project.theme.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import org.lenny.project.theme.domain.AppTheme
import org.lenny.project.theme.domain.AppThemePreferences

class AppThemePreferencesImpl(
    private val dataStore: DataStore<Preferences>
) : AppThemePreferences {

    private val themeKey = stringPreferencesKey("app_theme")

    override suspend fun read(): AppTheme? =
        AppTheme.fromCode(dataStore.data.first()[themeKey])

    override suspend fun write(theme: AppTheme) {
        dataStore.edit { prefs ->
            prefs[themeKey] = theme.code
        }
    }
}
