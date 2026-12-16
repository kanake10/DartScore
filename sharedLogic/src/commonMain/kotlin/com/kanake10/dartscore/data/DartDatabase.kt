package com.kanake10.dartscore.data

import androidx.room3.ConstructedBy
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Query
import androidx.room3.Relation
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.Transaction
import androidx.room3.ColumnTypeConverter
import androidx.room3.ColumnTypeConverters
import androidx.room3.Upsert
import androidx.room3.PrimaryKey
import androidx.room3.Insert
import androidx.sqlite.SQLiteDriver
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.flow.Flow

/** One match. Saved once its first leg is won, and updated after every leg. */
@Entity(tableName = "matches")
data class MatchEntity(
    /** The match's start time in epoch milliseconds. */
    @PrimaryKey val id: Long,
    val gameType: String,
    val bestOf: Int,
    val players: List<String>,
    /** Player index of the match winner; null while unfinished. */
    val winner: Int?,
    val finishedAt: Long?,
)

@Entity(
    tableName = "legs",
    primaryKeys = ["matchId", "number"],
    foreignKeys = [
        ForeignKey(
            entity = MatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["matchId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class LegEntity(
    val matchId: Long,
    val number: Int,
    val winner: Int,
    val startingPlayer: Int,
    val winnerDarts: Int,
)

data class MatchWithLegs(
    @Embedded val match: MatchEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["matchId"])
    val legs: List<LegEntity>,
)

@Dao
interface MatchDao {
    @Transaction
    @Query("SELECT * FROM matches ORDER BY id DESC")
    fun observeMatches(): Flow<List<MatchWithLegs>>

    @Upsert
    suspend fun upsertMatch(match: MatchEntity)

    @Insert
    suspend fun insertLegs(legs: List<LegEntity>)

    @Query("DELETE FROM legs WHERE matchId = :matchId")
    suspend fun deleteLegs(matchId: Long)

    @Query("DELETE FROM matches WHERE id = :matchId")
    suspend fun deleteMatch(matchId: Long)

    @Query("DELETE FROM matches")
    suspend fun deleteAll()
}

internal class Converters {
    @ColumnTypeConverter
    fun fromNames(names: List<String>): String = names.joinToString(SEPARATOR)

    @ColumnTypeConverter
    fun toNames(value: String): List<String> = if (value.isEmpty()) emptyList() else value.split(SEPARATOR)

    private companion object {
        /** ASCII unit separator: can't be typed into a player name. */
        const val SEPARATOR = "\u001F"
    }
}

@Database(entities = [MatchEntity::class, LegEntity::class], version = 1)
@ColumnTypeConverters(Converters::class)
@ConstructedBy(DartDatabaseConstructor::class)
abstract class DartDatabase : RoomDatabase() {
    abstract val matches: MatchDao
}

// Room generates the platform implementations.
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object DartDatabaseConstructor : RoomDatabaseConstructor<DartDatabase> {
    override fun initialize(): DartDatabase
}

internal const val DATABASE_NAME = "dartscore.db"

/** The SQLite driver for this platform: the bundled native build, or SQLite WASM in the browser. */
internal expect fun platformSQLiteDriver(): SQLiteDriver

/** Where database queries run: [kotlinx.coroutines.Dispatchers.IO] where it exists. */
internal expect val databaseQueryContext: CoroutineContext

internal fun buildDartDatabase(
    path: String,
    queryContext: CoroutineContext = databaseQueryContext,
): DartDatabase =
    Room.databaseBuilder<DartDatabase>(path) { DartDatabaseConstructor.initialize() }
        .setDriver(platformSQLiteDriver())
        .setQueryCoroutineContext(queryContext)
        .build()
