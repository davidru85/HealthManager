package com.ruizurraca.healthmanager.core.data.sync

/**
 * The changes token is too old for the server to resume from.
 *
 * It is its own type, not an `IllegalArgumentException` with a message, because the recovery is
 * specific and must not depend on string matching: the sync re-reads a window and reconciles
 * orphans instead of failing the type forever.
 */
class TokenExpiredException(
    message: String,
) : Exception(message)
