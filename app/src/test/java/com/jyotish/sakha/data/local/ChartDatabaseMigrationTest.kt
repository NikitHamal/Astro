package com.jyotish.sakha.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChartDatabaseMigrationTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ChartDatabase::class.java
    )

    private fun insertV1Chart(
        db: SupportSQLiteDatabase,
        name: String = "Aarav",
        timezone: String = "Asia/Kathmandu"
    ) {
        db.execSQL(
            """
            INSERT INTO charts (
                name, dateTime, latitude, longitude, timezone, location,
                julianDay, ayanamsa, ayanamsaName, ascendant, midheaven,
                planetPositionsJson, houseCuspsJson, houseSystem, createdAt
            ) VALUES (
                ?, '1995-05-15T10:30:00', 27.7172, 85.3240, ?, 'Kathmandu',
                2449852.9375, 23.79, 'Lahiri', 120.5, 30.2,
                '[]', '[]', 'WHOLE_SIGN', 1700000000000
            )
            """.trimIndent(),
            arrayOf(name, timezone)
        )
    }

    @Test
    fun migrate1To2() {
        val dbName = "migration-test-1-2"
        helper.createDatabase(dbName, 1).use { db ->
            insertV1Chart(db)
        }

        helper.runMigrationsAndValidate(dbName, 2, true, ChartDatabase.MIGRATION_1_2).use { db ->
            db.query("SELECT name, gender FROM charts WHERE name = 'Aarav'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Aarav", cursor.getString(0))
                assertEquals("OTHER", cursor.getString(1))
            }
        }
    }

    @Test
    fun migrate2To3() {
        val dbName = "migration-test-2-3"
        helper.createDatabase(dbName, 2).close()
        helper.runMigrationsAndValidate(dbName, 3, true, ChartDatabase.MIGRATION_2_3).close()
    }

    @Test
    fun migrate3To4() {
        val dbName = "migration-test-3-4"
        helper.createDatabase(dbName, 3).close()
        helper.runMigrationsAndValidate(dbName, 4, true, ChartDatabase.MIGRATION_3_4).close()
    }

    @Test
    fun migrate4To5() {
        val dbName = "migration-test-4-5"
        helper.createDatabase(dbName, 4).close()
        helper.runMigrationsAndValidate(dbName, 5, true, ChartDatabase.MIGRATION_4_5).close()
    }

    @Test
    fun migrate5To6() {
        val dbName = "migration-test-5-6"
        helper.createDatabase(dbName, 5).close()
        helper.runMigrationsAndValidate(dbName, 6, true, ChartDatabase.MIGRATION_5_6).close()
    }

    @Test
    fun migrate6To7() {
        val dbName = "migration-test-6-7"
        helper.createDatabase(dbName, 6).use { db ->
            db.execSQL(
                """
                INSERT INTO charts (
                    name, dateTime, latitude, longitude, timezone, location,
                    julianDay, ayanamsa, ayanamsaName, ascendant, midheaven,
                    planetPositionsJson, houseCuspsJson, houseSystem, gender, createdAt
                ) VALUES (
                    'LegacyUser', '1990-01-01T00:00:00', 27.7, 85.3, '', 'Kathmandu',
                    2447892.5, 23.7, 'Lahiri', 90.0, 0.0,
                    '[]', '[]', 'WHOLE_SIGN', 'PREFER_NOT_TO_SAY', 1700000000000
                )
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(dbName, 7, true, ChartDatabase.MIGRATION_6_7).use { db ->
            db.query("SELECT gender, timezone FROM charts WHERE name = 'LegacyUser'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("OTHER", cursor.getString(0))
                assertEquals("UTC", cursor.getString(1))
            }
        }
    }

    @Test
    fun migrate7To8() {
        val dbName = "migration-test-7-8"
        helper.createDatabase(dbName, 7).close()
        helper.runMigrationsAndValidate(dbName, 8, true, ChartDatabase.MIGRATION_7_8).close()
    }

    @Test
    fun migrateAll1To8() {
        val dbName = "migration-test-1-8"
        helper.createDatabase(dbName, 1).use { db ->
            insertV1Chart(db, name = "Maya", timezone = "")
        }

        helper.runMigrationsAndValidate(
            dbName,
            8,
            true,
            *ChartDatabase.ALL_MIGRATIONS
        ).use { db ->
            db.query("SELECT name, gender, timezone FROM charts WHERE name = 'Maya'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Maya", cursor.getString(0))
                assertEquals("OTHER", cursor.getString(1))
                assertEquals("UTC", cursor.getString(2))
            }
        }

        // Open with Room to verify full runtime TableInfo validation against ChartEntity,
        // ConversationEntity, and MessageEntity.
        val roomDb = Room.databaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ChartDatabase::class.java,
            dbName
        )
            .addMigrations(*ChartDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            roomDb.openHelper.writableDatabase
        } finally {
            roomDb.close()
        }
    }

    @Test
    fun migrate5To8PreservesLegacyChatHistory() {
        val dbName = "migration-test-5-8-legacy-chat"
        helper.createDatabase(dbName, 5).use { db ->
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS chat_conversations (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    title TEXT NOT NULL,
                    modelId TEXT NOT NULL,
                    providerId TEXT NOT NULL,
                    profileId INTEGER,
                    createdAt INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL,
                    isPinned INTEGER NOT NULL DEFAULT 0,
                    isArchived INTEGER NOT NULL DEFAULT 0,
                    systemPromptOverride TEXT,
                    messageCount INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS chat_messages (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    conversationId INTEGER NOT NULL,
                    role TEXT NOT NULL,
                    content TEXT NOT NULL,
                    reasoningContent TEXT,
                    toolCallsJson TEXT,
                    toolCallId TEXT,
                    toolsUsedJson TEXT,
                    modelId TEXT,
                    createdAt INTEGER NOT NULL,
                    isStreaming INTEGER NOT NULL DEFAULT 0,
                    errorMessage TEXT,
                    promptTokens INTEGER,
                    completionTokens INTEGER,
                    totalTokens INTEGER,
                    sectionsJson TEXT,
                    FOREIGN KEY (conversationId) REFERENCES chat_conversations(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_chat_messages_conversationId ON chat_messages(conversationId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_chat_messages_createdAt ON chat_messages(createdAt)")

            db.execSQL(
                """
                INSERT INTO chat_conversations (
                    id, title, modelId, providerId, createdAt, updatedAt, isPinned
                ) VALUES (
                    10, 'Birth Chart Reading', 'gpt-4o', 'openai', 1700000100000, 1700000200000, 1
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO chat_conversations (
                    id, title, modelId, providerId, createdAt, updatedAt, isPinned
                ) VALUES (
                    11, '', '', '', 1700000300000, 1700000300000, 0
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                INSERT INTO chat_messages (
                    id, conversationId, role, content, reasoningContent, toolCallsJson, toolCallId, createdAt
                ) VALUES (
                    100, 10, 'user', 'What does my Jupiter dasha mean?', NULL, NULL, NULL, 1700000105000
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO chat_messages (
                    id, conversationId, role, content, reasoningContent, toolCallsJson, toolCallId, createdAt
                ) VALUES (
                    101, 10, 'assistant', 'Jupiter brings growth and wisdom.', 'Checked 9th house', '[]', 'call_1', 1700000110000
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO chat_messages (
                    id, conversationId, role, content, reasoningContent, toolCallsJson, toolCallId, createdAt
                ) VALUES (
                    102, 11, '', 'Fallback role test', NULL, NULL, NULL, 1700000305000
                )
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(
            dbName,
            8,
            true,
            ChartDatabase.MIGRATION_5_6,
            ChartDatabase.MIGRATION_6_7,
            ChartDatabase.MIGRATION_7_8
        ).use { db ->
            // Verify legacy tables were dropped after migration
            db.query(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name IN ('chat_conversations', 'chat_messages')"
            ).use { cursor ->
                assertFalse("Legacy chat tables should be dropped at version 8", cursor.moveToFirst())
            }

            // Verify conversations were preserved into ai_conversations with safe defaults
            db.query(
                "SELECT id, title, providerId, model, createdAt, updatedAt, pinned, qwenChatId, qwenParentId FROM ai_conversations ORDER BY id ASC"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(10L, cursor.getLong(0))
                assertEquals("Birth Chart Reading", cursor.getString(1))
                assertEquals("openai", cursor.getString(2))
                assertEquals("gpt-4o", cursor.getString(3))
                assertEquals(1700000100000L, cursor.getLong(4))
                assertEquals(1700000200000L, cursor.getLong(5))
                assertEquals(1, cursor.getInt(6))
                assertNull(cursor.getString(7))
                assertNull(cursor.getString(8))

                assertTrue(cursor.moveToNext())
                assertEquals(11L, cursor.getLong(0))
                assertEquals("Untitled", cursor.getString(1))
                assertEquals("legacy", cursor.getString(2))
                assertEquals("unknown", cursor.getString(3))
                assertEquals(1700000300000L, cursor.getLong(4))
                assertEquals(1700000300000L, cursor.getLong(5))
                assertEquals(0, cursor.getInt(6))
            }

            // Verify messages were preserved into ai_messages with safe defaults
            db.query(
                "SELECT id, conversationId, role, content, thinking, toolCallsJson, toolCallId, toolName, createdAt FROM ai_messages ORDER BY id ASC"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(100L, cursor.getLong(0))
                assertEquals(10L, cursor.getLong(1))
                assertEquals("user", cursor.getString(2))
                assertEquals("What does my Jupiter dasha mean?", cursor.getString(3))
                assertNull(cursor.getString(4))
                assertEquals(1700000105000L, cursor.getLong(8))

                assertTrue(cursor.moveToNext())
                assertEquals(101L, cursor.getLong(0))
                assertEquals(10L, cursor.getLong(1))
                assertEquals("assistant", cursor.getString(2))
                assertEquals("Jupiter brings growth and wisdom.", cursor.getString(3))
                assertEquals("Checked 9th house", cursor.getString(4))
                assertEquals("[]", cursor.getString(5))
                assertEquals("call_1", cursor.getString(6))
                assertNull(cursor.getString(7))
                assertEquals(1700000110000L, cursor.getLong(8))

                assertTrue(cursor.moveToNext())
                assertEquals(102L, cursor.getLong(0))
                assertEquals(11L, cursor.getLong(1))
                assertEquals("user", cursor.getString(2))
                assertEquals("Fallback role test", cursor.getString(3))
                assertEquals(1700000305000L, cursor.getLong(8))
            }
        }
    }
}
