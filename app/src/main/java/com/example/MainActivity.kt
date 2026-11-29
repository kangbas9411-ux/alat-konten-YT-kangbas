package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.data.repository.StudioIntegrationRepository
import com.example.firebase.configureAppCheck
import com.example.ui.screens.ApiIntegrationScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.KangbasWebPortalScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioWebTool
import com.example.ui.screens.WebStudioScreen
import com.example.ui.theme.KangbasStudioTheme
import com.example.ui.theme.StudioTheme
import com.example.ui.theme.ThemeBackdropMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val context = LocalContext.current
            val integrationRepo = remember(context) { StudioIntegrationRepository.getInstance(context) }
            val integrationConfig by integrationRepo.config.collectAsStateWithLifecycle()
            val activeTheme = remember(integrationConfig.appThemeId) {
                StudioTheme.fromId(integrationConfig.appThemeId)
            }
            val activeBackdropMode = remember(integrationConfig.appBackdropMode) {
                ThemeBackdropMode.fromId(integrationConfig.appBackdropMode)
            }

            DisposableEffect(activeTheme.isDark) {
                val barStyle = if (activeTheme.isDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                onDispose {}
            }

            KangbasStudioTheme(
                studioTheme = activeTheme,
                backdropMode = activeBackdropMode
            ) {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent(
    auth: FirebaseAuth = Firebase.auth
) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            KangbasWebOnlyShell()
        }
    }
}

@Composable
fun KangbasWebOnlyShell() {
    val context = LocalContext.current
    val integrationRepo = remember(context) { StudioIntegrationRepository.getInstance(context) }
    val integrationConfig by integrationRepo.config.collectAsStateWithLifecycle()

    var activeWebTool by rememberSaveable { mutableStateOf<StudioWebTool?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showIntegrations by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, integrationRepo) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                lifecycleOwner.lifecycleScope.launch {
                    integrationRepo.refreshCreditsIfStale(maxAgeMs = 45_000L)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    androidx.compose.runtime.LaunchedEffect(integrationConfig.keys.size, integrationConfig.hasUncheckedKeys) {
        if (integrationConfig.keys.isNotEmpty() && integrationConfig.hasUncheckedKeys) {
            integrationRepo.refreshCreditsDebounced()
        }
    }

    if (showIntegrations) {
        Box(modifier = Modifier.fillMaxSize()) {
            ApiIntegrationScreen(
                onOpenEmailApp = {
                    showIntegrations = false
                    showSettings = false
                    activeWebTool = StudioWebTool.KANGBAS_EMAIL
                },
                onBack = { showIntegrations = false }
            )
        }
        return
    }

    if (showSettings) {
        Box(modifier = Modifier.fillMaxSize()) {
            SettingsScreen(
                onOpenAdvancedIntegrations = {
                    showSettings = false
                    showIntegrations = true
                },
                onOpenWebPortal = { showSettings = false },
                onBack = { showSettings = false }
            )
        }
        return
    }

    if (activeWebTool != null) {
        val currentWebTool = activeWebTool!!
        Box(modifier = Modifier.fillMaxSize()) {
            WebStudioScreen(
                tool = currentWebTool,
                onOpenIntegrations = { showIntegrations = true },
                onBack = { activeWebTool = null }
            )
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        KangbasWebPortalScreen(
            startWithLiveDomain = false,
            onOpenSettings = { showSettings = true },
            onOpenIntegrations = { showIntegrations = true },
            onBack = null
        )
    }
}
