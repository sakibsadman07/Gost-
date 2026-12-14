package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.GridConfig
import com.example.model.SafeZoneConfig
import com.example.model.SafeZoneCorner
import com.example.model.SafeZoneSize
import com.example.ui.i18n.AppLanguage
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ghost_touch_blocker_prefs"
)

data class StoredBlockerConfig(
    val blockedCells: Set<Int>,
    val language: AppLanguage,
    val showOverlayTint: Boolean,
    val safeZone: SafeZoneConfig = SafeZoneConfig()
)

/**
 * Stores user-configured blocked grid cells, SAFE zone settings, and UI preferences in DataStore.
 * Blocking active state is intentionally NOT persisted so that after a reboot
 * blocking remains OFF until the user manually enables it.
 */
class BlockMapRepository(private val context: Context) {

    private object Keys {
        val BLOCKED_CELLS = stringSetPreferencesKey("blocked_cells")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val SHOW_OVERLAY_TINT = booleanPreferencesKey("show_overlay_tint")
        val SAFE_ZONE_SIZE = stringPreferencesKey("safe_zone_size")
        val SAFE_ZONE_CORNER = stringPreferencesKey("safe_zone_corner")
    }

    val configFlow: Flow<StoredBlockerConfig> = context.dataStore.data.map { prefs ->
        val safeZone = SafeZoneConfig(
            size = SafeZoneSize.fromName(prefs[Keys.SAFE_ZONE_SIZE]),
            corner = SafeZoneCorner.fromName(prefs[Keys.SAFE_ZONE_CORNER])
        )
        val rawSet = prefs[Keys.BLOCKED_CELLS] ?: emptySet()
        val parsed = rawSet.mapNotNull { it.toIntOrNull() }
        val safeCells = GridConfig.sanitizeBlockedCells(parsed, safeZone)

        val savedLang = prefs[Keys.LANGUAGE_CODE]
        val language = when (savedLang) {
            AppLanguage.BENGALI.code -> AppLanguage.BENGALI
            AppLanguage.ENGLISH.code -> AppLanguage.ENGLISH
            else -> if (Locale.getDefault().language == "bn") {
                AppLanguage.BENGALI
            } else {
                AppLanguage.ENGLISH
            }
        }

        val showTint = prefs[Keys.SHOW_OVERLAY_TINT] ?: false

        StoredBlockerConfig(
            blockedCells = safeCells,
            language = language,
            showOverlayTint = showTint,
            safeZone = safeZone
        )
    }

    suspend fun getCurrentConfig(): StoredBlockerConfig = configFlow.first()

    suspend fun saveBlockedCells(cells: Set<Int>, safeZone: SafeZoneConfig? = null) {
        context.dataStore.edit { prefs ->
            val effectiveSafeZone = safeZone ?: SafeZoneConfig(
                size = SafeZoneSize.fromName(prefs[Keys.SAFE_ZONE_SIZE]),
                corner = SafeZoneCorner.fromName(prefs[Keys.SAFE_ZONE_CORNER])
            )
            val safe = GridConfig.sanitizeBlockedCells(cells, effectiveSafeZone)
            prefs[Keys.BLOCKED_CELLS] = safe.map { it.toString() }.toSet()
        }
    }

    suspend fun setSafeZone(safeZone: SafeZoneConfig) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SAFE_ZONE_SIZE] = safeZone.size.name
            prefs[Keys.SAFE_ZONE_CORNER] = safeZone.corner.name
            // Strip any previously blocked cells that now overlap the relocated/resized SAFE zone
            val existing = (prefs[Keys.BLOCKED_CELLS] ?: emptySet()).mapNotNull { it.toIntOrNull() }
            val reSanitized = GridConfig.sanitizeBlockedCells(existing, safeZone)
            prefs[Keys.BLOCKED_CELLS] = reSanitized.map { it.toString() }.toSet()
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = language.code
        }
    }

    suspend fun setShowOverlayTint(showTint: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOW_OVERLAY_TINT] = showTint
        }
    }
}
