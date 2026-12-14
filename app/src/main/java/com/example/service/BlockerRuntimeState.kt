package com.example.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BlockerRuntimeStatus(
    val isRunning: Boolean = false,
    val isTestMode: Boolean = false,
    val testSecondsRemaining: Int = 0,
    val activeZoneCount: Int = 0
)

object BlockerRuntimeState {
    private val _status = MutableStateFlow(BlockerRuntimeStatus())
    val status: StateFlow<BlockerRuntimeStatus> = _status.asStateFlow()

    fun update(status: BlockerRuntimeStatus) {
        _status.value = status
    }

    fun reset() {
        _status.value = BlockerRuntimeStatus()
    }
}
