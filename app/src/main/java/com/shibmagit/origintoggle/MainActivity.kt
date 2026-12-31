package com.shibmagit.origintoggle

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shibmagit.origintoggle.core.designsystem.FloatingToastPill
import com.shibmagit.origintoggle.core.designsystem.OriginBackground
import com.shibmagit.origintoggle.core.designsystem.OriginToggleTheme
import com.shibmagit.origintoggle.core.designsystem.StyledBottomBar
import com.shibmagit.origintoggle.core.model.NavTab
import com.shibmagit.origintoggle.core.model.ShizukuState
import com.shibmagit.origintoggle.feature.home.HomeScreen
import com.shibmagit.origintoggle.feature.inspector.InspectorScreen
import com.shibmagit.origintoggle.feature.styles.StylesScreen
import com.shibmagit.origintoggle.feature.tweaks.TweaksScreen
import com.shibmagit.origintoggle.feature.vault.VaultScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OriginToggleRoot()
        }
    }
}

@Composable
private fun OriginToggleRoot(vm: MainViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    var currentTab by rememberSaveable { mutableStateOf(NavTab.HOME) }

    fun tick() {
        if (state.prefs.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    OriginToggleTheme(
        uiStyle = state.prefs.uiStyle,
        themeMode = state.prefs.themeMode,
        amoledBlack = state.prefs.amoledBlack
    ) {
        OriginBackground {
            val canWrite = state.shizukuState is ShizukuState.Connected
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = Color.Transparent,
                    bottomBar = {
                        StyledBottomBar(
                            selectedTab = currentTab,
                            onSelect = {
                                tick()
                                currentTab = it
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(top = innerPadding.calculateTopPadding().coerceAtLeast(0.dp)),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Crossfade(
                            targetState = currentTab,
                            animationSpec = tween(durationMillis = 200),
                            label = "tabTransition"
                        ) { tab ->
                            when (tab) {
                                NavTab.HOME -> HomeScreen(
                                    shizukuState = state.shizukuState,
                                    profile = state.profile,
                                    features = state.features,
                                    vaultItems = state.vaultItems,
                                    isProbing = state.isProbing,
                                    onRequestShizuku = { tick(); vm.requestShizukuPermission() },
                                    onRefreshProbe = { tick(); vm.refreshShizukuAndProbe() },
                                    onApplyPreset = { preset -> tick(); vm.applyQuickPreset(preset) },
                                    onOpenTab = { currentTab = it }
                                )
                                NavTab.TWEAKS -> TweaksScreen(
                                    features = state.features,
                                    canWrite = canWrite,
                                    hasClockBackup = state.vaultItems.any { it.entry.featureId == "lockscreen_clock_studio" },
                                    animationScale = state.profile.animationScale,
                                    onToggleFeature = { f, on -> tick(); vm.toggleFeature(f, on) },
                                    onRevertFeature = { f -> tick(); vm.revertFeature(f) },
                                    onApplyAnimationPreset = { p -> tick(); vm.applyAnimationPreset(p) },
                                    onApplyClockStudio = { c -> tick(); vm.applyClockStudio(c) },
                                    onRestoreClockStudio = { tick(); vm.restoreClockStudio() }
                                )
                                NavTab.INSPECTOR -> InspectorScreen(
                                    profile = state.profile,
                                    superXFeatures = state.features.filter {
                                        it.definition.key.startsWith("superx_notification_")
                                    },
                                    onRefresh = { tick(); vm.refreshShizukuAndProbe() }
                                )
                                NavTab.VAULT -> VaultScreen(
                                    items = state.vaultItems,
                                    canWrite = canWrite,
                                    onVerifyNow = { tick(); vm.probeDevice() },
                                    onRevertOne = { item -> tick(); vm.revertBackup(item.entry) },
                                    onRevertAll = { tick(); vm.revertAll() },
                                    onExportRedactedReport = {
                                        tick()
                                        val share = Intent.createChooser(
                                            vm.buildShareReportIntent(),
                                            "Share Redacted OriginToggle Report"
                                        )
                                        context.startActivity(share)
                                    }
                                )
                                NavTab.STYLES -> StylesScreen(
                                    prefs = state.prefs,
                                    onSelectStyle = { tick(); vm.setUiStyle(it) },
                                    onSelectThemeMode = { tick(); vm.setThemeMode(it) },
                                    onToggleAmoled = { tick(); vm.setAmoledBlack(it) },
                                    onToggleHaptics = { tick(); vm.setHapticsEnabled(it) }
                                )
                            }
                        }
                    }
                }

                // Dismissible theme-matched top toast pill (auto-hides, never blocks cards!)
                AnimatedVisibility(
                    visible = state.activeToast != null,
                    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(180)),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 8.dp)
                ) {
                    state.activeToast?.let { toast ->
                        FloatingToastPill(
                            text = toast.text,
                            isError = toast.isError,
                            onDismiss = { vm.dismissToast() }
                        )
                    }
                }
            }
        }
    }
}
