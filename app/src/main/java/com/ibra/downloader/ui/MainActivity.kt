package com.ibra.downloader.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ibra.downloader.R
import com.ibra.downloader.ui.screens.WelcomeScreen
import com.ibra.downloader.ui.screens.MainScreen
import com.ibra.downloader.ui.screens.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            IBRADownloaderApp()
        }
    }
}

@Composable
fun IBRADownloaderApp() {
    val navController = rememberNavController()
    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            AppNavHost(navController)
        }
    }
}

@Composable
fun AppNavHost(navController: NavHostController) {
    NavHost(navController = navController, startDestination = "welcome") {
        composable("welcome") { WelcomeScreen(onContinue = { navController.navigate("main") }) }
        composable("main") { MainScreen(onSettings = { navController.navigate("settings") }) }
        composable("settings") { SettingsScreen(onBack = { navController.popBackStack() }) }
    }
}
