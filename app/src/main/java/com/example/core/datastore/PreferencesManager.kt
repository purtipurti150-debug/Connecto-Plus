package com.example.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.connectoDataStore by preferencesDataStore(name = "connecto_plus_prefs")

class PreferencesManager(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("app_language")
    private val keyOnboardingDone = booleanPreferencesKey("onboarding_done")

    val languageFlow: Flow<AppLanguage> = context.connectoDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLanguage] ?: AppLanguage.HINDI.code)
    }

    val onboardingDoneFlow: Flow<Boolean> = context.connectoDataStore.data.map { prefs ->
        prefs[keyOnboardingDone] ?: false
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.connectoDataStore.edit { prefs ->
            prefs[keyLanguage] = language.code
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.connectoDataStore.edit { prefs ->
            prefs[keyOnboardingDone] = done
        }
    }
}
