package me.xdan.aperture.data.local

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** the desktop app shipped at schema 8, so its history starts there */
object DesktopMigrations {
    val MIGRATION_8_9 = object : Migration(ProfileMigration.FROM, ProfileMigration.TO) {
        override fun migrate(connection: SQLiteConnection) {
            ProfileMigration.statements().forEach(connection::execSQL)
        }
    }

    val MIGRATION_9_10 = object : Migration(JellyfinMigration.FROM, JellyfinMigration.TO) {
        override fun migrate(connection: SQLiteConnection) {
            JellyfinMigration.statements.forEach(connection::execSQL)
        }
    }

    val MIGRATION_10_11 = object : Migration(LocalMetadataMigration.FROM, LocalMetadataMigration.TO) {
        override fun migrate(connection: SQLiteConnection) {
            LocalMetadataMigration.statements.forEach(connection::execSQL)
        }
    }

    val MIGRATION_11_12 = object : Migration(MissingFilesMigration.FROM, MissingFilesMigration.TO) {
        override fun migrate(connection: SQLiteConnection) {
            MissingFilesMigration.statements.forEach(connection::execSQL)
        }
    }

    val MIGRATION_12_13 = object : Migration(LogoMigration.FROM, LogoMigration.TO) {
        override fun migrate(connection: SQLiteConnection) {
            LogoMigration.statements.forEach(connection::execSQL)
        }
    }

    val ALL_MIGRATIONS = arrayOf(MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13)
}
