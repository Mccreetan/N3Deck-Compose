package io.github.mccreetan.n3deck

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import io.github.mccreetan.n3deck.model.ActionConfig
import io.github.mccreetan.n3deck.model.ControlId
import io.github.mccreetan.n3deck.model.DeckProfile
import io.github.mccreetan.n3deck.usb.N3Session

/**
 * Thin observable facade over the application-scoped DeckRuntime and the
 * persisted repository. All long-lived work belongs to DeckRuntime, never to
 * this ViewModel, so background control keeps working after the UI is closed.
 */
class DeckViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as N3Application
    val runtime = app.runtime
    val repository = app.repository

    val store = repository.store
    val connection = N3Session.state
    val sleeping = N3Session.sleeping
    val previews = runtime.previews
    val activityLog = runtime.activityLog
    val weather = runtime.weather
    val weatherErrors = runtime.weatherErrors
    val accessibilityReady = runtime.accessibilityReady

    fun refreshConnection() = N3Session.refreshConnection()
    fun userConnect() = N3Session.userConnect()
    fun userDisconnect() = N3Session.userDisconnect()
    fun refreshAccessibilityStatus() = runtime.refreshAccessibilityStatus()
    fun clearLog() = runtime.clearLog()
    fun testAction(action: ActionConfig) = runtime.testAction(action)

    fun setActiveProfile(id: String) = repository.setActiveProfile(id)
    fun setAction(control: ControlId, action: ActionConfig) = repository.setAction(control, action)
    fun clearAction(control: ControlId) = repository.clearAction(control)
    fun setBrightness(value: Int) = repository.setBrightness(value)
    fun setAutoConnect(enabled: Boolean) = repository.setAutoConnect(enabled)
    fun addProfile(profile: DeckProfile) = repository.addProfile(profile)
    fun duplicateProfile(id: String) = repository.duplicateProfile(id)
    fun updateProfileMeta(id: String, name: String, accent: Int) = repository.updateProfileMeta(id, name, accent)
    fun deleteProfile(id: String) = repository.deleteProfile(id)
    fun createBlank(name: String, accent: Int, copyFromId: String? = null) = repository.createBlank(name, accent, copyFromId)
    fun applyTemplate(key: String) = repository.applyTemplate(key)
    fun resetToDefaults() = repository.resetToDefaults()
}
