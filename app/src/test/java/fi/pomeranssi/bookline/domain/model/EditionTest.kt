package fi.pomeranssi.bookline.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EditionTest {
    @Test
    fun `Finnish comes first, then English, then the rest by the number of users`() {
        val editions =
            listOf(
                edition(1, "sv", userCount = 5),
                edition(2, null, userCount = 9),
                edition(3, "en", userCount = 1),
                edition(4, "en", userCount = 7),
                edition(5, "fi", userCount = 0),
            )

        assertEquals(listOf(5, 4, 3, 2, 1), editions.inDisplayOrder().map { it.id })
    }

    @Test
    fun `a cover, the year and the id decide between equally popular editions`() {
        val editions =
            listOf(
                edition(4, "fi"),
                edition(3, "fi"),
                edition(2, "fi", publishedYear = 1990),
                edition(1, "fi", publishedYear = 2010),
                edition(5, "fi", coverUrl = "https://example.com/5.jpg"),
            )

        assertEquals(listOf(5, 1, 2, 3, 4), editions.inDisplayOrder().map { it.id })
    }

    @Test
    fun `a book of the catalog takes its details from the chosen edition`() {
        val edition =
            edition(1, "fi", publishedYear = 2010, coverUrl = "https://example.com/1.jpg").copy(pages = 200, isbn = "9780000000001")

        val book = catalogBook.withEdition(edition)

        assertEquals("Edition 1", book.title)
        assertEquals("https://example.com/1.jpg", book.coverUrl)
        assertEquals(200, book.pages)
        assertEquals("9780000000001", book.isbn)
        assertEquals(1954, book.publishedYear)
    }

    @Test
    fun `the book of the catalog fills in what the edition lacks, except the ISBN`() {
        val book = catalogBook.copy(isbn = "9780000000002").withEdition(edition(1, null).copy(title = null))

        assertEquals(catalogBook, book)
        assertNull(book.isbn)
    }

    private val catalogBook =
        CatalogBook(
            hardcoverBookId = 100,
            title = "Rain Atlas",
            authors = listOf("Ines Valtamo"),
            publishedYear = 1954,
            coverUrl = "https://example.com/book.jpg",
            pages = 100,
        )

    private fun edition(
        id: Int,
        languageCode: String?,
        userCount: Int = 0,
        publishedYear: Int? = null,
        coverUrl: String? = null,
    ) = Edition(
        id = id,
        hardcoverBookId = 100,
        title = "Edition $id",
        coverUrl = coverUrl,
        pages = null,
        publishedYear = publishedYear,
        isbn = null,
        language = languageCode?.let { EditionLanguage(code = it, name = "Language $it") },
        format = null,
        userCount = userCount,
    )
}
