package com.example.applicationproject

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.applicationproject.ui.MainMenuScreen
import com.example.applicationproject.ui.ScreenOne
import com.example.applicationproject.ui.WatchListScreen
import com.example.applicationproject.ui.theme.ApplicationProjectTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ApplicationProjectTheme {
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
                                }
                            )
                        }

                        composable("screen_one") {
                            ScreenOne(navController = navController)
                        }

                        composable("watchlist") {
                            WatchListScreen(navController = navController)
                        }
                    }
                }
            }
        }
    }
}
