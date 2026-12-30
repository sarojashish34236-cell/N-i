package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.model.AppTab
import com.example.data.model.CoreState
import com.example.ui.screens.BriefingsScreen
import com.example.ui.screens.CommandDeckScreen
import com.example.ui.screens.SystemsScreen
import com.example.ui.theme.jarvisColors
import kotlinx.coroutines.launch

@Composable
fun JarvisApp(
    viewModel: JarvisViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceListening()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.mic_permission_needed)
                )
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachImage(uri)
        }
    }

    LaunchedEffect(state.statusNotice) {
        val notice = state.statusNotice
        if (!notice.isNullOrBlank()) {
            snackbarHostState.showSnackbar(notice)
            viewModel.clearNotice()
        }
    }

    BackHandler(enabled = state.selectedTab != AppTab.COMMAND) {
        viewModel.navigateBackToCommand()
    }

    val handleCoreTap: () -> Unit = {
        when (state.coreState) {
            CoreState.LISTENING -> viewModel.stopVoiceListening()
            CoreState.SPEAKING -> viewModel.stopSpeaking()
            CoreState.THINKING -> { /* Let current response complete */ }
            CoreState.IDLE -> {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    viewModel.startVoiceListening()
                } else {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    val handleAttachImage: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val handleCopied: () -> Unit = {
        scope.launch {
            snackbarHostState.showSnackbar("Copied to clipboard")
        }
    }

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceContainerLowest,
            MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        )
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    JarvisBottomBar(
                        selectedTab = state.selectedTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    JarvisNavRail(
                        selectedTab = state.selectedTab,
                        onSelectTab = viewModel::selectTab
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(
                        targetState = state.selectedTab,
                        label = "tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            AppTab.COMMAND -> CommandDeckScreen(
                                state = state,
                                onInputChange = viewModel::updateInputText,
                                onSendCommand = { viewModel.submitCommand() },
                                onRunProtocol = viewModel::runProtocol,
                                onCoreTap = handleCoreTap,
                                onAttachImage = handleAttachImage,
                                onRemoveImage = viewModel::clearAttachedImage,
                                onSpeakText = viewModel::speakText,
                                onStopSpeaking = viewModel::stopSpeaking,
                                onCopiedFeedback = handleCopied
                            )

                            AppTab.BRIEFINGS -> BriefingsScreen(
                                state = state,
                                onSelectCategory = viewModel::selectBriefingCategory,
                                onGenerateBriefing = viewModel::generateBriefing,
                                onDeleteBriefing = viewModel::deleteBriefing,
                                onClearMessages = viewModel::clearMessages,
                                onSpeakText = viewModel::speakText,
                                onCopiedFeedback = handleCopied
                            )

                            AppTab.SYSTEMS -> SystemsScreen(
                                state = state,
                                onRefreshTelemetry = viewModel::refreshTelemetry,
                                onUpdateOperatorName = viewModel::updateOperatorName,
                                onToggleTts = viewModel::updateTtsEnabled,
                                onSpeechRateChange = viewModel::updateSpeechRate,
                                onSpeechPitchChange = viewModel::updateSpeechPitch,
                                onTestVoice = viewModel::testVoice
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JarvisBottomBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp
    ) {
        AppTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.jarvisColors.mutedText,
                    unselectedTextColor = MaterialTheme.jarvisColors.mutedText
                ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun JarvisNavRail(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.width(80.dp)
    ) {
        Spacer(modifier = Modifier.weight(1f))
        AppTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = tabIcon(tab, selected),
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.jarvisColors.mutedText,
                    unselectedTextColor = MaterialTheme.jarvisColors.mutedText
                ),
                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.COMMAND -> if (selected) Icons.Rounded.Radar else Icons.Outlined.Radar
    AppTab.BRIEFINGS -> if (selected) Icons.Rounded.DashboardCustomize else Icons.Outlined.DashboardCustomize
    AppTab.SYSTEMS -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
}
