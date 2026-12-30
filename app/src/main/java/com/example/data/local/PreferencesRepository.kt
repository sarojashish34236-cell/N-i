package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.JarvisPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jarvisDataStore by preferencesDataStore(name = "jarvis_preferences")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val OPERATOR_NAME = stringPreferencesKey("operator_name")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
    }

    val preferences: Flow<JarvisPreferences> = context.jarvisDataStore.data.map { prefs ->
        JarvisPreferences(
            operatorName = prefs[Keys.OPERATOR_NAME] ?: "Operator",
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: true,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
            speechPitch = prefs[Keys.SPEECH_PITCH] ?: 0.95f
        )
    }

    suspend fun setOperatorName(name: String) {
        val cleaned = name.trim().ifEmpty { "Operator" }.take(24)
        context.jarvisDataStore.edit { it[Keys.OPERATOR_NAME] = cleaned }
    }

    suspend fun setTtsEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.TTS_ENABLED] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.6f, 1.4f) }
    }
}
