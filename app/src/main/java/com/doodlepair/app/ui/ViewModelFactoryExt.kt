package com.doodlepair.app.ui

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.doodlepair.app.DoodlePairApp
import com.doodlepair.app.di.AppContainer

/** Keeps UI state alive briefly across configuration changes without leaking work in the background. */
internal const val STATE_STOP_TIMEOUT_MS = 5_000L

internal fun CreationExtras.appContainer(): AppContainer =
    (checkNotNull(this[APPLICATION_KEY]) as DoodlePairApp).container
