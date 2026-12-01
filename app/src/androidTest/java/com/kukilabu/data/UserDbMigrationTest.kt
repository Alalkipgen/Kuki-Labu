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
 * The Room migration gate (docs/HARNESS.md §1): user.db 2 → 3 must keep
 * the user's favourites and history and add the setlist tables empty.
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

    private companion object {
        const val TEST_DB = "user-migration-test.db"
    }
}
