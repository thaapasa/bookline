# Sync

The app fetches the user's books from [Hardcover](https://hardcover.app) with its API, and saves
them on the device. Hardcover is the source of the books. The saved books make the app fast and let
it work offline.

## Connecting to Hardcover

- [x] Until the user has signed in to Hardcover, the main lists tell the user to do it in Settings.
- [x] User can sign in to Hardcover from Settings. The sign-in page opens in the browser, and the
      browser returns to the app. The app never sees the password.
- [x] The app asks only for the permissions that it uses.
- [x] If the user refuses access, or the sign-in fails, Settings says so and nothing changes.
- [x] After a sign-in, the app syncs right away.
- [x] The user stays signed in while using the app at least once in six months.
- [x] Settings shows whether the user is signed in.
- [x] User can sign out. The app asks for a confirmation, deletes the saved books too, and ends the
      session at Hardcover. Signing out works offline, but then the session stays on the list of
      connected apps in Hardcover until it expires or the user removes it there.
- [x] Settings has a link to a web page that tells how to delete the Hardcover account. Google Play
      requires it, because the sign-in page lets the user create an account.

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
- [x] If Hardcover no longer accepts the sign-in, the app tells the user to sign in again in
      Settings. The saved books stay.

## Not required

- Pasting an API token by hand. Hardcover forbids apps to ask for one.
- Syncing in the background when the app is closed.
- Keeping books that are missing from a sync. A sync gets the whole library or fails, so a missing
  book is one that the user removed.
