package io.appfactory.splitledger.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userSettingsDataStore by preferencesDataStore(name = "splitledger_settings")

data class UserSettings(
    val defaultCurrency: String = "USD",
    val dynamicColor: Boolean = false,
    val defaultTipPercent: Int = 18,
    val defaultTaxPercent: Int = 8,
    val activeGroupId: Long = 1L,
    val syncBannerDismissed: Boolean = false,
    val localProfileName: String = "You",
)

class UserPreferencesRepository(
    private val context: Context,
) {
    private object Keys {
        val defaultCurrency = stringPreferencesKey("default_currency")
        val dynamicColor = booleanPreferencesKey("dynamic_color")
        val defaultTipPercent = intPreferencesKey("default_tip_percent")
        val defaultTaxPercent = intPreferencesKey("default_tax_percent")
        val activeGroupId = longPreferencesKey("active_group_id")
        val syncBannerDismissed = booleanPreferencesKey("sync_banner_dismissed")
        val localProfileName = stringPreferencesKey("local_profile_name")
    }

    val settingsFlow: Flow<UserSettings> =
        context.userSettingsDataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { prefs ->
                UserSettings(
                    defaultCurrency = prefs[Keys.defaultCurrency] ?: "USD",
                    dynamicColor = prefs[Keys.dynamicColor] ?: false,
                    defaultTipPercent = prefs[Keys.defaultTipPercent] ?: 18,
                    defaultTaxPercent = prefs[Keys.defaultTaxPercent] ?: 8,
                    activeGroupId = prefs[Keys.activeGroupId] ?: 1L,
                    syncBannerDismissed = prefs[Keys.syncBannerDismissed] ?: false,
                    localProfileName = prefs[Keys.localProfileName] ?: "You",
                )
            }

    suspend fun getSettingsSync(): UserSettings = settingsFlow.first()

    suspend fun setDefaultCurrency(code: String) {
        context.userSettingsDataStore.edit { it[Keys.defaultCurrency] = code.uppercase() }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.userSettingsDataStore.edit { it[Keys.dynamicColor] = enabled }
    }

    suspend fun setDefaultTipPercent(percent: Int) {
        context.userSettingsDataStore.edit { it[Keys.defaultTipPercent] = percent.coerceIn(0, 50) }
    }

    suspend fun setDefaultTaxPercent(percent: Int) {
        context.userSettingsDataStore.edit { it[Keys.defaultTaxPercent] = percent.coerceIn(0, 35) }
    }

    suspend fun setActiveGroupId(groupId: Long) {
        context.userSettingsDataStore.edit { it[Keys.activeGroupId] = groupId }
    }

    suspend fun setSyncBannerDismissed(dismissed: Boolean) {
        context.userSettingsDataStore.edit { it[Keys.syncBannerDismissed] = dismissed }
    }

    suspend fun setLocalProfileName(name: String) {
        val trimmed = name.trim().ifBlank { "You" }
        context.userSettingsDataStore.edit { it[Keys.localProfileName] = trimmed }
    }
}
