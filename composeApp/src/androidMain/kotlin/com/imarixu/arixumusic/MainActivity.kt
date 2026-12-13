package com.imarixu.arixumusic

import android.Manifest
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
import com.imarixu.arixumusic.ui.theme.resolveIsDarkTheme

class MainActivity : ComponentActivity() {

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

        setContent {
            val settings by AndroidAppContainer.settingsManager.state.collectAsState()
            val isDark = resolveIsDarkTheme(settings.themeMode)
            var isNowPlayingOpen by remember { mutableStateOf(false) }
            // El reproductor inmersivo siempre usa fondo oscuro: mantener iconos claros mientras esté visible
            val useDarkSystemBars = isDark || isNowPlayingOpen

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
                httpClientProvider = AndroidAppContainer.httpClientProvider,
                onNowPlayingVisibleChange = { visible -> isNowPlayingOpen = visible },
            )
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
