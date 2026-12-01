package com.kukilabu.data.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Fts5
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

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
 * FTS5 index over normalized text. The trigram tokenizer gives true
 * substring matching over lyric lines (docs/DECISIONS.md D-6).
 */
// Room's FtsOptions has no trigram constant (checked against the 2.8.5
// artifact); the tokenizer name is passed as the literal string instead.
@Fts5(contentEntity = HymnEntity::class, tokenizer = "trigram")
@Entity(tableName = "hymns_fts")
data class HymnFtsEntity(
    @PrimaryKey val rowid: Int,
    @ColumnInfo(name = "normalizedBody") val normalizedBody: String,
)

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

    @Query("SELECT * FROM hymns WHERE id = :id")
    suspend fun hymnById(id: String): HymnEntity?

    @Query("SELECT * FROM hymns WHERE bookId = :bookId AND number = :number")
    suspend fun hymnByNumber(bookId: String, number: Int): HymnEntity?

    @Query(
        """
        SELECT h.* FROM hymns h
        JOIN hymns_fts f ON h.rowid = f.rowid
        WHERE hymns_fts MATCH :matchQuery
        ORDER BY rank
        LIMIT 60
        """
    )
    suspend fun search(matchQuery: String): List<HymnEntity>

    @Query("SELECT COUNT(*) FROM hymns")
    suspend fun hymnCount(): Int
}

@Database(entities = [HymnEntity::class, BookEntity::class, HymnFtsEntity::class], version = 1, exportSchema = true)
abstract class HymnDb : RoomDatabase() {
    abstract fun hymns(): HymnDao
}
