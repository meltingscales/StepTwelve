package app.steptwelve

import android.Manifest
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.steptwelve.ui.MainViewModel
import app.steptwelve.ui.cleantime.CleanTimeScreen
import app.steptwelve.ui.common.NoteEditorSheet
import app.steptwelve.ui.common.ScheduleSheet
import app.steptwelve.ui.contact.ContactDetailScreen
import app.steptwelve.ui.hasPermission
import app.steptwelve.ui.home.HomeScreen
import app.steptwelve.ui.inventory.InventoryScreen
import app.steptwelve.ui.onboarding.OnboardingScreen
import app.steptwelve.ui.lock.LockScreen
import app.steptwelve.ui.refreshPermissions
import app.steptwelve.ui.settings.SettingsScreen
import app.steptwelve.ui.tags.TagsScreen
import app.steptwelve.ui.theme.StepTwelveTheme
import app.steptwelve.ui.timelog.TimelogScreen

/** FragmentActivity because BiometricPrompt needs one. */
class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) viewModel.requestOpenContact(intent.getStringExtra(EXTRA_OPEN_CONTACT))
        enableEdgeToEdge()
        setContent {
            StepTwelveTheme {
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val locked by viewModel.locked.collectAsStateWithLifecycle()
                val noteTarget by viewModel.noteTarget.collectAsStateWithLifecycle()
                val scheduleTarget by viewModel.scheduleTarget.collectAsStateWithLifecycle()

                // FLAG_SECURE blocks screenshots and blanks the recent-apps preview.
                val secure = settings?.screenPrivacy == true || settings?.appLock == true && locked
                LaunchedEffect(secure) {
                    if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }

                // Decided once per launch, so granting contacts mid-walkthrough doesn't end it early.
                // Existing installs that already granted contacts access skip the walkthrough.
                var onboarding by rememberSaveable { mutableStateOf<Boolean?>(null) }
                LaunchedEffect(settings != null) {
                    val s = settings ?: return@LaunchedEffect
                    if (onboarding == null) {
                        onboarding = !s.onboardingDone && !hasPermission(Manifest.permission.READ_CONTACTS)
                        if (!s.onboardingDone && onboarding == false) {
                            viewModel.updateSettings(this@MainActivity) { it.copy(onboardingDone = true) }
                        }
                    }
                }

                when {
                    settings == null || onboarding == null -> Unit
                    onboarding == true -> OnboardingScreen(
                        viewModel = viewModel,
                        onDone = {
                            onboarding = false
                            viewModel.updateSettings(this@MainActivity) { it.copy(onboardingDone = true) }
                        },
                    )
                    settings!!.appLock && locked -> LockScreen(
                        appName = if (settings!!.discreetIcon) "Circle Back" else "StepTwelve",
                        onUnlocked = viewModel::unlock,
                    )
                    else -> {
                        AppNavigation(viewModel, discreet = settings!!.discreetIcon)
                        noteTarget?.let { target ->
                            NoteEditorSheet(
                                target = target,
                                onDismiss = viewModel::dismissNote,
                                onSave = viewModel::saveNote,
                                onDelete = viewModel::deleteNote,
                            )
                        }
                        scheduleTarget?.let { target ->
                            ScheduleSheet(
                                target = target,
                                calendarTitle = MainViewModel.calendarTitle(target.contact),
                                onDismiss = viewModel::dismissSchedule,
                                onSave = { call, addToCalendar -> viewModel.saveSchedule(this@MainActivity, call, addToCalendar) },
                                onDelete = viewModel::deleteSchedule,
                                onText = { at -> viewModel.textToSchedule(this@MainActivity, target.contact, at) },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(EXTRA_OPEN_CONTACT)?.let(viewModel::requestOpenContact)
    }

    override fun onStart() {
        super.onStart()
        viewModel.onForeground()
    }

    override fun onResume() {
        super.onResume()
        // The user may grant or revoke access in system settings while we're away.
        viewModel.refreshPermissions(this)
        viewModel.checkPendingCall()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onBackground(this)
    }

    companion object {
        /** Lookup key of a contact to open, set by reminder notifications. */
        const val EXTRA_OPEN_CONTACT = "open_contact"
    }
}

/** [discreetName] set: with the discreet icon on, the tab shows no label and screen readers hear this name. */
private enum class Tab(val route: String, val label: String, val icon: ImageVector, val discreetName: String? = null) {
    HOME("home", "Contacts", Icons.Filled.People),
    TIMELOG("timelog", "Timelog", Icons.AutoMirrored.Filled.List),
    CLEAN_TIME("clean_time", "Clean time", Icons.Filled.SelfImprovement, discreetName = "Counter"),
    INVENTORY("inventory", "Inventory", Icons.Filled.NightsStay, discreetName = "Review"),
    SETTINGS("settings", "Settings", Icons.Filled.Settings),
}

@androidx.compose.runtime.Composable
private fun AppNavigation(viewModel: MainViewModel, discreet: Boolean) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBar = Tab.entries.any { it.route == route }
    val openContact by viewModel.openContact.collectAsStateWithLifecycle()
    LaunchedEffect(openContact) {
        val key = openContact ?: return@LaunchedEffect
        navController.navigate("contact/${android.net.Uri.encode(key)}") { launchSingleTop = true }
        viewModel.contactOpened()
    }

    Scaffold(
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        val hideLabel = discreet && tab.discreetName != null
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = if (hideLabel) tab.discreetName else null) },
                            label = if (hideLabel) null else ({ Text(tab.label) }),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            NavHost(navController = navController, startDestination = Tab.HOME.route) {
                composable(Tab.HOME.route) {
                    HomeScreen(
                        viewModel = viewModel,
                        onOpenContact = { key -> navController.navigate("contact/${android.net.Uri.encode(key)}") },
                        onOpenTags = { navController.navigate("tags") },
                    )
                }
                composable(Tab.TIMELOG.route) { TimelogScreen(viewModel) }
                composable(Tab.CLEAN_TIME.route) { CleanTimeScreen(viewModel) }
                composable(Tab.INVENTORY.route) { InventoryScreen(viewModel) }
                composable(Tab.SETTINGS.route) {
                    SettingsScreen(viewModel, onOpenTags = { navController.navigate("tags") })
                }
                composable("contact/{lookupKey}") { entry ->
                    ContactDetailScreen(
                        lookupKey = entry.arguments?.getString("lookupKey").orEmpty(),
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable("tags") { TagsScreen(onBack = { navController.popBackStack() }) }
            }
        }
    }
}
