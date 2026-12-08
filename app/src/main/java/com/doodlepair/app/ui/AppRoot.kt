package com.doodlepair.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.doodlepair.app.ui.home.HomeRoute
import com.doodlepair.app.ui.pairing.PairingRoute

@Composable
fun AppRoot(viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory)) {
    val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
    when (sessionState) {
        SessionState.Loading -> LoadingScreen()
        SessionState.Unpaired -> PairingRoute()
        is SessionState.Paired -> HomeRoute()
    }
}

@Composable
private fun LoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
