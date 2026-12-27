# AGENTS.md

`CLAUDE.md` is a symlink to this file.

## Project

Bookline: single-module Android app (Kotlin + Jetpack Compose) that fetches a Goodreads RSS feed and
renders the library as a timeline. Personal prototype, single professional developer.

- Package: `fi.pomeranssi.bookline`
- Min SDK 28, target SDK 37, Java 17 source and target level, Gradle 9 (Kotlin DSL) on JDK 21.

## Authoritative docs

- `ARCHITECTURE.md`: package layout, data flow, sync safety, to-read sort overrides. Always consult
  for current layout. Update when packages or significant components change.
- `README.md`: user-facing feature list. Update when user-visible features change.
- `docs/PUBLICATION.md`: Google Play release checklist, and the Goodreads terms and trademark rules
  that the app follows.

## Specs

Requirements live in `specs/`, one file per app area. Format: `specs/README.md`.

- Read the relevant spec before planning or implementing a feature.
- Add new requirements as `- [ ]`. Tick them (`- [x]`) in the commit that implements them.
- Ask before changing or removing a requirement, and before implementing anything that depends on an
  "Open questions" item.
- Don't build "Not required" items or raise them in reviews.
- "Free choices", and any detail that the specs don't name, are yours to decide. Change one without
  asking if that gives the current task a better result, such as in design, architecture, or UX.

## Common commands

```bash
mise install                 # install the JDK and oxfmt
mise run format-docs         # format Markdown (oxfmt); run after editing it, including specs
mise run check-docs          # verify Markdown formatting (CI)
./gradlew assembleDebug      # build debug APK (CI)
./gradlew installDebug       # install on connected device/emulator
./gradlew assembleRelease    # signed release build (needs local.properties keystore vars)
./gradlew lint               # Android lint (CI); warningsAsErrors, must be clean
./gradlew spotlessApply      # format code (ktlint); always run after editing Kotlin or Gradle files
./gradlew spotlessCheck      # verify code formatting (CI)
./gradlew testDebugUnitTest  # run local unit tests (CI)
./gradlew clean
```

CI (`.github/workflows/ci.yml`) runs the commands marked CI on every PR and push to main. Lint
reports new-version-available checks as informational only. ktlint config is in `.editorconfig`.

Unit tests exist only for pure logic with mangling risk (e.g. `SeriesParser`). Don't add test files
elsewhere unless explicitly asked. `example-feed.rss` at repo root is sample Goodreads data for
manual parser testing. If missing, ask the user to re-export it from Goodreads.

## Tech stack

- **Kotlin 2.3+**: idiomatic modern Kotlin.
- **Jetpack Compose + Material 3**: no XML layouts, no deprecated Compose APIs (old `accompanist`
  libs folded into platform). Use `MaterialTheme` tokens (colors, typography, shapes), never
  hardcoded values. Support dynamic color.
- **Room** for local persistence, **Coil 3** for images.
- **HttpURLConnection** + `XmlPullParser` for RSS. No Retrofit/OkHttp client.
- **Compose Navigation**: one `MainActivity`, MVVM, ViewModels exposing `StateFlow<UiState>`.
- **Manual constructor injection**: no Hilt/Dagger/Koin. Lightweight `ServiceLocator` or factory is
  acceptable.
- **Dependencies**: add to `gradle/libs.versions.toml` first, then reference in
  `app/build.gradle.kts`. When adding or removing an `implementation` dependency, update the
  hand-maintained `OPEN_SOURCE_LIBRARIES` list in `ui/about/AboutScreen.kt`. Verify that a new
  library is Apache-2.0; if not, adjust the attribution text.
- No multi-module splits unless explicitly discussed.
- No release or deploy pipelines. Release builds run locally in Android Studio.

## Architecture essentials (full detail in ARCHITECTURE.md)

- **Offline-first**: Room is the single source of truth. `BookRepository.sync()` fetches all RSS
  pages, upserts into `books` + `book_series` + `series_info`, then emits via `Flow`.
- **SyncCoordinator** (`ui/common/`): Mutex-backed singleton that all ViewModels delegate to; at
  most one sync runs at a time. `checkSync()` for auto-sync on resume, `requestSync()` for
  pull-to-refresh. Shared `isRefreshing` + `lastSyncResult` StateFlows drive all screens.
- **30-day retention**: don't delete books missing from the feed immediately; `lastSyncedMs` keeps
  them, which protects against partial syncs and Goodreads outages. After >30 days of inactivity,
  all timestamps are refreshed before sync to avoid mass deletion.
- **Stale books**: `lastSyncedMs < lastSuccessfulSyncMs` renders at 50% opacity with a warning
  badge.
- **To-read manual reorder**: `book_sort_overrides` holds an effective sort date (epoch ms) per
  book, separate from `books` so it survives sync. Default: `userDateAdded` × 86 400 000.
  Drag-to-reorder computes midpoint / ±1 day vs neighbors.
- **Series rename/merge**: `series_info` maps parsed series name → display name. `BookRepository`
  applies it when writing `book_series`, in `sync()` and `renameSeries()`.
- **Settings**: `SettingsRepository` stores the feed URL Keystore-encrypted and the sync timestamp
  in plain text, both in SharedPreferences.

## Code conventions

- Keep composables small and focused; extract reusable pieces early.
- Keep business logic out of composables: push it into ViewModels or repositories.
- Use `sealed interface` / `sealed class` for UiState hierarchies.
- Prefer `data class` and `value class` for models.
- Use named arguments for Compose modifiers and non-obvious parameters.
- Group imports; no wildcard imports.

## File placement

- **New screen**: `<Name>Screen.kt` + `<Name>ViewModel.kt` with sealed `UiState` type, in `ui/`.
- **New data source**: DAO/entity in `data/db/`, domain model in `domain/model/`, repository class
  in `data/repository/`.
- Network code goes in `data/network/`, use cases (none yet) in `domain/`, theme, navigation and
  common UI utilities in `ui/`.
