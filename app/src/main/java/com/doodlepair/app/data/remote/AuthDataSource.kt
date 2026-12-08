package com.doodlepair.app.data.remote

interface AuthDataSource {

    /** Returns the current user id, signing in anonymously the first time. */
    suspend fun requireUserId(): String
}
