package fi.pomeranssi.bookline.domain.model

/**
 * A book in the catalog of Hardcover, which the user's library may not have. The search results lack
 * the properties that have a default value, except [matchingTitle], which only they can have.
 */
data class CatalogBook(
    val hardcoverBookId: Int,
    val title: String,
    val authors: List<String>,
    val publishedYear: Int?,
    val coverUrl: String?,
    val pages: Int? = null,
    val averageRating: Double? = null,
    val description: String? = null,
    /** The main series comes first. */
    val series: List<SeriesEntry> = emptyList(),
    /** Another title of the book, such as a translated one, that the search matched. */
    val matchingTitle: String? = null,
) {
    val hardcoverUrl: String
        get() = hardcoverUrl(hardcoverBookId)
}
