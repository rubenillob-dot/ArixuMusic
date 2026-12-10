package com.imarixu.arixumusic.player

import com.imarixu.arixumusic.domain.player.AudioPlayerController

internal actual fun createWebAudioPlayerController(): AudioPlayerController =
    WebAudioPlayerController()
