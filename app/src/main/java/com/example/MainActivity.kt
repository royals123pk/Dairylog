package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.JournalDateUtils
import com.example.data.JournalRepository
import com.example.data.MoodType
import com.example.ui.JournalViewModel
import com.example.ui.UiState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.EntryDetailScreen
import com.example.ui.screens.EntryEditorScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.theme.DaybookTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_JOURNAL = "journal"
const val ROUTE_CALENDAR = "calendar"
const val ROUTE_INSIGHTS = "insights"
const val ROUTE_DETAIL = "detail/{entryId}"
const val ROUTE_EDITOR = "editor?entryId={entryId}&date={date}&promptTitle={promptTitle}&promptTag={promptTag}&mood={mood}"

private data class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_LEVEL_TABS = listOf(
    TopLevelTab(
        route = ROUTE_JOURNAL,
        labelRes = R.string.nav_journal,
        selectedIcon = Icons.Rounded.SpaceDashboard,
        unselectedIcon = Icons.Outlined.SpaceDashboard,
        testTag = "nav_tab_journal"
    ),
    TopLevelTab(
        route = ROUTE_CALENDAR,
        labelRes = R.string.nav_calendar,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_tab_calendar"
    ),
    TopLevelTab(
        route = ROUTE_INSIGHTS,
        labelRes = R.string.nav_insights,
        selectedIcon = Icons.Rounded.AutoGraph,
        unselectedIcon = Icons.Outlined.AutoGraph,
        testTag = "nav_tab_insights"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DairyLogRoot()
        }
    }
}

@Composable
private fun DairyLogRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        DaybookTheme {
            AuthScreen(onAuthSuccess = {})
        }
    } else {
        key(user.uid) {
            DairyLogAuthenticatedShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun DairyLogAuthenticatedShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: JournalViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                JournalViewModel(
                    repository = JournalRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val entriesState by viewModel.entriesState.collectAsStateWithLifecycle()
    val filteredEntriesState by viewModel.filteredEntriesState.collectAsStateWithLifecycle()
    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val activePrompt by viewModel.activePrompt.collectAsStateWithLifecycle()
    val calendarSelection by viewModel.calendarSelection.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    val allEntries = (entriesState as? UiState.Success)?.data.orEmpty()

    DaybookTheme(
        fontStyle = profile.fontStyleType(),
        fontScale = profile.fontScaleType()
    ) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        val showTopLevelChrome = currentRoute in setOf(ROUTE_JOURNAL, ROUTE_CALENDAR, ROUTE_INSIGHTS)

        val snackbarHostState = remember { SnackbarHostState() }
        LaunchedEffect(viewModel) {
            viewModel.events.collect { message ->
                snackbarHostState.showSnackbar(message)
            }
        }

        fun navigateToEditor(
            entryId: String? = null,
            dateIso: String = JournalDateUtils.todayIso(),
            promptTitle: String? = null,
            promptTag: String? = null,
            mood: MoodType? = null
        ) {
            val idParam = Uri.encode(entryId.orEmpty())
            val dateParam = Uri.encode(dateIso)
            val titleParam = Uri.encode(promptTitle.orEmpty())
            val tagParam = Uri.encode(promptTag.orEmpty())
            val moodParam = Uri.encode(mood?.name.orEmpty())
            navController.navigate(
                "editor?entryId=$idParam&date=$dateParam&promptTitle=$titleParam&promptTag=$tagParam&mood=$moodParam"
            )
        }

        fun navigateToTab(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail && showTopLevelChrome) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        TOP_LEVEL_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier
                                    .navigationBarsPadding()
                                    .padding(bottom = if (!useNavRail && showTopLevelChrome) 88.dp else 16.dp)
                            )
                        },
                        floatingActionButton = {
                            if (currentRoute == ROUTE_JOURNAL) {
                                ExtendedFloatingActionButton(
                                    onClick = { navigateToEditor() },
                                    shape = RoundedCornerShape(20.dp),
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = stringResource(R.string.fab_new_entry)
                                        )
                                    },
                                    text = { Text(stringResource(R.string.fab_new_entry)) },
                                    modifier = Modifier
                                        .navigationBarsPadding()
                                        .padding(bottom = if (!useNavRail) 78.dp else 8.dp)
                                        .testTag("fab_new_entry")
                                )
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_JOURNAL,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            composable(ROUTE_JOURNAL) {
                                JournalScreen(
                                    entriesState = filteredEntriesState,
                                    allEntries = allEntries,
                                    profile = profile,
                                    stats = stats,
                                    filters = filters,
                                    activePrompt = activePrompt,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onMoodSelect = viewModel::selectMoodFilter,
                                    onToggleFavoritesFilter = viewModel::toggleFavoritesFilter,
                                    onClearFilters = viewModel::clearFilters,
                                    onCyclePrompt = viewModel::cyclePrompt,
                                    onWriteFromPrompt = { prompt ->
                                        navigateToEditor(
                                            promptTitle = prompt.title,
                                            promptTag = prompt.suggestedTag
                                        )
                                    },
                                    onQuickMoodEntry = { mood ->
                                        navigateToEditor(mood = mood)
                                    },
                                    onCreateNewEntry = { navigateToEditor() },
                                    onEntryClick = { entry ->
                                        if (entry.id.isNotBlank()) {
                                            navController.navigate("detail/${Uri.encode(entry.id)}")
                                        }
                                    },
                                    onToggleFavorite = viewModel::toggleFavorite
                                )
                            }

                            composable(ROUTE_CALENDAR) {
                                CalendarScreen(
                                    entriesState = entriesState,
                                    selection = calendarSelection,
                                    onShiftMonth = viewModel::shiftCalendarMonth,
                                    onSelectDay = viewModel::selectCalendarDay,
                                    onWriteForDate = { iso -> navigateToEditor(dateIso = iso) },
                                    onEntryClick = { entry ->
                                        if (entry.id.isNotBlank()) {
                                            navController.navigate("detail/${Uri.encode(entry.id)}")
                                        }
                                    },
                                    onToggleFavorite = viewModel::toggleFavorite
                                )
                            }

                            composable(ROUTE_INSIGHTS) {
                                InsightsScreen(
                                    stats = stats,
                                    profile = profile,
                                    userEmail = userEmail,
                                    onSavePreferences = viewModel::updatePreferences,
                                    onSaveAccountProfile = viewModel::updateAccountProfile,
                                    onUpdateFontSettings = viewModel::updateFontSettings,
                                    onSignOut = {
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    }
                                )
                            }

                            composable(
                                route = ROUTE_DETAIL,
                                arguments = listOf(navArgument("entryId") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val entryId = backStackEntry.arguments?.getString("entryId").orEmpty()
                                val entry = allEntries.firstOrNull { it.id == entryId }
                                EntryDetailScreen(
                                    entry = entry,
                                    onNavigateBack = { navController.popBackStack() },
                                    onEditEntry = { id -> navigateToEditor(entryId = id) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onDeleteEntry = { id ->
                                        viewModel.deleteEntry(id) {
                                            navController.popBackStack()
                                        }
                                    }
                                )
                            }

                            composable(
                                route = ROUTE_EDITOR,
                                arguments = listOf(
                                    navArgument("entryId") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    },
                                    navArgument("date") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    },
                                    navArgument("promptTitle") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    },
                                    navArgument("promptTag") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    },
                                    navArgument("mood") {
                                        type = NavType.StringType
                                        defaultValue = ""
                                    }
                                )
                            ) { backStackEntry ->
                                val entryId = backStackEntry.arguments?.getString("entryId").orEmpty()
                                val dateArg = backStackEntry.arguments?.getString("date").orEmpty()
                                val promptTitleArg = backStackEntry.arguments?.getString("promptTitle").orEmpty()
                                val promptTagArg = backStackEntry.arguments?.getString("promptTag").orEmpty()
                                val moodArg = backStackEntry.arguments?.getString("mood").orEmpty()

                                val existingEntry = remember(entryId, entriesState) {
                                    if (entryId.isNotBlank()) viewModel.findEntryById(entryId) else null
                                }
                                val initialMood = remember(moodArg) {
                                    moodArg.takeIf { it.isNotBlank() }?.let { MoodType.fromKey(it) }
                                }

                                EntryEditorScreen(
                                    existingEntry = existingEntry,
                                    initialDateIso = dateArg.ifBlank { JournalDateUtils.todayIso() },
                                    initialPromptTitle = promptTitleArg.ifBlank { null },
                                    initialPromptTag = promptTagArg.ifBlank { null },
                                    initialMood = initialMood,
                                    dailyGoalWords = profile.dailyGoalWords,
                                    isSaving = isSaving,
                                    onNavigateBack = { navController.popBackStack() },
                                    onSave = { id, title, content, mood, weather, tags, entryDate, favorite, gratitude, onErr ->
                                        viewModel.saveEntry(
                                            existingEntryId = id,
                                            title = title,
                                            content = content,
                                            mood = mood,
                                            weather = weather,
                                            tags = tags,
                                            entryDate = entryDate,
                                            favorite = favorite,
                                            gratitude = gratitude,
                                            onSaved = { navController.popBackStack() },
                                            onError = onErr
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Floating Liquid Glass Navigation Dock on Compact Screens
                    if (!useNavRail && showTopLevelChrome) {
                        LiquidGlassNavigationDock(
                            currentRoute = currentRoute,
                            onSelectTab = ::navigateToTab,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassNavigationDock(
    currentRoute: String?,
    onSelectTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 30.dp,
        prominence = 1.1f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TOP_LEVEL_TABS.forEach { tab ->
                val selected = currentRoute == tab.route
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            } else {
                                Color.Transparent
                            }
                        )
                        .clickable { onSelectTab(tab.route) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag(tab.testTag),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = stringResource(tab.labelRes),
                        tint = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}
