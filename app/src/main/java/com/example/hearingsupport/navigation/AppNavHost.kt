package com.example.hearingsupport.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.example.hearingsupport.feature.audio.ui.AudioProcessingScreen
import com.example.hearingsupport.feature.audio.AudioProfileViewModel
import com.example.hearingsupport.feature.auth.AuthViewModel
import com.example.hearingsupport.feature.auth.LoginScreen
import com.example.hearingsupport.feature.auth.RegisterScreen
import com.example.hearingsupport.feature.calendar.CalendarScreen
import com.example.hearingsupport.feature.call.ActiveCallViewModel
import com.example.hearingsupport.feature.call.CallDirection
import com.example.hearingsupport.feature.call.CallStatus
import com.example.hearingsupport.feature.call.IncomingCallLaunchRequest
import com.example.hearingsupport.feature.call.LocalizedActiveCallRoute
import com.example.hearingsupport.feature.contacts.ContactsScreen
import com.example.hearingsupport.feature.hearingtest.HearingTestResultsScreen
import com.example.hearingsupport.feature.hearingtest.HearingTestScreen
import com.example.hearingsupport.feature.hearingtest.HearingTestViewModel
import com.example.hearingsupport.feature.main.HomeScreen
import com.example.hearingsupport.feature.onboarding.UserTypeScreen
import com.example.hearingsupport.feature.profile.ProfileScreen
import com.example.hearingsupport.feature.soundsettings.SoundSettingsRoute
import com.example.hearingsupport.feature.situations.SituationsScreen
import com.example.hearingsupport.feature.welcome.WelcomeScreen
import com.example.hearingsupport.feature.wordsettings.WordSettingsRoute
import com.example.hearingsupport.feature.wordsettings.WordSettingsViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AppNavHost(
    navController: NavHostController,
    onOpenDrawer: () -> Unit,
    startDestination: String,
    openActiveCallRequests: Flow<IncomingCallLaunchRequest?>,
    modifier: Modifier = Modifier
) {
    val authVm: AuthViewModel = hiltViewModel()
    val audioVm: AudioProfileViewModel = hiltViewModel()
    val callVm: ActiveCallViewModel = hiltViewModel()

    val authState by authVm.state.collectAsState()
    val callState by callVm.uiState.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val authRoutes = setOf(Routes.Welcome, Routes.Login, Routes.Register)

    LaunchedEffect(authState.isLoggedIn, currentRoute) {
        if (authState.isLoggedIn && currentRoute in authRoutes) {
            navController.navigate(Routes.Home) {
                popUpTo(Routes.Welcome) { inclusive = true }
                launchSingleTop = true
            }
        }
        if (!authState.isLoggedIn && currentRoute != null && currentRoute !in authRoutes) {
            navController.navigate(Routes.Welcome) {
                popUpTo(Routes.Welcome) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(authState.isLoggedIn) {
        if (authState.isLoggedIn) {
            callVm.startIncomingObserver()
        }
    }

    LaunchedEffect(openActiveCallRequests) {
        openActiveCallRequests.collectLatest { request ->
            if (request == null) {
                return@collectLatest
            }
            callVm.startIncomingObserver()
            if (request.callId.isNotBlank()) {
                callVm.prepareIncomingCall(request)
            }
            navController.navigate(Routes.ActiveCall) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(callState.callId, callState.status, callState.direction, currentRoute) {
        if (
            !callState.callId.isNullOrBlank() &&
            callState.direction == CallDirection.INCOMING &&
            callState.status == CallStatus.RINGING &&
            currentRoute != Routes.ActiveCall
        ) {
            navController.navigate(Routes.ActiveCall) {
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Routes.Welcome) {
            WelcomeScreen(
                onLoginClick = { navController.navigate(Routes.Login) },
                onRegisterClick = { navController.navigate(Routes.Register) }
            )
        }

        composable(Routes.Login) {
            LoginScreen(
                vm = authVm,
                onBack = { navController.popBackStack() },
                onForgotPasswordClick = { navController.navigate(Routes.Register) }
            )
        }

        composable(Routes.Register) {
            RegisterScreen(
                vm = authVm,
                onBack = { navController.popBackStack() },
                onForgotPasswordClick = { navController.navigate(Routes.Login) }
            )
        }

        composable(Routes.Home) {
            HomeScreen(onOpenDrawer = onOpenDrawer)
        }

        composable(Routes.Profile) {
            ProfileScreen(
                authVm = authVm,
                onOpenDrawer = onOpenDrawer
            )
        }

        composable(Routes.HearingTest) {
            HearingTestScreen(
                onOpenDrawer = onOpenDrawer,
                onOpenResults = { navController.navigate(Routes.HearingTestResults) }
            )
        }

        composable(Routes.HearingTestResults) { backStackEntry ->
            val parentEntry = remember(backStackEntry) {
                navController.getBackStackEntry(Routes.HearingTest)
            }
            val testVm: HearingTestViewModel = viewModel(parentEntry)
            HearingTestResultsScreen(
                vm = testVm,
                audioVm = audioVm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.Audio) {
            AudioProcessingScreen(
                onOpenDrawer = onOpenDrawer,
                onOpenHearingTest = { navController.navigate(Routes.HearingTest) },
                onOpenWordSettings = { navController.navigate(Routes.WordSettings) },
                onOpenSoundSettings = { navController.navigate(Routes.SoundSettings) }
            )
        }

        composable(Routes.Situations) {
            SituationsScreen(
                onOpenDrawer = onOpenDrawer,
                onOpenSpecialWords = { situationId ->
                    navController.navigate("${Routes.SituationWords}/$situationId")
                }
            )
        }

        composable(Routes.Calendar) {
            CalendarScreen(onOpenDrawer = onOpenDrawer)
        }

        composable(Routes.Contacts) {
            ContactsScreen(
                onOpenDrawer = onOpenDrawer,
                onOpenActiveCall = {
                    navController.navigate(Routes.ActiveCall) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Routes.WordSettings) { backStackEntry ->
            val vm: WordSettingsViewModel = hiltViewModel(backStackEntry)

            WordSettingsRoute(
                onOpenDrawer = onOpenDrawer,
                vm = vm
            )
        }

        composable(
            route = "${Routes.SituationWords}/{situationId}",
            arguments = listOf(
                navArgument("situationId") {
                    type = NavType.LongType
                }
            )
        ) { backStackEntry ->
            val vm: WordSettingsViewModel = hiltViewModel(backStackEntry)

            WordSettingsRoute(
                onOpenDrawer = {
                    val returnedToSituations = navController.popBackStack(
                        route = Routes.Situations,
                        inclusive = false
                    )
                    if (!returnedToSituations) {
                        navController.navigate(Routes.Situations) {
                            launchSingleTop = true
                        }
                    }
                },
                vm = vm
            )
        }

        composable(Routes.StyleChoice) {
            UserTypeScreen(
                onBack = { navController.popBackStack() },
                onHasProblemsClick = {
                    navController.navigate(Routes.Home) {
                        popUpTo(Routes.StyleChoice) { inclusive = true }
                    }
                },
                onNoProblemsClick = {
                    navController.navigate(Routes.Home) {
                        popUpTo(Routes.StyleChoice) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.ActiveCall) {
            LocalizedActiveCallRoute(
                onBackAfterEnd = {
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.SoundSettings) {
            SoundSettingsRoute(
                onOpenDrawer = onOpenDrawer
            )
        }
    }
}
