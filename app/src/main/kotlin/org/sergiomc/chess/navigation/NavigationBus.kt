package org.sergiomc.chess.navigation

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object NavigationBus {
    // SharedFlow es perfecto para eventos "disparar y olvidar"
    private val _events = MutableSharedFlow<NavigationBusEvent>(extraBufferCapacity = 1)
    val events = _events.asSharedFlow()

    suspend fun sendEvent(event: NavigationBusEvent) {
        _events.emit(event)
    }
}

enum class NavigationBusEvent {
    OPEN_POSITIONS
}