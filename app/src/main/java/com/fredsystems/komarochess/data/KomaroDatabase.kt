package com.fredsystems.komarochess.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "clip_preferences")
data class ClipPreference(
    @PrimaryKey val clipKey: String,
    val rating: Int = 0,
    val favorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L
)

@Entity(tableName = "game_records")
data class GameRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pgn: String,
    val moves: String,
    val result: String,
    val playedAt: Long = System.currentTimeMillis()
)

@Dao
interface KomaroDao {
    @Query("SELECT * FROM clip_preferences")
    fun allPreferences(): Flow<List<ClipPreference>>

    @Query("SELECT * FROM clip_preferences WHERE clipKey = :key")
    suspend fun preference(key: String): ClipPreference?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePreference(pref: ClipPreference)

    @Query("UPDATE clip_preferences SET rating = :rating WHERE clipKey = :key")
    suspend fun setRating(key: String, rating: Int)

    @Query("UPDATE clip_preferences SET favorite = :favorite WHERE clipKey = :key")
    suspend fun setFavorite(key: String, favorite: Boolean)

    @Query("UPDATE clip_preferences SET playCount = playCount + 1, lastPlayedAt = :now WHERE clipKey = :key")
    suspend fun markPlayed(key: String, now: Long)

    @Query("SELECT * FROM clip_preferences WHERE favorite = 1")
    fun favorites(): Flow<List<ClipPreference>>

    @Insert
    suspend fun saveGame(game: GameRecordEntity): Long

    @Query("DELETE FROM game_records WHERE id = :id")
    suspend fun deleteGame(id: Long)

    @Query("SELECT * FROM game_records ORDER BY playedAt DESC LIMIT :limit")
    fun recentGames(limit: Int = 30): Flow<List<GameRecordEntity>>

    @Query("DELETE FROM game_records")
    suspend fun clearGames()
}

@Database(entities = [ClipPreference::class, GameRecordEntity::class], version = 1, exportSchema = false)
abstract class KomaroDatabase : RoomDatabase() {
    abstract fun dao(): KomaroDao

    companion object {
        @Volatile private var INSTANCE: KomaroDatabase? = null
        fun get(context: Context): KomaroDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: runCatching {
                Room.databaseBuilder(context.applicationContext, KomaroDatabase::class.java, "komaro.db")
                    .fallbackToDestructiveMigration()
                    .build()
            }.getOrElse {
                Room.inMemoryDatabaseBuilder(context.applicationContext, KomaroDatabase::class.java)
                    .allowMainThreadQueries()
                    .build()
            }.also { INSTANCE = it }
        }
    }
}

class LibraryRepository(private val db: KomaroDatabase) {
    val preferences = db.dao().allPreferences()
    val favorites = db.dao().favorites()
    val games = db.dao().recentGames()

    suspend fun preference(key: String) = db.dao().preference(key)
    suspend fun rate(key: String, rating: Int) {
        if (db.dao().preference(key) == null) db.dao().savePreference(ClipPreference(key, rating = rating))
        else db.dao().setRating(key, rating)
    }
    suspend fun favorite(key: String, value: Boolean) {
        if (db.dao().preference(key) == null) db.dao().savePreference(ClipPreference(key, favorite = value))
        else db.dao().setFavorite(key, value)
    }
    suspend fun markPlayed(key: String) = db.dao().markPlayed(key, System.currentTimeMillis())
    suspend fun saveGame(pgn: String, moves: String, result: String): Long =
        db.dao().saveGame(GameRecordEntity(pgn = pgn, moves = moves, result = result))

    suspend fun deleteGame(id: Long) = db.dao().deleteGame(id)
}
