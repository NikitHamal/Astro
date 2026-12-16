package com.jyotish.sakha.data.local

import androidx.room.RoomOpenDelegate
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class ChartDatabaseMigrationTest {

    @Test
    fun chartDatabaseVersionIs9_andSchemaCreatesCompositeIndex() {
        val dbImpl = ChartDatabase_Impl()
        val createDelegate = ChartDatabase_Impl::class.java.getDeclaredMethod("createOpenDelegate")
        createDelegate.isAccessible = true
        val delegate = createDelegate.invoke(dbImpl) as RoomOpenDelegate

        assertEquals(9, delegate.version)

        val ddlStatements = mutableListOf<String>()
        val fakeStatement = Proxy.newProxyInstance(
            SQLiteStatement::class.java.classLoader,
            arrayOf(SQLiteStatement::class.java)
        ) { _, method, _ ->
            when (method.name) {
                "step" -> false
                "close" -> Unit
                else -> null
            }
        } as SQLiteStatement

        val fakeConnection = Proxy.newProxyInstance(
            SQLiteConnection::class.java.classLoader,
            arrayOf(SQLiteConnection::class.java)
        ) { _, method, args ->
            if (method.name == "prepare" && args != null && args.isNotEmpty()) {
                ddlStatements.add(args[0].toString())
                fakeStatement
            } else {
                null
            }
        } as SQLiteConnection

        delegate.createAllTables(fakeConnection)

        assertTrue(
            "Expected composite index in Room schema DDL: $ddlStatements",
            ddlStatements.any {
                it.contains("index_ai_messages_conversationId_createdAt") &&
                    it.contains("`ai_messages` (`conversationId`, `createdAt`)")
            }
        )
        assertFalse(
            "Single-column conversationId index should be replaced by composite index",
            ddlStatements.any { it.contains("`index_ai_messages_conversationId`") }
        )
        assertFalse(
            "Single-column createdAt index should be replaced by composite index",
            ddlStatements.any { it.contains("`index_ai_messages_createdAt`") }
        )
    }

    @Test
    fun migration8To9_replacesSingleColumnIndicesWithCompositeIndexWithoutDataLoss() {
        val migration = ChartDatabase.MIGRATION_8_9
        assertEquals(8, migration.startVersion)
        assertEquals(9, migration.endVersion)

        val executedSql = mutableListOf<String>()
        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                executedSql.add(args[0].toString())
            }
            null
        } as SupportSQLiteDatabase

        migration.migrate(fakeDb)

        assertTrue(
            "Expected DROP INDEX IF EXISTS index_ai_messages_conversationId",
            executedSql.any { it.contains("DROP INDEX IF EXISTS index_ai_messages_conversationId") }
        )
        assertTrue(
            "Expected DROP INDEX IF EXISTS index_ai_messages_createdAt",
            executedSql.any { it.contains("DROP INDEX IF EXISTS index_ai_messages_createdAt") }
        )
        assertTrue(
            "Expected CREATE INDEX IF NOT EXISTS index_ai_messages_conversationId_createdAt ON ai_messages(conversationId, createdAt)",
            executedSql.any {
                it.contains("CREATE INDEX IF NOT EXISTS index_ai_messages_conversationId_createdAt") &&
                    it.contains("ON ai_messages(conversationId, createdAt)")
            }
        )
        assertFalse(
            "Migration must never drop tables or delete rows",
            executedSql.any {
                it.contains("DROP TABLE", ignoreCase = true) ||
                    it.contains("DELETE FROM", ignoreCase = true)
            }
        )
    }
}
