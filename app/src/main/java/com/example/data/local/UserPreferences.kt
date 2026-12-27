package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "minequard_prefs")

data class UserSettings(
    val userRole: UserRole = UserRole.WORKER,
    val hasSelectedRole: Boolean = false,
    val siteCode: String = "",
    val supervisorUid: String = "",
    val inspectorName: String = "",
    val badgeId: String = "",
    val mineSiteName: String = "",
    val defaultShift: ShiftType = ShiftType.MORNING,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val minOxygenPercent: Float = 19.5f,
    val maxMethanePpm: Int = 1000,
    val maxCoPpm: Int = 25,
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val USER_ROLE = stringPreferencesKey("user_role")
        val HAS_SELECTED_ROLE = booleanPreferencesKey("has_selected_role")
        val INSPECTOR_NAME = stringPreferencesKey("inspector_name")
        val BADGE_ID = stringPreferencesKey("badge_id")
        val MINE_SITE_NAME = stringPreferencesKey("mine_site_name")
        val DEFAULT_SHIFT = stringPreferencesKey("default_shift")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MIN_OXYGEN = floatPreferencesKey("min_oxygen_percent")
        val MAX_METHANE = intPreferencesKey("max_methane_ppm")
        val MAX_CO = intPreferencesKey("max_co_ppm")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            userRole = UserRole.from(prefs[Keys.USER_ROLE] ?: UserRole.WORKER.name),
            hasSelectedRole = prefs[Keys.HAS_SELECTED_ROLE] ?: false,
            inspectorName = prefs[Keys.INSPECTOR_NAME] ?: "",
            badgeId = prefs[Keys.BADGE_ID] ?: "",
            mineSiteName = prefs[Keys.MINE_SITE_NAME] ?: "",
            defaultShift = ShiftType.from(prefs[Keys.DEFAULT_SHIFT] ?: ShiftType.MORNING.name),
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            minOxygenPercent = prefs[Keys.MIN_OXYGEN] ?: 19.5f,
            maxMethanePpm = prefs[Keys.MAX_METHANE] ?: 1000,
            maxCoPpm = prefs[Keys.MAX_CO] ?: 25,
        )
    }

    suspend fun selectRole(role: UserRole, name: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_ROLE] = role.name
            prefs[Keys.HAS_SELECTED_ROLE] = true
            if (!name.isNullOrBlank()) {
                prefs[Keys.INSPECTOR_NAME] = name.trim()
            }
        }
    }

    suspend fun updateProfile(
        inspectorName: String,
        badgeId: String,
        mineSiteName: String,
        defaultShift: ShiftType,
        userRole: UserRole,
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.INSPECTOR_NAME] = inspectorName.trim()
            prefs[Keys.BADGE_ID] = badgeId.trim()
            prefs[Keys.MINE_SITE_NAME] = mineSiteName.trim()
            prefs[Keys.DEFAULT_SHIFT] = defaultShift.name
            prefs[Keys.USER_ROLE] = userRole.name
            prefs[Keys.HAS_SELECTED_ROLE] = true
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun updateThresholds(minOxygen: Float, maxMethane: Int, maxCo: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MIN_OXYGEN] = minOxygen.coerceIn(16.0f, 20.9f)
            prefs[Keys.MAX_METHANE] = maxMethane.coerceIn(100, 10000)
            prefs[Keys.MAX_CO] = maxCo.coerceIn(5, 200)
        }
    }
}
