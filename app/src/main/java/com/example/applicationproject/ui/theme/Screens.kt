package com.example.applicationproject.ui.theme

sealed class Screen(val route: String) {
    object MainMenu : Screen("main_menu")
    object ScreenOne : Screen("screen_one")
}
