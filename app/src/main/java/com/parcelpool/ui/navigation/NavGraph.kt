package com.parcelpool.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.parcelpool.ui.auth.LoginScreen
import com.parcelpool.ui.auth.RegisterScreen
import com.parcelpool.ui.booking.BookingDetailScreen
import com.parcelpool.ui.booking.BookPackageScreen
import com.parcelpool.ui.home.HomeScreen
import com.parcelpool.ui.profile.ProfileScreen
import com.parcelpool.ui.trip.PostTripScreen
import com.parcelpool.ui.trip.TripDetailScreen
import com.parcelpool.ui.trip.TripListScreen

// ── Route definitions ─────────────────────────────────────────────────────────

sealed class Screen(val route: String) {
    object Login         : Screen("login")
    object Register      : Screen("register")
    object Home          : Screen("home")
    object PostTrip      : Screen("post_trip")
    object TripList      : Screen("trip_list")
    object Profile       : Screen("profile")

    object TripDetail    : Screen("trip_detail/{tripId}") {
        fun createRoute(tripId: String) = "trip_detail/$tripId"
        const val ARG = "tripId"
    }
    object BookPackage   : Screen("book_package/{tripId}") {
        fun createRoute(tripId: String) = "book_package/$tripId"
        const val ARG = "tripId"
    }
    object BookingDetail : Screen("booking_detail/{bookingId}") {
        fun createRoute(bookingId: String) = "booking_detail/$bookingId"
        const val ARG = "bookingId"
    }
}

// ── Nav host ──────────────────────────────────────────────────────────────────

@Composable
fun ParcelPoolNavHost(
    navController: NavHostController,
    startDestination: String,
    currentUserId: String
) {
    NavHost(navController = navController, startDestination = startDestination) {

        // ── Auth ──────────────────────────────────────────────────────────────

        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess       = { navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Login.route) { inclusive = true }
                }},
                onNavigateToRegister = { navController.navigate(Screen.Register.route) }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onRegisterSuccess = { navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Login.route) { inclusive = true }
                }},
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

        // ── Home ──────────────────────────────────────────────────────────────

        composable(Screen.Home.route) {
            HomeScreen(
                onTripClick    = { tripId -> navController.navigate(Screen.TripDetail.createRoute(tripId)) },
                onBookingClick = { id    -> navController.navigate(Screen.BookingDetail.createRoute(id)) },
                onPostTrip     = { navController.navigate(Screen.PostTrip.route) },
                onBrowseTrips  = { navController.navigate(Screen.TripList.route) },
                onSignOut      = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }

        // ── Driver — post trip ────────────────────────────────────────────────

        composable(Screen.PostTrip.route) {
            PostTripScreen(
                onTripPosted = { tripId ->
                    navController.navigate(Screen.TripDetail.createRoute(tripId)) {
                        popUpTo(Screen.PostTrip.route) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        // ── Sender — browse trips ─────────────────────────────────────────────

        composable(Screen.TripList.route) {
            TripListScreen(
                onTripClick = { tripId -> navController.navigate(Screen.TripDetail.createRoute(tripId)) },
                onBack      = { navController.popBackStack() }
            )
        }

        // ── Trip detail ───────────────────────────────────────────────────────

        composable(
            route     = Screen.TripDetail.route,
            arguments = listOf(navArgument(Screen.TripDetail.ARG) { type = NavType.StringType })
        ) { backStack ->
            val tripId = backStack.arguments?.getString(Screen.TripDetail.ARG) ?: return@composable
            TripDetailScreen(
                tripId        = tripId,
                currentUserId = currentUserId,
                onBookPackage = { id -> navController.navigate(Screen.BookPackage.createRoute(id)) },
                onBack        = { navController.popBackStack() }
            )
        }

        // ── Book package ──────────────────────────────────────────────────────

        composable(
            route     = Screen.BookPackage.route,
            arguments = listOf(navArgument(Screen.BookPackage.ARG) { type = NavType.StringType })
        ) { backStack ->
            val tripId = backStack.arguments?.getString(Screen.BookPackage.ARG) ?: return@composable
            BookPackageScreen(
                tripId  = tripId,
                onBooked = { bookingId ->
                    navController.navigate(Screen.BookingDetail.createRoute(bookingId)) {
                        popUpTo(Screen.BookPackage.route) { inclusive = true }
                    }
                },
                onBack   = { navController.popBackStack() }
            )
        }

        // ── Booking detail ────────────────────────────────────────────────────

        composable(
            route     = Screen.BookingDetail.route,
            arguments = listOf(navArgument(Screen.BookingDetail.ARG) { type = NavType.StringType })
        ) { backStack ->
            val bookingId = backStack.arguments?.getString(Screen.BookingDetail.ARG) ?: return@composable
            BookingDetailScreen(
                bookingId     = bookingId,
                currentUserId = currentUserId,
                onBack        = { navController.popBackStack() }
            )
        }

        // ── Profile ───────────────────────────────────────────────────────────

        composable(Screen.Profile.route) {
            ProfileScreen(
                onSignOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }
    }
}
