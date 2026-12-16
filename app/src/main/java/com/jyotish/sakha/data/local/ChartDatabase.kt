package com.jyotish.sakha.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ChartEntity::class, ConversationEntity::class, MessageEntity::class],
    version = 8,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class ChartDatabase : RoomDatabase() {
    abstract fun chartDao(): ChartDao
    abstract fun conversationDao(): ConversationDao

    companion object {
        @Volatile
        private var INSTANCE: ChartDatabase? = null

        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE charts ADD COLUMN gender TEXT NOT NULL DEFAULT 'OTHER'")
            }
        }

        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) = Unit
        }

        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) = Unit
        }

        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_charts_createdAt ON charts(createdAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_charts_name ON charts(name)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_charts_location ON charts(location)")
            }
        }

        internal val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Preserve legacy chat_conversations and chat_messages tables so MIGRATION_7_8
                // can migrate existing rows into ai_conversations and ai_messages before dropping them.
            }
        }

        internal val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE charts SET gender = 'OTHER' WHERE gender IS NULL OR gender = '' OR gender = 'PREFER_NOT_TO_SAY'")
                db.execSQL("UPDATE charts SET timezone = 'UTC' WHERE timezone IS NULL OR timezone = ''")
            }
        }

        internal val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS ai_conversations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        providerId TEXT NOT NULL,
                        model TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        pinned INTEGER NOT NULL,
                        qwenChatId TEXT,
                        qwenParentId TEXT
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ai_conversations_updatedAt ON ai_conversations(updatedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ai_conversations_providerId ON ai_conversations(providerId)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS ai_messages (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        conversationId INTEGER NOT NULL,
                        role TEXT NOT NULL,
                        content TEXT NOT NULL,
                        thinking TEXT,
                        toolCallsJson TEXT,
                        toolCallId TEXT,
                        toolName TEXT,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY (conversationId) REFERENCES ai_conversations(id) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ai_messages_conversationId ON ai_messages(conversationId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ai_messages_createdAt ON ai_messages(createdAt)")

                migrateLegacyChatTables(db)

                db.execSQL("DROP TABLE IF EXISTS chat_messages")
                db.execSQL("DROP TABLE IF EXISTS chat_conversations")
                db.execSQL("DROP INDEX IF EXISTS index_chat_messages_conversationId")
                db.execSQL("DROP INDEX IF EXISTS index_chat_messages_createdAt")
            }
        }

        internal val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8
        )

        private fun tableExists(db: SupportSQLiteDatabase, tableName: String): Boolean {
            db.query(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?",
                arrayOf(tableName)
            ).use { cursor ->
                return cursor.moveToFirst()
            }
        }

        private fun getTableColumns(db: SupportSQLiteDatabase, tableName: String): Set<String> {
            val columns = mutableSetOf<String>()
            db.query("PRAGMA table_info($tableName)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIndex >= 0) {
                        columns.add(cursor.getString(nameIndex))
                    }
                }
            }
            return columns
        }

        private fun migrateLegacyChatTables(db: SupportSQLiteDatabase) {
            if (tableExists(db, "chat_conversations")) {
                val cols = getTableColumns(db, "chat_conversations")
                if ("id" in cols) {
                    val titleExpr = if ("title" in cols) "COALESCE(NULLIF(title, ''), 'Untitled')" else "'Untitled'"
                    val providerExpr = if ("providerId" in cols) "COALESCE(NULLIF(providerId, ''), 'legacy')" else "'legacy'"
                    val modelExpr = when {
                        "modelId" in cols -> "COALESCE(NULLIF(modelId, ''), 'unknown')"
                        "model" in cols -> "COALESCE(NULLIF(model, ''), 'unknown')"
                        else -> "'unknown'"
                    }
                    val createdAtExpr = if ("createdAt" in cols) "COALESCE(createdAt, 0)" else "0"
                    val updatedAtExpr = when {
                        "updatedAt" in cols && "createdAt" in cols -> "COALESCE(updatedAt, createdAt, 0)"
                        "updatedAt" in cols -> "COALESCE(updatedAt, 0)"
                        "createdAt" in cols -> "COALESCE(createdAt, 0)"
                        else -> "0"
                    }
                    val pinnedExpr = when {
                        "isPinned" in cols -> "COALESCE(isPinned, 0)"
                        "pinned" in cols -> "COALESCE(pinned, 0)"
                        else -> "0"
                    }
                    db.execSQL("""
                        INSERT OR IGNORE INTO ai_conversations (
                            id, title, providerId, model, createdAt, updatedAt, pinned, qwenChatId, qwenParentId
                        )
                        SELECT
                            id,
                            $titleExpr,
                            $providerExpr,
                            $modelExpr,
                            $createdAtExpr,
                            $updatedAtExpr,
                            $pinnedExpr,
                            NULL,
                            NULL
                        FROM chat_conversations
                    """.trimIndent())
                }
            }

            if (tableExists(db, "chat_messages")) {
                val cols = getTableColumns(db, "chat_messages")
                if ("id" in cols && "conversationId" in cols) {
                    val roleExpr = if ("role" in cols) "COALESCE(NULLIF(role, ''), 'user')" else "'user'"
                    val contentExpr = if ("content" in cols) "COALESCE(content, '')" else "''"
                    val thinkingExpr = when {
                        "reasoningContent" in cols -> "reasoningContent"
                        "thinking" in cols -> "thinking"
                        else -> "NULL"
                    }
                    val toolCallsExpr = if ("toolCallsJson" in cols) "toolCallsJson" else "NULL"
                    val toolCallIdExpr = if ("toolCallId" in cols) "toolCallId" else "NULL"
                    val toolNameExpr = if ("toolName" in cols) "toolName" else "NULL"
                    val createdAtExpr = if ("createdAt" in cols) "COALESCE(createdAt, 0)" else "0"
                    db.execSQL("""
                        INSERT OR IGNORE INTO ai_messages (
                            id, conversationId, role, content, thinking, toolCallsJson, toolCallId, toolName, createdAt
                        )
                        SELECT
                            id,
                            conversationId,
                            $roleExpr,
                            $contentExpr,
                            $thinkingExpr,
                            $toolCallsExpr,
                            $toolCallIdExpr,
                            $toolNameExpr,
                            $createdAtExpr
                        FROM chat_messages
                        WHERE conversationId IN (SELECT id FROM ai_conversations)
                    """.trimIndent())
                }
            }
        }

        fun getInstance(context: Context): ChartDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ChartDatabase::class.java,
                    "jyotishsakha_database"
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
