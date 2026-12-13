package com.heykay.snapkeymap

import android.app.Application
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

class SnapKeyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SnapEngine.init(this)
        // Keeps the experimental profile widget in step with the app.
        SnapEngine.store.config
            .map { Triple(it.experimental, it.exp.activeProfile, it.exp.profiles.map(Profile::name)) }
            .distinctUntilChanged()
            .drop(1)
            .onEach { runCatching { ProfileWidget.refresh(this) } }
            .launchIn(MainScope())
    }
}
