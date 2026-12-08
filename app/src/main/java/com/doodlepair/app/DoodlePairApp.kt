package com.doodlepair.app

import android.app.Application
import android.content.Context
import com.doodlepair.app.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DoodlePairApp : Application() {

    lateinit var container: AppContainer
        private set

    /** Lives as long as the process, which is exactly how long presence should be tracked. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AppCheckInstaller.install()
        appScope.launch { container.pairingRepository.trackPresence() }
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as DoodlePairApp).container
