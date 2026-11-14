package com.example.intapp

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.example.intapp.data.local.AppDatabase
import com.example.intapp.data.remote.RetrofitClient
import com.example.intapp.data.repository.*
import com.example.intapp.navigation.NavKey
import com.example.intapp.notifications.cancelChatAnnouncementNotifications
import com.example.intapp.notifications.scheduleChatAnnouncementNotifications
import com.example.intapp.ui.academics.AcademicCatalogueScreen
import com.example.intapp.ui.academics.AcademicCatalogueViewModel
import com.example.intapp.ui.announcements.AnnouncementsScreen
import com.example.intapp.ui.announcements.AnnouncementsViewModel
import com.example.intapp.ui.auth.*
import com.example.intapp.ui.components.AppBottomNavigation
import com.example.intapp.ui.components.AppChromeState
import com.example.intapp.ui.components.LocalAppChromeState
import com.example.intapp.ui.dashboard.DashboardScreen
import com.example.intapp.ui.dashboard.DashboardViewModel
import com.example.intapp.ui.features.GroupChatScreen
import com.example.intapp.ui.features.InternshipsScreen
import com.example.intapp.ui.features.MaterialsScreen
import com.example.intapp.ui.features.StudentsScreen
import com.example.intapp.ui.management.*
import com.example.intapp.ui.profile.ProfileScreen
import com.example.intapp.ui.settings.SettingsScreen
import com.example.intapp.ui.theme.INTAppTheme
import com.example.intapp.ui.timetable.TimetableScreen
import com.example.intapp.ui.timetable.TimetableViewModel
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        RetrofitClient.initialize(applicationContext)
        val database = AppDatabase.getInstance(applicationContext)
        val authViewModel = AuthViewModel(AuthRepository(database.userDao()))
        val managementRepository = ManagementRepository()
        val timetableViewModel = TimetableViewModel(TimetableRepository(database.timetableDao()), managementRepository)
        val announcementsViewModel = AnnouncementsViewModel(AnnouncementRepository(database.announcementDao()))
        val managementViewModel = ManagementViewModel(managementRepository)
        val academicViewModel = AcademicCatalogueViewModel(managementRepository)
        val dashboardViewModel = DashboardViewModel(DashboardRepository())
        val userPreferencesRepository = UserPreferencesRepository(applicationContext)

        setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides this@MainActivity) {
            val themeMode by userPreferencesRepository.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val language by userPreferencesRepository.language.collectAsState(initial = Language.EN)
            val authState by authViewModel.uiState.collectAsState()
            val currentUser by authViewModel.currentUser.collectAsState()
            val coroutineScope = rememberCoroutineScope()
            val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

            LaunchedEffect(Unit) { authViewModel.restoreSession() }
            LaunchedEffect(currentUser?.id) {
                if (currentUser != null) {
                    scheduleChatAnnouncementNotifications(applicationContext)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    cancelChatAnnouncementNotifications(applicationContext)
                }
            }

            LocalizedApp(language = language) {
                INTAppTheme(themeMode = themeMode) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        val backStack = remember { mutableStateListOf<NavKey>(NavKey.Login) }
                        val currentRoute = backStack.lastOrNull() ?: NavKey.Login
                        val onThemeSelected: (ThemeMode) -> Unit = { mode -> coroutineScope.launch { userPreferencesRepository.setThemeMode(mode) } }
                        val onLanguageSelected: (Language) -> Unit = { selected -> coroutineScope.launch { userPreferencesRepository.setLanguage(selected) } }
                        val goBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
                        val navigate: (NavKey) -> Unit = { key ->
                            when (key) {
                                NavKey.Login, NavKey.Signup, NavKey.Welcome -> Unit
                                NavKey.Exams -> { backStack.clear(); backStack.add(NavKey.Dashboard); backStack.add(NavKey.Materials) }
                                NavKey.Management -> if (currentUser?.role?.lowercase() in listOf("admin", "staff")) {
                                    backStack.clear(); backStack.add(NavKey.Dashboard); backStack.add(key)
                                }
                                NavKey.Dashboard -> { backStack.clear(); backStack.add(NavKey.Dashboard) }
                                else -> if (currentUser != null) {
                                    backStack.clear(); backStack.add(NavKey.Dashboard); backStack.add(key)
                                }
                            }
                        }
                        val logout: () -> Unit = {
                            authViewModel.logout { backStack.clear(); backStack.add(NavKey.Login) }
                        }

                        LaunchedEffect(authState) {
                            if (authState is AuthUiState.SessionRestored) {
                                val restored = (authState as AuthUiState.SessionRestored).user
                                if (restored != null) {
                                    backStack.clear(); backStack.add(NavKey.Dashboard)
                                } else if (backStack.lastOrNull() != NavKey.Login) {
                                    backStack.clear(); backStack.add(NavKey.Login)
                                }
                            }
                        }
                        LaunchedEffect(currentUser?.role) {
                            if (backStack.lastOrNull() == NavKey.Management && currentUser?.role?.lowercase() !in listOf("admin", "staff")) {
                                backStack.clear(); backStack.add(NavKey.Dashboard)
                            }
                        }

                        val isAuthRoute = currentRoute == NavKey.Login || currentRoute == NavKey.Signup || currentRoute == NavKey.Welcome
                        val chromeUser = currentUser?.takeIf {
                            !isAuthRoute && it.isVerified && it.status == "verified"
                        }
                        val chrome = chromeUser?.let { AppChromeState(it, navigate, logout) }
                        CompositionLocalProvider(LocalAppChromeState provides chrome) {
                            Column(Modifier.fillMaxSize()) {
                                NavDisplay(
                                    backStack = backStack,
                                    onBack = goBack,
                                    modifier = Modifier.weight(1f)
                                ) { key ->
                                    NavEntry(key) {
                                        when (key) {
                                            NavKey.Login -> LoginScreen(
                                                onLoginSuccess = {
                                                    backStack.clear(); backStack.add(NavKey.Welcome)
                                                },
                                                onNavigateToSignup = { authViewModel.resetState(); backStack.add(NavKey.Signup) },
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected,
                                                viewModel = authViewModel
                                            )
                                            NavKey.Signup -> SignupScreen(
                                                onNavigateToLogin = { goBack() },
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected,
                                                viewModel = authViewModel
                                            )
                                            NavKey.Welcome -> WelcomeScreen(
                                                user = (authState as? AuthUiState.Success)?.user ?: currentUser,
                                                onContinue = { backStack.clear(); backStack.add(NavKey.Dashboard) }
                                            )
                                            NavKey.Dashboard -> DashboardScreen(
                                                onLogout = logout,
                                                onNavigateToTimetable = { navigate(NavKey.Timetable) },
                                                onNavigateToExams = { navigate(NavKey.Exams) },
                                                onNavigateToStudents = { navigate(NavKey.Students) },
                                                onNavigateToInternships = { navigate(NavKey.Internships) },
                                                onNavigateToAcademics = { navigate(NavKey.Academics) },
                                                onNavigateToAnnouncements = { navigate(NavKey.Announcements) },
                                                onNavigateToManagement = { navigate(NavKey.Management) },
                                                onNavigateToProfile = { navigate(NavKey.Profile) },
                                                onNavigateToSettings = { navigate(NavKey.Settings) },
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected,
                                                authViewModel = authViewModel,
                                                dashboardViewModel = dashboardViewModel
                                            )
                                            NavKey.Timetable -> TimetableScreen(
                                                onBack = goBack,
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected,
                                                userRole = currentUser?.role,
                                                assignedClassName = currentUser?.className,
                                                viewModel = timetableViewModel
                                            )
                                            NavKey.Announcements -> AnnouncementsScreen(
                                                onBack = goBack,
                                                userRole = currentUser?.role,
                                                userName = currentUser?.name,
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected,
                                                viewModel = announcementsViewModel
                                            )
                                            NavKey.Management -> ManagementDashboardScreen(
                                                onBack = goBack,
                                                userRole = currentUser?.role,
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected,
                                                viewModel = managementViewModel
                                            )
                                            NavKey.Exams -> ExamsScreen(
                                                onBack = goBack,
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected,
                                                viewModel = managementViewModel
                                            )
                                            NavKey.Materials -> MaterialsScreen(
                                                onBack = goBack,
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected
                                            )
                                            NavKey.Students -> StudentsScreen(
                                                onBack = goBack,
                                                onOpenGroupChat = { navigate(NavKey.GroupChat) },
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected
                                            )
                                            NavKey.GroupChat -> GroupChatScreen(
                                                onBack = goBack,
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected
                                            )
                                            NavKey.Internships -> InternshipsScreen(
                                                onBack = goBack,
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected
                                            )
                                            NavKey.Academics -> AcademicCatalogueScreen(
                                                onBack = goBack,
                                                assignedClass = currentUser?.className,
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected,
                                                viewModel = academicViewModel
                                            )
                                            NavKey.Profile -> ProfileScreen(
                                                onBack = goBack,
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected,
                                                viewModel = authViewModel
                                            )
                                            NavKey.Settings -> SettingsScreen(
                                                onBack = goBack,
                                                currentTheme = themeMode,
                                                currentLanguage = language,
                                                onThemeSelected = onThemeSelected,
                                                onLanguageSelected = onLanguageSelected
                                            )
                                        }
                                    }
                                }
                                if (chrome != null && currentRoute != NavKey.Welcome) {
                                    AppBottomNavigation(currentRoute, navigate)
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
fun LocalizedApp(language: Language, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val localizedContext = remember(language, context, configuration) {
        val locale = Locale.forLanguageTag(language.code)
        Locale.setDefault(locale)
        val config = Configuration(configuration)
        config.setLocale(locale)
        LocalizedActivityContext(context, context.createConfigurationContext(config).resources)
    }
    CompositionLocalProvider(LocalContext provides localizedContext) { content() }
}

private class LocalizedActivityContext(
    base: Context,
    private val localizedResources: Resources
) : ContextWrapper(base) {
    override fun getResources(): Resources = localizedResources
}
