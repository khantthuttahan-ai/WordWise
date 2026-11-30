package com.example.wordwise.data.remote

import com.example.wordwise.data.local.WordEntity
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path

// ===== JSON models =====

/*
 * Data transfer objects that match the JSON returned by the Free Dictionary API
 * (https://dictionaryapi.dev). Fields we don't need are ignored.
 */

@Serializable
data class DictionaryEntryDto(
    val word: String,
    val phonetic: String? = null,
    val phonetics: List<PhoneticDto> = emptyList(),
    val meanings: List<MeaningDto> = emptyList(),
)

@Serializable
data class PhoneticDto(
    val text: String? = null,
    val audio: String? = null,
)

@Serializable
data class MeaningDto(
    val partOfSpeech: String = "",
    val definitions: List<DefinitionDto> = emptyList(),
)

@Serializable
data class DefinitionDto(
    val definition: String = "",
    val example: String? = null,
)

// ===== Retrofit API =====

/** Retrofit description of the Free Dictionary API. No API key or account is needed. */
interface DictionaryApi {

    @GET("api/v2/entries/en/{word}")
    suspend fun lookUp(@Path("word") word: String): List<DictionaryEntryDto>

    companion object {
        const val BASE_URL = "https://api.dictionaryapi.dev/"
    }
}

// ===== JSON to flashcard =====

/**
 * Turns the API's nested response into a single flashcard.
 * Returns null when the response has no usable definition.
 */
fun List<DictionaryEntryDto>.toWordEntity(today: Long): WordEntity? {
    val entry = firstOrNull() ?: return null
    val meaning = entry.meanings.firstOrNull { meaning ->
        meaning.definitions.any { it.definition.isNotBlank() }
    } ?: return null
    val definition = meaning.definitions.first { it.definition.isNotBlank() }

    val phonetic = entry.phonetic?.takeIf { it.isNotBlank() }
        ?: entry.phonetics.firstOrNull { !it.text.isNullOrBlank() }?.text

    // Some audio links start with "//", so add the https part.
    val audioUrl = entry.phonetics
        .firstOrNull { !it.audio.isNullOrBlank() }
        ?.audio
        ?.let { if (it.startsWith("//")) "https:$it" else it }

    // Use this definition's example, or another example for the same meaning.
    val example = definition.example?.takeIf { it.isNotBlank() }
        ?: meaning.definitions.firstNotNullOfOrNull { other ->
            other.example?.takeIf { it.isNotBlank() }
        }

    return WordEntity(
        word = entry.word.trim().lowercase(),
        phonetic = phonetic,
        partOfSpeech = meaning.partOfSpeech,
        definition = definition.definition,
        example = example,
        audioUrl = audioUrl,
        box = 0,
        dueEpochDay = today,
        addedEpochDay = today,
    )
}
