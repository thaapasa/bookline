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

## Technical notes

- The want-to-read status has no order in the Hardcover API. Books on a list have a `position`,
  which `update_list_books_many` can change for many books at once. This hasn't been tested against
  the API.
