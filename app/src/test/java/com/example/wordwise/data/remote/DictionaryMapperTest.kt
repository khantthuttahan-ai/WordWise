package com.example.wordwise.data.remote

import com.example.wordwise.testutil.TestData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DictionaryMapperTest {

    private val today = 200L

    @Test
    fun `maps the first meaning into a new flashcard`() {
        val card = listOf(TestData.entry("Evidence")).toWordEntity(today)

        assertNotNull(card)
        card!!
        assertEquals("evidence", card.word)
        assertEquals("noun", card.partOfSpeech)
        assertEquals("A test definition of Evidence.", card.definition)
        assertEquals("An example sentence with Evidence.", card.example)
        assertEquals("/Evidence/", card.phonetic)
        assertEquals("https://example.com/Evidence.mp3", card.audioUrl)
        assertEquals(0, card.box)
        assertEquals(today, card.dueEpochDay)
        assertEquals(today, card.addedEpochDay)
    }

    @Test
    fun `uses phonetics text when the main phonetic is missing`() {
        val entry = TestData.entry("concept").copy(phonetic = null)

        val card = listOf(entry).toWordEntity(today)

        assertEquals("/concept/", card?.phonetic)
    }

    @Test
    fun `adds https to protocol-relative audio links`() {
        val entry = TestData.entry("assess", audio = "//ssl.gstatic.com/assess.mp3")

        val card = listOf(entry).toWordEntity(today)

        assertEquals("https://ssl.gstatic.com/assess.mp3", card?.audioUrl)
    }

    @Test
    fun `skips meanings that have no definitions`() {
        val entry = TestData.entry("derive").copy(
            meanings = listOf(
                MeaningDto(partOfSpeech = "noun", definitions = emptyList()),
                MeaningDto(
                    partOfSpeech = "verb",
                    definitions = listOf(DefinitionDto(definition = "To get something from a source.")),
                ),
            ),
        )

        val card = listOf(entry).toWordEntity(today)

        assertEquals("verb", card?.partOfSpeech)
        assertEquals("To get something from a source.", card?.definition)
        assertNull(card?.example)
    }

    @Test
    fun `empty response gives no card`() {
        assertNull(emptyList<DictionaryEntryDto>().toWordEntity(today))
    }

    @Test
    fun `response without any definitions gives no card`() {
        val entry = TestData.entry("empty").copy(meanings = emptyList())

        assertNull(listOf(entry).toWordEntity(today))
    }
}
