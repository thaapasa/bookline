# To read

The [books](books.md) that the user wants to read, in the order the user wants to read them.

- [x] The list shows the books with the status Want to read in Hardcover.
- [ ] Books that the user hasn't moved are ordered by the date they were added to Hardcover, with
      the latest first. They come before the books that the user has moved.

## Order

Changing the order is part of [editing](editing.md), and gets built with it.

- [ ] User can turn on reordering and drag a book to a new place.
- [ ] The order is saved in Hardcover, in a private list that the app makes for it. The app doesn't
      save an order of its own.
- [ ] The library doesn't offer this list as a [filter](library.md), and book details don't show it.
- [ ] When a book is no longer one that the user wants to read, the app takes it off the list.
- [ ] Moving a book also saves the places of the books below it, so that the order stays as the user
      sees it.
- [ ] If saving the order fails, the app says so and shows the order that Hardcover has.

## Technical notes

These cases were tested against the API:

- The want-to-read status has no order in the Hardcover API. Books on a list have a `position`,
  which starts from 0 and must be unique on the list at every moment.
- `update_list_books_many` changes the positions of many books in one transaction. Swapping two
  books directly fails. Move the books to unused positions first and then to the final ones, in the
  same call.
- `insert_list_book` adds a book to the end of the list, and numbers the whole list again from 0. It
  fails with a `position` that is in use. Another `position` is only a hint, so don't send one.
- Adding a book that is already on the list returns its old row, and can move it.
- Each added book leaves a private entry in the user's reading journal in Hardcover.
- Taking a book off the list moves the later books up by one.
- Each top-level field counts toward the rate limit. The free plan allows 60 in a minute and 10 at
  once, and refuses a request with more than 10. Adding many books takes several requests with
  pauses.
