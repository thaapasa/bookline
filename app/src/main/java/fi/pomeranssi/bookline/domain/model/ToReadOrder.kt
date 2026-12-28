package fi.pomeranssi.bookline.domain.model

/**
 * The to-read list in the order that the user sees, by [Book.hardcoverBookId]. The books before the
 * index [firstPlaced] have no place on the order list.
 */
data class ToReadOrder(
    val bookIds: List<Int>,
    val firstPlaced: Int,
) {
    val unplacedIds: List<Int>
        get() = bookIds.take(firstPlaced)

    val placedIds: List<Int>
        get() = bookIds.drop(firstPlaced)

    /**
     * Moves a book to [toIndex]. The moved book and everything below it get a place, because the
     * unplaced books always come first.
     */
    fun move(
        bookId: Int,
        toIndex: Int,
    ): ToReadOrder {
        val fromIndex = bookIds.indexOf(bookId)
        if (fromIndex == -1 || fromIndex == toIndex) return this
        val moved = bookIds.toMutableList()
        moved.removeAt(fromIndex)
        moved.add(toIndex.coerceIn(0, moved.size), bookId)
        return orderOf(moved, placedIds.toSet() + bookId)
    }

    /**
     * Fits this order to the books that are saved now. New books come first, and the books that are no
     * longer on the to-read list are left out. A book with a saved place never loses it.
     */
    fun updatedTo(saved: ToReadOrder): ToReadOrder {
        val savedIds = saved.bookIds.toSet()
        val newIds = saved.bookIds - bookIds.toSet()
        return orderOf(newIds + bookIds.filter { it in savedIds }, placedIds.toSet() + saved.placedIds)
    }

    /**
     * The next step from [saved] towards this order. A step adds at most [MAX_BOOKS_TO_ADD] books. The
     * lowest books go first, so that the list looks the same after each step but the last one, also if
     * the app is closed in between.
     */
    fun nextStep(saved: ToReadOrder): OrderStep {
        val placed = placedIds.toSet()
        val missingIds = saved.unplacedIds.filter { it in placed }
        val idsToAdd = missingIds.takeLast(MAX_BOOKS_TO_ADD)
        return OrderStep(
            idsToAdd = idsToAdd,
            placedIds = if (idsToAdd.size == missingIds.size) placedIds else idsToAdd + saved.placedIds,
        )
    }

    companion object {
        /** Together with setting the positions, this is the number of changes that Hardcover allows at once. */
        const val MAX_BOOKS_TO_ADD = 9

        /** The order of [books], which are in the order that the user sees. */
        fun of(books: List<Book>): ToReadOrder {
            val distinctBooks = books.distinctBy { it.hardcoverBookId }
            return ToReadOrder(
                bookIds = distinctBooks.map { it.hardcoverBookId },
                firstPlaced = distinctBooks.count { it.toReadPosition == null },
            )
        }

        private fun orderOf(
            bookIds: List<Int>,
            placedIds: Set<Int>,
        ): ToReadOrder {
            val firstPlaced = bookIds.indexOfFirst { it in placedIds }
            return ToReadOrder(bookIds = bookIds, firstPlaced = if (firstPlaced == -1) bookIds.size else firstPlaced)
        }
    }
}

/** First adds [idsToAdd] to the order list, and then sets the order of the whole list to [placedIds]. */
data class OrderStep(
    val idsToAdd: List<Int>,
    val placedIds: List<Int>,
)
