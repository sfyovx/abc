package com.twig.fs.smb

import android.util.Log
import com.twig.core.FsException

/** Called on the SMB IO thread so errors are captured before any other native call. */
internal fun <T> smbRequest(
    operation: String,
    failed: (T) -> Boolean,
    error: () -> String,
    denied: () -> Boolean,
    reconnect: () -> Boolean,
    request: () -> T,
    traceId: String? = null,
): T {
    fun log(message: String) {
        if (traceId != null) Log.i("TwigSMB", "NATIVE_REQUEST trace=$traceId $message")
    }
    log("BEGIN operation=$operation")
    val first = request()
    if (!failed(first)) {
        log("FIRST_SUCCESS operation=$operation")
        return first
    }
    val original = error().takeIf { it.isNotBlank() } ?: "$operation failed (result $first)"
    val rejected = denied()
    log("FIRST_FAILURE operation=$operation result=$first error=$original denied=$rejected")
    if (rejected) {
        log("RECONNECT_SKIPPED operation=$operation reason=server_denied")
        throw FsException(original)
    }
    val reconnected = reconnect()
    log("RECONNECT_RESULT operation=$operation success=$reconnected")
    if (!reconnected) throw FsException(original)
    val retry = request()
    if (!failed(retry)) {
        log("RETRY_SUCCESS operation=$operation result=$retry")
        return retry
    }
    val retryError = error().takeIf { it.isNotBlank() }
        ?: "$operation failed (result $retry); $original"
    log("RETRY_FAILURE operation=$operation result=$retry error=$retryError")
    throw FsException(retryError)
}
