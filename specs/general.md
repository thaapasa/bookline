# General

The requirements and the decisions that apply to the whole app. The app shows the books of one
Hardcover user on that user's own Android device. It has no server and no user accounts of its own.

- [x] The app works on Android 9 and later.
- [x] User can browse the saved books without a network connection. Cover images that the device
      hasn't loaded before can be missing.
- [x] The app follows the light or dark mode of the device. On Android 12 and later, it also uses
      the device's color theme.
- [x] The top bar shows the number of books or series on the current list.

## Languages

- [x] The app is available in English and Finnish. In Finnish, the app's name is Lukujana.
- [x] All text in the app is translated, except the technical reason of a failed sync, change or
      search, which is in English.
- [x] Dates, month names and counts follow the language of the app.

User can change the language in [Settings](settings.md#language).

## Privacy and security

Signing in gives the app tokens for the user's Hardcover library.

- [x] The app collects no analytics or other usage data.
- [x] The tokens are encrypted when they are saved on the device. The app sends them only to
      Hardcover, and never writes them to the device log.
- [x] Saved books and settings stay on the device. They are not part of Android backups or device
      transfers, and uninstalling the app deletes them.

## Hardcover

The app has no agreement with Hardcover. The reasons for these requirements are in the
[publication plan](../docs/PUBLICATION.md).

- [x] The app is free.
- [x] The [About page](settings.md#about) says that the app is unofficial.
- [x] The app doesn't use the Hardcover logo. It uses the name only to tell where the books come
      from.
- [x] The app identifies itself to Hardcover when it uses the API.

## Saved data

Hardcover is the source of the books, so the app can fetch them again. Only the sign-in and the
settings exist just on the device.

- [x] Upgrading from a version that used Goodreads deletes the saved books, the order of the to-read
      list, the series names, the feed URL and the login of the Goodreads browser. Nothing is moved
      to Hardcover.
- [x] The app deletes an API token that the user pasted in an earlier version. The user has to sign
      in once.
- [x] The sign-in and the settings stay when the app is updated. The saved books can be deleted and
      fetched again.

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

- `BooklineDatabase` deletes all tables when it has no migration from the saved version. This is
  fine for every change to the tables, because the next sync fetches the books again. The app then
  has to sync at once, also when the last sync was recent.
