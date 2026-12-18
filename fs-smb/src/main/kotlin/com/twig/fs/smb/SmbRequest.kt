package com.twig.fs.smb

import com.twig.core.FsException

/** Called on the SMB IO thread so errors are captured before any other native call. */
internal fun <T> smbRequest(
    operation: String,
    failed: (T) -> Boolean,
    error: () -> String,
    denied: () -> Boolean,
    reconnect: () -> Boolean,
    request: () -> T,
): T {
    val first = request()
    if (!failed(first)) return first
    val original = error().takeIf { it.isNotBlank() } ?: "$operation failed (result $first)"
    if (denied() || !reconnect()) throw FsException(original)
    val retry = request()
    if (!failed(retry)) return retry
    throw FsException(error().takeIf { it.isNotBlank() }
        ?: "$operation failed (result $retry); $original")
}


/**
 * A successful SMB directory open can still produce an empty listing. Treat one empty
 * result as potentially transient (for example, immediately after opening a saved
 * location) and confirm it with one fresh request after a short settling interval.
 * A second empty result is accepted as a genuinely empty directory. Exceptions from
 * either request are deliberately propagated; failures must never become empty lists.
 */
internal fun <T> smbListWithEmptyRetry(
    operation: String,
    delayMillis: Long = 250L,
    pause: (Long) -> Unit = { Thread.sleep(it) },
    request: () -> List<T>,
): List<T> {
    val first = request()
    if (first.isNotEmpty()) return first

    try {
        pause(delayMillis)
    } catch (e: InterruptedException) {
        Thread.currentThread().interrupt()
        throw FsException("$operation interrupted while confirming an empty listing", e)
    }

    return request()
}
