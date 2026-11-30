package com.example.wordwise.data.repository

import com.example.wordwise.domain.Rating
import com.example.wordwise.testutil.FakeDictionaryApi
import com.example.wordwise.testutil.FakeReviewLogDao
import com.example.wordwise.testutil.FakeWordDao
import com.example.wordwise.testutil.TestData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFirstWordRepositoryTest {

    private val wordDao = FakeWordDao()
    private val reviewLogDao = FakeReviewLogDao()
    private val api = FakeDictionaryApi()
    private val repository = OfflineFirstWordRepository(wordDao, reviewLogDao, api)
    private val today = 100L

    @Test
    fun `adding a known word saves it on the device`() = runTest {
        api.responses["evidence"] = listOf(TestData.entry("evidence"))

        val result = repository.addWord("  Evidence ", today)

        assertEquals(AddWordResult.Added("evidence"), result)
        assertEquals(listOf("evidence"), wordDao.allWords.map { it.word })
    }

    @Test
    fun `adding a duplicate does not call the API again`() = runTest {
        api.responses["evidence"] = listOf(TestData.entry("evidence"))
        repository.addWord("evidence", today)

        val result = repository.addWord("EVIDENCE", today)

        assertEquals(AddWordResult.AlreadyExists, result)
        assertEquals(1, api.lookUpCount)
        assertEquals(1, wordDao.allWords.size)
    }

    @Test
    fun `unknown word returns NotFound and saves nothing`() = runTest {
        val result = repository.addWord("qwertyuiop", today)

        assertEquals(AddWordResult.NotFound, result)
        assertTrue(wordDao.allWords.isEmpty())
    }

    @Test
    fun `no internet returns NetworkError and saves nothing`() = runTest {
        api.isOffline = true

        val result = repository.addWord("context", today)

        assertEquals(AddWordResult.NetworkError, result)
        assertTrue(wordDao.allWords.isEmpty())
    }

    @Test
    fun `blank input is rejected without calling the API`() = runTest {
        val result = repository.addWord("   ", today)

        assertEquals(AddWordResult.NotFound, result)
        assertEquals(0, api.lookUpCount)
    }

    @Test
    fun `recording a review moves the card and logs it`() = runTest {
        api.responses["concept"] = listOf(TestData.entry("concept"))
        repository.addWord("concept", today)
        val saved = wordDao.allWords.single()

        val updated = repository.recordReview(saved, Rating.GOT_IT, today)

        assertEquals(1, updated.box)
        assertEquals(today + 2, updated.dueEpochDay)
        assertEquals(updated, wordDao.allWords.single())
        assertEquals(Rating.GOT_IT, reviewLogDao.allLogs.single().rating)
        assertEquals(1, repository.observeReviewsOn(today).first())
    }

    @Test
    fun `due words only include cards due today or earlier`() = runTest {
        wordDao.insert(TestData.word(word = "old", dueEpochDay = today - 3))
        wordDao.insert(TestData.word(word = "now", dueEpochDay = today))
        wordDao.insert(TestData.word(word = "later", dueEpochDay = today + 5))

        val due = repository.getDueWords(today, limit = 10)

        assertEquals(listOf("old", "now"), due.map { it.word })
    }

    @Test
    fun `due words respect the limit`() = runTest {
        repeat(5) { wordDao.insert(TestData.word(word = "word$it", dueEpochDay = today)) }

        assertEquals(3, repository.getDueWords(today, limit = 3).size)
    }

    @Test
    fun `deleting all data clears words and history`() = runTest {
        api.responses["assess"] = listOf(TestData.entry("assess"))
        repository.addWord("assess", today)
        repository.recordReview(wordDao.allWords.single(), Rating.FORGOT, today)

        repository.deleteAllData()

        assertEquals(0, repository.observeWordCount().first())
        assertEquals(0, repository.observeTotalReviews().first())
    }
}
