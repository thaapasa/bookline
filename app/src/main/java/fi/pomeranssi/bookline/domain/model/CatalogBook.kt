package fi.pomeranssi.bookline.domain.model

/** A book in the catalog of Hardcover, which the user's library may not have. */
data class CatalogBook(
    val hardcoverBookId: Int,
    val title: String,
    val authors: List<String>,
    val publishedYear: Int?,
    val coverUrl: String?,
)
