package com.parcelpool

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import com.parcelpool.data.repository.AuthRepository
import com.parcelpool.ui.navigation.ParcelPoolNavHost
import com.parcelpool.ui.navigation.Screen
import com.parcelpool.ui.theme.ParcelPoolTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var authRepository: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        // Install splash screen BEFORE super.onCreate
        installSplashScreen()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isLoggedIn    = authRepository.isLoggedIn()
        val currentUserId = authRepository.currentUserId() ?: ""
        val startDest     = if (isLoggedIn) Screen.Home.route else Screen.Login.route

        setContent {
            ParcelPoolTheme {
                val navController = rememberNavController()
                ParcelPoolNavHost(
                    navController    = navController,
                    startDestination = startDest,
                    currentUserId    = currentUserId
                )
            }
        }
    }
}
