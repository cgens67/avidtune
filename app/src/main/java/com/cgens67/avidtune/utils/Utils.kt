package com.cgens67.avidtune.utils

import android.util.Log
import kotlinx.coroutines.CancellationException

fun reportException(throwable: Throwable) {
    if (throwable is CancellationException) return
    throwable.printStackTrace()
    LogManager.log(
        priority = Log.ERROR,
        tag = "Exception",
        message = throwable.localizedMessage ?: throwable.message ?: "Exception occurred",
        t = throwable
    )
}
