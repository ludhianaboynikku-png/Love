package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.languageDataStore by preferencesDataStore(name = "deep_embroidery_prefs")

class LanguagePreferences(private val context: Context) {
    private val keyLang = stringPreferencesKey("preferred_language")
    private val keyHasSelected = booleanPreferencesKey("has_selected_language")

    val languageFlow: Flow<AppLanguage> = context.languageDataStore.data
        .catch { exception ->
            if (exception is CancellationException) throw exception
            emit(emptyPreferences())
        }
        .map { prefs ->
            AppLanguage.fromCode(prefs[keyLang])
        }

    val hasSelectedLanguageFlow: Flow<Boolean> = context.languageDataStore.data
        .catch { exception ->
            if (exception is CancellationException) throw exception
            emit(emptyPreferences())
        }
        .map { prefs ->
            prefs[keyHasSelected] == true
        }

    suspend fun saveLanguage(language: AppLanguage) {
        runCatching {
            context.languageDataStore.edit { prefs ->
                prefs[keyLang] = language.code
                prefs[keyHasSelected] = true
            }
        }
    }
}
