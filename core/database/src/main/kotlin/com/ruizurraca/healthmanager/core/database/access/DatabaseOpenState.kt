package com.ruizurraca.healthmanager.core.database.access

/** Why opening the database failed, when the cause is known. */
enum class DatabaseOpenState { OPEN, OPEN_FAILED, KEY_LOST }
