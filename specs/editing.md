# Editing

Changing the user's library from the app. Each change goes to Hardcover and to the saved books on
the device.

- [x] User can set the reading status of a book.
- [x] A new status adds a reading only when the book's readings don't fit the status yet. If the
      book has a reading that is started but not finished, "Currently reading" adds none. If the
      book has any reading, "Read" adds none, but ends an unfinished one today.
- [x] User can set the start and end dates of a reading.
- [x] User can add a reading to a book.
- [x] User can remove a reading. The app asks for a confirmation first.
- [x] User can rate a book with half stars, and clear the rating.
- [x] User can search Hardcover for books, and add one to the library.
- [x] User can open the details of a book in the search results before adding it, and add it on that
      page. What needs the book in the library, such as the status, the rating and the readings,
      appears once the book is there.
- [x] The page of a book that isn't in the library links only to the series that the library has.
- [x] User can remove a book from the library. The app asks for a confirmation first.
- [x] Books and lists that the app adds to Hardcover are private.
- [x] If Hardcover doesn't accept a change, the app says so and shows the book as it was.
- [x] Without a network connection, a change fails with an error. User can still browse the saved
      books.

## Not required

- Saving changes made offline and sending them later. Editing needs a network connection.
- Avoiding a new sign-in when the app starts to ask for write permissions. The app isn't deployed
  anywhere, so signing in again is fine. A public release would make this matter.

## Free choices

- The permissions that the app asks for at sign-in, and the rest of the sign-in configuration. The
  app still asks only for the permissions that it uses, as [Sync](sync.md#connecting-to-hardcover)
  requires.

## Technical notes

Hardcover changes readings on its own when a book changes. These cases were tested against the API:

- Setting a rating without the current status turns a book that is to be read or being read into a
  read book. Send the current status with the rating.
- Setting the status to read ends the open reading today, or adds a reading that ended today.
  Setting it to currently reading adds a reading that started today, also next to an open one. A
  paused book with an open reading gets no new one. The app removes an added reading that isn't
  needed, and this doesn't change the status.
- An end date on the open reading of a book that is being read or paused sets the status to read.
- A rating of 0 doesn't clear the rating. Send `null`.
- Adding a book that is already in the library overwrites its fields.
- Removing a book or a reading that doesn't exist gives no error. The answer has the id that was
  sent.
