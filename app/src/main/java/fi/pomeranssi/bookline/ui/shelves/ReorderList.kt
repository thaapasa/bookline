package fi.pomeranssi.bookline.ui.shelves

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.domain.model.Book
import fi.pomeranssi.bookline.ui.common.PreviewData
import fi.pomeranssi.bookline.ui.components.BookCover
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

/** The list scrolls when the dragged book is this close to the top or the bottom. */
private val SCROLL_EDGE = 64.dp

/** Lifts the dragged book above the others. */
private val DRAGGED_ELEVATION = 8.dp

/** The scrolling speed at the very edge. */
private val SCROLL_SPEED_PER_SECOND = 900.dp

/** The books as compact rows that the user can drag by their handles. [onMove] gets the new index. */
@Composable
internal fun ReorderList(
    books: List<Book>,
    onMove: (book: Book, toIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val dragState = remember { DragState(listState, books) }
    val currentBooks by rememberUpdatedState(books)
    val currentOnMove by rememberUpdatedState(onMove)
    val density = LocalDensity.current

    LaunchedEffect(books) {
        if (dragState.draggedId == null) dragState.books = books
    }
    LaunchedEffect(dragState.draggedId) {
        if (dragState.draggedId != null) {
            with(density) { dragState.scrollAtEdges(edge = SCROLL_EDGE.toPx(), speed = SCROLL_SPEED_PER_SECOND.toPx()) }
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        itemsIndexed(items = dragState.books, key = { _, book -> book.id }) { index, book ->
            DisposableEffect(book.id) {
                onDispose { dragState.cancel(book.id, currentBooks) }
            }
            ReorderRow(
                book = book,
                isDragged = book.id == dragState.draggedId,
                moveActions = moveActions(index, dragState.books.lastIndex) { currentOnMove(book, it) },
                // The dragged row follows the finger above the others, and the others slide to their new places.
                modifier =
                    if (book.id == dragState.draggedId) {
                        Modifier
                            .zIndex(1f)
                            .graphicsLayer { translationY = dragState.draggedOffset }
                    } else {
                        Modifier.animateItem()
                    },
            ) {
                DragHandle(
                    modifier =
                        Modifier.pointerInput(book.id) {
                            detectVerticalDragGestures(
                                onDragStart = { dragState.start(book.id) },
                                onVerticalDrag = { change, distance ->
                                    change.consume()
                                    dragState.dragBy(distance)
                                },
                                onDragEnd = { dragState.end(currentBooks)?.let { currentOnMove(book, it) } },
                                onDragCancel = { dragState.cancel(book.id, currentBooks) },
                            )
                        },
                )
            }
        }
    }
}

/** What a screen reader or a switch offers instead of dragging. */
@Composable
private fun moveActions(
    index: Int,
    lastIndex: Int,
    onMoveTo: (Int) -> Unit,
): List<CustomAccessibilityAction> {
    fun action(
        label: String,
        toIndex: Int,
    ) = CustomAccessibilityAction(label) {
        onMoveTo(toIndex)
        true
    }

    val up = stringResource(R.string.action_move_up)
    val down = stringResource(R.string.action_move_down)
    val top = stringResource(R.string.action_move_top)
    val bottom = stringResource(R.string.action_move_bottom)
    return buildList {
        if (index > 0) {
            add(action(up, index - 1))
            add(action(top, 0))
        }
        if (index < lastIndex) {
            add(action(down, index + 1))
            add(action(bottom, lastIndex))
        }
    }
}

@Composable
private fun ReorderRow(
    book: Book,
    isDragged: Boolean,
    moveActions: List<CustomAccessibilityAction>,
    modifier: Modifier = Modifier,
    handle: @Composable () -> Unit,
) {
    Card(
        // The color sets the row apart in the dark theme, where the shadow hardly shows.
        colors =
            if (isDragged) {
                CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            } else {
                CardDefaults.cardColors()
            },
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDragged) DRAGGED_ELEVATION else 0.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { customActions = moveActions },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BookCover(
                imageUrl = book.coverUrl,
                contentDescription = "",
                modifier =
                    Modifier
                        .size(width = 40.dp, height = 60.dp)
                        .clearAndSetSemantics {},
            )
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                // Also without authors, so that all rows are equally high and dragging works evenly.
                Text(
                    text = book.authors.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            handle()
        }
    }
}

/** Hidden from screen readers, which get the actions of the row instead. */
@Composable
private fun DragHandle(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(width = 56.dp, height = 60.dp)
                .clearAndSetSemantics {},
    ) {
        Icon(
            imageVector = Icons.Default.DragHandle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The order of the rows during a drag. The indexes of [books] and of the items in [listState] are the same. */
private class DragState(
    private val listState: LazyListState,
    initialBooks: List<Book>,
) {
    var books by mutableStateOf(initialBooks)

    var draggedId by mutableStateOf<Int?>(null)
        private set

    private var startIndex = 0
    private var startTop = 0f

    /** Whether the dragged row has been away from both the top and the bottom during this drag. */
    private var hasLeftEdges = false

    /** Where the finger has taken the top of the row. Can be outside the list. */
    private var fingerTop by mutableFloatStateOf(0f)

    /** How far the dragged row is from its place in the list. */
    val draggedOffset: Float
        get() = draggedItem()?.let { topOf(it) - it.offset } ?: 0f

    fun start(id: Int) {
        draggedId = id
        startIndex = books.indexOfFirst { it.id == id }
        startTop = draggedItem()?.offset?.toFloat() ?: 0f
        fingerTop = startTop
        hasLeftEdges = false
    }

    fun dragBy(distance: Float) {
        fingerTop += distance
        moveToFinger()
    }

    /** Ends the drag, and returns the new index of the row if it moved. Shows [latestBooks] if it didn't. */
    fun end(latestBooks: List<Book>): Int? {
        val index = books.indexOfFirst { it.id == draggedId }
        draggedId = null
        // The books can have changed during the drag, such as after a sync.
        val hasSameBooks = books.map { it.id }.toSet() == latestBooks.map { it.id }.toSet()
        if (index == startIndex || !hasSameBooks) books = latestBooks
        return index.takeIf { it != startIndex && it != -1 }
    }

    /** Ends the drag of [id] without a move. */
    fun cancel(
        id: Int,
        latestBooks: List<Book>,
    ) {
        if (draggedId != id) return
        draggedId = null
        books = latestBooks
    }

    /**
     * Scrolls the list while the dragged row is near the top or the bottom. A row that was there at the
     * start scrolls the list only when the user drags it towards that edge. Runs until cancelled.
     */
    suspend fun scrollAtEdges(
        edge: Float,
        speed: Float,
    ) {
        var lastFrame = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            val seconds = (frame - lastFrame) / 1e9f
            lastFrame = frame
            val item = draggedItem() ?: continue
            val top = topOf(item)
            val aboveEdge = listState.layoutInfo.viewportStartOffset + edge - top
            val belowEdge = top + item.size - (listState.layoutInfo.viewportEndOffset - edge)
            if (aboveEdge <= 0 && belowEdge <= 0) hasLeftEdges = true
            val direction =
                when {
                    aboveEdge > 0 && (hasLeftEdges || fingerTop < startTop) -> -aboveEdge / edge
                    belowEdge > 0 && (hasLeftEdges || fingerTop > startTop) -> belowEdge / edge
                    else -> continue
                }
            listState.scrollBy(direction.coerceIn(-1f, 1f) * speed * seconds)
            moveToFinger()
        }
    }

    /** Gives the dragged row the place of the row that is under its middle. */
    private fun moveToFinger() {
        val dragged = draggedItem() ?: return
        val middle = topOf(dragged) + dragged.size / 2f
        val items = listState.layoutInfo.visibleItemsInfo
        val target =
            items.firstOrNull { middle >= it.offset && middle < it.offset + it.size }
                ?: items.first().takeIf { middle < it.offset }
                ?: items.last().takeIf { middle >= it.offset + it.size }
                ?: return
        val from = books.indexOfFirst { it.id == dragged.key }
        // Until the list has its new layout after a move, the items are still in the old order.
        if (target.key == dragged.key || from != dragged.index || books.getOrNull(target.index)?.id != target.key) return

        val firstVisible = listState.firstVisibleItemIndex
        if (from == firstVisible || target.index == firstVisible) {
            // The list would otherwise scroll along with its first row.
            listState.requestScrollToItem(firstVisible, listState.firstVisibleItemScrollOffset)
        }
        books = books.toMutableList().apply { add(target.index, removeAt(from)) }
    }

    /** Keeps the row inside the list also when the finger is outside. */
    private fun topOf(item: LazyListItemInfo): Float {
        val start = listState.layoutInfo.viewportStartOffset.toFloat()
        val end = listState.layoutInfo.viewportEndOffset.toFloat() - item.size
        return fingerTop.coerceIn(start, maxOf(start, end))
    }

    private fun draggedItem(): LazyListItemInfo? = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == draggedId }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 400)
@Composable
private fun ReorderListPreview() {
    BooklineTheme(dynamicColor = false) {
        ReorderList(books = PreviewData.toReadBooks, onMove = { _, _ -> })
    }
}
