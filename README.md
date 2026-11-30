# WordWise 📚

A vocabulary-building Android app for university students. Learn a few words a day with flashcards and spaced repetition. There's no pressure and nothing is tracked.

Built for **CP3406 Assessment 3 (Education App)** with Kotlin, Jetpack Compose and Material Design 3.

## Features

| Screen | What it does |
|---|---|
| **Home** (landing) | Today's progress towards the daily goal, a "kind" streak, a Start review button and shortcuts. Starter words for empty decks. |
| **Review** (activity) | Flip each flashcard, hear the pronunciation, then rate it *Forgot / Almost / Got it*. A session stops at the daily goal ("Done for today"). |
| **Words** | Add any English word. It is looked up online and saved for offline use. You can see and delete words. |
| **Stats** (user statistics) | Words learned, accuracy, current and best streak, a 7-day chart and the words you forget most. |
| **Settings** | Daily goal, pronunciation sound, larger text, optional daily reminder, "What WordWise stores" and **Delete all my data**. |

### Screenshots

| Home | Review | Words | Stats | Settings |
|---|---|---|---|---|
| ![Home](screenshots/home.png) | ![Review](screenshots/review.png) | ![Words](screenshots/words.png) | ![Stats](screenshots/stats.png) | ![Settings](screenshots/settings.png) |

### How learning works
- **Spaced repetition (Leitner boxes).** Each card sits in box 0 to 5. "Got it" moves it up a box, and higher boxes wait longer (1, 2, 4, 7, 14 then 30 days). "Forgot" sends it back to box 0.
- **Kind streaks.** One rest day never breaks your streak.
- **Natural stopping point.** Each session ends at your daily goal. Extra practice is clearly optional.

## Architecture

MVVM with a Repository layer, Hilt dependency injection and an offline-first data flow.

```
UI (Compose screens)  ->  ViewModels (StateFlow)  ->  Repository  ->  Room (local) + Retrofit (network)
```

```
com.example.wordwise
├── domain/        Pure Kotlin logic: SpacedRepetition, StreakCalculator, StatsCalculator, TodayProvider
├── data/
│   ├── local/     Room entities, DAOs (Flow queries, a JOIN, GROUP BY stats, a foreign key) and the database
│   ├── remote/    Retrofit API, DTOs (kotlinx.serialization) and the DTO -> entity mapper
│   ├── settings/  DataStore-backed SettingsRepository
│   └── repository/ WordRepository interface + OfflineFirstWordRepository
├── di/            Hilt modules (storage, network, interface bindings)
├── reminders/     Optional daily reminder (WorkManager + notification channel)
└── ui/            navigation/, home/, review/, words/, stats/, settings/
```

- **Navigation:** Navigation Compose with type-safe `@Serializable` routes, a bottom navigation bar that saves and restores each tab's state, and a route argument (`ReviewRoute(extraPractice)`) read in the ViewModel with `SavedStateHandle.toRoute()`.
- **Networking:** [Free Dictionary API](https://dictionaryapi.dev/) through Retrofit. It handles 404 (unknown word) and no-internet errors.
- **Persistence:** Room for words and review history, DataStore for settings.

## Ethical design (from Assessment 2)

| Commitment | How it's built |
|---|---|
| No dangerous permissions | Only `INTERNET`, plus `POST_NOTIFICATIONS`, which is asked for only when the user turns reminders on. `AD_ID` is removed in the manifest. |
| Data stays on the device | Room and DataStore only. No account. Only the word being looked up is sent to the dictionary API. |
| No ad or tracking SDKs | The dependencies are AndroidX, Hilt, Retrofit/OkHttp and kotlinx.serialization only. |
| Opt-in reminders | Off by default, with their own notification channel and a time the user picks. At most one a day, and only if the user hasn't studied yet. |
| Kind streaks | Rest days allowed, a "Done for today" stopping point, no guilt-trip wording. |
| Accessible by default | Content descriptions, headings for TalkBack, whole-row switch targets, a Larger text setting, and a spoken description for each chart bar. |
| User control | An in-app "What WordWise stores" explanation and a one-tap **Delete all my data**. |

## Testing

- **Unit tests** (`app/src/test`): spaced repetition, streaks, stats, DTO mapping, the repository (with fake DAOs and a fake API) and `WordsViewModel`.
  Run them with `./gradlew test`, or right-click the `test` folder and choose **Run Tests**.
- **GUI tests** (`app/src/androidTest`): the Compose flashcard and Home screen.
  Run them on an emulator with `./gradlew connectedAndroidTest`.
- ![UI tests passing](screenshots/ui-tests.png)

## Running the app
1. Open the project in Android Studio.
2. Let Gradle sync, then run the app on an emulator or phone running Android 9.0 Pie (API 28) or newer.
3. Tap **Add starter words** on the Home screen. This needs an internet connection.

## Design decisions
- **Pronunciation uses on-device text-to-speech.** The Free Dictionary API's audio links started returning 404, so WordWise reads words aloud with the phone's own speech engine instead. It works offline, for every word, and sends nothing extra over the network.