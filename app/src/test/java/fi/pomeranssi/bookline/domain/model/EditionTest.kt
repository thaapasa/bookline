package fi.pomeranssi.bookline.domain.model

import org.junit.Assert.assertEquals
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
