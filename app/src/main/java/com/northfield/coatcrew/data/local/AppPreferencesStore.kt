package com.northfield.coatcrew.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.coatCrewPrefs: DataStore<Preferences> by preferencesDataStore(name = "coatcrew_prefs")

data class UserSettings(
    val dynamicColorEnabled: Boolean = false,
    val proPreviewOverride: Boolean = false,
    val activeBidId: String? = null,
    val calibratedSqFtPerHour: Double? = null,
)

class AppPreferencesStore(private val context: Context) {

    private object Keys {
        val dynamicColor = booleanPreferencesKey("dynamic_color_enabled")
        val proPreview = booleanPreferencesKey("pro_preview_override")
        val activeBidId = stringPreferencesKey("active_bid_id")
        val calibratedRate = doublePreferencesKey("calibrated_sqft_per_hr")
    }

    val settingsFlow: Flow<UserSettings> = context.coatCrewPrefs.data
        .map { prefs ->
            UserSettings(
                dynamicColorEnabled = prefs[Keys.dynamicColor] ?: false,
                proPreviewOverride = prefs[Keys.proPreview] ?: false,
                activeBidId = prefs[Keys.activeBidId],
                calibratedSqFtPerHour = prefs[Keys.calibratedRate],
            )
        }
        .flowOn(Dispatchers.IO)

    suspend fun getSettingsSnapshot(): UserSettings = withContext(Dispatchers.IO) {
        settingsFlow.first()
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.coatCrewPrefs.edit { prefs ->
                prefs[Keys.dynamicColor] = enabled
            }
        }
    }

    suspend fun setProPreviewOverride(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            context.coatCrewPrefs.edit { prefs ->
                prefs[Keys.proPreview] = enabled
            }
        }
    }

    suspend fun setActiveBidId(bidId: String) {
        withContext(Dispatchers.IO) {
            context.coatCrewPrefs.edit { prefs ->
                prefs[Keys.activeBidId] = bidId
            }
        }
    }

    suspend fun setCalibratedRate(rateSqFtPerHour: Double?) {
        withContext(Dispatchers.IO) {
            context.coatCrewPrefs.edit { prefs ->
                if (rateSqFtPerHour == null) {
                    prefs.remove(Keys.calibratedRate)
                } else {
                    prefs[Keys.calibratedRate] = rateSqFtPerHour
                }
            }
        }
    }
}
