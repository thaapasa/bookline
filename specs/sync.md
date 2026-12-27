# Sync

The app fetches the user's books from the RSS feed that Goodreads makes for each user, and saves
them on the device. The feed is read-only: changes in the app don't go to Goodreads.

## Connecting to Goodreads

- [x] Until a feed is set, the main lists tell the user to set it in Settings.
- [x] User can paste the feed URL in Settings.
- [x] User can let the app find the feed URL from the Goodreads website. This works after the user
      has logged in to Goodreads inside the app.
- [x] The app asks before it saves a feed URL that it found.
- [x] If the app finds no feed, it says so and offers to try again.

## Goodreads website

- [x] User can browse the Goodreads website inside the app. The back button goes to the previous web
      page first.
- [x] User can switch between the mobile and desktop versions of the website.

## Fetching books

- [x] The app syncs on its own when the user opens it, or returns to the timeline, the series list
      or the library, and the last successful sync is more than 24 hours old.
- [x] User can start a sync by pulling down any of the main lists.
- [x] Only one sync runs at a time.
- [x] A sync fetches all pages of the feed. Books show up as each page arrives.
- [x] The main lists show when a sync is running.
- [x] If a sync fails, the main lists show the reason and a button to try again. The saved books
      stay.
- [x] A feed without any books counts as a failed sync, because it usually means a temporary problem
      at Goodreads.

## Missing books

A book can be missing from the feed because the user removed it from Goodreads, or because a sync
got only a part of the books. A missing book is one that the latest successful sync didn't return.

- [x] The app keeps a missing book for 30 days, and then deletes it at the next successful sync.
- [x] If the last successful sync is more than 30 days old, the 30 days start again at the next
      sync. A long break doesn't delete books.
- [x] A missing book looks [different from other books](books.md#in-lists).
- [x] User can delete missing books at once in [Settings](settings.md#data-management).

## Open questions

- If a sync fails before any books are saved, the lists say that the feed has no books, and don't
  show the reason. Should they show the reason?
