package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.VideoViewModel
import kotlinx.coroutines.flow.collectLatest

sealed class Screen {
    object Auth : Screen()
    object Dashboard : Screen()
    object History : Screen()
    object Admin : Screen()
    data class Preview(val videoId: Long) : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: VideoViewModel = viewModel()
            val isDarkTheme by viewModel.isDarkTheme.collectAsState()
            val activeUser by viewModel.activeUser.collectAsState()

            var currentScreen by remember { mutableStateOf<Screen>(Screen.Auth) }

            // Automatic Session Routing
            LaunchedEffect(activeUser) {
                if (activeUser == null) {
                    currentScreen = Screen.Auth
                } else if (currentScreen == Screen.Auth) {
                    currentScreen = Screen.Dashboard
                }
            }

            // Route to newly generated video Preview instantly!
            LaunchedEffect(Unit) {
                viewModel.lastGeneratedId.collectLatest { generatedId ->
                    currentScreen = Screen.Preview(generatedId)
                }
            }

            // Compilable back pressed control
            BackHandler(enabled = currentScreen != Screen.Auth && currentScreen != Screen.Dashboard) {
                currentScreen = Screen.Dashboard
            }

            MyApplicationTheme(darkTheme = isDarkTheme) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        when (val screen = currentScreen) {
                            is Screen.Auth -> {
                                AuthScreen(
                                    viewModel = viewModel,
                                    onLoginSuccess = { currentScreen = Screen.Dashboard }
                                )
                            }
                            is Screen.Dashboard -> {
                                DashboardScreen(
                                    viewModel = viewModel,
                                    onNavigateToHistory = { currentScreen = Screen.History },
                                    onNavigateToAdmin = { currentScreen = Screen.Admin }
                                )
                            }
                            is Screen.History -> {
                                HistoryScreen(
                                    viewModel = viewModel,
                                    onNavigateToDashboard = { currentScreen = Screen.Dashboard },
                                    onNavigateToAdmin = { currentScreen = Screen.Admin },
                                    onSelectVideo = { videoId -> currentScreen = Screen.Preview(videoId) }
                                )
                            }
                            is Screen.Admin -> {
                                AdminScreen(
                                    viewModel = viewModel,
                                    onNavigateToDashboard = { currentScreen = Screen.Dashboard },
                                    onNavigateToHistory = { currentScreen = Screen.History }
                                )
                            }
                            is Screen.Preview -> {
                                PreviewScreen(
                                    videoId = screen.videoId,
                                    viewModel = viewModel,
                                    onNavigateBack = { currentScreen = Screen.Dashboard }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
