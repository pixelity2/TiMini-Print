package com.example.timiniprintservice

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.timiniprintservice.ui.history.HistoryScreen
import com.example.timiniprintservice.ui.integration.IntegrationScreen
import com.example.timiniprintservice.ui.printers.PrintersScreen
import com.example.timiniprintservice.ui.settings.SettingsScreen
import com.example.timiniprintservice.ui.studio.PrintStudioScreen

enum class AppTab(val title: String) {
    STUDIO("Print Studio"),
    PRINTERS("Printers"),
    HISTORY("History"),
    INTEGRATION("App Integration"),
    SETTINGS("Settings")
}

@Composable
fun MainNavigation() {
    var selectedTab by remember { mutableStateOf(AppTab.STUDIO) }
    val sharedContent by SharedContentHolder.content.collectAsState()

    LaunchedEffect(sharedContent) {
        if (sharedContent !is SharedContent.None) {
            selectedTab = AppTab.STUDIO
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                AppTab.values().forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            Text(
                                text = when (tab) {
                                    AppTab.STUDIO -> "🖨️"
                                    AppTab.PRINTERS -> "📶"
                                    AppTab.HISTORY -> "📜"
                                    AppTab.INTEGRATION -> "🔗"
                                    AppTab.SETTINGS -> "⚙️"
                                }
                            )
                        },
                        label = {
                            Text(
                                text = tab.title,
                                fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                AppTab.STUDIO -> PrintStudioScreen(
                    onNavigateToPrinters = { selectedTab = AppTab.PRINTERS }
                )
                AppTab.PRINTERS -> PrintersScreen()
                AppTab.HISTORY -> HistoryScreen()
                AppTab.INTEGRATION -> IntegrationScreen()
                AppTab.SETTINGS -> SettingsScreen()
            }
        }
    }
}
