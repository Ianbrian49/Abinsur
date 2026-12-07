package com.example

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.service.quicksettings.TileService
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.calendar.CalendarDateFormatter
import com.example.calendar.CalendarIntentHelper
import com.example.data.TileTapAction
import com.example.tile.CalendarTileService
import com.example.ui.TileCalViewModel
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.TileStudioScreen
import com.example.ui.theme.TileCalTheme
import java.util.Calendar
import kotlinx.coroutines.launch

private enum class TileCalDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CALENDAR(
        route = CalendarIntentHelper.TAB_CALENDAR,
        labelRes = R.string.nav_calendar,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
    ),
    TILE_STUDIO(
        route = CalendarIntentHelper.TAB_TILE_STUDIO,
        labelRes = R.string.nav_tile_studio,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
    ),
}

class MainActivity : ComponentActivity() {

    private var requestedStartRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestedStartRoute = resolveRouteFromIntent(intent)

        setContent {
            TileCalTheme {
                TileCalApp(
                    requestedRoute = requestedStartRoute,
                    onConsumeRequestedRoute = { requestedStartRoute = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedStartRoute = resolveRouteFromIntent(intent)
    }

    private fun resolveRouteFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        if (intent.action == TileService.ACTION_QS_TILE_PREFERENCES) {
            return TileCalDestination.TILE_STUDIO.route
        }
        return when (intent.getStringExtra(CalendarIntentHelper.EXTRA_OPEN_TAB)) {
            CalendarIntentHelper.TAB_TILE_STUDIO -> TileCalDestination.TILE_STUDIO.route
            CalendarIntentHelper.TAB_CALENDAR -> TileCalDestination.CALENDAR.route
            else -> null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TileCalApp(
    requestedRoute: String?,
    onConsumeRequestedRoute: () -> Unit,
    viewModel: TileCalViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showPreviewPopupDialog by remember { mutableStateOf(false) }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshDeviceEnvironment()
        CalendarTileService.requestRefresh(context)
        coroutineScope.launch {
            snackbarHostState.showSnackbar(
                if (granted) {
                    "Calendar connected. Events now appear in TileCal."
                } else {
                    "Calendar permission declined. You can still launch your calendar app anytime."
                },
            )
        }
    }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshDeviceEnvironment()
        CalendarTileService.requestRefresh(context)
        onPauseOrDispose {}
    }

    LaunchedEffect(requestedRoute) {
        if (requestedRoute != null) {
            navController.navigate(requestedRoute) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            onConsumeRequestedRoute()
        }
    }

    val openDefaultCalendarApp: () -> Unit = {
        if (CalendarIntentHelper.hasExternalCalendarApp(context)) {
            runCatching {
                context.startActivity(CalendarIntentHelper.createDefaultCalendarIntent(context))
            }.onFailure {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.no_calendar_app_found))
                }
            }
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.no_calendar_app_found))
            }
        }
    }

    val createNewCalendarEvent: () -> Unit = {
        val intent = CalendarIntentHelper.createNewEventIntent(viewModel.selectedDayStartMillis())
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.no_calendar_app_found))
            }
        }
    }

    val requestAddTileToQuickSettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val statusBarManager = context.getSystemService(StatusBarManager::class.java)
            val label = CalendarDateFormatter.formatTileLabel(
                Calendar.getInstance(),
                uiState.settings.labelFormat,
            )
            if (statusBarManager != null) {
                statusBarManager.requestAddTileService(
                    ComponentName(context, CalendarTileService::class.java),
                    label,
                    Icon.createWithResource(context, R.drawable.ic_tile_calendar),
                    context.mainExecutor,
                ) { resultCode ->
                    val message = when (resultCode) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                            context.getString(R.string.tile_added_success)
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                            context.getString(R.string.tile_already_added)
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED ->
                            context.getString(R.string.tile_add_declined)
                        else -> context.getString(R.string.tile_add_unavailable)
                    }
                    coroutineScope.launch { snackbarHostState.showSnackbar(message) }
                }
            } else {
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.tile_add_unavailable))
                }
            }
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.tile_add_unavailable))
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: TileCalDestination.CALENDAR.route

    val navigateTo: (TileCalDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        TileCalDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(text = stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        TileCalDestination.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(text = stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("rail_nav_${dest.route}"),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = TileCalDestination.CALENDAR.route,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(TileCalDestination.CALENDAR.route) {
                        CalendarScreen(
                            uiState = uiState,
                            onPreviousMonth = { viewModel.changeMonth(-1) },
                            onNextMonth = { viewModel.changeMonth(1) },
                            onJumpToToday = { viewModel.jumpToToday() },
                            onSelectDay = { cell -> viewModel.selectDay(cell) },
                            onOpenSystemCalendar = openDefaultCalendarApp,
                            onCreateNewEvent = createNewCalendarEvent,
                            onRequestCalendarPermission = {
                                calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                            },
                            onOpenTileStudio = { navigateTo(TileCalDestination.TILE_STUDIO) },
                        )
                    }

                    composable(TileCalDestination.TILE_STUDIO.route) {
                        TileStudioScreen(
                            uiState = uiState,
                            onRequestAddTile = requestAddTileToQuickSettings,
                            onSyncTileNow = {
                                CalendarTileService.requestRefresh(context)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar("Quick Settings tile synced to today's date.")
                                }
                            },
                            onPreviewTileClick = {
                                when (uiState.settings.tapAction) {
                                    TileTapAction.OPEN_DEFAULT_CALENDAR -> openDefaultCalendarApp()
                                    TileTapAction.OPEN_TILECAL -> navigateTo(TileCalDestination.CALENDAR)
                                    TileTapAction.SHOW_QUICK_DIALOG -> showPreviewPopupDialog = true
                                }
                            },
                            onSelectLabelFormat = viewModel::updateLabelFormat,
                            onSelectSubtitleMode = viewModel::updateSubtitleMode,
                            onSelectIconStyle = viewModel::updateIconStyle,
                            onSelectTapAction = viewModel::updateTapAction,
                            onSelectVisualState = viewModel::updateVisualState,
                            onSelectWeekStart = viewModel::updateWeekStartDay,
                            onRequestCalendarPermission = {
                                calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showPreviewPopupDialog) {
        val meta = uiState.todayMeta
        AlertDialog(
            onDismissRequest = { showPreviewPopupDialog = false },
            title = { Text("${meta.monthFull} ${meta.dayOfMonth}, ${meta.year}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = meta.weekdayFull, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Week ${meta.weekOfYear}  •  Day ${meta.dayOfYear} of ${meta.daysInYear}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = "ISO Date: ${meta.isoDate}",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPreviewPopupDialog = false
                        openDefaultCalendarApp()
                    },
                ) {
                    Text(stringResource(R.string.action_open_system_calendar))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPreviewPopupDialog = false }) {
                    Text("Close")
                }
            },
        )
    }
}
