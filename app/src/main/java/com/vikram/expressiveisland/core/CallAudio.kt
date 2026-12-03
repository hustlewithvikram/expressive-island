package com.vikram.expressiveisland.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.content.getSystemService
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Live in-call audio controls for the expanded phone tile.
 *
 * State is refreshed from AudioManager whenever the call card opens because the dialer's own
 * in-call screen may change mute or speaker routing while our overlay is not visible.
 */
object CallAudioBus {
    private val _muted = MutableStateFlow(false)
    val muted: StateFlow<Boolean> = _muted.asStateFlow()

    private val _speakerOn = MutableStateFlow(false)
    val speakerOn: StateFlow<Boolean> = _speakerOn.asStateFlow()

    private val _bluetoothOn = MutableStateFlow(false)
    val bluetoothOn: StateFlow<Boolean> = _bluetoothOn.asStateFlow()

    private val _bluetoothAvailable = MutableStateFlow(false)
    val bluetoothAvailable: StateFlow<Boolean> = _bluetoothAvailable.asStateFlow()

    fun refresh(context: Context) {
        val audio = context.getSystemService<AudioManager>() ?: return
        _muted.value = runCatching { audio.isMicrophoneMute }.getOrDefault(false)
        _speakerOn.value = runCatching { audio.isSpeakerOnCompat() }.getOrDefault(false)
        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            _bluetoothAvailable.value = runCatching { audio.hasBluetoothCommunicationDevice() }.getOrDefault(false)
            _bluetoothOn.value = runCatching { audio.isBluetoothCommunicationDevice() }.getOrDefault(false)
        } else {
            _bluetoothAvailable.value = false
            _bluetoothOn.value = false
        }
    }

    fun toggleMute(context: Context) {
        val audio = context.getSystemService<AudioManager>() ?: return
        runCatching { audio.isMicrophoneMute = !audio.isMicrophoneMute }
        _muted.value = runCatching { audio.isMicrophoneMute }.getOrDefault(_muted.value)
    }

    fun toggleSpeaker(context: Context) {
        val audio = context.getSystemService<AudioManager>() ?: return
        runCatching { audio.setSpeakerOnCompat(!audio.isSpeakerOnCompat()) }
        _speakerOn.value = runCatching { audio.isSpeakerOnCompat() }.getOrDefault(_speakerOn.value)
    }

    fun toggleBluetooth(context: Context) {
        val audio = context.getSystemService<AudioManager>() ?: return
        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val current = audio.communicationDevice
                val bluetoothTypes = setOf(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLE_HEADSET)
                if (current?.type?.let { it in bluetoothTypes } == true) {
                    audio.clearCommunicationDevice()
                } else {
                    audio.availableCommunicationDevices
                        .firstOrNull { it.type in bluetoothTypes }
                        ?.let(audio::setCommunicationDevice)
                }
            } else {
                @Suppress("DEPRECATION")
                if (audio.isBluetoothScoOn) {
                    @Suppress("DEPRECATION")
                    audio.stopBluetoothSco()
                    @Suppress("DEPRECATION")
                    audio.isBluetoothScoOn = false
                } else {
                    @Suppress("DEPRECATION")
                    audio.startBluetoothSco()
                    @Suppress("DEPRECATION")
                    audio.isBluetoothScoOn = true
                }
            }
        }
        _bluetoothAvailable.value = runCatching { audio.hasBluetoothCommunicationDevice() }.getOrDefault(false)
        _bluetoothOn.value = runCatching { audio.isBluetoothCommunicationDevice() }.getOrDefault(false)
    }

    private fun AudioManager.hasBluetoothCommunicationDevice(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            availableCommunicationDevices.any {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            }
        } else {
            @Suppress("DEPRECATION")
            isBluetoothScoAvailableOffCall
        }

    private fun AudioManager.isBluetoothCommunicationDevice(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            communicationDevice?.type?.let {
                it == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || it == AudioDeviceInfo.TYPE_BLE_HEADSET
            } == true
        } else {
            @Suppress("DEPRECATION")
            isBluetoothScoOn
        }

    private fun AudioManager.isSpeakerOnCompat(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            communicationDevice?.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        } else {
            @Suppress("DEPRECATION")
            isSpeakerphoneOn
        }

    private fun AudioManager.setSpeakerOnCompat(enabled: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (enabled) {
                availableCommunicationDevices
                    .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    ?.let(::setCommunicationDevice)
            } else {
                clearCommunicationDevice()
            }
        } else {
            @Suppress("DEPRECATION")
            isSpeakerphoneOn = enabled
        }
    }
}
