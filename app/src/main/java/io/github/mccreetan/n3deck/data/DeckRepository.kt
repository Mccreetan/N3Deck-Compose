package io.github.mccreetan.n3deck.data

import android.content.Context
import io.github.mccreetan.n3deck.model.ActionConfig
import io.github.mccreetan.n3deck.model.ActionType
import io.github.mccreetan.n3deck.model.ControlId
import io.github.mccreetan.n3deck.model.DeckProfile
import io.github.mccreetan.n3deck.model.DeckStore
import io.github.mccreetan.n3deck.model.DefaultProfiles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Single source of truth for scenes, bindings and global N3 settings.
 * Small enough to persist synchronously as one JSON document in SharedPreferences.
 */
class DeckRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val _store = MutableStateFlow(load())
    val store: StateFlow<DeckStore> = _store.asStateFlow()

    private fun load(): DeckStore {
        val raw = prefs.getString(KEY_STORE, null)
        if (raw != null) {
            runCatching { json.decodeFromString<DeckStore>(raw) }
                .getOrNull()
                ?.takeIf { it.profiles.isNotEmpty() && it.activeProfileId.isNotBlank() }
                ?.let { return it }
        }
        return DefaultProfiles.initialStore()
    }

    private fun persist(value: DeckStore) {
        _store.value = value
        prefs.edit().putString(KEY_STORE, json.encodeToString(value)).apply()
    }

    fun setActiveProfile(id: String) {
        val current = _store.value
        if (current.profiles.any { it.id == id } && current.activeProfileId != id) {
            persist(current.copy(activeProfileId = id))
        }
    }

    fun setAction(control: ControlId, action: ActionConfig) {
        val current = _store.value
        val profile = current.active()
        val updated = profile.copy(bindings = profile.bindings + (control.name to action))
        persist(current.copy(profiles = current.profiles.map { if (it.id == profile.id) updated else it }))
    }

    fun clearAction(control: ControlId) = setAction(control, ActionConfig())

    fun setBrightness(value: Int) {
        val current = _store.value
        val clamped = value.coerceIn(0, 100)
        if (current.brightness != clamped) persist(current.copy(brightness = clamped))
    }

    fun setAutoConnect(enabled: Boolean) {
        val current = _store.value
        if (current.autoConnect != enabled) persist(current.copy(autoConnect = enabled))
    }

    fun addProfile(profile: DeckProfile, activate: Boolean = false) {
        val current = _store.value
        val unique = uniqueName(profile.name, current.profiles.map { it.name })
        val added = profile.copy(id = UUID.randomUUID().toString(), name = unique, builtIn = false)
        persist(current.copy(profiles = current.profiles + added, activeProfileId = if (activate) added.id else current.activeProfileId))
    }

    fun duplicateProfile(id: String) {
        val current = _store.value
        val source = current.profiles.firstOrNull { it.id == id } ?: return
        addProfile(source.copy(name = "${source.name} 副本", builtIn = false))
    }

    fun updateProfileMeta(id: String, name: String, accent: Int) {
        val trimmed = name.trim().ifBlank { "未命名场景" }
        val current = _store.value
        persist(current.copy(profiles = current.profiles.map {
            if (it.id == id) it.copy(name = trimmed, accent = accent, builtIn = false) else it
        }))
    }

    fun deleteProfile(id: String) {
        val current = _store.value
        if (current.profiles.size <= 1) return
        val remaining = current.profiles.filterNot { it.id == id }
        if (remaining.size == current.profiles.size) return
        val active = if (current.activeProfileId == id) remaining.first().id else current.activeProfileId
        persist(current.copy(profiles = remaining, activeProfileId = active))
    }

    fun createBlank(name: String, accent: Int, copyFromId: String? = null) {
        val current = _store.value
        val template = current.profiles.firstOrNull { it.id == copyFromId }
        val profile = DeckProfile(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "新场景" },
            accent = accent,
            bindings = template?.bindings ?: emptyMap(),
            builtIn = false
        )
        addProfile(profile, activate = true)
    }

    fun applyTemplate(key: String) {
        val template = DefaultProfiles.templates.firstOrNull { it.key == key } ?: return
        addProfile(template.make(), activate = false)
    }

    fun resetToDefaults() {
        persist(DefaultProfiles.initialStore())
    }

    fun switchSceneBy(offset: Int) {
        val current = _store.value
        if (current.profiles.isEmpty()) return
        val index = current.profiles.indexOfFirst { it.id == current.activeProfileId }.coerceAtLeast(0)
        val next = current.profiles[Math.floorMod(index + offset, current.profiles.size)]
        setActiveProfile(next.id)
    }

    private fun uniqueName(base: String, existing: List<String>): String {
        if (base !in existing) return base
        var i = 2
        while ("$base $i" in existing) i++
        return "$base $i"
    }

    companion object {
        private const val PREFS = "n3deck_store"
        private const val KEY_STORE = "deck_store_v1"
    }
}
