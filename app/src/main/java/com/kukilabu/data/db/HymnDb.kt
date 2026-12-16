package com.kukilabu.data.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomDatabase
import androidx.room.execSQL
import androidx.room.useWriterConnection
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow
import java.util.Collections
import java.util.WeakHashMap

/** Content table. rowid exists so the FTS content table can link to it. */
@Entity(tableName = "hymns")
data class HymnEntity(
    @PrimaryKey(autoGenerate = true) val rowid: Int = 0,
    val id: String,
    val bookId: String,
    val number: Int,
    val title: String,
    val firstLine: String,
    val writer: String?,
    /** Normalized full text (title + first line + every line), for snippets. */
    val normalizedBody: String,
    /** The full hymn as pack JSON, rendered by the reader. */
    val bodyJson: String,
)

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val edition: String?,
    val rightsStatus: String,
    val hymnCount: Int,
)

/**
 * FTS5 index over normalized text, created with raw DDL instead of a
 * Room entity: Room 2.x has no @Fts5 annotation (it arrives in Room 3.0),
 * so the virtual table and its sync triggers live outside Room's schema
 * (see docs/DECISIONS.md). The trigram tokenizer gives true substring
 * matching over lyric lines; the bundled SQLite driver ships an
 * SQLite new enough to provide it. External-content mode: the index
 * stores nothing itself, it points at [HymnEntity] rows by rowid, and
 * the triggers keep it in sync on every insert/update/delete.
 */
object HymnFtsSchema {
    private val statements = listOf(
        """
        CREATE VIRTUAL TABLE IF NOT EXISTS hymns_fts USING fts5(
            normalizedBody,
            content='hymns',
            content_rowid='rowid',
            tokenize='trigram'
        )
        """.trimIndent(),
        """
        CREATE TRIGGER IF NOT EXISTS hymns_fts_ai AFTER INSERT ON hymns BEGIN
            INSERT INTO hymns_fts(rowid, normalizedBody)
            VALUES (new.rowid, new.normalizedBody);
        END
        """.trimIndent(),
        """
        CREATE TRIGGER IF NOT EXISTS hymns_fts_ad AFTER DELETE ON hymns BEGIN
            INSERT INTO hymns_fts(hymns_fts, rowid, normalizedBody)
            VALUES ('delete', old.rowid, old.normalizedBody);
        END
        """.trimIndent(),
        """
        CREATE TRIGGER IF NOT EXISTS hymns_fts_au AFTER UPDATE ON hymns BEGIN
            INSERT INTO hymns_fts(hymns_fts, rowid, normalizedBody)
            VALUES ('delete', old.rowid, old.normalizedBody);
            INSERT INTO hymns_fts(rowid, normalizedBody)
            VALUES (new.rowid, new.normalizedBody);
        END
        """.trimIndent(),
    )

    /**
     * Databases whose schema [ensure] has already created. Weak keys: an
     * instance that is closed and dropped (tests open many) leaves the set.
     */
    private val ensured: MutableSet<HymnDb> =
        Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

    /**
     * Creates the FTS table and its sync triggers. This is the only path:
     * Room 2.8.5 does not invoke a Support `RoomDatabase.Callback` on a
     * database built with a SQLiteDriver — the on-device FTS test proved
     * it (run 46758318285: `no such table: hymns_fts` even though a
     * callback was registered), so the old callback was removed (see docs/DECISIONS.md).
     * Call it before the first write (import) and before the first MATCH
     * (search), so the triggers exist when rows land and a search on a
     * fresh database returns empty instead of throwing. `CREATE … IF NOT
     * EXISTS` keeps it idempotent; the [ensured] guard makes every call
     * after the first per database instance free, so a search no longer
     * takes the writer connection just to re-run the DDL.
     * Note the API: a `Transactor` is a `PooledConnection` — it has no
     * `prepare`, only `usePrepared` and the `execSQL` extension.
     */
    suspend fun ensure(db: HymnDb) {
        if (db in ensured) return
        db.useWriterConnection { connection ->
            statements.forEach { connection.execSQL(it) }
        }
        ensured += db
    }
}

@Dao
interface HymnDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<BookEntity>)

    @Insert
    suspend fun insertHymns(hymns: List<HymnEntity>)

    @Query("DELETE FROM hymns")
    suspend fun clearHymns()

    @Query("DELETE FROM books")
    suspend fun clearBooks()

    @Query("SELECT * FROM books ORDER BY title")
    fun books(): Flow<List<BookEntity>>

    @Query("SELECT * FROM hymns WHERE bookId = :bookId ORDER BY number")
    fun hymnsInBook(bookId: String): Flow<List<HymnEntity>>

    @Query("SELECT number FROM hymns WHERE bookId = :bookId ORDER BY number")
    suspend fun numbersInBook(bookId: String): List<Int>

    @Query("SELECT * FROM hymns WHERE bookId = :bookId AND number = :number")
    suspend fun hymnByNumber(bookId: String, number: Int): HymnEntity?

    /** Batch lookup by "bookId:number" keys (one query for a whole list). */
    @Query("SELECT * FROM hymns WHERE (bookId || ':' || number) IN (:keys)")
    suspend fun hymnsByKeys(keys: List<String>): List<HymnEntity>

    /** Every entry key in the corpus, in book + number order. */
    @Query("SELECT bookId, number FROM hymns ORDER BY bookId, number")
    suspend fun entryKeys(): List<EntryKeyRow>

    // RawQuery: hymns_fts is created outside Room's schema (HymnFtsSchema),
    // so Room cannot validate a @Query against it at compile time.
    @RawQuery(observedEntities = [HymnEntity::class])
    suspend fun search(query: SupportSQLiteQuery): List<HymnEntity>

    @Query("SELECT COUNT(*) FROM hymns")
    suspend fun hymnCount(): Int

    /** Every hymn; used for the did-you-mean vocabulary. */
    @Query("SELECT * FROM hymns")
    suspend fun allHymns(): List<HymnEntity>
}

@Database(entities = [HymnEntity::class, BookEntity::class], version = 1, exportSchema = true)
abstract class HymnDb : RoomDatabase() {
    abstract fun hymns(): HymnDao

    companion object {
        /**
         * Opens hymns.db. Its rows are only a copy of the bundled pack, so a
         * version change with no migration starts the file over instead of
         * crashing at open: the empty table makes the startup import run
         * again. user.db, which holds what the user made, never does this.
         */
        fun open(context: Context, name: String = "hymns.db"): HymnDb =
            Room.databaseBuilder(context, HymnDb::class.java, name)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
