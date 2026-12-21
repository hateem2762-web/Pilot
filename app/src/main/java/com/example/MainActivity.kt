package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.cloud.signOutGoogle
import com.example.core.configureAppCheck
import com.example.ui.PilotViewModel
import com.example.ui.components.InAppSkydiveBubble
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.PilotTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import java.util.Locale

private object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: PilotViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()

            LocalizedAppContainer(languageCode = prefs.language) {
                PilotTheme(themeMode = prefs.themeMode) {
                    AuthGatedPilotRoot(
                        viewModel = viewModel,
                        hostActivity = this@MainActivity
                    )
                }
            }
        }
    }
}

/**
 * Applies Turkish (tr) or English (en) locale dynamically at runtime so switching
 * languages inside Settings updates all stringResource() calls immediately.
 */
@Composable
private fun LocalizedAppContainer(
    languageCode: String,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val locale = remember(languageCode) {
        if (languageCode.startsWith("en")) Locale.ENGLISH else Locale("tr", "TR")
    }
    val localizedContext: Context = remember(languageCode, baseContext, baseConfig) {
        val config = Configuration(baseConfig).apply { setLocale(locale) }
        val resContext = baseContext.createConfigurationContext(config)
        // Wrap baseContext so ContextWrapper chain keeps the host Activity intact for
        // CredentialManager, startActivity(), and system services.
        object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = resContext.resources
            override fun getAssets(): AssetManager = resContext.assets
        }
    }
    val localizedConfig = remember(languageCode, baseConfig) {
        Configuration(baseConfig).apply { setLocale(locale) }
    }
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig
    ) {
        content()
    }
}

@Composable
private fun AuthGatedPilotRoot(
    viewModel: PilotViewModel,
    hostActivity: Activity
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(
            hostActivity = hostActivity,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            PilotAppRoot(
                viewModel = viewModel,
                userEmail = currentUser?.email
            )
        }
    }
}

@Composable
private fun PilotAppRoot(
    viewModel: PilotViewModel,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val overlayState by viewModel.overlayState.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val macros by viewModel.macros.collectAsStateWithLifecycle()
    val safetyLogs by viewModel.safetyLogs.collectAsStateWithLifecycle()
    val appProfiles by viewModel.appProfiles.collectAsStateWithLifecycle()
    val contextMemory by viewModel.contextMemory.collectAsStateWithLifecycle()

    if (!prefs.onboardingComplete) {
        OnboardingScreen(
            isAccessibilityConnected = overlayState.isAccessibilityConnected,
            onFinish = { viewModel.completeOnboarding() }
        )
        return
    }

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.HOME

    val destinations = listOf(
        NavDestination(Routes.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
        NavDestination(Routes.HISTORY, R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History),
        NavDestination(Routes.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(Routes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) }
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                prefs = prefs,
                                overlayState = overlayState,
                                macros = macros,
                                recentTasks = tasks,
                                onStartVoice = { viewModel.startVoiceListening() },
                                onSubmitCommand = { viewModel.submitCommand(it) },
                                onStop = { viewModel.stopAutomation() },
                                onResume = { viewModel.resumeAutomation() },
                                onCancelResume = { viewModel.cancelAll() },
                                onApproveConfirmation = { viewModel.respondConfirmation(it, true) },
                                onRejectConfirmation = { viewModel.respondConfirmation(it, false) },
                                onToggleMode = { viewModel.toggleWorkMode() },
                                onToggleSystemOverlay = { viewModel.toggleSystemOverlayService() },
                                onOpenHistory = { navController.navigate(Routes.HISTORY) }
                            )
                        }
                        composable(Routes.HISTORY) {
                            HistoryScreen(
                                tasks = tasks,
                                onRerun = { cmd ->
                                    viewModel.submitCommand(cmd)
                                    navController.navigate(Routes.HOME)
                                },
                                onDelete = { viewModel.deleteTask(it) }
                            )
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                prefs = prefs,
                                macros = macros,
                                safetyLogs = safetyLogs,
                                appProfiles = appProfiles,
                                contextMemory = contextMemory,
                                onSetWorkMode = { viewModel.setWorkMode(it) },
                                onSetWakeWord = { viewModel.setWakeWord(it) },
                                onToggleWakeListening = { viewModel.toggleWakeWordListening(it) },
                                onSetConfirmationLevel = { viewModel.setConfirmationLevel(it) },
                                onSetLanguage = { viewModel.setLanguage(it) },
                                onSetVoiceOutput = { viewModel.setVoiceOutputEnabled(it) },
                                onSetVisualFeedback = { viewModel.setVisualFeedbackEnabled(it) },
                                onSetCursorColor = { viewModel.setCursorColor(it) },
                                onSetCursorSize = { viewModel.setCursorSize(it) },
                                onSetAnimationSpeed = { viewModel.setAnimationSpeed(it) },
                                onSetLogging = { viewModel.setLoggingEnabled(it) },
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetScreenReaderMode = { viewModel.setScreenReaderMode(it) },
                                onSetBatterySaver = { viewModel.setBatterySaverEnabled(it) },
                                onSetCarVoiceOnly = { viewModel.setCarVoiceOnlyMode(it) },
                                onToggleTrustedApp = { viewModel.toggleTrustedApp(it) },
                                onAddMacro = { n, t, c -> viewModel.addMacro(n, t, c) },
                                onDeleteMacro = { viewModel.deleteMacro(it) },
                                onClearLogs = { viewModel.clearSafetyLogs() },
                                onAddMemory = { k, v, cat -> viewModel.addContextMemory(k, v, cat) },
                                onDeleteMemory = { viewModel.deleteContextMemory(it) },
                                userEmail = userEmail,
                                onSignOut = { signOutGoogle(credentialManager, scope) }
                            )
                        }
                    }
                }

                // Persistent interactive Skydive bubble inside app
                InAppSkydiveBubble(
                    overlayState = overlayState,
                    onToggleExpand = { viewModel.toggleBubbleExpanded() },
                    onStop = { viewModel.stopAutomation() },
                    onToggleMode = { viewModel.toggleWorkMode() },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 16.dp)
                )
            }
        }
    }
}
