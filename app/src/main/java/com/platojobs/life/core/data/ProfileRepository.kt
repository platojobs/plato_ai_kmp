package com.platojobs.life.core.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lifeDataStore: DataStore<Preferences> by preferencesDataStore(name = "life_prefs")

/**
 * 用户本地偏好：昵称、隐私授权状态、搜索历史、外观模式。使用 DataStore 替代 SharedPreferences。
 */
class ProfileRepository(
    context: Context,
    moshi: Moshi
) {
    private val dataStore = context.lifeDataStore
    private val historyAdapter =
        moshi.adapter<List<String>>(Types.newParameterizedType(List::class.java, String::class.java))

    val nickname: Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_NICKNAME]?.takeIf { it.isNotBlank() } ?: DEFAULT_NICKNAME
    }

    val privacyAccepted: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_PRIVACY_ACCEPTED] ?: false
    }

    val searchHistory: Flow<List<String>> = dataStore.data.map { prefs ->
        prefs[KEY_SEARCH_HISTORY]?.let { json ->
            runCatching { historyAdapter.fromJson(json) }.getOrNull()
        }.orEmpty()
    }

    /** 取值为 [AppCompatDelegate] 的 MODE_NIGHT_* 常量，默认跟随系统。 */
    val themeMode: Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_THEME_MODE] ?: AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
    }

    suspend fun setNickname(value: String) {
        dataStore.edit { it[KEY_NICKNAME] = value.trim().take(16) }
    }

    suspend fun acceptPrivacy() {
        dataStore.edit { it[KEY_PRIVACY_ACCEPTED] = true }
    }

    suspend fun addSearchKeyword(keyword: String) {
        val value = keyword.trim()
        if (value.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs[KEY_SEARCH_HISTORY]
                ?.let { runCatching { historyAdapter.fromJson(it) }.getOrNull() }
                .orEmpty()
            val updated = (listOf(value) + current.filterNot { it.equals(value, true) })
                .take(MAX_HISTORY)
            prefs[KEY_SEARCH_HISTORY] = historyAdapter.toJson(updated)
        }
    }

    suspend fun clearSearchHistory() {
        dataStore.edit { it.remove(KEY_SEARCH_HISTORY) }
    }

    suspend fun setThemeMode(mode: Int) {
        dataStore.edit { it[KEY_THEME_MODE] = mode }
    }

    companion object {
        const val DEFAULT_NICKNAME = "拾光旅人"
        private const val MAX_HISTORY = 8
        private val KEY_NICKNAME = stringPreferencesKey("nickname")
        private val KEY_PRIVACY_ACCEPTED = booleanPreferencesKey("privacy_accepted")
        private val KEY_SEARCH_HISTORY = stringPreferencesKey("search_history")
        private val KEY_THEME_MODE = intPreferencesKey("theme_mode")
    }
}
