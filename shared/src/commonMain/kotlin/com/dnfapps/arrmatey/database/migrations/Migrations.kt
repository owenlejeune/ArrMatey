package com.dnfapps.arrmatey.database.migrations

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

private val MIGRATION_1_2 =
    object : Migration(1, 2) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                "ALTER TABLE instances ADD COLUMN headers TEXT NOT NULL DEFAULT '[]'",
            )
        }
    }

private val MIGRATION_2_3 =
    object : Migration(2, 3) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                """
                ALTER TABLE instances
                ADD COLUMN localNetworkEnabled INTEGER NOT NULL DEFAULT 0
                """.trimIndent(),
            )

            connection.execSQL(
                """
                ALTER TABLE instances
                ADD COLUMN localNetworkEndpoint TEXT DEFAULT NULL
                """.trimIndent(),
            )

            connection.execSQL(
                """
                ALTER TABLE instances
                ADD COLUMN localNetworkSsid TEXT DEFAULT NULL
                """.trimIndent(),
            )
        }
    }

private val MIGRATION_3_4 =
    object : Migration(3, 4) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `download_clients` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `type` TEXT NOT NULL,
                    `label` TEXT NOT NULL,
                    `url` TEXT NOT NULL,
                    `username` TEXT NOT NULL DEFAULT '',
                    `password` TEXT NOT NULL DEFAULT '',
                    `apiKey` TEXT NOT NULL DEFAULT '',
                    `enabled` INTEGER NOT NULL,
                    `selected` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_download_clients_url` ON `download_clients` (`url`)",
            )
            connection.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_download_clients_label` ON `download_clients` (`label`)",
            )
        }
    }

private val MIGRATION_4_5 =
    object : Migration(4, 5) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                "ALTER TABLE download_clients ADD COLUMN headers TEXT NOT NULL DEFAULT '[]'",
            )
        }
    }

private val MIGRATION_5_6 =
    object : Migration(5, 6) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS custom_webpages (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    url TEXT NOT NULL,
                    headers TEXT NOT NULL DEFAULT '[]'
                )
                """.trimIndent(),
            )
        }
    }

private val MIGRATION_6_7 =
    object : Migration(6, 7) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                """
                ALTER TABLE instances ADD COLUMN notificationsEnabled INTEGER NOT NULL DEFAULT 0
                """.trimIndent(),
            )
        }
    }

private val MIGRATION_7_8 =
    object : Migration(7, 8) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE instances ADD COLUMN localNetworkSsids TEXT NOT NULL DEFAULT '[]'")

            // Migrate existing SSID to the new list format
            connection.execSQL(
                "UPDATE instances SET localNetworkSsids = '[\"' || localNetworkSsid || '\"]' WHERE localNetworkSsid IS NOT NULL AND localNetworkSsid != ''",
            )

            connection.execSQL("ALTER TABLE instances DROP COLUMN localNetworkSsid")
        }
    }

private val MIGRATION_8_9 =
    object : Migration(8, 9) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE instances ADD COLUMN noApiKeyRequired INTEGER NOT NULL DEFAULT 0")
            connection.execSQL("ALTER TABLE download_clients ADD COLUMN noApiKeyRequired INTEGER NOT NULL DEFAULT 0")
        }
    }

private val MIGRATION_9_10 =
    object : Migration(9, 10) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE download_clients DROP COLUMN enabled")
        }
    }

private val MIGRATION_10_11 =
    object : Migration(10, 11) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE download_clients ADD COLUMN localNetworkEnabled INTEGER NOT NULL DEFAULT 0")
            connection.execSQL("ALTER TABLE download_clients ADD COLUMN localNetworkSsids TEXT NOT NULL DEFAULT '[]'")
            connection.execSQL("ALTER TABLE download_clients ADD COLUMN localNetworkEndpoint TEXT DEFAULT NULL")
        }
    }

private val MIGRATION_11_12 =
    object : Migration(11, 12) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("UPDATE instances SET type = 'Bookshelf' WHERE type = 'Booksehelf'")
        }
    }

private val MIGRATION_12_13 =
    object : Migration(12, 13) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE custom_webpages ADD COLUMN allowSelfSignedCerts INTEGER NOT NULL DEFAULT 0")
        }
    }

private val MIGRATION_13_14 =
    object : Migration(13, 14) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE download_clients ADD COLUMN showExternalIpAddress INTEGER NOT NULL DEFAULT 0")
        }
    }

private val MIGRATION_14_15 =
    object : Migration(14, 15) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS wol_devices (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    macAddress TEXT NOT NULL,
                    ipAddress TEXT DEFAULT NULL,
                    port INTEGER NOT NULL DEFAULT 9
                )
                """.trimIndent(),
            )
        }
    }

private val MIGRATION_15_16 =
    object : Migration(15, 16) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE instances ADD COLUMN seerrAuthType TEXT NOT NULL DEFAULT 'ApiKey'")
            connection.execSQL("ALTER TABLE instances ADD COLUMN sessionToken TEXT NOT NULL DEFAULT ''")
        }
    }

private val MIGRATION_16_17 =
    object : Migration(16, 17) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `media_server_integrations` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `serverType` TEXT NOT NULL,
                    `label` TEXT NOT NULL,
                    `url` TEXT NOT NULL,
                    `token` TEXT NOT NULL,
                    `userId` TEXT,
                    `username` TEXT,
                    `clientIdentifier` TEXT NOT NULL,
                    `serverId` TEXT,
                    `enabled` INTEGER NOT NULL,
                    `localNetworkEnabled` INTEGER NOT NULL,
                    `localNetworkSsids` TEXT NOT NULL,
                    `localNetworkEndpoint` TEXT,
                    `headers` TEXT NOT NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_media_server_integrations_serverType` ON `media_server_integrations` (`serverType`)",
            )
        }
    }

private val MIGRATION_17_18 =
    object : Migration(17, 18) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                "ALTER TABLE instances ADD COLUMN tlsTrustMode TEXT NOT NULL DEFAULT 'SystemDefault'",
            )
            connection.execSQL(
                "ALTER TABLE instances ADD COLUMN customCaCertificate TEXT DEFAULT NULL",
            )
            connection.execSQL(
                "ALTER TABLE download_clients ADD COLUMN tlsTrustMode TEXT NOT NULL DEFAULT 'SystemDefault'",
            )
            connection.execSQL(
                "ALTER TABLE download_clients ADD COLUMN customCaCertificate TEXT DEFAULT NULL",
            )
            connection.execSQL(
                "ALTER TABLE media_server_integrations ADD COLUMN tlsTrustMode TEXT NOT NULL DEFAULT 'SystemDefault'",
            )
            connection.execSQL(
                "ALTER TABLE media_server_integrations ADD COLUMN customCaCertificate TEXT DEFAULT NULL",
            )
            connection.execSQL(
                "ALTER TABLE custom_webpages ADD COLUMN tlsTrustMode TEXT NOT NULL DEFAULT 'SystemDefault'",
            )
            connection.execSQL(
                "ALTER TABLE custom_webpages ADD COLUMN customCaCertificate TEXT DEFAULT NULL",
            )
        }
    }

val migrations =
    arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4,
        MIGRATION_4_5,
        MIGRATION_5_6,
        MIGRATION_6_7,
        MIGRATION_7_8,
        MIGRATION_8_9,
        MIGRATION_9_10,
        MIGRATION_10_11,
        MIGRATION_11_12,
        MIGRATION_12_13,
        MIGRATION_13_14,
        MIGRATION_14_15,
        MIGRATION_15_16,
        MIGRATION_16_17,
        MIGRATION_17_18,
    )
