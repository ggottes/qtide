package com.qtide.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.qtide.app.ui.connections.ConnectionsScreen
import com.qtide.app.ui.diagnostics.DiagnosticsScreen
import com.qtide.app.ui.donate.DonateScreen
import com.qtide.app.ui.help.HelpScreen
import com.qtide.app.ui.home.HomeScreen
import com.qtide.app.ui.logs.LogsScreen
import com.qtide.app.ui.onboarding.OnboardingScreen
import com.qtide.app.ui.onboarding.OnboardingUi
import com.qtide.app.ui.onboarding.OnboardingViewModel
import com.qtide.app.ui.onboarding.signInEyebrow
import android.net.Uri
import com.qtide.app.ui.music.AlbumDetailScreen
import com.qtide.app.ui.music.ArtistDetailScreen
import com.qtide.app.ui.music.LibraryScreen
import com.qtide.app.ui.music.NowPlayingScreen
import com.qtide.app.ui.navigation.RootTab
import com.qtide.app.ui.service.AppleDevicesScreen
import com.qtide.app.ui.service.ServiceDetailScreen
import com.qtide.app.ui.services.ServicesScreen
import com.qtide.app.ui.settings.SettingsMusicPage
import com.qtide.app.ui.settings.BackupScreen
import com.qtide.app.ui.settings.SettingsAboutPage
import com.qtide.app.ui.settings.SettingsDataPage
import com.qtide.app.ui.settings.SettingsGeneralPage
import com.qtide.app.ui.settings.SettingsPrivacyPage
import com.qtide.app.ui.settings.SettingsScreen
import com.qtide.app.ui.settings.SettingsServerPage
import com.qtide.app.ui.settings.UpdatesScreen
import com.qtide.app.ui.signin.DeezerWebSignInScreen
import com.qtide.app.ui.signin.QobuzWebSignInScreen
import com.qtide.app.ui.signin.SignInAmazonScreen
import com.qtide.app.ui.signin.SignInAppleScreen
import com.qtide.app.ui.signin.SignInDeezerScreen
import com.qtide.app.ui.signin.SignInQobuzScreen
import com.qtide.app.ui.signin.SignInTidalScreen
import com.qtide.core.model.Service

object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val PLAYER = "player"
    const val ALBUM = "album/{svc}/{title}/{artist}"
    const val ARTIST = "artist/{svc}/{name}"
    const val SERVICES = "services"
    const val CONNECTIONS = "connections"
    const val ONBOARDING = "onboarding"
    const val SETTINGS = "settings"
    const val SETTINGS_GENERAL = "settings/general"
    const val SETTINGS_SERVER = "settings/server"
    const val SETTINGS_DATA = "settings/data"
    const val SETTINGS_ABOUT = "settings/about"
    const val SETTINGS_PRIVACY = "settings/privacy"
    const val SETTINGS_MUSIC = "settings/music"
    const val DIAGNOSTICS_ROUTE = "diagnostics?autorun={autorun}"
    const val DIAGNOSTICS = "diagnostics"
    const val LOGS = "logs"
    const val HELP = "help"
    const val BACKUP = "settings/backup"
    const val UPDATES = "settings/updates"
    const val DONATE = "donate"
    const val SERVICE = "service/{svc}"
    const val APPLE_DEVICES = "apple/devices"
    const val SIGNIN = "signin/{svc}"
    const val ONBOARDING_SIGNIN = "onboarding/signin/{svc}"
    const val WEB_SIGNIN = "signin/{svc}/web"

    fun service(service: Service) = "service/${service.slug}"
    fun signin(service: Service) = "signin/${service.slug}"
    fun onboardingSignin(service: Service) = "onboarding/signin/${service.slug}"
    fun webSignIn(service: Service) = "signin/${service.slug}/web"
    fun album(service: Service, title: String, artist: String): String =
        "album/${service.slug}/${Uri.encode(title)}/${Uri.encode(artist.ifBlank { "-" })}"
    fun artist(service: Service, name: String): String =
        "artist/${service.slug}/${Uri.encode(name)}"
    fun diagnostics(autorun: Boolean = false): String =
        if (autorun) "$DIAGNOSTICS?autorun=true" else DIAGNOSTICS
}

private const val OPEN_QOBUZ_TOKEN = "open_qobuz_token"

private val rootRoutes = setOf(Routes.HOME, Routes.LIBRARY, Routes.SERVICES, Routes.CONNECTIONS)

private fun serviceFromArg(raw: String?): Service =
    Service.fromSlug(raw.orEmpty()) ?: Service.DEEZER

@Composable
fun QtideNavHost(startOnboarding: Boolean) {
    val nav = rememberNavController()
    val tabNavigate: (RootTab) -> Unit = { tab ->
        nav.navigate(tab.route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    NavHost(
        navController = nav,
        startDestination = if (startOnboarding) Routes.ONBOARDING else Routes.HOME,
        enterTransition = {
            if (initialState.destination.route in rootRoutes && targetState.destination.route in rootRoutes) {
                fadeIn(tween(200))
            } else {
                slideInHorizontally(tween(300)) { width -> width / 5 } + fadeIn(tween(280))
            }
        },
        exitTransition = {
            if (initialState.destination.route in rootRoutes && targetState.destination.route in rootRoutes) {
                fadeOut(tween(150))
            } else {
                slideOutHorizontally(tween(260)) { width -> -width / 8 } + fadeOut(tween(240))
            }
        },
        popEnterTransition = {
            slideInHorizontally(tween(280)) { width -> -width / 5 } + fadeIn(tween(260))
        },
        popExitTransition = {
            slideOutHorizontally(tween(260)) { width -> width / 5 } + fadeOut(tween(220))
        },
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onOpenDiagnostics = { nav.navigate(Routes.diagnostics()) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onOpenDonate = { nav.navigate(Routes.DONATE) },
                onOpenUpdates = { nav.navigate(Routes.UPDATES) },
                onRunAllTests = { nav.navigate(Routes.diagnostics(true)) },
                onSelectTab = tabNavigate,
            )
        }
        composable(Routes.LIBRARY) {
            LibraryScreen(
                onSelectTab = tabNavigate,
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onOpenDiagnostics = { nav.navigate(Routes.diagnostics()) },
                onOpenAlbum = { svc, title, artist -> nav.navigate(Routes.album(svc, title, artist)) },
                onOpenArtist = { svc, name -> nav.navigate(Routes.artist(svc, name)) },
                onOpenPlayer = { nav.navigate(Routes.PLAYER) },
            )
        }
        composable(Routes.PLAYER) {
            NowPlayingScreen(onBack = { nav.popBackStack() })
        }
        composable(
            Routes.ALBUM,
            arguments = listOf(
                navArgument("svc") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType },
                navArgument("artist") { type = NavType.StringType },
            ),
        ) { entry ->
            val service = serviceFromArg(entry.arguments?.getString("svc"))
            val title = entry.arguments?.getString("title").orEmpty()
            val rawArtist = entry.arguments?.getString("artist").orEmpty()
            AlbumDetailScreen(
                service = service,
                title = title,
                artist = if (rawArtist == "-") "" else rawArtist,
                onBack = { nav.popBackStack() },
                onOpenArtist = { svc, name -> nav.navigate(Routes.artist(svc, name)) },
                onOpenPlayer = { nav.navigate(Routes.PLAYER) },
            )
        }
        composable(
            Routes.ARTIST,
            arguments = listOf(
                navArgument("svc") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType },
            ),
        ) { entry ->
            val service = serviceFromArg(entry.arguments?.getString("svc"))
            val name = entry.arguments?.getString("name").orEmpty()
            ArtistDetailScreen(
                service = service,
                name = name,
                onBack = { nav.popBackStack() },
                onOpenAlbum = { svc, title, artist -> nav.navigate(Routes.album(svc, title, artist)) },
                onOpenPlayer = { nav.navigate(Routes.PLAYER) },
            )
        }
        composable(Routes.SERVICES) {
            ServicesScreen(
                onOpenService = { nav.navigate(Routes.service(it)) },
                onSignIn = { nav.navigate(Routes.signin(it)) },
                onOpenDiagnostics = { nav.navigate(Routes.diagnostics()) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onSelectTab = tabNavigate,
            )
        }
        composable(Routes.CONNECTIONS) {
            ConnectionsScreen(
                onOpenDiagnostics = { nav.navigate(Routes.diagnostics()) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onSignIn = { nav.navigate(Routes.signin(it)) },
                onSelectTab = tabNavigate,
            )
        }
        composable(Routes.ONBOARDING) {
            val canExit = nav.previousBackStackEntry != null
            OnboardingScreen(
                onDone = {
                    nav.navigate(Routes.HOME) {
                        popUpTo(nav.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onStartSignIn = { nav.navigate(Routes.onboardingSignin(it)) },
                onExit = if (canExit) {
                    { nav.popBackStack() }
                } else {
                    null
                },
            )
        }
        composable(
            Routes.ONBOARDING_SIGNIN,
            arguments = listOf(navArgument("svc") { type = NavType.StringType }),
        ) { entry ->
            val service = serviceFromArg(entry.arguments?.getString("svc"))
            // The onboarding entry can already be gone after a state restore; never crash.
            val onboardingEntry = remember(entry) {
                runCatching { nav.getBackStackEntry(Routes.ONBOARDING) }.getOrNull()
            }
            val onboardingVm: OnboardingViewModel? = onboardingEntry?.let { viewModel(it) }
            val uiState = onboardingVm?.ui?.collectAsStateWithLifecycle()
                ?: remember { mutableStateOf<OnboardingUi?>(null) }
            val ui = uiState.value
            val openQobuzTokenFlow = remember(entry) {
                entry.savedStateHandle.getStateFlow(OPEN_QOBUZ_TOKEN, false)
            }
            val openQobuzToken by openQobuzTokenFlow.collectAsStateWithLifecycle()
            val afterSignIn: (Service?) -> Unit = { next ->
                when {
                    next != null -> nav.navigate(Routes.onboardingSignin(next)) {
                        popUpTo(Routes.ONBOARDING_SIGNIN) { inclusive = true }
                    }
                    onboardingVm == null -> nav.popBackStack()
                    else -> nav.popBackStack(Routes.ONBOARDING, inclusive = false)
                }
            }
            SignInRoute(
                service = service,
                eyebrow = ui?.let { signInEyebrow(it.plan, service) },
                onBack = { nav.popBackStack() },
                onSignedIn = { afterSignIn(onboardingVm?.onSignedIn(service)) },
                onSkip = { afterSignIn(onboardingVm?.onSkipped(service)) },
                onWebSignIn = { nav.navigate(Routes.webSignIn(service)) },
                openQobuzToken = openQobuzToken,
                onQobuzTokenConsumed = { entry.savedStateHandle[OPEN_QOBUZ_TOKEN] = false },
            )
        }
        composable(Routes.SERVICE, arguments = listOf(navArgument("svc") { type = NavType.StringType })) { entry ->
            val service = serviceFromArg(entry.arguments?.getString("svc"))
            ServiceDetailScreen(
                service = service,
                onBack = { nav.popBackStack() },
                onSignIn = { nav.navigate(Routes.signin(service)) },
                onOpenDiagnostics = { nav.navigate(Routes.diagnostics()) },
                onOpenAppleDevices = { nav.navigate(Routes.APPLE_DEVICES) },
            )
        }
        composable(Routes.APPLE_DEVICES) {
            AppleDevicesScreen(
                onBack = { nav.popBackStack() },
                onSignIn = { nav.navigate(Routes.signin(Service.APPLE)) },
            )
        }
        composable(Routes.SIGNIN, arguments = listOf(navArgument("svc") { type = NavType.StringType })) { entry ->
            val service = serviceFromArg(entry.arguments?.getString("svc"))
            val openQobuzTokenFlow = remember(entry) {
                entry.savedStateHandle.getStateFlow(OPEN_QOBUZ_TOKEN, false)
            }
            val openQobuzToken by openQobuzTokenFlow.collectAsStateWithLifecycle()
            SignInRoute(
                service = service,
                onBack = { nav.popBackStack() },
                onSignedIn = { nav.popBackStack() },
                onWebSignIn = { nav.navigate(Routes.webSignIn(service)) },
                openQobuzToken = openQobuzToken,
                onQobuzTokenConsumed = { entry.savedStateHandle[OPEN_QOBUZ_TOKEN] = false },
            )
        }
        composable(
            Routes.WEB_SIGNIN,
            arguments = listOf(navArgument("svc") { type = NavType.StringType }),
        ) { entry ->
            val service = serviceFromArg(entry.arguments?.getString("svc"))
            // Sign-in launched this screen; on success drop it together with the sign-in
            // screen below and (in onboarding) hand the queue to the next service.
            val belowEntry = remember(entry) { nav.previousBackStackEntry }
            val below = belowEntry?.destination?.route
            val onboardingEntry = remember(entry, below) {
                if (below == Routes.ONBOARDING_SIGNIN) {
                    runCatching { nav.getBackStackEntry(Routes.ONBOARDING) }.getOrNull()
                } else {
                    null
                }
            }
            val onboardingVm: OnboardingViewModel? = onboardingEntry?.let { viewModel(it) }
            val onSignedIn: () -> Unit = {
                if (below == Routes.ONBOARDING_SIGNIN && onboardingVm != null) {
                    val signedService = serviceFromArg(belowEntry.arguments?.getString("svc"))
                    val next = onboardingVm.onSignedIn(signedService)
                    nav.popBackStack(Routes.WEB_SIGNIN, inclusive = true)
                    if (next != null) {
                        nav.navigate(Routes.onboardingSignin(next)) {
                            popUpTo(Routes.ONBOARDING_SIGNIN) { inclusive = true }
                        }
                    } else {
                        nav.popBackStack(Routes.ONBOARDING_SIGNIN, inclusive = true)
                    }
                } else if (below == Routes.SIGNIN) {
                    nav.popBackStack(Routes.SIGNIN, inclusive = true)
                } else {
                    nav.popBackStack()
                }
            }
            when (service) {
                Service.DEEZER -> DeezerWebSignInScreen(
                    onBack = { nav.popBackStack() },
                    onSignedIn = onSignedIn,
                )
                Service.QOBUZ -> QobuzWebSignInScreen(
                    onBack = { nav.popBackStack() },
                    onSignedIn = onSignedIn,
                    onUseToken = {
                        belowEntry?.savedStateHandle?.set(OPEN_QOBUZ_TOKEN, true)
                        nav.popBackStack()
                    },
                )
                Service.TIDAL -> LaunchedEffect(Unit) { nav.popBackStack() }
                // Apple Music signs in in-app (email + password + 2FA), never in a WebView.
                Service.APPLE -> LaunchedEffect(Unit) { nav.popBackStack() }
                // Amazon Music hosts its marketplace picker and browser page on the sign-in
                // screen itself (the OAuth state lives in that screen's view model).
                Service.AMAZON -> LaunchedEffect(Unit) { nav.popBackStack() }
            }
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onOpenGeneral = { nav.navigate(Routes.SETTINGS_GENERAL) },
                onOpenMusic = { nav.navigate(Routes.SETTINGS_MUSIC) },
                onOpenServer = { nav.navigate(Routes.SETTINGS_SERVER) },
                onOpenData = { nav.navigate(Routes.SETTINGS_DATA) },
                onOpenAbout = { nav.navigate(Routes.SETTINGS_ABOUT) },
                onOpenUpdates = { nav.navigate(Routes.UPDATES) },
            )
        }
        composable(Routes.SETTINGS_GENERAL) {
            SettingsGeneralPage(onBack = { nav.popBackStack() })
        }
        composable(Routes.SETTINGS_MUSIC) {
            SettingsMusicPage(onBack = { nav.popBackStack() })
        }
        composable(Routes.SETTINGS_SERVER) {
            SettingsServerPage(
                onBack = { nav.popBackStack() },
                onOpenDiagnostics = { nav.navigate(Routes.diagnostics()) },
                onOpenLogs = { nav.navigate(Routes.LOGS) },
            )
        }
        composable(Routes.SETTINGS_DATA) {
            SettingsDataPage(
                onBack = { nav.popBackStack() },
                onOpenBackup = { nav.navigate(Routes.BACKUP) },
                onOpenPrivacy = { nav.navigate(Routes.SETTINGS_PRIVACY) },
            )
        }
        composable(Routes.SETTINGS_ABOUT) {
            SettingsAboutPage(
                onBack = { nav.popBackStack() },
                onOpenHelp = { nav.navigate(Routes.HELP) },
                onOpenDonate = { nav.navigate(Routes.DONATE) },
                onOpenOnboarding = { nav.navigate(Routes.ONBOARDING) },
            )
        }
        composable(Routes.SETTINGS_PRIVACY) {
            SettingsPrivacyPage(onBack = { nav.popBackStack() })
        }
        composable(Routes.HELP) {
            HelpScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.BACKUP) {
            BackupScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.UPDATES) {
            UpdatesScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.DONATE) {
            DonateScreen(onBack = { nav.popBackStack() })
        }
        composable(
            Routes.DIAGNOSTICS_ROUTE,
            arguments = listOf(
                navArgument("autorun") {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) { entry ->
            DiagnosticsScreen(
                onBack = { nav.popBackStack() },
                onOpenLogs = { nav.navigate(Routes.LOGS) },
                autorun = entry.arguments?.getBoolean("autorun") ?: false,
            )
        }
        composable(Routes.LOGS) {
            LogsScreen(onBack = { nav.popBackStack() })
        }
    }
}

@Composable
private fun SignInRoute(
    service: Service,
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    onWebSignIn: () -> Unit,
    openQobuzToken: Boolean = false,
    onQobuzTokenConsumed: () -> Unit = {},
    eyebrow: String? = null,
    onSkip: (() -> Unit)? = null,
) {
    when (service) {
        Service.QOBUZ -> SignInQobuzScreen(
            onBack = onBack,
            onSignedIn = onSignedIn,
            onWebSignIn = onWebSignIn,
            openTokenOnReturn = openQobuzToken,
            onOpenTokenConsumed = onQobuzTokenConsumed,
            eyebrow = eyebrow,
            onSkip = onSkip,
        )
        Service.DEEZER -> SignInDeezerScreen(
            onBack = onBack,
            onSignedIn = onSignedIn,
            onWebSignIn = onWebSignIn,
            eyebrow = eyebrow,
            onSkip = onSkip,
        )
        Service.TIDAL -> SignInTidalScreen(
            onBack = onBack,
            onSignedIn = onSignedIn,
            eyebrow = eyebrow,
            onSkip = onSkip,
        )
        Service.APPLE -> SignInAppleScreen(
            onBack = onBack,
            onSignedIn = onSignedIn,
            eyebrow = eyebrow,
            onSkip = onSkip,
        )
        Service.AMAZON -> SignInAmazonScreen(
            onBack = onBack,
            onSignedIn = onSignedIn,
            eyebrow = eyebrow,
            onSkip = onSkip,
        )
    }
}
