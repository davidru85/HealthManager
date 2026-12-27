package com.ruizurraca.healthmanager.buildlogic

/**
 * The four release signing values, read from `local.properties` first and the environment second.
 *
 * P10-01 forbids a debug-key or unsigned fallback for `release` and `benchmark`: a locally "working"
 * release built with the debug key installs over nothing and cannot be uploaded, so the mistake would
 * only surface at the Play upload. This object therefore fails the **configuration** phase naming the
 * keys that are missing, and never prints a value — not the path, not the alias, not a password.
 *
 * Names only, never contents: the message is build output, and build output ends up in CI logs.
 */
object ReleaseSigning {
    const val KEYSTORE_PATH = "RELEASE_KEYSTORE_PATH"
    const val KEYSTORE_PASSWORD = "RELEASE_KEYSTORE_PASSWORD"
    const val KEY_ALIAS = "RELEASE_KEY_ALIAS"
    const val KEY_PASSWORD = "RELEASE_KEY_PASSWORD"

    private val KEYS = listOf(KEYSTORE_PATH, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD)

    /** The resolved values, or a failure naming exactly the keys that are absent. */
    fun read(
        localProperties: java.util.Properties,
        environment: (String) -> String?,
        resolvePath: (String) -> java.io.File,
    ): Result {
        val missing = KEYS.filter { value(localProperties, environment, it) == null }
        if (missing.isNotEmpty()) {
            return Result.Missing(missing)
        }
        val keystore = resolvePath(value(localProperties, environment, KEYSTORE_PATH)!!)
        if (!keystore.isFile) {
            return Result.KeystoreAbsent(KEYSTORE_PATH)
        }
        return Result.Ok(
            keystorePath = keystore.absolutePath,
            keystorePassword = value(localProperties, environment, KEYSTORE_PASSWORD)!!,
            keyAlias = value(localProperties, environment, KEY_ALIAS)!!,
            keyPassword = value(localProperties, environment, KEY_PASSWORD)!!,
        )
    }

    private fun value(
        localProperties: java.util.Properties,
        environment: (String) -> String?,
        key: String,
    ): String? = localProperties.getProperty(key)?.takeIf { it.isNotBlank() } ?: environment(key)?.takeIf { it.isNotBlank() }

    sealed interface Result {
        data class Ok(
            val keystorePath: String,
            val keystorePassword: String,
            val keyAlias: String,
            val keyPassword: String,
        ) : Result

        /** One or more keys are absent; the names are safe to print, the values would not be. */
        data class Missing(val keys: List<String>) : Result

        /** The path was given but does not point at a readable file. */
        data class KeystoreAbsent(val key: String) : Result
    }
}
