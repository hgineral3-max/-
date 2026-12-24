package com.example.service

import com.example.data.model.TasbihLiveState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Shared in-process state hub keeping ForegroundService, FloatingBubbleController,
 * MainActivity, and TasbihViewModel synchronized with zero latency.
 */
object TasbihStateHub {
    private val _state = MutableStateFlow(TasbihLiveState())
    val state: StateFlow<TasbihLiveState> = _state.asStateFlow()

    fun update(transform: (TasbihLiveState) -> TasbihLiveState) {
        _state.update(transform)
    }

    fun current(): TasbihLiveState = _state.value
}
