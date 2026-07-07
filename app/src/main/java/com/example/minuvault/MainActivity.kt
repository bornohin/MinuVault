package com.example.minuvault

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.minuvault.ui.components.TopPrivacyHeader
import com.example.minuvault.ui.screens.ChatScreen
import com.example.minuvault.ui.screens.DashboardScreen
import com.example.minuvault.ui.screens.LedgerScreen
import com.example.minuvault.ui.screens.ModelSetupScreen
import com.example.minuvault.ui.screens.OnboardingScreen
import com.example.minuvault.ui.screens.SettingsScreen
import com.example.minuvault.ui.theme.MinuTheme
import com.example.minuvault.ui.theme.MinuVaultTheme
import com.example.minuvault.ui.theme.resolveDarkTheme
import kotlinx.coroutines.launch

private const val TAB_ANIM_MS = 260
private const val ROOT_ANIM_MS = 380
private const val ROOT_SLIDE_DIVISOR = 4
private const val TAB_SLIDE_DIVISOR = 20

private enum class RootRoute { Onboarding, ModelSetup, Main }

private enum class MainTab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Default.Home),
    Ledger("Transactions", Icons.AutoMirrored.Filled.List),
    Chat("Ask", Icons.Default.AutoAwesome),
    Settings("Settings", Icons.Default.Settings),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        SettingsRepository.init(this)
        TransactionRepository.init(this)
        ModelManager.init(this)

        var keepSplash = true
        splashScreen.setKeepOnScreenCondition { keepSplash }

        lifecycleScope.launch {
            TransactionRepository.ensureDefaultCategories()
            keepSplash = false
        }

        setContent {
            val themeMode by SettingsRepository.themeMode.collectAsState()
            MinuVaultTheme(darkTheme = resolveDarkTheme(themeMode)) {
                RootNavigation()
            }
        }
    }
}

@Composable
private fun RootNavigation() {
    val onboarded by SettingsRepository.onboardingComplete.collectAsState()
    val modelState by ModelManager.state.collectAsState()
    var modelSetupDismissed by rememberSaveable { mutableStateOf(false) }

    val route = when {
        !onboarded -> RootRoute.Onboarding
        !modelSetupDismissed && modelState.needsSetup() -> RootRoute.ModelSetup
        else -> RootRoute.Main
    }

    AnimatedContent(
        targetState = route,
        transitionSpec = {
            (slideInHorizontally(tween(ROOT_ANIM_MS)) { it / ROOT_SLIDE_DIVISOR } + fadeIn(tween(ROOT_ANIM_MS)))
                .togetherWith(fadeOut(tween(ROOT_ANIM_MS / 2)))
        },
        label = "rootRoute",
    ) { target ->
        when (target) {
            RootRoute.Onboarding -> OnboardingScreen(onFinished = { SettingsRepository.setOnboardingComplete() })
            RootRoute.ModelSetup -> ModelSetupScreen(onContinue = { modelSetupDismissed = true })
            RootRoute.Main -> MinuVaultApp()
        }
    }
}

/** Whether the dedicated model-setup screen should gate the main app. */
private fun ModelState.needsSetup(): Boolean =
    this is ModelState.Missing || this is ModelState.Downloading || this is ModelState.Error

@Composable
fun MinuVaultApp() {
    var currentTab by rememberSaveable { mutableStateOf(MainTab.Home) }
    var previousTab by remember { mutableStateOf(MainTab.Home) }
    val chatViewModel: ChatViewModel = viewModel()
    val ledgerViewModel: LedgerViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()
    val dashboardViewModel: DashboardViewModel = viewModel()
    val c = MinuTheme.palette

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        uri?.let { ledgerViewModel.importStatement(it) }
    }
    val pickStatement = {
        filePicker.launch(
            arrayOf("application/pdf", "text/comma-separated-values", "text/csv", "text/plain")
        )
    }

    fun navigate(tab: MainTab) {
        previousTab = currentTab
        currentTab = tab
    }

    Scaffold(
        bottomBar = { MinuBottomNav(currentTab) { navigate(it) } },
        containerColor = c.background,
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                // Without this, screens applying imePadding() pad for the nav
                // bar twice, leaving a dead gap above the open keyboard.
                .consumeWindowInsets(paddingValues),
        ) {
            TopPrivacyHeader()
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    val forward = targetState.ordinal >= previousTab.ordinal
                    val slide = slideInVertically(tween(TAB_ANIM_MS)) {
                        if (forward) it / TAB_SLIDE_DIVISOR else -it / TAB_SLIDE_DIVISOR
                    }
                    (slide + fadeIn(tween(TAB_ANIM_MS))).togetherWith(fadeOut(tween(TAB_ANIM_MS / 2)))
                },
                label = "mainTab",
            ) { tab ->
                when (tab) {
                    MainTab.Home -> DashboardScreen(
                        viewModel = dashboardViewModel,
                        onSeeAll = { navigate(MainTab.Ledger) },
                        onImport = {
                            navigate(MainTab.Ledger)
                            pickStatement()
                        },
                    )
                    MainTab.Ledger -> LedgerScreen(ledgerViewModel, onPickFile = pickStatement)
                    MainTab.Chat -> ChatScreen(chatViewModel)
                    MainTab.Settings -> SettingsScreen(settingsViewModel)
                }
            }
        }
    }
}

@Composable
private fun MinuBottomNav(currentTab: MainTab, onNavigate: (MainTab) -> Unit) {
    val c = MinuTheme.palette
    NavigationBar(
        containerColor = c.navBar,
        contentColor = c.textSecondary,
        tonalElevation = 0.dp,
    ) {
        MainTab.entries.forEach { tab ->
            NavigationBarItem(
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label, fontSize = 11.sp) },
                selected = currentTab == tab,
                onClick = { onNavigate(tab) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = c.textPrimary,
                    selectedTextColor = c.textPrimary,
                    unselectedIconColor = c.textSecondary,
                    unselectedTextColor = c.textSecondary,
                    indicatorColor = c.accent.copy(alpha = 0.28f),
                ),
            )
        }
    }
}
