# Books

How the app shows one book, in the lists and on its own page. The information comes from Goodreads,
and the user edits it there.

## Reading status

- [x] A book is currently being read, to be read, not finished or read. The status comes from the
      Goodreads shelf of the book.
- [x] A book counts as read when it isn't on the Goodreads shelf Currently Reading, Want to Read or
      Did Not Finish.

## In lists

- [x] Each book shows its cover, title, author, the user's rating, reading status, page count and
      publication year, when Goodreads has them.
- [x] A book in a series shows the series name and the book's number. A list of one series shows
      only the number.
- [x] A read book shows the date when the user finished it.
- [x] A book that the user didn't finish has a gray cover and muted colors, so that it stands out
      from read books. It shows the date when the user stopped, if Goodreads has one.
- [x] A [missing book](sync.md#missing-books) is faded and has a warning badge.
- [x] A book without a cover shows an icon in its place.
- [x] User can open the details of a book from every list of books.

## Book details

- [x] The page shows the cover, title, author, series, the user's rating and the reading status.
- [x] User can view the cover in full screen.
- [x] User can open each series of the book.
- [x] The page shows the average rating, ISBN, page count, publication year, dates and shelves, when
      Goodreads has them.
- [x] The page shows the description of the book with its formatting.
- [x] User can open the book's Goodreads page inside the app or outside it.
