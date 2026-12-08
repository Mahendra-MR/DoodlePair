package com.doodlepair.app.ui

import androidx.annotation.StringRes
import androidx.test.platform.app.InstrumentationRegistry

/** Looks up app strings, so tests find buttons by the same text users see. */
fun string(@StringRes id: Int, vararg args: Any): String =
    InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)
