package com.example.wordwise.testutil

import com.example.wordwise.data.local.ReviewLogDao
import com.example.wordwise.data.local.ReviewLogEntity
import com.example.wordwise.data.local.WordDao
import com.example.wordwise.data.local.WordEntity
import com.example.wordwise.data.remote.DefinitionDto
import com.example.wordwise.data.remote.DictionaryApi
import com.example.wordwise.data.remote.DictionaryEntryDto
import com.example.wordwise.data.remote.MeaningDto
import com.example.wordwise.data.remote.PhoneticDto
import com.example.wordwise.domain.DailyStat
import com.example.wordwise.domain.HardWord
import com.example.wordwise.domain.Rating
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

// ===== Main dispatcher for ViewModel tests =====

/**
 * ViewModels use Dispatchers.Main, which needs a real Android device.
 * This JUnit rule swaps it for a test dispatcher during unit tests.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

// ===== Fake WordDao =====

/** An in-memory stand-in for the Room WordDao, so repository tests run without a device. */
class FakeWordDao : WordDao {

    private val words = MutableStateFlow<List<WordEntity>>(emptyList())
    private var nextId = 1L

    /** Lets tests check exactly what was saved. */
    val allWords: List<WordEntity> get() = words.value

    override fun observeAll(): Flow<List<WordEntity>> =
        words.map { list -> list.sortedBy { it.word.lowercase() } }

    override suspend fun getDueWords(today: Long, limit: Int): List<WordEntity> =
        words.value
            .filter { it.dueEpochDay <= today }
            .sortedWith(compareBy({ it.dueEpochDay }, { it.box }))
            .take(limit)

    override suspend fun getPracticeWords(limit: Int): List<WordEntity> =
        words.value.sortedBy { it.box }.take(limit)

    override fun observeDueCount(today: Long): Flow<Int> =
        words.map { list -> list.count { it.dueEpochDay <= today } }

    override fun observeWordCount(): Flow<Int> = words.map { it.size }

    override fun observeLearnedCount(minBox: Int): Flow<Int> =
        words.map { list -> list.count { it.box >= minBox } }

    override suspend fun exists(word: String): Boolean =
        words.value.any { it.word.equals(word, ignoreCase = true) }

    override suspend fun insert(word: WordEntity): Long {
        if (exists(word.word)) return -1L
        val saved = word.copy(id = nextId++)
        words.value = words.value + saved
        return saved.id
    }

    override suspend fun update(word: WordEntity) {
        words.value = words.value.map { if (it.id == word.id) word else it }
    }

    override suspend fun delete(word: WordEntity) {
        words.value = words.value.filterNot { it.id == word.id }
    }

    override suspend fun deleteAll() {
        words.value = emptyList()
    }
}

// ===== Fake ReviewLogDao =====

/** An in-memory stand-in for the Room ReviewLogDao. */
class FakeReviewLogDao : ReviewLogDao {

    private val logs = MutableStateFlow<List<ReviewLogEntity>>(emptyList())
    private var nextId = 1L

    val allLogs: List<ReviewLogEntity> get() = logs.value

    override suspend fun insert(log: ReviewLogEntity) {
        logs.value = logs.value + log.copy(id = nextId++)
    }

    override fun observeReviewDays(): Flow<List<Long>> =
        logs.map { list -> list.map { it.epochDay }.distinct().sortedDescending() }

    override fun observeReviewCountOn(day: Long): Flow<Int> =
        logs.map { list -> list.count { it.epochDay == day } }

    override fun observeTotalReviews(): Flow<Int> = logs.map { it.size }

    override fun observeCorrectReviews(): Flow<Int> =
        logs.map { list -> list.count { it.rating == Rating.GOT_IT } }

    override fun observeDailyStats(fromDay: Long): Flow<List<DailyStat>> =
        logs.map { list ->
            list.filter { it.epochDay >= fromDay }
                .groupBy { it.epochDay }
                .toSortedMap()
                .map { (day, dayLogs) ->
                    DailyStat(
                        epochDay = day,
                        total = dayLogs.size,
                        correct = dayLogs.count { it.rating == Rating.GOT_IT },
                    )
                }
        }

    override fun observeHardestWords(limit: Int): Flow<List<HardWord>> =
        logs.map { list ->
            list.filter { it.rating == Rating.FORGOT }
                .groupBy { it.wordId }
                .map { (wordId, misses) -> HardWord(word = "word $wordId", misses = misses.size) }
                .sortedByDescending { it.misses }
                .take(limit)
        }

    override suspend fun deleteAll() {
        logs.value = emptyList()
    }
}

// ===== Fake dictionary API =====

/**
 * A fake dictionary API. Tests choose the answers, so no real network is used.
 * Unknown words behave like the real API: an HTTP 404 error.
 */
class FakeDictionaryApi : DictionaryApi {

    val responses = mutableMapOf<String, List<DictionaryEntryDto>>()
    var isOffline = false
    var lookUpCount = 0
        private set

    override suspend fun lookUp(word: String): List<DictionaryEntryDto> {
        lookUpCount++
        if (isOffline) throw IOException("No internet connection")
        return responses[word] ?: throw HttpException(
            Response.error<List<DictionaryEntryDto>>(
                404,
                "{}".toResponseBody("application/json".toMediaType()),
            ),
        )
    }
}

// ===== Sample data =====

/** Ready-made sample data shared by the unit tests. */
object TestData {

    fun entry(
        word: String,
        definition: String = "A test definition of $word.",
        example: String? = "An example sentence with $word.",
        audio: String? = "https://example.com/$word.mp3",
    ): DictionaryEntryDto = DictionaryEntryDto(
        word = word,
        phonetic = "/$word/",
        phonetics = listOf(PhoneticDto(text = "/$word/", audio = audio)),
        meanings = listOf(
            MeaningDto(
                partOfSpeech = "noun",
                definitions = listOf(DefinitionDto(definition = definition, example = example)),
            ),
        ),
    )

    fun word(
        word: String = "test",
        box: Int = 0,
        dueEpochDay: Long = 100,
    ): WordEntity = WordEntity(
        word = word,
        phonetic = null,
        partOfSpeech = "noun",
        definition = "A test definition of $word.",
        example = null,
        audioUrl = null,
        box = box,
        dueEpochDay = dueEpochDay,
        addedEpochDay = dueEpochDay,
    )
}
