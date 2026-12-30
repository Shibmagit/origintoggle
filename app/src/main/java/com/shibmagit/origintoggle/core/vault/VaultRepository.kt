package com.shibmagit.origintoggle.core.vault

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shibmagit.origintoggle.core.catalog.JsonPatcher
import com.shibmagit.origintoggle.core.model.BackupEntry
import com.shibmagit.origintoggle.core.model.FeatureKind
import com.shibmagit.origintoggle.core.model.PersistenceStatus
import com.shibmagit.origintoggle.core.model.ThemeMode
import com.shibmagit.origintoggle.core.model.UiStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.originDataStore by preferencesDataStore(name = "origintoggle_store")

object VaultLogic {

    fun classifyPersistence(
        entry: BackupEntry,
        liveRawValue: String?,
        rebootSeen: Boolean
    ): PersistenceStatus {
        val matchesTarget = if (entry.kind == FeatureKind.JSON_GLASS_PATCH) {
            val liveGlass = JsonPatcher.extractGlassValue(liveRawValue)
            val targetGlass = JsonPatcher.extractGlassValue(entry.targetValue)
            liveGlass != null && liveGlass == targetGlass
        } else {
            liveRawValue == entry.targetValue ||
                (entry.targetValue == "120.0" && liveRawValue?.toFloatOrNull()?.let { it >= 119f } == true)
        }

        return when {
            matchesTarget && entry.rebootRequired && !rebootSeen -> PersistenceStatus.PENDING_REBOOT
            matchesTarget -> PersistenceStatus.VERIFIED
            !matchesTarget && entry.rebootRequired && rebootSeen -> PersistenceStatus.RESET_BY_OS
            else -> PersistenceStatus.MODIFIED_EXTERNALLY
        }
    }

    fun shouldDeleteOnRevert(entry: BackupEntry): Boolean {
        return entry.previousValue == null || entry.previousValue == "null"
    }
}

data class UserPrefs(
    val uiStyle: UiStyle = UiStyle.ORIGIN_OS,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val amoledBlack: Boolean = false,
    val hapticsEnabled: Boolean = true
)

class VaultRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private object Keys {
        val BACKUPS = stringPreferencesKey("backups_json")
        val UI_STYLE = stringPreferencesKey("ui_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMOLED = booleanPreferencesKey("amoled_black")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val LAST_BOOT_MARKER = stringPreferencesKey("last_boot_marker")
    }

    val prefs: Flow<UserPrefs> = context.originDataStore.data.map { data ->
        UserPrefs(
            uiStyle = data[Keys.UI_STYLE]
                ?.let { runCatching { UiStyle.valueOf(it) }.getOrNull() }
                ?: UiStyle.ORIGIN_OS,
            themeMode = data[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.DARK,
            amoledBlack = data[Keys.AMOLED] ?: false,
            hapticsEnabled = data[Keys.HAPTICS] ?: true
        )
    }

    val backups: Flow<List<BackupEntry>> = context.originDataStore.data.map { data ->
        decodeBackups(data[Keys.BACKUPS])
    }

    suspend fun setUiStyle(style: UiStyle) {
        context.originDataStore.edit { it[Keys.UI_STYLE] = style.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.originDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.originDataStore.edit { it[Keys.AMOLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.originDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun recordBackupIfAbsentAndUpdateTarget(entry: BackupEntry) {
        context.originDataStore.edit { data ->
            val current = decodeBackups(data[Keys.BACKUPS]).toMutableList()
            val existingIdx = current.indexOfFirst { it.featureId == entry.featureId }
            if (existingIdx >= 0) {
                // Keep the very first original previousValue so Revert always returns to stock!
                val original = current[existingIdx]
                current[existingIdx] = original.copy(
                    targetValue = entry.targetValue,
                    timestampMs = entry.timestampMs
                )
            } else {
                current.add(0, entry)
            }
            data[Keys.BACKUPS] = json.encodeToString(current)
        }
    }

    suspend fun removeBackup(featureId: String) {
        context.originDataStore.edit { data ->
            val updated = decodeBackups(data[Keys.BACKUPS]).filterNot { it.featureId == featureId }
            data[Keys.BACKUPS] = json.encodeToString(updated)
        }
    }

    suspend fun clearAllBackups() {
        context.originDataStore.edit { it[Keys.BACKUPS] = "[]" }
    }

    suspend fun getBackupsOnce(): List<BackupEntry> {
        return decodeBackups(context.originDataStore.data.first()[Keys.BACKUPS])
    }

    suspend fun hasRebootedSince(marker: String): Boolean {
        val last = context.originDataStore.data.first()[Keys.LAST_BOOT_MARKER]
        if (marker.isBlank()) return false
        context.originDataStore.edit { it[Keys.LAST_BOOT_MARKER] = marker }
        return last != null && last != marker
    }

    private fun decodeBackups(raw: String?): List<BackupEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<BackupEntry>>(raw) }.getOrDefault(emptyList())
    }
}
