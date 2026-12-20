package com.kukilabu.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kukilabu.data.db.UserDb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Room migration gate (docs/ARCHITECTURE.md §8): user.db 2 → 3 must keep
 * the user's favourites and history and add the setlist tables empty;
 * 3 → 4 keeps them all and adds the reader's own chords, empty; 4 → 5
 * keeps them all and gives every setlist its own shared ID (Drive sync);
 * 5 → 6 keeps them all and adds the collection tables, empty.
 * The helper builds the v2 database from the committed schema bundle,
 * runs the app's real MIGRATION_2_3, and validates the result against
 * the committed v3 bundle — a migration whose DDL drifts from the
 * exported schema fails here, not on a user's phone.
 */
@RunWith(AndroidJUnit4::class)
class UserDbMigrationTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val dbFile = instrumentation.targetContext.getDatabasePath(TEST_DB)

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = instrumentation,
        file = dbFile,
        driver = BundledSQLiteDriver(),
        databaseClass = UserDb::class,
    )

    @Test
    fun migrate2To3_preservesUserData_andAddsEmptySetlistTables() {
        // Deterministic start even on a reused emulator: drop any file
        // a previous run left behind (plus its WAL sidecars).
        dbFile.parentFile?.mkdirs()
        for (suffix in listOf("", "-wal", "-shm", "-journal")) {
            val f = if (suffix.isEmpty()) dbFile else dbFile.resolveSibling(dbFile.name + suffix)
            if (f.exists()) f.delete()
        }

        val created = helper.createDatabase(2)
        created.execSQL(
            "INSERT INTO favourites (bookId, number, addedAt) VALUES ('sample', 1, 1700000000000)"
        )
        created.execSQL(
            "INSERT INTO history (bookId, number, viewedAt) VALUES ('sample', 2, 1700000001000)"
        )
        created.close()

        val migrated = helper.runMigrationsAndValidate(3, listOf(UserDb.MIGRATION_2_3))
        try {
            migrated.prepare("SELECT bookId, number, addedAt FROM favourites").use { stmt ->
                assertTrue("favourite row lost in migration", stmt.step())
                assertEquals("sample", stmt.getText(0))
                assertEquals(1L, stmt.getLong(1))
                assertEquals(1700000000000L, stmt.getLong(2))
                assertFalse("unexpected extra favourite row", stmt.step())
            }
            migrated.prepare("SELECT bookId, number, viewedAt FROM history").use { stmt ->
                assertTrue("history row lost in migration", stmt.step())
                assertEquals("sample", stmt.getText(0))
                assertEquals(2L, stmt.getLong(1))
                assertEquals(1700000001000L, stmt.getLong(2))
                assertFalse("unexpected extra history row", stmt.step())
            }
            // The v3 tables exist (the SELECT itself proves it) and land empty.
            migrated.prepare("SELECT COUNT(*) FROM setlists").use { stmt ->
                assertTrue(stmt.step())
                assertEquals(0L, stmt.getLong(0))
            }
            migrated.prepare("SELECT COUNT(*) FROM setlist_entries").use { stmt ->
                assertTrue(stmt.step())
                assertEquals(0L, stmt.getLong(0))
            }
        } finally {
            migrated.close()
        }
    }

    @Test
    fun migrate3To4_preservesUserData_andAddsEmptyChordsTable() {
        dbFile.parentFile?.mkdirs()
        for (suffix in listOf("", "-wal", "-shm", "-journal")) {
            val f = if (suffix.isEmpty()) dbFile else dbFile.resolveSibling(dbFile.name + suffix)
            if (f.exists()) f.delete()
        }
        val created = helper.createDatabase(3)
        created.execSQL("INSERT INTO favourites (bookId, number, addedAt) VALUES ('sample', 1, 1700000000000)")
        created.execSQL("INSERT INTO setlists (id, name, createdAt) VALUES (7, 'Sunday', 1700000002000)")
        created.execSQL("INSERT INTO setlist_entries (setlistId, bookId, number, position) VALUES (7, 'sample', 3, 0)")
        created.close()

        val migrated = helper.runMigrationsAndValidate(4, listOf(UserDb.MIGRATION_3_4))
        try {
            migrated.prepare("SELECT bookId, number FROM favourites").use { stmt ->
                assertTrue("favourite row lost in migration", stmt.step())
                assertEquals("sample", stmt.getText(0))
                assertEquals(1L, stmt.getLong(1))
            }
            migrated.prepare("SELECT s.name, e.number FROM setlists s JOIN setlist_entries e ON e.setlistId = s.id").use { stmt ->
                assertTrue("setlist lost in migration", stmt.step())
                assertEquals("Sunday", stmt.getText(0))
                assertEquals(3L, stmt.getLong(1))
            }
            migrated.prepare("SELECT COUNT(*) FROM user_chords").use { stmt ->
                assertTrue(stmt.step())
                assertEquals(0L, stmt.getLong(0))
            }
        } finally {
            migrated.close()
        }
    }

    @Test
    fun migrate4To5_givesEverySetlistItsOwnSharedId_andKeepsTheRest() {
        dbFile.parentFile?.mkdirs()
        for (suffix in listOf("", "-wal", "-shm", "-journal")) {
            val f = if (suffix.isEmpty()) dbFile else dbFile.resolveSibling(dbFile.name + suffix)
            if (f.exists()) f.delete()
        }
        val created = helper.createDatabase(4)
        created.execSQL("INSERT INTO favourites (bookId, number, addedAt) VALUES ('sample', 1, 1700000000000)")
        created.execSQL("INSERT INTO setlists (id, name, createdAt) VALUES (7, 'Sunday', 1700000002000)")
        created.execSQL("INSERT INTO setlists (id, name, createdAt) VALUES (8, 'Youth', 1700000003000)")
        created.execSQL("INSERT INTO setlist_entries (setlistId, bookId, number, position) VALUES (7, 'sample', 3, 0)")
        created.execSQL("INSERT INTO user_chords (bookId, number, chordPro, updatedAt) VALUES ('sample', 3, '[G]Amen', 5)")
        created.close()

        val migrated = helper.runMigrationsAndValidate(5, listOf(UserDb.MIGRATION_4_5))
        try {
            migrated.prepare("SELECT s.name, e.number FROM setlists s JOIN setlist_entries e ON e.setlistId = s.id").use { stmt ->
                assertTrue("setlist lost in migration", stmt.step())
                assertEquals("Sunday", stmt.getText(0))
                assertEquals(3L, stmt.getLong(1))
            }
            migrated.prepare("SELECT syncId FROM setlists ORDER BY id").use { stmt ->
                val ids = buildList { while (stmt.step()) add(stmt.getText(0)) }
                assertEquals(2, ids.size)
                assertTrue("a setlist without a shared ID", ids.all { it.length == 32 })
                assertEquals("two setlists share an ID", 2, ids.toSet().size)
            }
            migrated.prepare("SELECT COUNT(*) FROM favourites").use { stmt ->
                assertTrue(stmt.step())
                assertEquals(1L, stmt.getLong(0))
            }
            migrated.prepare("SELECT chordPro FROM user_chords").use { stmt ->
                assertTrue("chords lost in migration", stmt.step())
                assertEquals("[G]Amen", stmt.getText(0))
            }
        } finally {
            migrated.close()
        }
    }

    @Test
    fun migrate5To6_keepsEverything_andAddsEmptyCollectionTables() {
        dbFile.parentFile?.mkdirs()
        for (suffix in listOf("", "-wal", "-shm", "-journal")) {
            val f = if (suffix.isEmpty()) dbFile else dbFile.resolveSibling(dbFile.name + suffix)
            if (f.exists()) f.delete()
        }
        val created = helper.createDatabase(5)
        created.execSQL("INSERT INTO favourites (bookId, number, addedAt) VALUES ('sample', 1, 1700000000000)")
        created.execSQL("INSERT INTO setlists (id, name, createdAt, syncId) VALUES (7, 'Sunday', 1700000002000, 'abc')")
        created.execSQL("INSERT INTO setlist_entries (setlistId, bookId, number, position) VALUES (7, 'sample', 3, 0)")
        created.close()

        val migrated = helper.runMigrationsAndValidate(6, listOf(UserDb.MIGRATION_5_6))
        try {
            migrated.prepare("SELECT s.syncId, e.number FROM setlists s JOIN setlist_entries e ON e.setlistId = s.id").use { stmt ->
                assertTrue("setlist lost in migration", stmt.step())
                assertEquals("abc", stmt.getText(0))
                assertEquals(3L, stmt.getLong(1))
            }
            migrated.prepare("SELECT COUNT(*) FROM favourites").use { stmt ->
                assertTrue(stmt.step())
                assertEquals(1L, stmt.getLong(0))
            }
            for (table in listOf("collections", "collection_entries")) {
                migrated.prepare("SELECT COUNT(*) FROM $table").use { stmt ->
                    assertTrue(stmt.step())
                    assertEquals("$table not empty", 0L, stmt.getLong(0))
                }
            }
            migrated.execSQL("INSERT INTO collections (name, createdAt, syncId) VALUES ('Christmas', 1, 'x')")
            migrated.execSQL("INSERT INTO collection_entries (collectionId, bookId, number) VALUES (1, 'sample', 1)")
        } finally {
            migrated.close()
        }
    }

    private companion object {
        const val TEST_DB = "user-migration-test.db"
    }
}
