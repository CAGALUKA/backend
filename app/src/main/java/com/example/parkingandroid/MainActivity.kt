package com.example.parkingandroid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.parkingandroid.data.model.SpotStatus
import com.example.parkingandroid.ui.screens.*
import com.example.parkingandroid.ui.theme.ParkingAndroidTheme
import com.example.parkingandroid.ui.viewmodel.AuthViewModel
import com.example.parkingandroid.ui.viewmodel.ParkingViewModel

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Home        : Screen("home",                   "Anasayfa",   Icons.Default.Home)
    object Map         : Screen("map",                    "Otopark",    Icons.Default.Place)
    object Profile     : Screen("profile",                "Profil",     Icons.Default.Person)
    object Login       : Screen("login",                  "Giriş",      Icons.Default.Person)
    object Register    : Screen("register",               "Kayıt Ol",   Icons.Default.Person)
    object Reservation : Screen("reservation/{spotId}",   "Rezervasyon",Icons.Default.Place)
}

class MainActivity : ComponentActivity() {

    private val parkingViewModel: ParkingViewModel by viewModels()
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ParkingAndroidTheme {
                val navController   = rememberNavController()
                val isLoggedIn      by authViewModel.isLoggedIn.collectAsState()
                val currentUser     by authViewModel.currentUser.collectAsState()
                val spots           by parkingViewModel.spots.collectAsState()
                val activeSpotId    by parkingViewModel.activeReservationSpotId.collectAsState()
                val backendConnected by parkingViewModel.backendConnected.collectAsState()
                val lastUpdated      by parkingViewModel.lastUpdated.collectAsState()

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDest = navBackStackEntry?.destination
                val bottomBarRoutes = listOf(Screen.Home.route, Screen.Map.route, Screen.Profile.route)
                val showBottomBar = currentDest?.route in bottomBarRoutes

                Scaffold(
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar {
                                listOf(Screen.Home, Screen.Map, Screen.Profile).forEach { screen ->
                                    NavigationBarItem(
                                        icon     = { Icon(screen.icon, contentDescription = null) },
                                        label    = { Text(screen.label) },
                                        selected = currentDest?.hierarchy?.any { it.route == screen.route } == true,
                                        onClick  = {
                                            navController.navigate(screen.route) {
                                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                                launchSingleTop = true
                                                restoreState    = true
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController    = navController,
                        startDestination = "splash",
                        modifier         = Modifier.padding(innerPadding)
                    ) {

                        // ── Splash ────────────────────────────────────────────
                        composable("splash") {
                            SplashScreen(onTimeout = {
                                val dest = if (isLoggedIn) Screen.Home.route else Screen.Login.route
                                navController.navigate(dest) {
                                    popUpTo("splash") { inclusive = true }
                                }
                            })
                        }

                        // ── Login ─────────────────────────────────────────────
                        composable(Screen.Login.route) {
                            LoginScreen(
                                onLoginSuccess = { email, pass, onResult ->
                                    authViewModel.login(email, pass) { result ->
                                        result
                                            .onSuccess {
                                                navController.navigate(Screen.Home.route) {
                                                    popUpTo(Screen.Login.route) { inclusive = true }
                                                }
                                                onResult(true)
                                            }
                                            .onFailure { onResult(false) }
                                    }
                                },
                                onNavigateToRegister = { navController.navigate(Screen.Register.route) }
                            )
                        }

                        // ── Register ──────────────────────────────────────────
                        composable(Screen.Register.route) {
                            RegisterScreen(
                                onRegister = { email, pass, fullName, onResult ->
                                    authViewModel.register(email, pass, fullName, onResult)
                                },
                                onNavigateToLogin = { navController.popBackStack() }
                            )
                        }

                        // ── Home ──────────────────────────────────────────────
                        composable(Screen.Home.route) {
                            HomeScreen(
                                totalSpots     = spots.size.takeIf { it > 0 } ?: 11,
                                availableSpots = spots.count { it.status == SpotStatus.AVAILABLE },
                                reservationCount = spots.count { it.status == SpotStatus.RESERVED },
                                onShowParkingClick = { navController.navigate(Screen.Map.route) }
                            )
                        }

                        // ── Map / Otopark ─────────────────────────────────────
                        composable(Screen.Map.route) {
                            MainScreen(
                                spots                    = spots,
                                hasActiveReservation     = activeSpotId != null,
                                currentReservationSpotId = activeSpotId,
                                backendConnected         = backendConnected,
                                lastUpdated              = lastUpdated,           // ← EKLE
                                onSpotClick = { spotId ->
                                    if (activeSpotId == null) {
                                        parkingViewModel.reserveSpot(spotId, currentUser?.email)
                                    }
                                    navController.navigate("reservation/$spotId")
                                },
                                onRefresh = { parkingViewModel.refreshNow() }    // ← EKLE
                            )
                        }

                        // ── Reservation ───────────────────────────────────────
                        composable(
                            route = Screen.Reservation.route,
                            arguments = listOf(navArgument("spotId") { type = NavType.IntType })
                        ) { backStackEntry ->
                            val spotId             = backStackEntry.arguments?.getInt("spotId") ?: 0
                            val remainingSeconds   by parkingViewModel.remainingSeconds.collectAsState()
                            val showVerification   by parkingViewModel.showVerificationInput.collectAsState()
                            val verificationCode   by parkingViewModel.verificationCode.collectAsState()
                            val verificationError  by parkingViewModel.verificationError.collectAsState()

                            ReservationStatusScreen(
                                spotId               = spotId,
                                remainingSeconds      = remainingSeconds,
                                showVerificationInput = showVerification,
                                verificationCode      = verificationCode,   // test modu
                                verificationError     = verificationError,
                                onVerifyCode = { code -> parkingViewModel.verifyCode(code) },
                                onBackToMap = {
                                    navController.navigate(Screen.Map.route) {
                                        popUpTo(Screen.Map.route) { inclusive = true }
                                    }
                                },
                                onCancelReservation = { parkingViewModel.cancelReservation() }
                            )
                        }

                        // ── Profile ───────────────────────────────────────────
                        composable(Screen.Profile.route) {
                            ProfileScreen(
                                user = currentUser,
                                onLogout = {
                                    parkingViewModel.cancelReservation()
                                    authViewModel.logout()
                                    navController.navigate(Screen.Login.route) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                },
                                reservationCount     = if (activeSpotId != null) 1 else 0,
                                activeReservationSpot = activeSpotId?.let { "B$it" }
                            )
                        }
                    }
                }
            }
        }
    }
}