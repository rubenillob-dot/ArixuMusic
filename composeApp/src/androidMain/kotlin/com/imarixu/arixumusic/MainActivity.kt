package com.imarixu.arixumusic

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.imarixu.arixumusic.ui.navigation.ArixuRouter
import com.imarixu.arixumusic.ui.theme.resolveIsDarkTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val externalRouteFlow = MutableStateFlow<String?>(null)

    private val requestNotificationsPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* La app funciona igual si el usuario deniega notificaciones */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        AndroidAppContainer.ensureInitialized(applicationContext)
        requestNotificationPermissionIfNeeded()
        updateExternalRouteFromIntent(intent)

        setContent {
            val settings by AndroidAppContainer.settingsManager.state.collectAsState()
            val isDark = resolveIsDarkTheme(settings.themeMode)
            var isNowPlayingOpen by remember { mutableStateOf(false) }
            var isMoodOverlayOpen by remember { mutableStateOf(false) }
            // El reproductor inmersivo y el check-in diario usan fondo oscuro: mantener iconos claros
            val useDarkSystemBars = isDark || isNowPlayingOpen || isMoodOverlayOpen

            LaunchedEffect(useDarkSystemBars) {
                val barStyle = if (useDarkSystemBars) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            ArixuMusicApp(
                playerManager = AndroidAppContainer.playerManager,
                catalogRepository = AndroidAppContainer.catalogRepository,
                libraryManager = AndroidAppContainer.libraryManager,
                settingsManager = AndroidAppContainer.settingsManager,
                dailyMoodManager = AndroidAppContainer.dailyMoodManager,
                httpClientProvider = AndroidAppContainer.httpClientProvider,
                externalRouteFlow = externalRouteFlow,
                onNowPlayingVisibleChange = { visible -> isNowPlayingOpen = visible },
                onMoodCheckInVisibleChange = { visible -> isMoodOverlayOpen = visible },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        updateExternalRouteFromIntent(intent)
    }

    private fun updateExternalRouteFromIntent(intent: Intent?) {
        val rawRoute = intent?.getStringExtra(ArixuRouter.EXTRA_ANDROID_ROUTE)
            ?: intent?.data?.path
        if (!rawRoute.isNullOrBlank()) {
            externalRouteFlow.value = rawRoute
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            requestNotificationsPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
