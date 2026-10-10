package io.github.sooppark.oratio.core.data.records

/**
 * 앱 버전 1이 남긴 데이터베이스다. `schemas/…/1.json`에서 복사했다(이 문자열이 거기에 그대로 있는지
 * jvm SchemaFilesTest가 확인한다).
 */
internal object SchemaV1 {
    const val IDENTITY_HASH = "f0ba4d686db629a692301349f5dc5145"

    const val CREATE_PRAYER_CHECK =
        "CREATE TABLE IF NOT EXISTS `prayer_check` (`prayer_day` TEXT NOT NULL, `item_id` TEXT NOT NULL, " +
            "`checked_at_ms` INTEGER NOT NULL, PRIMARY KEY(`prayer_day`, `item_id`))"

    const val CREATE_MASTER_TABLE = "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)"

    const val INSERT_IDENTITY = "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '$IDENTITY_HASH')"
}
