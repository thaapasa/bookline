package fi.pomeranssi.bookline.domain.model

enum class EditionFormat { Hardcover, Paperback, Print, Ebook, Audiobook }

data class EditionLanguage(
    /** Two letters, such as "fi". */
    val code: String,
    /** The English name in Hardcover. */
    val name: String,
)

/** One edition of a book in the catalog of Hardcover, such as a translation or an audiobook. */
data class Edition(
    val id: Int,
    val hardcoverBookId: Int,
    val title: String?,
    val coverUrl: String?,
    val pages: Int?,
    val publishedYear: Int?,
    val isbn: String?,
    val language: EditionLanguage?,
    val format: EditionFormat?,
    /** How many users of Hardcover have this edition. */
    val userCount: Int,
)

/** The place of the language in lists: Finnish first, then English, then the rest. */
val EditionLanguage?.rank: Int
    get() =
        when (this?.code) {
            "fi" -> 0
            "en" -> 1
            else -> 2
        }

/**
 * Orders the editions by the [rank] of the language. In each group, the most popular edition comes
 * first. Many editions have no users, so a cover and the year decide between them.
 */
fun List<Edition>.inDisplayOrder(): List<Edition> =
    sortedWith(
        compareBy<Edition> { it.language.rank }
            .thenByDescending { it.userCount }
            .thenByDescending { it.coverUrl != null }
            .thenByDescending { it.publishedYear }
            .thenBy { it.id },
    )
