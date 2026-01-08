package com.example.applicationproject

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.applicationproject.ui.ArchiveScreen
import com.example.applicationproject.ui.GraphScreen
import com.example.applicationproject.ui.MainMenuScreen
import com.example.applicationproject.ui.ScreenOne
import com.example.applicationproject.ui.WatchListScreen
import com.example.applicationproject.ui.theme.ApplicationProjectTheme

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            // Permission granted
        } else {
            // Permission denied
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        NotificationHelper.createNotificationChannel(this)
        askNotificationPermission()
        
        // Schedule background price checking
        PriceCheckWorker.schedule(this)

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel()
            val darkModeEnabled by settingsViewModel.darkModeEnabled.collectAsState()

            ApplicationProjectTheme(darkTheme = darkModeEnabled) {
                val navController = rememberNavController()

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "main_menu"
                    ) {
                        composable("main_menu") {
                            MainMenuScreen(
                                onScreenOneClick = {
                                    navController.navigate("screen_one")
                                },
                                onWatchListClick = {
                                    navController.navigate("watchlist")
                                },
                                onGraphClick = {
                                    navController.navigate("graph")
                                },
                                onArchiveClick = {
                                    navController.navigate("archive")
                                }
                            )
                        }

                        composable("screen_one") {
                            ScreenOne(navController = navController)
                        }

                        composable("watchlist") {
                            WatchListScreen(navController = navController)
                        }

                        composable("graph") {
                            GraphScreen(navController = navController)
                        }

                        composable("archive") {
                            ArchiveScreen(navController = navController)
                        }
                    }
                }
            }
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
