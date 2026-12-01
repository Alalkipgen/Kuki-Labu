package com.kukilabu.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.Flow

/**
 * User data lives in its own database file so content updates can never
 * endanger it (see docs/DECISIONS.md). Rows key on the entry — book plus
 * number — because the same text can appear in more than one book, so a
 * bare text ID cannot name what the user favourited or viewed.
 */
@Entity(tableName = "favourites", primaryKeys = ["bookId", "number"])
data class FavouriteEntity(
    val bookId: String,
    val number: Int,
    val addedAt: Long,
)

@Entity(tableName = "history", primaryKeys = ["bookId", "number"])
data class HistoryEntity(
    val bookId: String,
    val number: Int,
    val viewedAt: Long,
)

/** Projection for entry-key queries. */
data class EntryKeyRow(
    val bookId: String,
    val number: Int,
)

@Dao
interface UserDao {
    // Favourites read in book + number order (the plan's acceptance rule),
    // not in the order they were added.
    @Query("SELECT bookId, number FROM favourites ORDER BY bookId, number")
    fun favouriteKeys(): Flow<List<EntryKeyRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavourite(f: FavouriteEntity)

    @Query("DELETE FROM favourites WHERE bookId = :bookId AND number = :number")
    suspend fun removeFavourite(bookId: String, number: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM favourites WHERE bookId = :bookId AND number = :number)")
    fun isFavourite(bookId: String, number: Int): Flow<Boolean>

    @Query("SELECT bookId, number FROM history ORDER BY viewedAt DESC LIMIT 100")
    fun historyKeys(): Flow<List<EntryKeyRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordView(h: HistoryEntity)

    @Query(
        "DELETE FROM history WHERE (bookId || ':' || number) NOT IN " +
            "(SELECT bookId || ':' || number FROM history ORDER BY viewedAt DESC LIMIT 100)"
    )
    suspend fun pruneHistory()

    @Query("DELETE FROM history")
    suspend fun clearHistory()
}

@Database(entities = [FavouriteEntity::class, HistoryEntity::class], version = 2, exportSchema = true)
abstract class UserDb : RoomDatabase() {
    abstract fun user(): UserDao

    companion object {
        /**
         * Version 1 keyed rows by text ID alone, which cannot name an entry
         * when a text appears in two books. The app has never been released,
         * so there is no user data worth migrating: version 2 drops and
         * recreates both tables.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("DROP TABLE IF EXISTS favourites")
                connection.execSQL("DROP TABLE IF EXISTS history")
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS favourites " +
                        "(bookId TEXT NOT NULL, number INTEGER NOT NULL, addedAt INTEGER NOT NULL, " +
                        "PRIMARY KEY(bookId, number))"
                )
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS history " +
                        "(bookId TEXT NOT NULL, number INTEGER NOT NULL, viewedAt INTEGER NOT NULL, " +
                        "PRIMARY KEY(bookId, number))"
                )
            }
        }
    }
}
