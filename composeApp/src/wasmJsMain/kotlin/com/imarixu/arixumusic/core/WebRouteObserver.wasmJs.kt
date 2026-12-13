package com.imarixu.arixumusic.core

import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.w3c.dom.events.Event

actual fun observeWebLocationRoute(scope: CoroutineScope): StateFlow<String?> {
    val flow = MutableStateFlow(currentHashRoute())
    val listener: (Event) -> Unit = {
        flow.value = currentHashRoute()
    }
    window.addEventListener("hashchange", listener)
    return flow.asStateFlow()
}

private fun currentHashRoute(): String? =
    window.location.hash.takeIf { it.isNotBlank() && it != "#" && it != "#/" }
