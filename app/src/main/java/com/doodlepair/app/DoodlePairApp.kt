package com.doodlepair.app

import android.app.Application
import android.content.Context
import com.doodlepair.app.di.AppContainer

class DoodlePairApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as DoodlePairApp).container
