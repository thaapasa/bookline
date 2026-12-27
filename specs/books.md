# Books

How the app shows one book, in the lists and on its own page. The information comes from Hardcover.
[Editing](editing.md) describes the changes that the user can make in the app.

## Information from Hardcover

- [x] A book has one of these reading statuses: want to read, currently reading, read, paused or did
      not finish. The app leaves out the books with the status Ignored.
- [x] The title, cover, page count and ISBN come from the edition that the user has chosen in
      Hardcover. If the edition has no title, cover or page count, it comes from the book.
- [x] The publication year is the year when the book first came out, not the year of the edition. If
      Hardcover doesn't have it, the year comes from the edition.
- [x] The user's rating can have half stars.
- [x] A book can have many readings, each with a start date and an end date. Where a list shows a
      book once, its read date is the end date of the latest finished reading.

## In lists

- [x] Each book shows its cover, title, author, the user's rating, reading status, page count and
      publication year, when Hardcover has them.
- [x] A book in a series shows the series name and the book's number, if it has one. A list of one
      series shows only the number.
- [x] A read book shows the date when the user finished it.
- [x] A book that the user didn't finish has a gray cover and muted colors, so that it stands out
      from read books. It shows the date when the user stopped, if Hardcover has one.
- [x] A book without a cover shows an icon in its place.
- [x] User can open the details of a book from every list of books.

## Book details

- [x] The page shows the cover, title, author, series, the user's rating and the reading status.
- [x] User can view the cover in full screen, and zoom into it by pinching or double-tapping.
- [x] User can open each series of the book.
- [x] The page shows the start and end dates of every reading of the book.
- [x] The page shows the average rating, ISBN, page count, publication year, the date when the book
      was added and the user's Hardcover lists that have the book, when Hardcover has them.
- [x] The page shows the description of the book.
- [x] User can open the book's Hardcover page in the browser.
