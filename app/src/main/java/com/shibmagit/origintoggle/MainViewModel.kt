package com.shibmagit.origintoggle

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shibmagit.origintoggle.core.catalog.CatalogRepository
import com.shibmagit.origintoggle.core.catalog.CatalogScorer
import com.shibmagit.origintoggle.core.catalog.JsonPatcher
import com.shibmagit.origintoggle.core.catalog.ProbeSnapshot
import com.shibmagit.origintoggle.core.model.AnimationPreset
import com.shibmagit.origintoggle.core.model.BackupEntry
import com.shibmagit.origintoggle.core.model.ClockStudioConfig
import com.shibmagit.origintoggle.core.model.DeviceProfile
import com.shibmagit.origintoggle.core.model.FeatureKind
import com.shibmagit.origintoggle.core.model.FeatureState
import com.shibmagit.origintoggle.core.model.ShizukuState
import com.shibmagit.origintoggle.core.model.ThemeMode
import com.shibmagit.origintoggle.core.model.UiStyle
import com.shibmagit.origintoggle.core.model.VaultItem
import com.shibmagit.origintoggle.core.redact.ReportRedactor
import com.shibmagit.origintoggle.core.shizuku.ShizukuBridge
import com.shibmagit.origintoggle.core.vault.UserPrefs
import com.shibmagit.origintoggle.core.vault.VaultLogic
import com.shibmagit.origintoggle.core.vault.VaultRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val shizukuState: ShizukuState = ShizukuState.Checking,
    val profile: DeviceProfile = DeviceProfile(),
    val features: List<FeatureState> = emptyList(),
    val vaultItems: List<VaultItem> = emptyList(),
    val prefs: UserPrefs = UserPrefs(),
    val isProbing: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val shizuku = ShizukuBridge(application)
    private val catalogRepo = CatalogRepository(application)
    private val vaultRepo = VaultRepository(application)
    private val baseDefinitions = catalogRepo.loadDefinitions()

    private val _snapshot = MutableStateFlow(ProbeSnapshot())
    private val _isProbing = MutableStateFlow(false)
    private val _rebootSeen = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        shizuku.state,
        _snapshot,
        vaultRepo.backups,
        vaultRepo.prefs,
        _isProbing
    ) { shizukuState, snapshot, backups, prefs, probing ->
        val profile = CatalogScorer.buildDeviceProfile(snapshot)
        val dynamicSuperX = CatalogScorer.discoverDynamicSuperX(baseDefinitions, snapshot)
        val allDefs = baseDefinitions + dynamicSuperX
        val backupIds = backups.map { it.featureId }.toSet()
        val features = allDefs.map { def ->
            CatalogScorer.evaluate(def, snapshot, profile, backupIds)
        }
        val vaultItems = backups.map { entry ->
            val live = snapshot.valueOf(entry.namespace, entry.key)
            VaultItem(
                entry = entry,
                liveValue = if (entry.kind == FeatureKind.JSON_GLASS_PATCH) {
                    JsonPatcher.extractGlassValue(live)?.toString() ?: "UNSET"
                } else {
                    live
                },
                persistence = VaultLogic.classifyPersistence(entry, live, _rebootSeen.value)
            )
        }
        MainUiState(
            shizukuState = shizukuState,
            profile = profile,
            features = features,
            vaultItems = vaultItems,
            prefs = prefs,
            isProbing = probing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(
            profile = CatalogScorer.buildDeviceProfile(ProbeSnapshot()),
            features = baseDefinitions.map {
                CatalogScorer.evaluate(it, ProbeSnapshot(), CatalogScorer.buildDeviceProfile(ProbeSnapshot()), emptySet())
            }
        )
    )

    init {
        shizuku.registerListeners()
        viewModelScope.launch {
            shizuku.state.collect { st ->
                if (st is ShizukuState.Connected && _snapshot.value.props.isEmpty()) {
                    probeDevice()
                }
            }
        }
    }

    override fun onCleared() {
        shizuku.unregisterListeners()
        super.onCleared()
    }

    fun requestShizukuPermission() {
        shizuku.requestPermission()
    }

    fun refreshShizukuAndProbe() {
        shizuku.refreshState()
        if (shizuku.isConnected) {
            probeDevice()
        }
    }

    fun probeDevice() {
        if (!shizuku.isConnected) {
            _messages.tryEmit("Start Shizuku first to probe live device flags.")
            return
        }
        viewModelScope.launch {
            _isProbing.value = true
            val props = shizuku.getProps()
            val sys = shizuku.listSettings("system")
            val sec = shizuku.listSettings("secure")
            val glb = shizuku.listSettings("global")
            val pkgs = shizuku.listEnabledPackages()
            val disp = shizuku.exec("dumpsys display | grep -iE 'supportedRefreshRates|fps=' | head -n 20")
            val bootMarker = props["sys.boot.reason.last"] ?: props["ro.boot.bootreason"] ?: ""
            val uptimeBoot = shizuku.exec("cat /proc/sys/kernel/random/boot_id").trim()
            val marker = uptimeBoot.ifBlank { bootMarker }
            if (vaultRepo.hasRebootedSince(marker)) {
                _rebootSeen.value = true
            }
            _snapshot.value = ProbeSnapshot(
                props = props,
                systemSettings = sys,
                secureSettings = sec,
                globalSettings = glb,
                enabledPackages = pkgs,
                displayDump = disp
            )
            _isProbing.value = false
            _messages.tryEmit("Probed ${props.size} props & ${sys.size + sec.size + glb.size} settings.")
        }
    }

    fun toggleFeature(state: FeatureState, enable: Boolean) {
        if (!shizuku.isConnected) {
            _messages.tryEmit("Shizuku is not connected.")
            return
        }
        viewModelScope.launch {
            val def = state.definition
            val rawBefore = shizuku.getSetting(def.namespace, def.key)

            val targetValue = if (def.kind == FeatureKind.JSON_GLASS_PATCH) {
                val result = JsonPatcher.patchGlass(rawBefore, enable)
                if (result.isFailure) {
                    _messages.tryEmit("Glass patch skipped: ${result.exceptionOrNull()?.message}")
                    return@launch
                }
                result.getOrThrow().patchedJson
            } else {
                if (enable) def.onValue else def.offValue
            }

            vaultRepo.recordBackupIfAbsentAndUpdateTarget(
                BackupEntry(
                    featureId = def.id,
                    title = def.title,
                    namespace = def.namespace,
                    key = def.key,
                    previousValue = rawBefore,
                    targetValue = targetValue,
                    timestampMs = System.currentTimeMillis(),
                    rebootRequired = def.rebootRequired,
                    kind = def.kind
                )
            )

            val ok = if (def.valueType == "int" && def.kind == FeatureKind.SETTING) {
                val intVal = targetValue.toIntOrNull()
                if (intVal != null) {
                    shizuku.putTypedIntSetting(def.namespace, def.key, intVal)
                } else {
                    shizuku.putSetting(def.namespace, def.key, targetValue)
                }
            } else {
                shizuku.putSetting(def.namespace, def.key, targetValue)
            }
            if (ok) {
                updateLocalSnapshot(def.namespace, def.key, targetValue)
                def.reloadPackage?.let { pkg -> shizuku.reloadPackage(pkg) }
                val suffix = if (def.rebootRequired) " (reboot to verify)" else ""
                _messages.tryEmit("${def.title}: ${if (enable) "ON" else "OFF"}$suffix")
            } else {
                _messages.tryEmit("Failed writing ${def.namespace}.${def.key}")
            }
        }
    }

    fun applyClockStudio(config: ClockStudioConfig) {
        if (!shizuku.isConnected) {
            _messages.tryEmit("Shizuku is not connected.")
            return
        }
        viewModelScope.launch {
            val rawBefore = shizuku.getSetting("secure", "lock_screen_theme_id_os")
            val result = JsonPatcher.applyClockStudioConfig(rawBefore, config)
            if (result.isFailure) {
                _messages.tryEmit("Clock Studio failed: ${result.exceptionOrNull()?.message}")
                return@launch
            }
            val patched = result.getOrThrow()
            vaultRepo.recordBackupIfAbsentAndUpdateTarget(
                BackupEntry(
                    featureId = "lockscreen_clock_studio",
                    title = "Lock Screen Glass Clock (${config.layout.styleId})",
                    namespace = "secure",
                    key = "lock_screen_theme_id_os",
                    previousValue = rawBefore,
                    targetValue = patched,
                    timestampMs = System.currentTimeMillis(),
                    rebootRequired = false,
                    kind = FeatureKind.SETTING
                )
            )
            val ok = shizuku.putSetting("secure", "lock_screen_theme_id_os", patched)
            if (ok) {
                updateLocalSnapshot("secure", "lock_screen_theme_id_os", patched)
                _messages.tryEmit("Applied ${config.layout.label} (${config.opacityPercent}% glass). Lock screen to preview!")
            } else {
                _messages.tryEmit("Failed writing lock_screen_theme_id_os")
            }
        }
    }

    fun restoreClockStudio() {
        viewModelScope.launch {
            val entry = vaultRepo.getBackupsOnce().firstOrNull { it.featureId == "lockscreen_clock_studio" }
            if (entry != null) {
                revertBackup(entry)
            } else {
                _messages.tryEmit("No Clock Studio backup found yet.")
            }
        }
    }

    fun applyAnimationPreset(preset: AnimationPreset) {
        if (!shizuku.isConnected) {
            _messages.tryEmit("Shizuku is not connected.")
            return
        }
        viewModelScope.launch {
            val keys = listOf(
                "window_animation_scale",
                "transition_animation_scale",
                "animator_duration_scale"
            )
            keys.forEach { k ->
                val prev = shizuku.getSetting("global", k)
                vaultRepo.recordBackupIfAbsentAndUpdateTarget(
                    BackupEntry(
                        featureId = "anim_$k",
                        title = "Animation: $k",
                        namespace = "global",
                        key = k,
                        previousValue = prev,
                        targetValue = preset.scale,
                        timestampMs = System.currentTimeMillis(),
                        rebootRequired = false
                    )
                )
                shizuku.putSetting("global", k, preset.scale)
                updateLocalSnapshot("global", k, preset.scale)
            }
            _messages.tryEmit("Applied ${preset.label} animation preset (${preset.scale}x).")
        }
    }

    fun applyQuickPreset(name: String) {
        if (!shizuku.isConnected) {
            _messages.tryEmit("Connect Shizuku first to run presets.")
            return
        }
        when (name) {
            "visual" -> {
                applyAnimationPreset(AnimationPreset.FLUID)
                uiState.value.features
                    .filter {
                        it.definition.id in setOf(
                            "window_blurs",
                            "reduce_transparency",
                            "realtime_blur_state",
                            "motion_blur_state",
                            "enter_exit_app_realtime_blur",
                            "launcher_widget_blur"
                        )
                    }
                    .forEach { toggleFeature(it, true) }
            }
            "snappy" -> {
                applyAnimationPreset(AnimationPreset.SNAPPY)
                uiState.value.features
                    .filter { it.definition.id in setOf("window_blurs", "reduce_transparency", "unlock_enter_launcher_anim", "predictive_back_anim") }
                    .forEach { toggleFeature(it, true) }
            }
            "stock" -> revertAll()
        }
    }

    fun revertBackup(entry: BackupEntry) {
        if (!shizuku.isConnected) {
            _messages.tryEmit("Shizuku is not connected.")
            return
        }
        viewModelScope.launch {
            val ok = if (VaultLogic.shouldDeleteOnRevert(entry)) {
                shizuku.deleteSetting(entry.namespace, entry.key)
            } else {
                shizuku.putSetting(entry.namespace, entry.key, entry.previousValue!!)
            }
            if (ok) {
                vaultRepo.removeBackup(entry.featureId)
                updateLocalSnapshot(entry.namespace, entry.key, entry.previousValue)
                _messages.tryEmit("Reverted ${entry.title}.")
            } else {
                _messages.tryEmit("Failed reverting ${entry.title}.")
            }
        }
    }

    fun revertFeature(state: FeatureState) {
        viewModelScope.launch {
            val entry = vaultRepo.getBackupsOnce().firstOrNull { it.featureId == state.definition.id }
            if (entry != null) revertBackup(entry)
        }
    }

    fun revertAll() {
        if (!shizuku.isConnected) {
            _messages.tryEmit("Shizuku is not connected.")
            return
        }
        viewModelScope.launch {
            val entries = vaultRepo.getBackupsOnce()
            entries.forEach { entry ->
                if (VaultLogic.shouldDeleteOnRevert(entry)) {
                    shizuku.deleteSetting(entry.namespace, entry.key)
                } else {
                    shizuku.putSetting(entry.namespace, entry.key, entry.previousValue!!)
                }
                updateLocalSnapshot(entry.namespace, entry.key, entry.previousValue)
            }
            vaultRepo.clearAllBackups()
            _messages.tryEmit("Reverted ${entries.size} setting(s) back to stock.")
        }
    }

    fun buildShareReportIntent(): Intent {
        val state = uiState.value
        val raw = buildString {
            appendLine("=== OriginToggle Redacted Report ===")
            appendLine("app_version=${BuildConfig.VERSION_NAME}")
            appendLine("brand=${state.profile.brand}")
            appendLine("model=${state.profile.model}")
            appendLine("device=${state.profile.deviceName}")
            appendLine("os=${state.profile.osDisplay}")
            appendLine("build=${state.profile.buildDisplay}")
            appendLine("android=${state.profile.androidVersion}")
            appendLine("tier=${state.profile.tierLevel}")
            appendLine("panel=${state.profile.panelType}")
            appendLine("sf_blur=${state.profile.sfSupportsBlur}")
            appendLine("bypass_charge=${state.profile.bypassChargeSupported}")
            appendLine("hz_modes=${state.profile.supportedHzModes}")
            appendLine("rms_reason=${state.profile.rmsThrottleReason}")
            appendLine("--- Feature States ---")
            state.features.forEach { f ->
                appendLine("${f.definition.namespace}.${f.definition.key}=${f.currentValue ?: "null"} [${f.status.label}]")
            }
            appendLine("--- Vault Persistence ---")
            state.vaultItems.forEach { v ->
                appendLine("${v.entry.namespace}.${v.entry.key}: stock=${v.entry.previousValue ?: "UNSET"} -> live=${v.liveValue ?: "UNSET"} [${v.persistence.label}]")
            }
        }
        val redacted = ReportRedactor.redactReport(raw)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "OriginToggle Report - ${state.profile.model}")
            putExtra(Intent.EXTRA_TEXT, redacted)
        }
    }

    fun setUiStyle(style: UiStyle) = viewModelScope.launch { vaultRepo.setUiStyle(style) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { vaultRepo.setThemeMode(mode) }
    fun setAmoledBlack(enabled: Boolean) = viewModelScope.launch { vaultRepo.setAmoledBlack(enabled) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { vaultRepo.setHapticsEnabled(enabled) }

    private fun updateLocalSnapshot(ns: String, key: String, newValue: String?) {
        val snap = _snapshot.value
        val updated = when (ns) {
            "system" -> snap.copy(systemSettings = snap.systemSettings.toMutableMap().apply {
                if (newValue == null) remove(key) else put(key, newValue)
            })
            "secure" -> snap.copy(secureSettings = snap.secureSettings.toMutableMap().apply {
                if (newValue == null) remove(key) else put(key, newValue)
            })
            "global" -> snap.copy(globalSettings = snap.globalSettings.toMutableMap().apply {
                if (newValue == null) remove(key) else put(key, newValue)
            })
            else -> snap
        }
        _snapshot.value = updated
    }
}
