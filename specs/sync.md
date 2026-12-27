# Sync

The app fetches the user's books from [Hardcover](https://hardcover.app) with its API, and saves
them on the device. Hardcover is the source of the books. The saved books make the app fast and let
it work offline.

## Connecting to Hardcover

- [x] Until a token is set, the main lists tell the user to set it in Settings.
- [x] User can paste a Hardcover API token in Settings. A link opens the Hardcover page where the
      user makes the token, and the text tells which permissions the token needs.
- [x] The app checks a new token with Hardcover before it saves it. If Hardcover refuses the token,
      the app says so and keeps the old one.
- [x] After saving a token, the app syncs right away.
- [x] Settings shows whether a token is set, but never shows the token itself.
- [x] User can remove the token. The app asks for a confirmation, and deletes the saved books too.

## Fetching books

- [x] The app syncs on its own when the user opens it or returns to a main list, and the last
      successful sync is more than an hour old.
- [x] User can start a sync by pulling down any of the main lists.
- [x] Only one sync runs at a time.
- [x] A sync fetches the whole library and replaces the saved books in one step. A failed sync
      changes nothing.
- [x] A book that the user has removed from Hardcover disappears from the app at the next sync.
- [x] The main lists show when a sync is running.
- [x] If a sync fails, the main lists show the reason and a button to try again, also when the app
      has no saved books.
- [x] If Hardcover no longer accepts the token, the app tells the user to set a new one in Settings.

## Not required

- Logging in to Hardcover with OAuth. The app has one user, who makes a token by hand. It would
  matter if other people started to use the app.
- Syncing in the background when the app is closed.
- Keeping books that are missing from a sync. A sync gets the whole library or fails, so a missing
  book is one that the user removed.
