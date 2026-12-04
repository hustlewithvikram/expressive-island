package com.vikram.expressiveisland.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TorchState(
    val isOn: Boolean = false,
    val cameraId: String? = null,
    val strengthLevel: Int = 1,
    val maxStrengthLevel: Int = 1,
)

/** Shared torch state fed by the system camera callback and used by the expanded island controls. */
object TorchStateBus {
    private val _state = MutableStateFlow(TorchState())
    val state: StateFlow<TorchState> = _state.asStateFlow()

    private val _on = MutableStateFlow(false)
    val on: StateFlow<Boolean> = _on.asStateFlow()

    fun update(on: Boolean) {
        _on.value = on
        _state.value = _state.value.copy(isOn = on)
    }

    fun updateDetails(cameraId: String, on: Boolean, strengthLevel: Int = 1, maxStrengthLevel: Int = 1) {
        val max = maxStrengthLevel.coerceAtLeast(1)
        _on.value = on
        _state.value = TorchState(on, cameraId, strengthLevel.coerceIn(1, max), max)
    }
}