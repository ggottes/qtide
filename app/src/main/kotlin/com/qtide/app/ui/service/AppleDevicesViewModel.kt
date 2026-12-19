package com.qtide.app.ui.service

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qtide.app.QtideApplication
import com.qtide.app.R
import com.qtide.core.sources.apple.AppleDeviceSlots
import com.qtide.core.sources.apple.AppleException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Screen state of the Apple Music device-slot manager. */
sealed interface AppleDevicesState {
    data object Loading : AppleDevicesState
    data class Loaded(val info: AppleDeviceSlots) : AppleDevicesState
    data class Failed(
        @param:StringRes val messageRes: Int,
        /** True when signing in again is the remedy (missing/expired session or Apple 5008). */
        val needsSignIn: Boolean = false,
    ) : AppleDevicesState
}

/**
 * Loads the Apple devices associated with the signed-in Apple ID through
 * [com.qtide.core.sources.apple.AppleEngine.deviceSlots] and unbinds one slot only after the
 * screen's confirmation dialog. A slot matching this app's device identity and cooldown-locked
 * slots are never unbound. No device GUIDs reach the UI or logs.
 */
class AppleDevicesViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as QtideApplication).container

    private val _state = MutableStateFlow<AppleDevicesState>(AppleDevicesState.Loading)
    val state: StateFlow<AppleDevicesState> = _state.asStateFlow()

    private val _removing = MutableStateFlow<Int?>(null)
    val removing: StateFlow<Int?> = _removing.asStateFlow()

    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    /** One-shot string resources for the screen's Snackbar. */
    val messages: SharedFlow<Int> = _messages.asSharedFlow()

    private var loadJob: Job? = null

    /** Reloads when the screen resumes: first entry, or after returning from sign-in. */
    fun onResume() {
        val current = _state.value
        if (current is AppleDevicesState.Loading ||
            (current is AppleDevicesState.Failed && current.needsSignIn)
        ) {
            refresh()
        }
    }

    /** Reloads the device-slot list; concurrent calls while a load is running are ignored. */
    fun refresh() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            _state.value = AppleDevicesState.Loading
            val outcome = withContext(Dispatchers.IO) {
                try {
                    Result.success(container.appleEngine.deviceSlots())
                } catch (e: AppleException) {
                    Result.failure(e)
                } catch (e: Exception) {
                    Result.failure(AppleException("upstream_error", e.message.orEmpty(), e))
                }
            }
            _state.value = outcome.fold(
                onSuccess = { AppleDevicesState.Loaded(it) },
                onFailure = { failureState(it as? AppleException) },
            )
        }
    }

    /**
     * Unbinds the slot at [index] after the screen collected an explicit confirmation.
     * Refuses the current device and locked slots again on the Python side.
     */
    fun unbind(index: Int) {
        if (_removing.value != null) return
        val loaded = _state.value as? AppleDevicesState.Loaded ?: return
        val slot = loaded.info.slots.firstOrNull { it.index == index } ?: return
        if (slot.currentDevice || !slot.removable) return
        viewModelScope.launch {
            _removing.value = index
            val error = withContext(Dispatchers.IO) {
                try {
                    container.appleEngine.unbindDeviceSlot(index)
                    null
                } catch (e: AppleException) {
                    e
                } catch (e: Exception) {
                    AppleException("upstream_error", e.message.orEmpty(), e)
                }
            }
            _removing.value = null
            if (error == null) {
                _messages.tryEmit(R.string.apple_devices_removed)
                refresh()
                return@launch
            }
            when (error.code) {
                "signed_out" -> _state.value = AppleDevicesState.Failed(
                    R.string.apple_devices_error_signed_out,
                    needsSignIn = true,
                )
                "reauth" -> _state.value = AppleDevicesState.Failed(
                    R.string.apple_devices_error_reauth,
                    needsSignIn = true,
                )
                "locked" -> {
                    _messages.tryEmit(R.string.apple_devices_error_locked)
                    refresh()
                }
                "current_device" -> _messages.tryEmit(R.string.apple_devices_error_current)
                "network" -> _messages.tryEmit(R.string.apple_devices_error_network)
                "bad_request" -> {
                    _messages.tryEmit(R.string.apple_devices_error_remove_generic)
                    refresh()
                }
                else -> _messages.tryEmit(R.string.apple_devices_error_remove_generic)
            }
        }
    }

    private fun failureState(e: AppleException?): AppleDevicesState.Failed = when (e?.code) {
        "signed_out" -> AppleDevicesState.Failed(R.string.apple_devices_error_signed_out, needsSignIn = true)
        "reauth" -> AppleDevicesState.Failed(R.string.apple_devices_error_reauth, needsSignIn = true)
        "network" -> AppleDevicesState.Failed(R.string.apple_devices_error_network)
        else -> AppleDevicesState.Failed(R.string.apple_devices_error_generic)
    }
}
