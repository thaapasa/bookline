package fi.pomeranssi.bookline.domain.model

/** The private Hardcover list that has the order of the to-read list. */
data class OrderList(
    val id: Int,
    val rows: List<OrderRow>,
)

/** The place of a book on the [OrderList]. */
data class OrderRow(
    val id: Int,
    val hardcoverBookId: Int,
    val position: Int,
)

/**
 * The rows to take off the order list: books that the user doesn't want to read any more, and extra
 * rows of the same book.
 */
fun List<OrderRow>.unneededRows(wantToReadBookIds: Set<Int>): List<OrderRow> {
    val neededRowIds =
        filter { it.hardcoverBookId in wantToReadBookIds }
            .groupBy { it.hardcoverBookId }
            .map { (_, rows) -> rows.minOf { it.id } }
            .toSet()
    return filter { it.id !in neededRowIds }
}
