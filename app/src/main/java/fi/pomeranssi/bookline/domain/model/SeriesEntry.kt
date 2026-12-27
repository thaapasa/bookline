package fi.pomeranssi.bookline.domain.model

/** The place of a book in a series. A book can be in several series. */
data class SeriesEntry(
    /** Identifies the series. Two series can have the same name. */
    val seriesId: Int,
    val name: String,
    /** For sorting. */
    val position: Double?,
    /** For showing. Can be a range, such as "1-3". */
    val number: String?,
    val isMain: Boolean,
) {
    /** The name with the number, such as "Discworld #3". */
    val label: String
        get() = if (number == null) name else "$name #$number"
}
