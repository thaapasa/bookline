# 📚 Bookline

**A timeline for your books.**

Bookline is an Android app that reads your library from [Hardcover](https://hardcover.app/) and
shows the books that you have read, and the ones that you want to read, on a timeline.

Bookline is an unofficial app. It is not affiliated with, endorsed by, or sponsored by Hardcover.

## ✨ Features

### Core Screens

- **Reading Timeline** — your books by the year and month when you read them. A book that you have
  read many times appears once for each reading. The books that you are reading now or have paused
  come first. You can collapse one section or all of them.
- **To read** — the books that you want to read, in your own order. Turn on reordering in the top
  bar and drag the books. New books come first. Bookline saves the order in a private list in
  Hardcover.
- **Series** — the main series of your books as cards with a fan of covers. Filter them by name, and
  open a series to see its books in order.
- **Library** — all your books. Search by title or author, and filter by reading status or by your
  Hardcover lists.
- **Add a Book** — search Hardcover by title, author or ISBN, and add a book to the ones that you
  want to read. Tap the plus sign in To read or Library. Tap a result to see its details first. A
  result also shows the translated title that you searched for. On the details page, you can choose
  the edition before you add the book.
- **Did Not Finish** — books that you gave up have a gray cover and muted colors, so that they stand
  out from the books that you finished.

### Book Detail

- Cover, title, author, reading status, and your rating with half stars. Tap the cover to view it
  full-screen, then pinch or double-tap to zoom.
- Tap the status, the rating or the dates of a reading to change them. You can also add and remove
  readings, and remove the book from your library.
- Choose the edition of the book, such as a translation or an audiobook. You can filter the editions
  by language. The title, cover, page count and ISBN come from the edition that you choose.
- Choose which of your Hardcover lists have the book, or make a new private list for it.
- All series of the book, with links to them
- The start and end dates of every reading
- Average rating, ISBN, page count, publication year, date added, and your lists that have the book
- Description, and a link to the page of the book in Hardcover

### Hardcover Integration

- **Sync** — fetches your whole library when you open the app and the last sync is more than an hour
  old. To sync at any time, pull down a list.
- **Offline-ready** — the books are saved on the device, so you can browse them without a network
  connection.
- **Editing** — the changes that you make in Bookline go to Hardcover right away. They need a
  network connection.

### Look & Feel

- **Material You theming** — dynamic color support with Material 3
- **Dark mode** — full light and dark theme support
- **Animated UI** — the arrow of a section turns when you collapse or expand it, and the message
  about deleted books fades in
- **Localized** — English (default) and Finnish (as _Lukujana_), selectable in-app from Settings or
  via the Android 13+ system per-app language settings

## 📸 Screenshots

| Timeline                                                          | Book details                                                              | To read                                                         |
| ----------------------------------------------------------------- | ------------------------------------------------------------------------- | --------------------------------------------------------------- |
| ![Timeline](assets/play-store/screenshots/en/play-1-timeline.png) | ![Book details](assets/play-store/screenshots/en/play-2-book-details.png) | ![To read](assets/play-store/screenshots/en/play-3-to-read.png) |

| Series                                                        | Library                                                         | Editions                                                          |
| ------------------------------------------------------------- | --------------------------------------------------------------- | ----------------------------------------------------------------- |
| ![Series](assets/play-store/screenshots/en/play-4-series.png) | ![Library](assets/play-store/screenshots/en/play-5-library.png) | ![Editions](assets/play-store/screenshots/en/play-6-editions.png) |

## 🏗️ Tech Stack

| Layer             | Technology                                     |
| ----------------- | ---------------------------------------------- |
| **Language**      | Kotlin 2.3+                                    |
| **UI**            | Jetpack Compose with Material 3 / Material You |
| **Async**         | Kotlin Coroutines + Flow                       |
| **Networking**    | HttpURLConnection and kotlinx.serialization    |
| **Image loading** | Coil 3 (Compose)                               |
| **Local storage** | Room                                           |
| **Navigation**    | Compose Navigation                             |
| **Minimum SDK**   | 28 (Android 9 Pie)                             |
| **Target SDK**    | 37                                             |
| **Build system**  | Gradle 9 (Kotlin DSL) with version catalog     |
| **Architecture**  | Single-activity MVVM, single module            |
| **DI**            | Manual constructor injection (no Hilt/Dagger)  |

> For a deeper dive into the architecture, data flow, and package layout see
> [`ARCHITECTURE.md`](ARCHITECTURE.md). For the requirements of each area of the app, see
> [`specs/README.md`](specs/README.md).

## 🚀 Getting Started

### Prerequisites

- **Android Studio** Meerkat (2024.3+) or newer
- [**mise**](https://mise.jdx.dev/), which installs the JDK and the Markdown formatter
- An Android device or emulator running **API 28+**

### Build & Run

```bash
# Clone the repository
git clone https://github.com/thaapasa/bookline.git
cd bookline

# Install the tools
mise install

# Build a debug APK
./gradlew assembleDebug

# Install on a connected device / emulator
./gradlew installDebug
```

### Sign in to Hardcover

To see your books, sign in with your Hardcover account:

1. In Bookline, open **Settings** and tap **Sign in with Hardcover**. The browser opens.
2. Approve the access. Bookline asks to read and change your library and your lists.
3. The browser returns to Bookline, which fetches your books.

The debug build is a separate app named Bookline Debug, so you can install it next to the production
app. It has its own books and sign-in.

To publish your own version with another application ID, register it at Hardcover with the redirect
URIs `<application ID>:/oauth/callback` and `<application ID>.debug:/oauth/callback`, and change the
client ID in `HardcoverAuth`. The registration must allow the permissions that `HardcoverAuth` asks
for.

## 🗂️ Project Structure

```
bookline/
├── app/
│   └── src/main/
│       ├── java/fi/pomeranssi/bookline/
│       │   ├── data/                # Data layer (db, network, repository)
│       │   ├── domain/model/        # Domain models (Book, Series, etc.)
│       │   ├── ui/                  # Presentation layer
│       │   │   ├── common/          # Shared utilities (SyncCoordinator, DateFormatters)
│       │   │   ├── components/      # Shared composables (BookCard, SearchField, etc.)
│       │   │   ├── navigation/      # App scaffold, routes, bottom nav
│       │   │   ├── timeline/        # Timeline screen + ViewModel
│       │   │   ├── shelves/         # To read screen + ViewModel
│       │   │   ├── series/          # Series list & detail screens + ViewModels
│       │   │   ├── library/         # Library screen + ViewModel
│       │   │   ├── add/             # Add a book screen + ViewModel
│       │   │   ├── detail/          # Book detail screen + ViewModel
│       │   │   ├── settings/        # Settings screen + ViewModel
│       │   │   └── theme/           # Material 3 theming
│       │   └── MainActivity.kt
│       └── res/                     # Resources & drawables
├── gradle/
│   └── libs.versions.toml           # Version catalog
├── specs/                           # Requirements, one file per area
├── ARCHITECTURE.md                  # Detailed architecture documentation
├── mise.toml                        # Development tools and documentation tasks
├── build.gradle.kts
└── README.md
```

## 🔒 Privacy

Bookline collects no user data and includes no analytics or telemetry. All data (sign-in tokens,
saved books) stays on your device, and network requests go only to Hardcover. See the full
[privacy policy](https://pomeranssi.fi/bookline/privacy-policy.html) — also linked from the in-app
About screen (top bar menu), which shows the app version and a link to this repository.

## 📄 License

This project is licensed under the [MIT License](LICENSE).

---

_Built with ❤️ and Jetpack Compose._
