package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AudioFormat
import com.example.domain.AudioQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.extractPrefs by preferencesDataStore(name = "extract_prefs")

data class UserPreferences(
  val darkTheme: Boolean = true,
  val preferredFormat: AudioFormat = AudioFormat.M4A,
  val preferredQuality: AudioQuality = AudioQuality.ORIGINAL,
)

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val DARK_THEME = booleanPreferencesKey("dark_theme")
    val FORMAT = stringPreferencesKey("preferred_format")
    val QUALITY = stringPreferencesKey("preferred_quality")
  }

  val preferences: Flow<UserPreferences> = context.extractPrefs.data.map { prefs ->
    val format = prefs[Keys.FORMAT]
      ?.let { name -> runCatching { AudioFormat.valueOf(name) }.getOrNull() }
      ?: AudioFormat.M4A
    val quality = prefs[Keys.QUALITY]
      ?.let { name -> runCatching { AudioQuality.valueOf(name) }.getOrNull() }
      ?: AudioQuality.ORIGINAL
    UserPreferences(
      darkTheme = prefs[Keys.DARK_THEME] ?: true,
      preferredFormat = format,
      preferredQuality = quality,
    )
  }

  suspend fun setDarkTheme(enabled: Boolean) {
    context.extractPrefs.edit { it[Keys.DARK_THEME] = enabled }
  }

  suspend fun setFormat(format: AudioFormat) {
    context.extractPrefs.edit { it[Keys.FORMAT] = format.name }
  }

  suspend fun setQuality(quality: AudioQuality) {
    context.extractPrefs.edit { it[Keys.QUALITY] = quality.name }
  }
}
