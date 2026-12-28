package fi.pomeranssi.bookline.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** The books are numbers. In the test names, a bar separates the books without a place from the others. */
class ToReadOrderTest {
    private val abcXy = ToReadOrder(bookIds = listOf(A, B, C, X, Y), firstPlaced = 3)

    @Test
    fun `an unplaced book moved to the top places all books`() {
        assertEquals(ToReadOrder(listOf(C, A, B, X, Y), firstPlaced = 0), abcXy.move(C, toIndex = 0))
    }

    @Test
    fun `an unplaced book moved down leaves the books above it unplaced`() {
        assertEquals(ToReadOrder(listOf(B, A, C, X, Y), firstPlaced = 1), abcXy.move(A, toIndex = 1))
        assertEquals(ToReadOrder(listOf(B, C, X, Y, A), firstPlaced = 2), abcXy.move(A, toIndex = 4))
    }

    @Test
    fun `a placed book moved among the unplaced ones places the books below it`() {
        assertEquals(ToReadOrder(listOf(A, Y, B, C, X), firstPlaced = 1), abcXy.move(Y, toIndex = 1))
        assertEquals(ToReadOrder(listOf(Y, A, B, C, X), firstPlaced = 0), abcXy.move(Y, toIndex = 0))
    }

    @Test
    fun `a move among the placed books places no others`() {
        assertEquals(ToReadOrder(listOf(A, B, C, Y, X), firstPlaced = 3), abcXy.move(Y, toIndex = 3))
        assertEquals(ToReadOrder(listOf(A, B, C, Y, X), firstPlaced = 3), abcXy.move(X, toIndex = 4))
    }

    @Test
    fun `moving works when all or none of the books have a place`() {
        assertEquals(ToReadOrder(listOf(B, A), firstPlaced = 0), ToReadOrder(listOf(A, B), firstPlaced = 0).move(A, toIndex = 1))
        assertEquals(ToReadOrder(listOf(B, A), firstPlaced = 1), ToReadOrder(listOf(A, B), firstPlaced = 2).move(A, toIndex = 1))
    }

    @Test
    fun `a move to the same place or of a missing book changes nothing`() {
        assertEquals(abcXy, abcXy.move(B, toIndex = 1))
        assertEquals(abcXy, abcXy.move(99, toIndex = 0))
    }

    @Test
    fun `new books come first and missing ones are left out`() {
        val pending = ToReadOrder(listOf(B, A, C, X), firstPlaced = 1)
        val saved = ToReadOrder(listOf(98, 99, A, B, X), firstPlaced = 4)

        assertEquals(ToReadOrder(listOf(98, 99, B, A, X), firstPlaced = 3), pending.updatedTo(saved))
    }

    @Test
    fun `a book with a saved place keeps a place`() {
        val pending = ToReadOrder(listOf(A, B, X), firstPlaced = 2)
        val saved = ToReadOrder(listOf(A, B, X), firstPlaced = 1)

        assertEquals(1, pending.updatedTo(saved).firstPlaced)
    }

    @Test
    fun `a move of placed books is one step that adds nothing`() {
        assertEquals(OrderStep(idsToAdd = emptyList(), placedIds = listOf(Y, X)), abcXy.move(Y, toIndex = 3).nextStep(abcXy))
    }

    @Test
    fun `many books are placed in groups that keep the visible order until the last one`() {
        val ids = (1..25).toList()
        for ((bookId, toIndex) in listOf(25 to 0, 1 to 24, 2 to 2, 13 to 3, 3 to 13)) {
            val before = ToReadOrder(bookIds = ids, firstPlaced = 22)
            val target = before.move(bookId, toIndex)

            val states = statesWhileSaving(before, target)

            assertEquals(target, states.last())
            states.dropLast(1).forEach { assertEquals(ids, it.bookIds) }
        }
    }

    /** Does what saving does, and returns the order that the user would see after each step. */
    private fun statesWhileSaving(
        before: ToReadOrder,
        target: ToReadOrder,
    ): List<ToReadOrder> {
        val states = mutableListOf<ToReadOrder>()
        var saved = before
        while (saved != target) {
            val step = target.nextStep(saved)
            check(step.idsToAdd.size <= ToReadOrder.MAX_BOOKS_TO_ADD)
            check(states.size < 10)
            assertEquals((saved.placedIds + step.idsToAdd).toSet(), step.placedIds.toSet())
            val unplaced = saved.unplacedIds - step.idsToAdd.toSet()
            saved = ToReadOrder(bookIds = unplaced + step.placedIds, firstPlaced = unplaced.size)
            states += saved
        }
        return states
    }

    private companion object {
        const val A = 1
        const val B = 2
        const val C = 3
        const val X = 11
        const val Y = 12
    }
}
