package com.ruizurraca.healthmanager.core.data.sync

/**
 * The changes token is too old for the server to resume from, or it no longer covers the classes the
 * app is allowed to read.
 *
 * It is its own type, not an `IllegalArgumentException` with a message, because the recovery is
 * specific and must not depend on string matching: the sync re-reads a window and reconciles
 * orphans instead of failing the type forever.
 *
 * [newClassGranted] tells the recovery whether a class was **added** to the grants. A new class has no
 * history in the old token, so the re-read must cover the full configured range instead of starting
 * from the last success.
 */
class TokenExpiredException(
    message: String,
    val newClassGranted: Boolean = false,
) : Exception(message)
