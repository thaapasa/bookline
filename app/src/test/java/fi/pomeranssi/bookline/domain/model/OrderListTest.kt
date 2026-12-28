package fi.pomeranssi.bookline.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class OrderListTest {
    private val rows = listOf(OrderRow(id = 1, hardcoverBookId = 101, position = 0), OrderRow(id = 2, hardcoverBookId = 102, position = 1))

    @Test
    fun `books that the user wants to read stay on the list`() {
        assertEquals(emptyList<OrderRow>(), rows.unneededRows(wantToReadBookIds = setOf(101, 102, 103)))
    }

    @Test
    fun `a book that is finished or removed is taken off`() {
        assertEquals(listOf(rows[1]), rows.unneededRows(wantToReadBookIds = setOf(101)))
        assertEquals(rows, rows.unneededRows(wantToReadBookIds = emptySet()))
    }

    @Test
    fun `the oldest row of a book stays`() {
        val extra = OrderRow(id = 3, hardcoverBookId = 101, position = 2)

        assertEquals(listOf(extra), (listOf(extra) + rows).unneededRows(wantToReadBookIds = setOf(101, 102)))
    }
}
