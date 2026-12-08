package com.doodlepair.app.util

import kotlin.coroutines.cancellation.CancellationException

/** Like [runCatching], but lets coroutine cancellation propagate instead of swallowing it. */
inline fun <T> runSuspendCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
