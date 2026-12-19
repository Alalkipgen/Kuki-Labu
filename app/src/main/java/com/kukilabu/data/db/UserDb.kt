package com.kukilabu.data.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import java.util.UUID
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

/**
 * A named setlist (docs/PLAN.md §5.2); entries live in their own table.
 * [syncId] names it on every phone of the reader's (Drive sync), where
 * [id] is this phone's own; a new setlist gets a fresh one.
 */
@Entity(tableName = "setlists", indices = [Index(value = ["syncId"], unique = true)])
data class SetlistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "") val syncId: String = UUID.randomUUID().toString(),
)

/**
 * One entry in a setlist, keyed like favourites (book + number), with
 * an explicit position: play order is position order, and an entry
 * appears at most once per setlist.
 */
@Entity(tableName = "setlist_entries", primaryKeys = ["setlistId", "bookId", "number"])
data class SetlistEntryEntity(
    val setlistId: Long,
    val bookId: String,
    val number: Int,
    val position: Int,
)

/**
 * A reader's own chords for an entry, as one ChordPro document
 * (domain/ChordSheet). They never change the book's text.
 */
@Entity(tableName = "user_chords", primaryKeys = ["bookId", "number"])
data class UserChordsEntity(
    val bookId: String,
    val number: Int,
    val chordPro: String,
    val updatedAt: Long,
)

/**
 * A named group inside Favourites: every hymn in a collection is also a
 * favourite (the repository keeps it so). Entries live in their own
 * table; [syncId] names the collection on all the reader's phones, like
 * a setlist's.
 */
@Entity(tableName = "collections", indices = [Index(value = ["syncId"], unique = true)])
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val syncId: String = UUID.randomUUID().toString(),
)

/** One hymn in a collection, keyed like favourites; a collection has no order of its own. */
@Entity(tableName = "collection_entries", primaryKeys = ["collectionId", "bookId", "number"])
data class CollectionEntryEntity(
    val collectionId: Long,
    val bookId: String,
    val number: Int,
)

/** Projection for the collection chips: the row plus its entry count. */
data class CollectionRow(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val entryCount: Int,
)

/** Projection for the setlist list: the row plus its entry count. */
data class SetlistRow(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val entryCount: Int,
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

    @Query("SELECT * FROM history ORDER BY viewedAt DESC LIMIT 100")
    fun historyEntries(): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordView(h: HistoryEntity)

    // Undo of Clear history: an entry opened again since then keeps its newer time.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun restoreHistory(entries: List<HistoryEntity>)

    @Query(
        "DELETE FROM history WHERE (bookId || ':' || number) NOT IN " +
            "(SELECT bookId || ':' || number FROM history ORDER BY viewedAt DESC LIMIT 100)"
    )
    suspend fun pruneHistory()

    @Query("DELETE FROM history WHERE bookId = :bookId AND number = :number")
    suspend fun removeHistoryEntry(bookId: String, number: Int)

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    // ---- setlists ----

    @Query(
        "SELECT s.id, s.name, s.createdAt, COUNT(e.setlistId) AS entryCount " +
            "FROM setlists s LEFT JOIN setlist_entries e ON e.setlistId = s.id " +
            "GROUP BY s.id ORDER BY s.createdAt"
    )
    fun setlistsWithCounts(): Flow<List<SetlistRow>>

    @Insert
    suspend fun createSetlist(s: SetlistEntity): Long

    @Query("UPDATE setlists SET name = :name WHERE id = :setlistId")
    suspend fun renameSetlist(setlistId: Long, name: String)

    @Query("DELETE FROM setlists WHERE id = :setlistId")
    suspend fun deleteSetlist(setlistId: Long)

    @Query("DELETE FROM setlist_entries WHERE setlistId = :setlistId")
    suspend fun clearSetlistEntries(setlistId: Long)

    @Query("SELECT * FROM setlist_entries WHERE setlistId = :setlistId ORDER BY position")
    fun setlistEntries(setlistId: Long): Flow<List<SetlistEntryEntity>>

    @Query("SELECT * FROM setlist_entries WHERE setlistId = :setlistId ORDER BY position")
    suspend fun setlistEntriesList(setlistId: Long): List<SetlistEntryEntity>

    @Query("SELECT * FROM setlists ORDER BY createdAt")
    suspend fun setlistsList(): List<SetlistEntity>

    @Query("SELECT * FROM setlists WHERE syncId = :syncId")
    suspend fun setlistBySyncId(syncId: String): SetlistEntity?

    @Query("SELECT * FROM setlist_entries ORDER BY setlistId, position")
    suspend fun allSetlistEntries(): List<SetlistEntryEntity>

    @Query("SELECT position FROM setlist_entries WHERE setlistId = :setlistId ORDER BY position")
    suspend fun positionsInSetlist(setlistId: Long): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addSetlistEntry(e: SetlistEntryEntity)

    @Query("DELETE FROM setlist_entries WHERE setlistId = :setlistId AND bookId = :bookId AND number = :number")
    suspend fun removeSetlistEntry(setlistId: Long, bookId: String, number: Int)

    // ---- collections (groups inside Favourites) ----

    @Query(
        "SELECT c.id, c.name, c.createdAt, COUNT(e.collectionId) AS entryCount " +
            "FROM collections c LEFT JOIN collection_entries e ON e.collectionId = c.id " +
            "GROUP BY c.id ORDER BY c.createdAt, c.id"
    )
    fun collectionsWithCounts(): Flow<List<CollectionRow>>

    @Query("SELECT * FROM collections ORDER BY createdAt, id")
    suspend fun collectionsList(): List<CollectionEntity>

    @Query("SELECT * FROM collections WHERE id = :collectionId")
    suspend fun collection(collectionId: Long): CollectionEntity?

    @Query("SELECT * FROM collections WHERE syncId = :syncId")
    suspend fun collectionBySyncId(syncId: String): CollectionEntity?

    @Insert
    suspend fun createCollection(c: CollectionEntity): Long

    @Query("UPDATE collections SET name = :name WHERE id = :collectionId")
    suspend fun renameCollection(collectionId: Long, name: String)

    @Query("DELETE FROM collections WHERE id = :collectionId")
    suspend fun deleteCollection(collectionId: Long)

    @Query("DELETE FROM collection_entries WHERE collectionId = :collectionId")
    suspend fun clearCollectionEntries(collectionId: Long)

    @Query("SELECT bookId, number FROM collection_entries WHERE collectionId = :collectionId ORDER BY bookId, number")
    fun collectionEntryKeys(collectionId: Long): Flow<List<EntryKeyRow>>

    @Query("SELECT * FROM collection_entries WHERE collectionId = :collectionId ORDER BY bookId, number")
    suspend fun collectionEntriesList(collectionId: Long): List<CollectionEntryEntity>

    @Query("SELECT * FROM collection_entries ORDER BY collectionId, bookId, number")
    suspend fun allCollectionEntries(): List<CollectionEntryEntity>

    @Query("SELECT collectionId FROM collection_entries WHERE bookId = :bookId AND number = :number")
    fun collectionIdsOf(bookId: String, number: Int): Flow<List<Long>>

    @Query("SELECT setlistId FROM setlist_entries WHERE bookId = :bookId AND number = :number")
    fun setlistIdsOf(bookId: String, number: Int): Flow<List<Long>>

    @Query("SELECT collectionId FROM collection_entries WHERE bookId = :bookId AND number = :number")
    suspend fun collectionIdsOfNow(bookId: String, number: Int): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addCollectionEntries(entries: List<CollectionEntryEntity>)

    @Query("DELETE FROM collection_entries WHERE collectionId = :collectionId AND bookId = :bookId AND number = :number")
    suspend fun removeCollectionEntry(collectionId: Long, bookId: String, number: Int)

    @Query("DELETE FROM collection_entries WHERE bookId = :bookId AND number = :number")
    suspend fun removeFromAllCollections(bookId: String, number: Int)

    /** Every hymn in a collection is a favourite: adds the missing ones, keeping the rest as they are. */
    @Query(
        "INSERT OR IGNORE INTO favourites (bookId, number, addedAt) " +
            "SELECT DISTINCT bookId, number, :now FROM collection_entries"
    )
    suspend fun favouriteCollectionEntries(now: Long)

    @Query("SELECT addedAt FROM favourites WHERE bookId = :bookId AND number = :number")
    suspend fun favouriteAddedAt(bookId: String, number: Int): Long?

    // ---- the reader's own chords ----

    @Query("SELECT chordPro FROM user_chords WHERE bookId = :bookId AND number = :number")
    fun userChords(bookId: String, number: Int): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUserChords(c: UserChordsEntity)

    @Query("DELETE FROM user_chords WHERE bookId = :bookId AND number = :number")
    suspend fun removeUserChords(bookId: String, number: Int)

    // ---- backup: every row, and rows put back without replacing any ----

    @Query("SELECT * FROM favourites ORDER BY bookId, number")
    suspend fun allFavourites(): List<FavouriteEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun restoreFavourites(entries: List<FavouriteEntity>)

    @Query("SELECT * FROM history ORDER BY viewedAt DESC")
    suspend fun allHistory(): List<HistoryEntity>

    @Query("SELECT * FROM user_chords ORDER BY bookId, number")
    suspend fun allUserChords(): List<UserChordsEntity>
}

@Database(
    entities = [
        FavouriteEntity::class,
        HistoryEntity::class,
        SetlistEntity::class,
        SetlistEntryEntity::class,
        UserChordsEntity::class,
        CollectionEntity::class,
        CollectionEntryEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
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

        /** Version 3 adds the setlist tables; existing tables are untouched. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS setlists " +
                        "(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, " +
                        "createdAt INTEGER NOT NULL)"
                )
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS setlist_entries " +
                        "(setlistId INTEGER NOT NULL, bookId TEXT NOT NULL, number INTEGER NOT NULL, " +
                        "position INTEGER NOT NULL, PRIMARY KEY(setlistId, bookId, number))"
                )
            }
        }

        /** Version 4 adds the reader's own chords; existing tables are untouched. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS user_chords " +
                        "(bookId TEXT NOT NULL, number INTEGER NOT NULL, chordPro TEXT NOT NULL, " +
                        "updatedAt INTEGER NOT NULL, PRIMARY KEY(bookId, number))"
                )
            }
        }

        /**
         * Version 5 gives every setlist the ID its copies on the reader's
         * other phones share (Drive sync); existing rows keep everything
         * else and each gets its own random ID.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL("ALTER TABLE setlists ADD COLUMN syncId TEXT NOT NULL DEFAULT ''")
                connection.execSQL("UPDATE setlists SET syncId = lower(hex(randomblob(16))) WHERE syncId = ''")
                connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_setlists_syncId ON setlists (syncId)")
            }
        }

        /** Version 6 adds collections (groups inside Favourites), empty; existing tables are untouched. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(connection: SQLiteConnection) {
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS collections " +
                        "(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, " +
                        "createdAt INTEGER NOT NULL, syncId TEXT NOT NULL)"
                )
                connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_collections_syncId ON collections (syncId)")
                connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS collection_entries " +
                        "(collectionId INTEGER NOT NULL, bookId TEXT NOT NULL, number INTEGER NOT NULL, " +
                        "PRIMARY KEY(collectionId, bookId, number))"
                )
            }
        }
    }
}
