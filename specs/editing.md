# Editing

Changing the user's library from the app. Each change goes to Hardcover and to the saved books on
the device. This is the next step after the app shows the library from Hardcover, and it needs a
round of planning of its own.

- [ ] User can set the reading status of a book.
- [ ] User can set the start and end dates of a reading.
- [ ] User can rate a book with half stars, and clear the rating.
- [ ] User can search Hardcover for books, and add one to the library.
- [ ] User can remove a book from the library.
- [ ] If Hardcover doesn't accept a change, the app says so and shows the book as it was.

## Technical notes

Hardcover changes readings on its own when a book changes. These cases were tested against the API:

- Setting a rating without the current status turns a book that is to be read or being read into a
  read book. Send the current status with the rating.
- Setting the status to read ends the open reading today, or adds a reading that ended today.
  Setting it to currently reading adds a reading that started today, except for a paused book.
- An end date on the open reading of a book that is being read or paused sets the status to read.
- A rating of 0 doesn't clear the rating. Send `null`.
- Adding a book that is already in the library overwrites its fields.

## Open questions

- Do changes need to work without a network connection?
