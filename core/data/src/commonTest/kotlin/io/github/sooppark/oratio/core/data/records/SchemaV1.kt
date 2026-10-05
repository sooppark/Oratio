package io.github.sooppark.oratio.core.data.records

/**
 * The database as version 1 of the app left it, copied from `schemas/…/1.json` (the jvm
 * SchemaFilesTest checks that these strings still appear there verbatim).
 */
internal object SchemaV1 {
    const val IDENTITY_HASH = "f0ba4d686db629a692301349f5dc5145"

    const val CREATE_PRAYER_CHECK =
        "CREATE TABLE IF NOT EXISTS `prayer_check` (`prayer_day` TEXT NOT NULL, `item_id` TEXT NOT NULL, " +
            "`checked_at_ms` INTEGER NOT NULL, PRIMARY KEY(`prayer_day`, `item_id`))"

    const val CREATE_MASTER_TABLE = "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)"

    const val INSERT_IDENTITY = "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$IDENTITY_HASH')"
}
