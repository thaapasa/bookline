# Bookline — Architecture

> **Last updated:** 2027-01-01

## Overview

Bookline is a personal Android app that reads your library from the Hardcover API, displays your
books in a visually pleasing timeline, and saves your changes to Hardcover. It is a small-scope,
single-developer project — the emphasis is on clean code, not enterprise process.

The requirements of each area of the app are in [`specs/`](specs/README.md). The UI design is a
Brilliant project in [`design/Bookline/`](design/Bookline/README.md).

## Tech Stack

| Concern       | Choice                                                                 |
| ------------- | ---------------------------------------------------------------------- |
| Language      | Kotlin (2.3+)                                                          |
| UI toolkit    | Jetpack Compose                                                        |
| Design system | Material 3 (Material You, dynamic color)                               |
| Min SDK       | 28 (Android 9) · Target SDK 37                                         |
| Build         | Gradle 9 with Kotlin DSL + version catalog (`libs.versions.toml`)      |
| Async         | Kotlin Coroutines + Flow                                               |
| Networking    | HttpURLConnection (no library for a few requests)                      |
| JSON parsing  | kotlinx.serialization                                                  |
| Image loading | Coil 3 (Compose)                                                       |
| Local storage | Room (SQLite)                                                          |
| Navigation    | Compose Navigation                                                     |
| DI            | Manual / simple constructor injection (no Hilt/Dagger — keep it light) |
| Secrets       | Android Keystore (AES-256-GCM) + plain SharedPreferences               |
| Architecture  | Single-activity, MVVM with UiState pattern                             |

## Module Structure

Single `:app` module — no multi-module split planned unless complexity grows.

## Package Layout

```
fi.pomeranssi.bookline
├── data                          # Data layer
│   ├── db                        # Room database
│   │   ├── LibraryEntities       # Tables for books, readings, series, the lists of the books, all lists, the to-read order and the time of the last sync
│   │   ├── LibraryDao            # Observes all books, and replaces one or all of them in one transaction
│   │   └── BooklineDatabase
│   ├── network                   # Hardcover GraphQL API
│   │   ├── HardcoverApi          # The GraphQL requests
│   │   ├── HardcoverAuth         # OAuth sign-in, renewing and revoking the tokens
│   │   ├── HardcoverHttp         # Sends requests, and turns failures into a SyncError
│   │   ├── HardcoverDto          # The JSON of the API as data classes
│   │   ├── HardcoverMapper       # JSON classes → Book, Edition, BookList and OrderList
│   │   └── SyncError             # Why a sync or a change failed
│   └── repository
│       ├── BookRepository        # The saved books, and the series and the to-read list made from them
│       └── SettingsRepository    # The Hardcover session, encrypted
├── domain
│   └── model
│       ├── Book                  # Book, ReadingStatus, Reading and BookList
│       ├── CatalogBook           # A search result, which may not be in the user's library
│       ├── Edition               # An edition of a book, and the order of the editions in the list
│       ├── OrderList             # The Hardcover list that has the order of the to-read list
│       ├── ToReadOrder           # The order of the to-read list, and the steps that save it
│       ├── Series                # A series with the user's books in it
│       └── SeriesEntry           # The place of a book in a series
├── ui                            # Presentation layer
│   ├── theme                     # Material 3 theme (Color, Type, Theme)
│   ├── navigation                # NavHost, route definitions, BooklineApp scaffold
│   │   ├── BooklineApp           # Top-level scaffold with TopAppBar + BottomNavBar
│   │   └── TopLevelRoute         # Enum of bottom-nav destinations
│   ├── components                # Shared UI components (BookCard, SeriesCard, BookCover, RatingStars, ConfirmationDialog, ExternalLinkButton, SyncErrorBanner, placeholders)
│   ├── common                    # Cross-cutting utilities (DateFormatters, PreviewData fixtures)
│   │   ├── SyncCoordinator       # Runs syncs and changes one at a time, signs in and out
│   │   └── LibraryEditor         # The changes that the user can make to the library
│   ├── timeline                  # Timeline screen (main screen)
│   │   ├── TimelineEntry         # Turns books into cards, one for each reading
│   │   ├── TimelineScreen        # LazyColumn of book cards with covers
│   │   └── TimelineViewModel     # Groups the cards into sections, exposes TimelineUiState
│   ├── shelves                   # To read screen
│   │   ├── ToReadScreen          # LazyColumn of BookCards, or ReorderList when reordering is on
│   │   ├── ToReadViewModel       # Shows the order that the user has made also while it is being saved
│   │   └── ReorderList           # Compact rows that the user can drag
│   ├── library                   # Library screen (all books with search and filters)
│   │   ├── LibraryScreen         # Search field, chips for lists and statuses, LazyColumn of BookCards
│   │   └── LibraryViewModel      # Search and filters, exposes LibraryUiState
│   ├── series                    # Book Series screens (list + detail)
│   │   ├── SeriesListScreen      # LazyColumn of series cards, pull-to-refresh
│   │   ├── SeriesListViewModel   # Observes the main series, exposes SeriesListUiState
│   │   ├── SeriesDetailScreen    # Books in a series ordered by position
│   │   └── SeriesDetailViewModel # Loads one series by id
│   ├── detail                    # Book detail screen, and the dialogs for the rating and the dates of a reading
│   │   ├── ListsDialog           # Dialog where the user chooses the lists of a book and names a new one
│   │   ├── EditionPicker         # Loads and filters the editions, owned by the ViewModel of a page
│   │   └── EditionSheet          # Bottom sheet where the user chooses an edition
│   ├── add                       # Searches Hardcover and adds a book, opened from To read and Library
│   ├── settings                  # Settings screen (language, sign-in, saved books)
│   │   ├── SettingsScreen        # Compose UI for settings
│   │   └── SettingsViewModel     # Signs in and out, deletes the saved books
│   └── about                     # About screen (version, disclaimer, external links)
│       └── AboutScreen           # Static content, no ViewModel needed
└── MainActivity.kt               # Single Activity entry point
```

## Data Flow

```
Hardcover GraphQL API
        │
        ▼
   HardcoverApi        ──  one request for the whole library
        │
        ▼
   HardcoverMapper     ──  checks that nothing is missing, JSON classes → Library
        │
        ▼
   SyncCoordinator     ──  at most one request at a time, writes only if the session is still the same
        │
        ▼
   BookRepository      ──  replaces all books in one transaction, exposes Flow<List<Book>>
        │
        ▼
   ViewModel           ──  exposes StateFlow<UiState>, isRefreshing and the last error
        │
        ▼
   Compose Screen      ──  observes state, pull-to-refresh triggers sync
```

A change to a book goes the other way:

```
Compose Screen        ──  the user edits a book
        │
        ▼
   LibraryEditor       ──  one function for each change, exposes the unfinished changes and the last error
        │
        ▼
   SyncCoordinator     ──  waits for a running sync, renews the tokens
        │
        ▼
   HardcoverApi        ──  a mutation that asks for the whole row of the book
        │
        ▼
   BookRepository      ──  replaces the book with the one in the answer
```

Adding a book first reads what the library in Hardcover has about it. The saved books can be old,
and an add would overwrite the fields of a book that is in the library already. If the library has
the book, the app changes only the edition, and only if the user chose another one.

Changing the lists of a book takes several requests. The app first reads which lists have the book,
because taking it off a list needs the id of its row, and the app doesn't save those ids. An old id
would give no error, so the app would wrongly show the book as removed. `ListsDialog` passes on only
the lists that the user changed, so a list that the book got on the website stays as it is. The app
first takes the book off lists, then adds it to others, and makes the new list last. It saves each
step when it succeeds. If a later step fails, the app keeps the earlier ones, because Hardcover has
them too.

The app saves the answer, because Hardcover changes readings and statuses on its own when a book
changes. The screens show the old values until the answer comes, so a refused change needs no undo.
`BooklineApp` shows the error of a failed change on every screen, because the user can leave the
page of the book before the change ends.

## Key Screens

1. **Timeline** — chronological view of books read (main screen)
2. **Series** — browse the main series of the books with fan-style cover cards
3. **To read** — books with the status Want to read, in the user's order
4. **Library** — all books with search (title/author), and filters by list and reading status
5. **Book detail** — cover, metadata, rating, readings, description; editing and removing the book;
   choosing the edition and the lists; series names link to series detail
6. **Series detail** — books in a series ordered by position
7. **Add a book** — search the catalog of Hardcover, and add a book as Want to read; a result opens
   its details, where the user can choose the edition, and the book detail page replaces them when
   the book is in the library
8. **Settings** — language, Hardcover sign-in, data management

## Sync Safety

A sync fetches the whole library or fails. A failed sync changes nothing.

- **One transaction**: a sync deletes the old books and inserts the new ones in one transaction, and
  every screen reads the books with one query. So no screen shows half of a sync.
- **Missing rows**: Hardcover can limit the number of rows in an answer without an error. The query
  also asks for the number of books and of rows in each list, and the sync fails if they don't
  match.
- **One request at a time**: a sync and a change to the library use the same lock in
  `SyncCoordinator`. So a sync that started before a change can't overwrite it. A sync that the user
  or the app starts is ignored while the lock is taken. A change and the sync after a sign-in wait
  for their turn. The work runs in a scope that lives as long as the app, so leaving a screen
  doesn't stop it.
- **A sync after a change**: Hardcover can return the old library for some seconds after a change. A
  sync waits until 5 seconds have passed since the last change.
- **Lost answers**: `SyncError.NoAnswer` means that a request was sent but the answer got lost. The
  app can't know whether Hardcover saved the change, so it syncs at once. It does the same after
  `SyncError.Other`. After the other errors, Hardcover hasn't run the request.
- **Rate limit**: when Hardcover asks the app to slow down, the app waits and sends the request
  again. This is safe for a change too, because Hardcover rejects the whole request. The app never
  repeats a change for another reason, except after renewing refused tokens.
- **Automatic sync**: the main lists call `checkSync` when they resume. It syncs when the last
  successful sync is over an hour old, or when the database has no time for it. The time is in the
  database, so it disappears together with the books.
- **Signing out**: a sync and a change remember the session that they started with. If the session
  has changed when the answer arrives, they drop the answer. Signing out never waits for the
  network.

The tokens and the answers have private data. They are never logged, and the errors have only what
Hardcover says about the failure. Redirects are off, so that the tokens go to no other host.

## To-Read Order

Hardcover has no order for the want-to-read status, so the order is a private list named "Bookline
to read". Its positions are the places of the books. The app saves a copy of the places for use
offline.

- **Identity**: the mark `[bookline:to-read-order]` in the description identifies the list. The name
  can't do that, because the user can rename the list or have another one with the same name. If the
  user removes the mark, the list becomes a normal list that the app doesn't change. This takes
  effect after the next sync. Until then, the app uses the list that it knows.
- **Hidden**: `HardcoverMapper` leaves the list out of the lists of the books and out of the lists
  that the user can choose from, so no screen shows it.
- **Books without a place** come first, with the latest added first.
- **Moving a book** gives a place to it and to every book below it, because the books without a
  place always come first. `ToReadOrder` calculates this.
- **Saving in steps**: Hardcover allows 10 changes at once, and then one in a second. A step adds up
  to 9 books to the list and then sets the positions of the whole list in one atomic call. The
  lowest books go first, so the visible order stays the same until the last step. If the app is
  closed in between, only the move is lost. The first move of a long list can take a minute.
- **More moves while saving**: `LibraryEditor` keeps the newest order, and each save takes that one.
  If a save fails, the app drops the order and shows what Hardcover has.
- **No second list**: if the app doesn't know the list, it asks Hardcover for it before making one.
- **Cleanup**: after each sync and each change, `SyncCoordinator` takes off the books that the user
  no longer wants to read. One request takes off at most 10, and the rest wait for the next time.

## Sign-in

The app uses the [OAuth authorization code flow with PKCE](https://docs.hardcover.app/api/oauth/).
`SyncCoordinator` runs it, and `HardcoverAuth` has the requests.

1. The app saves a random state and verifier, and opens the sign-in page in the browser. It asks for
   a browser, because the Android app of Hardcover also opens links to the site.
2. Hardcover sends the browser to `fi.pomeranssi.bookline:/oauth/callback`, which opens
   `MainActivity`. The debug build uses the scheme `fi.pomeranssi.bookline.debug`. Any app can open
   that address, so the app ignores one without the saved state.
3. The app trades the code for an access token, which lasts a week, and a refresh token, which lasts
   six months.

The app asks for permission to read the catalog and the user's library, lists and content, and to
change the library and the lists. A session without the new permissions still syncs. A change then
fails, and Settings offers the sign-in again.

A sync or a change renews the tokens when the access token is about to expire, or when Hardcover
refuses it. A refresh token works once, and Hardcover ends the session if it gets the same one
twice. So only one renewal runs at a time, it is never repeated on its own, and the new tokens are
on the disk before the app uses them. If the answer to a renewal gets lost, the user has to sign in
again.

## Localization

- **Languages**: English (default, `res/values/strings.xml`) and Finnish
  (`res/values-fi/strings.xml`, where the app is named _Lukujana_). All user-facing text goes
  through string resources; only `@Preview` composables may use hardcoded strings.
- **Per-app language**: `res/xml/locales_config.xml` + `android:localeConfig` in the manifest enable
  the Android 13+ system per-app language picker. `androidResources.localeFilters` in
  `app/build.gradle.kts` limits packaged locales to `en`/`fi` — add new languages in both places,
  plus an option in `LanguageDropdown` in `SettingsScreen`.
- **In-app language selector**: the Settings screen opens with a Language dropdown (System default /
  English / Suomi) that reads and writes the same per-app locale store via
  `LocaleManager.applicationLocales`, so it stays in sync with the system dialog. API 33+ only; the
  section is hidden on older versions (`currentLanguageTag = null`), where the app follows the
  system locale.
- **Counts use `<plurals>`** (`book_count`, `series_count`, `page_count`, …) via
  `pluralStringResource`.
- **ViewModels never resolve display text**: `TimelineViewModel` emits `SectionTitle` (sealed:
  `Text` / `MonthName` / `CurrentlyReading` / `DateUnknown`) and the composable resolves it against
  the current locale, because ViewModels outlive locale changes. Dates are formatted with
  `DateFormatters.displayDate` (localized `FormatStyle.MEDIUM`, resolved per call).
- **Sync errors** are data (`SyncError`), and the UI turns them into text. Only the technical reason
  in `SyncError.Other` stays in English.

## Design Decisions

- **Few tests** — this is a quick personal prototype. Unit tests cover only pure logic that is easy
  to break, such as mapping the answer of Hardcover to books. Otherwise code quality is maintained
  via clean architecture and code review.
- **No deployment pipeline** — GitHub Actions checks formatting, lint, unit tests and the debug
  build. Release builds run locally in Android Studio.
- **No DI framework** — simple constructor injection keeps the dependency graph transparent. A
  `ServiceLocator` or manual factory is fine at this scale.
- **Offline-first** — the UI shows only what is in Room. A sync and a change update Room from the
  answers of Hardcover. Changes need a network connection, and the app doesn't queue them.
- **No database migrations** — when the version of the database changes, Room deletes the tables,
  and the next check fetches the books again.
- **Single module** — avoids build complexity; package-level separation provides enough boundary
  enforcement.
