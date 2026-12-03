package vn.com.vieclammienbac.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import vn.com.vieclammienbac.app.ui.theme.DEFAULT_VLMB_THEME_ID
import vn.com.vieclammienbac.app.ui.theme.resolveVlmbPalette

private val Context.vlmbThemeDataStore: DataStore<Preferences> by preferencesDataStore(name = "vlmb_preferences")

object VlmbThemePreferences {
    private val KEY_THEME_ID = stringPreferencesKey("selected_theme_id")

    fun themeIdFlow(context: Context): Flow<String> =
        context.applicationContext.vlmbThemeDataStore.data.map { prefs ->
            resolveVlmbPalette(prefs[KEY_THEME_ID]).id
        }

    suspend fun saveThemeId(context: Context, themeId: String) {
        val canonicalId = resolveVlmbPalette(themeId).id
        context.applicationContext.vlmbThemeDataStore.edit { prefs ->
            prefs[KEY_THEME_ID] = canonicalId
        }
    }

    fun defaultThemeId(): String = DEFAULT_VLMB_THEME_ID
}
