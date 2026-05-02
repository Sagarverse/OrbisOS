package com.sagar.orbis

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.sagar.orbis.ui.screens.OrbisHomeScreen
import com.sagar.orbis.ui.screens.AISettingsScreen
import com.sagar.orbis.ui.theme.OrbisTheme
import com.sagar.orbis.viewmodel.VoiceAssistantViewModel
import com.sagar.orbis.viewmodel.SettingsViewModel
import com.sagar.orbis.ui.components.ModernAssistantOverlay
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import androidx.compose.runtime.LaunchedEffect

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OrbisTheme {
                val voiceViewModel: VoiceAssistantViewModel = viewModel()
                val settingsViewModel: SettingsViewModel = viewModel()
                val navController = rememberNavController()
                
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                    onResult = { isGranted ->
                        if (!isGranted) {
                            // Handle permission denial if needed
                        }
                    }
                )

                LaunchedEffect(Unit) {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            OrbisHomeScreen(
                                onAssistantTrigger = { voiceViewModel.handleTrigger() },
                                onOpenSettings = { navController.navigate("settings") }
                            )
                        }
                        composable("settings") {
                            AISettingsScreen(
                                viewModel = settingsViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    // Global AI Overlay
                    ModernAssistantOverlay(viewModel = voiceViewModel)
                }
            }
        }
    }
}