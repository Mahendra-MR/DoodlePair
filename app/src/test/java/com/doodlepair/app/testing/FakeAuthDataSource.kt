package com.doodlepair.app.testing

import com.doodlepair.app.data.remote.AuthDataSource

class FakeAuthDataSource(var userId: String = ME) : AuthDataSource {

    override suspend fun requireUserId(): String = userId

    companion object {
        const val ME = "me"
        const val PARTNER = "partner"
    }
}
