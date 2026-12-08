package com.doodlepair.app.data.remote

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await

class FirebaseAuthDataSource(private val auth: FirebaseAuth) : AuthDataSource {

    override suspend fun requireUserId(): String {
        auth.currentUser?.let { return it.uid }
        val user = auth.signInAnonymously().await().user
        return checkNotNull(user) { "Anonymous sign-in returned no user" }.uid
    }
}
