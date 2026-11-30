package com.example.wordwise.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.wordwise.data.local.ReviewLogDao
import com.example.wordwise.data.local.WordDao
import com.example.wordwise.data.local.WordWiseDatabase
import com.example.wordwise.data.remote.DictionaryApi
import com.example.wordwise.data.repository.OfflineFirstWordRepository
import com.example.wordwise.data.repository.WordRepository
import com.example.wordwise.data.settings.DataStoreSettingsRepository
import com.example.wordwise.data.settings.SettingsRepository
import com.example.wordwise.domain.SystemTodayProvider
import com.example.wordwise.domain.TodayProvider
import com.example.wordwise.reminders.ReminderScheduler
import com.example.wordwise.reminders.WorkManagerReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import javax.inject.Singleton

// ===== Storage =====

/** Tells Hilt how to build the on-device storage: the Room database and DataStore. */
@Module
@InstallIn(SingletonComponent::class)
object StorageModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WordWiseDatabase =
        Room.databaseBuilder(context, WordWiseDatabase::class.java, "wordwise.db").build()

    @Provides
    fun provideWordDao(database: WordWiseDatabase): WordDao = database.wordDao()

    @Provides
    fun provideReviewLogDao(database: WordWiseDatabase): ReviewLogDao = database.reviewLogDao()

    @Provides
    @Singleton
    fun provideSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("settings") },
        )
}

// ===== Network =====

/** Tells Hilt how to build the network objects (Retrofit and the dictionary API). */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideDictionaryApi(json: Json): DictionaryApi =
        Retrofit.Builder()
            .baseUrl(DictionaryApi.BASE_URL)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(DictionaryApi::class.java)
}

// ===== Interface bindings =====

/**
 * Connects each interface to the class that implements it.
 * Tests can swap in fakes because the app only ever asks for the interfaces.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {

    @Binds
    @Singleton
    abstract fun bindWordRepository(impl: OfflineFirstWordRepository): WordRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    abstract fun bindTodayProvider(impl: SystemTodayProvider): TodayProvider

    @Binds
    abstract fun bindReminderScheduler(impl: WorkManagerReminderScheduler): ReminderScheduler
}
