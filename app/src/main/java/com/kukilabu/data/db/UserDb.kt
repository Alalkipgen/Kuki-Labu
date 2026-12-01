package com.kukilabu.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * User data lives in its own database file so content updates can never
 * endanger it (docs/DECISIONS.md D-12). Keys are stable hymn IDs.
 */
@Entity(tableName = "favourites")
data class FavouriteEntity(
    @PrimaryKey val hymnId: String,
    val addedAt: Long,
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val hymnId: String,
    val viewedAt: Long,
)

@Dao
interface UserDao {
    @Query("SELECT hymnId FROM favourites ORDER BY addedAt DESC")
    fun favouriteIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavourite(f: FavouriteEntity)

    @Query("DELETE FROM favourites WHERE hymnId = :hymnId")
    suspend fun removeFavourite(hymnId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favourites WHERE hymnId = :hymnId)")
    fun isFavourite(hymnId: String): Flow<Boolean>

    @Query("SELECT hymnId FROM history ORDER BY viewedAt DESC LIMIT 100")
    fun historyIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordView(h: HistoryEntity)

    @Query("DELETE FROM history WHERE hymnId NOT IN (SELECT hymnId FROM history ORDER BY viewedAt DESC LIMIT 100)")
    suspend fun pruneHistory()

    @Query("DELETE FROM history")
    suspend fun clearHistory()
}

@Database(entities = [FavouriteEntity::class, HistoryEntity::class], version = 1, exportSchema = true)
abstract class UserDb : RoomDatabase() {
    abstract fun user(): UserDao
}
