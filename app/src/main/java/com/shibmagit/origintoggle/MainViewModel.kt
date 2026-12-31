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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ToastMessage(
    val id: Long,
    val text: String,
    val isError: Boolean = false
)

data class MainUiState(
    val shizukuState: ShizukuState = ShizukuState.Checking,
    val profile: DeviceProfile = DeviceProfile(),
    val features: List<FeatureState> = emptyList(),
    val vaultItems: List<VaultItem> = emptyList(),
    val prefs: UserPrefs = UserPrefs(),
    val isProbing: Boolean = false,
    val activeToast: ToastMessage? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val shizuku = ShizukuBridge(application)
    private val catalogRepo = CatalogRepository(application)
    private val vaultRepo = VaultRepository(application)
    private val baseDefinitions = catalogRepo.loadDefinitions()

    private val _snapshot = MutableStateFlow(ProbeSnapshot())
    private val _isProbing = MutableStateFlow(false)
    private val _rebootSeen = MutableStateFlow(false)
    private val _activeToast = MutableStateFlow<ToastMessage?>(null)
    private var toastJob: Job? = null

    private fun showToast(text: String, isError: Boolean = false, durationMs: Long = 2400L) {
        toastJob?.cancel()
        val msg = ToastMessage(id = System.nanoTime(), text = text, isError = isError)
        _activeToast.value = msg
        toastJob = viewModelScope.launch {
            delay(durationMs)
            if (_activeToast.value?.id == msg.id) {
                _activeToast.value = null
            }
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _activeToast.value = null
    }

    val uiState: StateFlow<MainUiState> = combine(
        combine(shizuku.state, _snapshot, vaultRepo.backups) { s, snap, b -> Triple(s, snap, b) },
        combine(vaultRepo.prefs, _isProbing, _activeToast) { p, prob, toast -> Triple(p, prob, toast) }
    ) { (shizukuState, snapshot, backups), (prefs, probing, toast) ->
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
            isProbing = probing,
            activeToast = toast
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
            showToast("Start Shizuku first to probe device flags.", isError = true)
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
            showToast("Probed ${props.size} props · ${sys.size + sec.size + glb.size} settings")
        }
    }

    fun toggleFeature(state: FeatureState, enable: Boolean, silent: Boolean = false) {
        if (!shizuku.isConnected) {
            if (!silent) showToast("Shizuku is not connected.", isError = true)
            return
        }
        val def = state.definition
        val cachedBefore = _snapshot.value.valueOf(def.namespace, def.key)

        // Optimistic UI flip (0 ms lag!) for standard setting toggles
        val optimisticTarget = if (def.kind == FeatureKind.SETTING) {
            if (enable) def.onValue else def.offValue
        } else {
            null
        }
        if (optimisticTarget != null) {
            updateLocalSnapshot(def.namespace, def.key, optimisticTarget)
        }

        viewModelScope.launch {
            val rawBefore = if (def.kind == FeatureKind.JSON_GLASS_PATCH) {
                shizuku.getSetting(def.namespace, def.key)
            } else {
                cachedBefore
            }

            val targetValue = if (def.kind == FeatureKind.JSON_GLASS_PATCH) {
                val result = JsonPatcher.patchGlass(rawBefore, enable)
                if (result.isFailure) {
                    if (!silent) showToast("Glass patch skipped: ${result.exceptionOrNull()?.message}", isError = true)
                    return@launch
                }
                val patched = result.getOrThrow().patchedJson
                updateLocalSnapshot(def.namespace, def.key, patched)
                patched
            } else {
                optimisticTarget!!
            }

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
                if (!silent) {
                    val suffix = if (def.rebootRequired) " · reboot to verify" else ""
                    showToast("${def.title}: ${if (enable) "ON" else "OFF"}$suffix")
                }
            } else {
                // Roll back optimistic state immediately on write failure
                updateLocalSnapshot(def.namespace, def.key, rawBefore)
                if (!silent) {
                    showToast("Failed writing ${def.namespace}.${def.key}", isError = true)
                }
            }
        }
    }

    fun applyClockStudio(config: ClockStudioConfig) {
        if (!shizuku.isConnected) {
            showToast("Shizuku is not connected.", isError = true)
            return
        }
        viewModelScope.launch {
            val rawBefore = shizuku.getSetting("secure", "lock_screen_theme_id_os")
            val result = JsonPatcher.applyClockStudioConfig(rawBefore, config)
            if (result.isFailure) {
                showToast("Clock Studio failed: ${result.exceptionOrNull()?.message}", isError = true)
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
                showToast("Applied ${config.layout.label} (${config.opacityPercent}% glass)")
            } else {
                showToast("Failed writing lock_screen_theme_id_os", isError = true)
            }
        }
    }

    fun restoreClockStudio() {
        viewModelScope.launch {
            val entry = vaultRepo.getBackupsOnce().firstOrNull { it.featureId == "lockscreen_clock_studio" }
            if (entry != null) {
                revertBackup(entry)
            } else {
                showToast("No Clock Studio backup found.")
            }
        }
    }

    fun applyAnimationPreset(preset: AnimationPreset, silent: Boolean = false) {
        if (!shizuku.isConnected) {
            if (!silent) showToast("Shizuku is not connected.", isError = true)
            return
        }
        val keys = listOf(
            "window_animation_scale",
            "transition_animation_scale",
            "animator_duration_scale"
        )
        val cached = keys.associateWith { _snapshot.value.valueOf("global", it) }
        keys.forEach { k -> updateLocalSnapshot("global", k, preset.scale) }
        if (!silent) showToast("${preset.label} animations applied (${preset.scale}x)")

        viewModelScope.launch {
            keys.forEach { k ->
                val prev = cached[k]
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
            }
        }
    }

    fun applyQuickPreset(name: String) {
        if (!shizuku.isConnected) {
            showToast("Connect Shizuku first to run presets.", isError = true)
            return
        }
        when (name) {
            "visual" -> {
                applyAnimationPreset(AnimationPreset.FLUID, silent = true)
                val targets = uiState.value.features.filter {
                    it.definition.id in setOf(
                        "window_blurs",
                        "reduce_transparency",
                        "realtime_blur_state",
                        "motion_blur_state",
                        "enter_exit_app_realtime_blur",
                        "clock_seconds"
                    )
                }
                targets.forEach { toggleFeature(it, true, silent = true) }
                showToast("Visual preset applied (${targets.size} flags + 1.0x)")
            }
            "snappy" -> {
                applyAnimationPreset(AnimationPreset.SNAPPY, silent = true)
                val targets = uiState.value.features.filter {
                    it.definition.id in setOf(
                        "window_blurs",
                        "reduce_transparency",
                        "unlock_enter_launcher_anim",
                        "predictive_back_anim"
                    )
                }
                targets.forEach { toggleFeature(it, true, silent = true) }
                showToast("Snappy preset applied (${targets.size} flags + 0.5x)")
            }
            "stock" -> revertAll()
        }
    }

    fun revertBackup(entry: BackupEntry) {
        if (!shizuku.isConnected) {
            showToast("Shizuku is not connected.", isError = true)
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
                showToast("Reverted ${entry.title}")
            } else {
                showToast("Failed reverting ${entry.title}", isError = true)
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
            showToast("Shizuku is not connected.", isError = true)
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
            showToast("Restored ${entries.size} setting(s) to stock")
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
