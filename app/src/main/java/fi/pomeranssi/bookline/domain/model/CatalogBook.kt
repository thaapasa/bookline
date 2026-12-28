package fi.pomeranssi.bookline.domain.model

/**
 * A book in the catalog of Hardcover, which the user's library may not have. The search results lack
 * the properties that have a default value.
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
) {
    val hardcoverUrl: String
        get() = hardcoverUrl(hardcoverBookId)
}
