package com.imarixu.arixumusic

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.imarixu.arixumusic.ui.theme.resolveIsDarkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        AndroidAppContainer.ensureInitialized(applicationContext)

        setContent {
            val settings by AndroidAppContainer.settingsManager.state.collectAsState()
            val isDark = resolveIsDarkTheme(settings.themeMode)

            SideEffect {
                val barStyle = if (isDark) {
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
            )
        }
    }
}
