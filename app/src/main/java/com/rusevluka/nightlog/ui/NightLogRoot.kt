package com.rusevluka.nightlog.ui

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rusevluka.nightlog.ui.components.SleepEditorSheet
import com.rusevluka.nightlog.ui.screens.HistoryScreen
import com.rusevluka.nightlog.ui.screens.HomeScreen
import com.rusevluka.nightlog.ui.screens.StatsScreen
import com.rusevluka.nightlog.ui.theme.DeepIndigoContainer
import com.rusevluka.nightlog.ui.theme.NightBackground
import com.rusevluka.nightlog.ui.theme.NightSurface
import com.rusevluka.nightlog.ui.theme.StarlightPeriwinkle
import com.rusevluka.nightlog.ui.theme.TextMuted

private enum class NightLogTab(
    val label: String,
    val icon: ImageVector
) {
    HOME("Sleep", Icons.Rounded.Bedtime),
    HISTORY("Log", Icons.Rounded.History),
    STATS("Stats", Icons.Rounded.Insights)
}

@Composable
fun NightLogRoot(
    viewModel: SleepViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var currentTab by rememberSaveable { mutableStateOf(NightLogTab.HOME) }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        containerColor = NightBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (currentTab == NightLogTab.HISTORY) {
                FloatingActionButton(
                    onClick = { viewModel.openManualEntry() },
                    containerColor = StarlightPeriwinkle,
                    contentColor = NightBackground
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Log sleep manually"
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = NightSurface
            ) {
                NightLogTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StarlightPeriwinkle,
                            selectedTextColor = StarlightPeriwinkle,
                            indicatorColor = DeepIndigoContainer,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                NightLogTab.HOME -> HomeScreen(
                    uiState = uiState,
                    onStartSleep = viewModel::startSleepTimer,
                    onWakeUp = viewModel::requestWakeUpCheckIn,
                    onCancelSleep = viewModel::cancelActiveSleep,
                    onManualLog = viewModel::openManualEntry,
                    onEditSession = viewModel::openEditSession
                )

                NightLogTab.HISTORY -> HistoryScreen(
                    uiState = uiState,
                    onSelectFilter = viewModel::setHistoryFilter,
                    onEditSession = viewModel::openEditSession,
                    onAddManual = viewModel::openManualEntry,
                    onExportCsv = {
                        val csv = viewModel.buildCsvExport()
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_SUBJECT, "NightLog Sleep History")
                            putExtra(Intent.EXTRA_TEXT, csv)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Export NightLog CSV"))
                    }
                )

                NightLogTab.STATS -> StatsScreen(
                    uiState = uiState,
                    onSelectRange = viewModel::setStatsRange,
                    onUpdateGoal = viewModel::updateSleepGoal
                )
            }
        }
    }

    uiState.editorMode?.let { mode ->
        SleepEditorSheet(
            mode = mode,
            onDismiss = viewModel::dismissEditor,
            onSave = viewModel::saveFromEditor,
            onDelete = if (mode is SleepEditorMode.EditingExisting) {
                { id -> viewModel.deleteSession(id) }
            } else {
                null
            }
        )
    }
}
