package io.github.mccreetan.n3deck.usb

sealed interface N3ConnectionState {
    data object Disconnected : N3ConnectionState
    data class AwaitingPermission(val deviceName: String) : N3ConnectionState
    data class PermissionDenied(val deviceName: String) : N3ConnectionState
    data class Connecting(val deviceName: String) : N3ConnectionState
    data class Connected(
        val serial: String,
        val deviceName: String,
        val connectedAt: Long
    ) : N3ConnectionState
    data class Error(val message: String) : N3ConnectionState
}

val N3ConnectionState.isConnected: Boolean get() = this is N3ConnectionState.Connected
val N3ConnectionState.isBusy: Boolean get() = this is N3ConnectionState.Connecting
