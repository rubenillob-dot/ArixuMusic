package com.imarixu.arixumusic

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.imarixu.arixumusic.data.repository.MockCatalogRepository
import com.imarixu.arixumusic.domain.library.LibraryManager
import com.imarixu.arixumusic.domain.player.PlayerManager
import com.imarixu.arixumusic.player.createWebAudioPlayerController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val catalogRepository = MockCatalogRepository()
    val libraryManager = LibraryManager()
    val playerManager = PlayerManager(
        controller = createWebAudioPlayerController(),
        scope = appScope,
    )

    ComposeViewport {
        ArixuMusicApp(
            playerManager = playerManager,
            catalogRepository = catalogRepository,
            libraryManager = libraryManager,
        )
    }
}
