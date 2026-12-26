package com.sentinel.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE emergency_contacts ADD COLUMN user_id INTEGER NOT NULL DEFAULT 0"
        )
        db.execSQL(
            "UPDATE emergency_contacts SET user_id = COALESCE((SELECT MIN(id) FROM users), 0)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_emergency_contacts_user_id " +
                "ON emergency_contacts(user_id)"
        )

        db.execSQL(
            "ALTER TABLE emergency_alerts ADD COLUMN user_id INTEGER NOT NULL DEFAULT 0"
        )
        db.execSQL(
            "UPDATE emergency_alerts SET user_id = COALESCE((SELECT MIN(id) FROM users), 0)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_emergency_alerts_user_id " +
                "ON emergency_alerts(user_id)"
        )
    }
}
