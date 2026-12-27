package fi.pomeranssi.bookline.domain.model

import java.time.LocalDate

/** A series and the user's books in it, in the order of their number. */
data class Series(
    val id: Int,
    val name: String,
    val books: List<Book>,
) {
    val lastReadAt: LocalDate?
        get() = books.mapNotNull { it.lastReadAt }.maxOrNull()

    /** Covers of the first books for the fan image. */
    val coverUrls: List<String>
        get() = books.mapNotNull { it.coverUrl }.take(3)

    val authors: List<String>
        get() = books.flatMap { it.authors }.distinct()
}
