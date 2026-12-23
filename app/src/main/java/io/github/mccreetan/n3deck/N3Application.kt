package io.github.mccreetan.n3deck

import android.app.Application
import io.github.mccreetan.n3deck.data.DeckRepository
import io.github.mccreetan.n3deck.runtime.DeckRuntime
import io.github.mccreetan.n3deck.usb.N3Session

class N3Application : Application() {
    lateinit var repository: DeckRepository
        private set
    lateinit var runtime: DeckRuntime
        private set

    override fun onCreate() {
        super.onCreate()
        repository = DeckRepository(this)
        N3Session.initialize(this)
        N3Session.autoConnectProvider = { repository.store.value.autoConnect }
        runtime = DeckRuntime(this, repository)
        N3Session.refreshConnection()
    }
}
