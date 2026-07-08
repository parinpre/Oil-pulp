package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.OilPriceViewModel
import com.example.util.Trans

sealed class Screen(val route: String) {
    object Dashboard : Screen("dashboard")
    object Analysis : Screen("analysis")
    object Search : Screen("search")
    object Alerts : Screen("alerts")
    object Settings : Screen("settings")
    object Admin : Screen("admin")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: OilPriceViewModel = viewModel()
            val isDarkPref by viewModel.isDarkMode.collectAsState()
            val lang by viewModel.language.collectAsState()
            val unreadNotifs by viewModel.unreadNotificationsCount.collectAsState(initial = 0)

            var currentScreen by remember { mutableStateOf<Screen>(Screen.Dashboard) }

            MyApplicationTheme(darkTheme = isDarkPref) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        // Bottom navigation bar only shown for primary screens
                        if (currentScreen != Screen.Admin) {
                            NavigationBar(
                                modifier = Modifier.height(80.dp),
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 8.dp
                            ) {
                                NavigationBarItem(
                                    selected = currentScreen == Screen.Dashboard,
                                    onClick = { currentScreen = Screen.Dashboard },
                                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                                    label = { Text(Trans.get("nav_home", lang), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                )

                                NavigationBarItem(
                                    selected = currentScreen == Screen.Analysis,
                                    onClick = { currentScreen = Screen.Analysis },
                                    icon = { Icon(Icons.Default.Analytics, contentDescription = "Analysis") },
                                    label = { Text(Trans.get("nav_history", lang), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                )

                                NavigationBarItem(
                                    selected = currentScreen == Screen.Search,
                                    onClick = { currentScreen = Screen.Search },
                                    icon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                                    label = { Text(Trans.get("nav_search", lang), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                )

                                NavigationBarItem(
                                    selected = currentScreen == Screen.Alerts,
                                    onClick = { currentScreen = Screen.Alerts },
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (unreadNotifs > 0) {
                                                    Badge {
                                                        Text("$unreadNotifs")
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Default.Notifications, contentDescription = "Alerts")
                                        }
                                    },
                                    label = { Text(Trans.get("nav_alerts", lang), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                )

                                NavigationBarItem(
                                    selected = currentScreen == Screen.Settings,
                                    onClick = { currentScreen = Screen.Settings },
                                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                                    label = { Text(Trans.get("nav_settings", lang), fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (currentScreen) {
                            is Screen.Dashboard -> {
                                DashboardScreen(
                                    viewModel = viewModel,
                                    onFuelSelected = { fuel ->
                                        // Navigate to Analysis tab and pre-select this fuel
                                        viewModel.selectFuelType(fuel)
                                        currentScreen = Screen.Analysis
                                    },
                                    modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                                )
                            }
                            is Screen.Analysis -> {
                                HistoryScreen(
                                    viewModel = viewModel,
                                    modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                                )
                            }
                            is Screen.Search -> {
                                SearchScreen(
                                    viewModel = viewModel,
                                    modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                                )
                            }
                            is Screen.Alerts -> {
                                NotificationScreen(
                                    viewModel = viewModel,
                                    modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                                )
                            }
                            is Screen.Settings -> {
                                Box(modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())) {
                                    SettingsScreen(
                                        viewModel = viewModel,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    // floating floating gear to open Admin simulations
                                    FloatingActionButton(
                                        onClick = { currentScreen = Screen.Admin },
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary,
                                        modifier = Modifier
                                            .align(androidx.compose.ui.Alignment.BottomEnd)
                                            .padding(16.dp)
                                    ) {
                                        Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin Panel")
                                    }
                                }
                            }
                            is Screen.Admin -> {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    AdminScreen(
                                        viewModel = viewModel,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    // Floating back arrow to return to settings
                                    FloatingActionButton(
                                        onClick = { currentScreen = Screen.Settings },
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier
                                            .align(androidx.compose.ui.Alignment.BottomStart)
                                            .padding(16.dp)
                                    ) {
                                        Icon(Icons.Default.ArrowBack, contentDescription = "Back to Settings")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
