package com.example.wordwise.data.repository

import com.example.wordwise.data.local.ReviewLogDao
import com.example.wordwise.data.local.ReviewLogEntity
import com.example.wordwise.data.local.WordDao
import com.example.wordwise.data.local.WordEntity
import com.example.wordwise.data.remote.DictionaryApi
import com.example.wordwise.data.remote.toWordEntity
import com.example.wordwise.domain.DailyStat
import com.example.wordwise.domain.HardWord
import com.example.wordwise.domain.Rating
import com.example.wordwise.domain.SpacedRepetition
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

// ===== Interface =====

/** What happened when the learner tried to add a word. */
sealed interface AddWordResult {
    data class Added(val word: String) : AddWordResult
    data object AlreadyExists : AddWordResult
    data object NotFound : AddWordResult
    data object NetworkError : AddWordResult
}

/**
 * The single place the rest of the app gets word data from.
 * ViewModels depend on this interface, not on Room or Retrofit directly.
 */
interface WordRepository {
    fun observeWords(): Flow<List<WordEntity>>
    fun observeDueCount(today: Long): Flow<Int>
    fun observeWordCount(): Flow<Int>
    fun observeLearnedCount(): Flow<Int>
    fun observeReviewDays(): Flow<List<Long>>
    fun observeReviewsOn(day: Long): Flow<Int>
    fun observeTotalReviews(): Flow<Int>
    fun observeCorrectReviews(): Flow<Int>
    fun observeDailyStats(fromDay: Long): Flow<List<DailyStat>>
    fun observeHardestWords(limit: Int): Flow<List<HardWord>>

    suspend fun addWord(rawWord: String, today: Long): AddWordResult
    suspend fun getDueWords(today: Long, limit: Int): List<WordEntity>
    suspend fun getPracticeWords(limit: Int): List<WordEntity>
    suspend fun recordReview(word: WordEntity, rating: Rating, today: Long): WordEntity
    suspend fun deleteWord(word: WordEntity)
    suspend fun deleteAllData()
}

// ===== Implementation =====

/**
 * Offline-first repository. Everything is read from the local Room database,
 * and the network is only used when the learner adds a new word.
 */
class OfflineFirstWordRepository @Inject constructor(
    private val wordDao: WordDao,
    private val reviewLogDao: ReviewLogDao,
    private val dictionaryApi: DictionaryApi,
) : WordRepository {

    override fun observeWords(): Flow<List<WordEntity>> = wordDao.observeAll()

    override fun observeDueCount(today: Long): Flow<Int> = wordDao.observeDueCount(today)

    override fun observeWordCount(): Flow<Int> = wordDao.observeWordCount()

    override fun observeLearnedCount(): Flow<Int> =
        wordDao.observeLearnedCount(SpacedRepetition.LEARNED_BOX)

    override fun observeReviewDays(): Flow<List<Long>> = reviewLogDao.observeReviewDays()

    override fun observeReviewsOn(day: Long): Flow<Int> = reviewLogDao.observeReviewCountOn(day)

    override fun observeTotalReviews(): Flow<Int> = reviewLogDao.observeTotalReviews()

    override fun observeCorrectReviews(): Flow<Int> = reviewLogDao.observeCorrectReviews()

    override fun observeDailyStats(fromDay: Long): Flow<List<DailyStat>> =
        reviewLogDao.observeDailyStats(fromDay)

    override fun observeHardestWords(limit: Int): Flow<List<HardWord>> =
        reviewLogDao.observeHardestWords(limit)

    override suspend fun addWord(rawWord: String, today: Long): AddWordResult {
        val word = rawWord.trim().lowercase()
        if (word.isEmpty()) return AddWordResult.NotFound
        // Don't call the API again for a word we already have.
        if (wordDao.exists(word)) return AddWordResult.AlreadyExists

        val response = try {
            dictionaryApi.lookUp(word)
        } catch (e: HttpException) {
            // The API answers 404 when it doesn't know a word.
            return if (e.code() == 404) AddWordResult.NotFound else AddWordResult.NetworkError
        } catch (e: IOException) {
            return AddWordResult.NetworkError
        } catch (e: SerializationException) {
            return AddWordResult.NotFound
        }

        val entity = response.toWordEntity(today) ?: return AddWordResult.NotFound
        val newId = wordDao.insert(entity)
        return if (newId == -1L) AddWordResult.AlreadyExists else AddWordResult.Added(entity.word)
    }

    override suspend fun getDueWords(today: Long, limit: Int): List<WordEntity> =
        wordDao.getDueWords(today, limit)

    override suspend fun getPracticeWords(limit: Int): List<WordEntity> =
        wordDao.getPracticeWords(limit)

    override suspend fun recordReview(word: WordEntity, rating: Rating, today: Long): WordEntity {
        val next = SpacedRepetition.schedule(word.box, rating, today)
        val updated = word.copy(box = next.box, dueEpochDay = next.dueEpochDay)
        wordDao.update(updated)
        reviewLogDao.insert(ReviewLogEntity(wordId = word.id, epochDay = today, rating = rating))
        return updated
    }

    override suspend fun deleteWord(word: WordEntity) {
        wordDao.delete(word)
    }

    override suspend fun deleteAllData() {
        reviewLogDao.deleteAll()
        wordDao.deleteAll()
    }
}
