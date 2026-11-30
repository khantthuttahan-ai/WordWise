package com.example.wordwise.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.wordwise.domain.DailyStat
import com.example.wordwise.domain.HardWord
import com.example.wordwise.domain.Rating
import kotlinx.coroutines.flow.Flow

// ===== Tables =====

/** One flashcard in the learner's deck. Stored only on the device. */
@Entity(
    tableName = "words",
    indices = [Index(value = ["word"], unique = true)],
)
data class WordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val phonetic: String?,
    val partOfSpeech: String,
    val definition: String,
    val example: String?,
    val audioUrl: String?,
    /** Leitner box, from 0 (new) to 5 (well known). */
    val box: Int = 0,
    /** The epoch day this card is next due for review. */
    val dueEpochDay: Long,
    val addedEpochDay: Long,
)

/**
 * One review of one card, used for statistics and streaks.
 * Deleting a word also deletes its review history (CASCADE).
 */
@Entity(
    tableName = "review_logs",
    foreignKeys = [
        ForeignKey(
            entity = WordEntity::class,
            parentColumns = ["id"],
            childColumns = ["wordId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("wordId"), Index("epochDay")],
)
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wordId: Long,
    val epochDay: Long,
    /** Room stores the enum as its name, e.g. "GOT_IT". */
    val rating: Rating,
)

// ===== Queries =====

/** Database queries for the words table. Flow queries update the UI automatically. */
@Dao
interface WordDao {

    @Query("SELECT * FROM words ORDER BY word COLLATE NOCASE")
    fun observeAll(): Flow<List<WordEntity>>

    /** Cards due today or earlier: oldest first, then the least-known first. */
    @Query("SELECT * FROM words WHERE dueEpochDay <= :today ORDER BY dueEpochDay, box LIMIT :limit")
    suspend fun getDueWords(today: Long, limit: Int): List<WordEntity>

    /** The least-known cards, for optional extra practice. */
    @Query("SELECT * FROM words ORDER BY box, RANDOM() LIMIT :limit")
    suspend fun getPracticeWords(limit: Int): List<WordEntity>

    @Query("SELECT COUNT(*) FROM words WHERE dueEpochDay <= :today")
    fun observeDueCount(today: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM words")
    fun observeWordCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE box >= :minBox")
    fun observeLearnedCount(minBox: Int): Flow<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM words WHERE word = :word COLLATE NOCASE)")
    suspend fun exists(word: String): Boolean

    /** Returns the new row id, or -1 if the word is already saved. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(word: WordEntity): Long

    @Update
    suspend fun update(word: WordEntity)

    @Delete
    suspend fun delete(word: WordEntity)

    @Query("DELETE FROM words")
    suspend fun deleteAll()
}

/** Database queries for review history, used by the Home and Stats screens. */
@Dao
interface ReviewLogDao {

    @Insert
    suspend fun insert(log: ReviewLogEntity)

    /** Every day the learner reviewed at least one card, newest first. */
    @Query("SELECT DISTINCT epochDay FROM review_logs ORDER BY epochDay DESC")
    fun observeReviewDays(): Flow<List<Long>>

    @Query("SELECT COUNT(*) FROM review_logs WHERE epochDay = :day")
    fun observeReviewCountOn(day: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM review_logs")
    fun observeTotalReviews(): Flow<Int>

    @Query("SELECT COUNT(*) FROM review_logs WHERE rating = 'GOT_IT'")
    fun observeCorrectReviews(): Flow<Int>

    /** Reviews per day, with how many were correct, from [fromDay] onwards. */
    @Query(
        """
        SELECT epochDay,
               COUNT(*) AS total,
               SUM(CASE WHEN rating = 'GOT_IT' THEN 1 ELSE 0 END) AS correct
        FROM review_logs
        WHERE epochDay >= :fromDay
        GROUP BY epochDay
        ORDER BY epochDay
        """
    )
    fun observeDailyStats(fromDay: Long): Flow<List<DailyStat>>

    /** The words forgotten most often. Joins review_logs with words. */
    @Query(
        """
        SELECT words.word AS word, COUNT(review_logs.id) AS misses
        FROM review_logs
        INNER JOIN words ON words.id = review_logs.wordId
        WHERE review_logs.rating = 'FORGOT'
        GROUP BY review_logs.wordId
        ORDER BY misses DESC
        LIMIT :limit
        """
    )
    fun observeHardestWords(limit: Int): Flow<List<HardWord>>

    @Query("DELETE FROM review_logs")
    suspend fun deleteAll()
}

// ===== Database =====

/** The app's Room database. It lives only on the device (no cloud sync). */
@Database(
    entities = [WordEntity::class, ReviewLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class WordWiseDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao
    abstract fun reviewLogDao(): ReviewLogDao
}
