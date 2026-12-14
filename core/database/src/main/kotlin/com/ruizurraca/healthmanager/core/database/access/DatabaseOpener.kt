package com.ruizurraca.healthmanager.core.database.access

import com.ruizurraca.healthmanager.core.database.HealthDatabase

/** Opens the database. P3 supplies the plaintext opener; P9-06 replaces it with encrypted opening. */
fun interface DatabaseOpener {
    suspend fun open(): HealthDatabase
}
