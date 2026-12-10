package com.imarixu.arixumusic

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        AndroidAppContainer.ensureInitialized(applicationContext)

        setContent {
            ArixuMusicApp(
                playerManager = AndroidAppContainer.playerManager,
                catalogRepository = AndroidAppContainer.catalogRepository,
                libraryManager = AndroidAppContainer.libraryManager,
                httpClientProvider = AndroidAppContainer.httpClientProvider,
            )
        }
    }
}
