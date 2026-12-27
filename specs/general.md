# General

The requirements and the decisions that apply to the whole app. The app shows the books of one
Goodreads user on that user's own Android device. It has no server and no user accounts.

- [x] The app works on Android 9 and later.
- [x] User can browse the saved books without a network connection. Cover images that the device
      hasn't loaded before can be missing.
- [x] The app follows the light or dark mode of the device. On Android 12 and later, it also uses
      the device's color theme.
- [x] The top bar shows the number of books or series on the current list.

## Languages

- [x] The app is available in English and Finnish. In Finnish, the app's name is Lukujana.
- [x] All text in the app is translated, except the technical reason of a failed sync, which is in
      English.
- [x] Dates, month names and counts follow the language of the app.

User can change the language in [Settings](settings.md#language).

## Privacy and security

The feed URL contains a private key that gives access to the user's Goodreads books.

- [x] The app collects no analytics or other usage data.
- [x] The feed URL is encrypted when it is saved on the device.
- [x] Saved books and settings stay on the device. They are not part of Android backups or device
      transfers, and uninstalling the app deletes them.
- [x] User logs in to Goodreads on the Goodreads website inside the app. The app's own code doesn't
      read the password.

## Goodreads

The app has no agreement with Goodreads or its owner, Amazon. The reasons for these requirements are
in the [publication plan](../docs/PUBLICATION.md).

- [x] The app is free.
- [x] The [About page](settings.md#about) says that the app is unofficial.
- [x] The app doesn't use the Goodreads logo. It uses the name only to tell where the books come
      from.
- [x] The app identifies itself to Goodreads when it fetches the feed.

## Saved data

Goodreads is the source of the books, so the app can fetch them again. The order of the
[to-read list](to-read.md), the names of renamed [series](series.md) and the feed URL exist only on
the device.

- [x] Data saved with version 1.0 or later works in the latest version. The app upgrades it to the
      latest format on its own.

## Not required

The app is a personal project. The items here are decisions, not gaps. Agents don't build guards for
them, and reviews don't raise them. If one becomes a real problem, the owner fixes it then.

- Backups of the saved data, or moving it to a new device. The privacy policy promises that
  uninstalling the app deletes all data.
- Crash reports, monitoring and alerts. The app collects no data about its use, and a bug gets fixed
  when someone finds it.
- Targets for speed, such as a start time. If the app works well on the owner's devices, it's fast
  enough. Agents don't optimize before a slow case shows up.

## Free choices

- The code's internals, such as the database schema and the split into packages. They keep to the
  rules of [Saved data](#saved-data).
- What the app writes to the device log, and the wording of the messages. Log messages need no
  translations.
- Animations, icons and haptic feedback.

## Technical notes

- `BooklineDatabase` deletes all tables when it has no migration from the saved version. Every
  change to the tables needs a migration, because the to-read order and the series names can't be
  fetched again.
