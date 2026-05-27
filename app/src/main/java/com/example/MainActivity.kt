package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.screens.HomeScreenCompose
import com.example.ui.screens.PlayerScreenCompose
import com.example.ui.screens.RecordingsScreenCompose
import com.example.ui.screens.SettingsScreenCompose
import com.example.ui.theme.BgDark
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.Surface
import com.example.ui.theme.Accent
import com.example.ui.theme.IconTint
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.Screen

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Request storage and playback network permissions on low-end and mid-end targets
        requestPermissionsIfNeeded()
        
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                val currentScreen by viewModel.currentScreen.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        // Hide bottom navigation bar cleanly when player active as requested
                        if (currentScreen != Screen.Player) {
                            NavigationBar(
                                containerColor = Surface,
                                contentColor = Accent,
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_bottom_bar")
                            ) {
                                NavigationBarItem(
                                    selected = currentScreen == Screen.Inicio,
                                    onClick = { viewModel.navigateTo(Screen.Inicio) },
                                    icon = { Icon(Icons.Default.Home, contentDescription = "Inicio", tint = if (currentScreen == Screen.Inicio) Accent else IconTint) },
                                    label = { Text("Inicio", color = if (currentScreen == Screen.Inicio) Accent else IconTint) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = Accent.copy(alpha = 0.12f)
                                    ),
                                    modifier = Modifier.testTag("nav_inicio_tab")
                                )

                                NavigationBarItem(
                                    selected = currentScreen == Screen.Grabaciones,
                                    onClick = { viewModel.navigateTo(Screen.Grabaciones) },
                                    icon = { Icon(Icons.Default.PlayArrow, contentDescription = "Grabaciones", tint = if (currentScreen == Screen.Grabaciones) Accent else IconTint) },
                                    label = { Text("Grabaciones", color = if (currentScreen == Screen.Grabaciones) Accent else IconTint) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = Accent.copy(alpha = 0.12f)
                                    ),
                                    modifier = Modifier.testTag("nav_grabaciones_tab")
                                )

                                NavigationBarItem(
                                    selected = currentScreen == Screen.Configuracion,
                                    onClick = { viewModel.navigateTo(Screen.Configuracion) },
                                    icon = { Icon(Icons.Default.Settings, contentDescription = "Ajustes", tint = if (currentScreen == Screen.Configuracion) Accent else IconTint) },
                                    label = { Text("Ajustes", color = if (currentScreen == Screen.Configuracion) Accent else IconTint) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = Accent.copy(alpha = 0.12f)
                                    ),
                                    modifier = Modifier.testTag("nav_configuracion_tab")
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BgDark)
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = if (currentScreen == Screen.Player) 0.dp else innerPadding.calculateBottomPadding())
                    ) {
                        when (currentScreen) {
                            Screen.Inicio -> HomeScreenCompose(viewModel = viewModel)
                            Screen.Grabaciones -> RecordingsScreenCompose(viewModel = viewModel)
                            Screen.Configuracion -> SettingsScreenCompose(viewModel = viewModel)
                            Screen.Player -> PlayerScreenCompose(viewModel = viewModel, snackbarHostState = snackbarHostState)
                        }
                    }
                }
            }
        }
    }

    private fun requestPermissionsIfNeeded() {
        val permissions = mutableListOf<String>()
        
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }

        if (permissions.isNotEmpty()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                requestPermissions(permissions.toTypedArray(), 101)
            }
        }
    }
}
