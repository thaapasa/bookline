package fi.pomeranssi.bookline.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.domain.model.BookList
import fi.pomeranssi.bookline.ui.common.PreviewData
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

/**
 * Lets the user choose which of [lists] have a book, and name a new list for it. [onSave] gets only
 * what the user changed, so that a list that the book got elsewhere stays as it is.
 *
 * [startsWithNewList] tells whether the field for the new list is open from the start.
 */
@Composable
internal fun ListsDialog(
    lists: List<BookList>,
    bookLists: List<BookList>,
    onDismiss: () -> Unit,
    onSave: (listsToAdd: List<BookList>, listsToRemove: List<BookList>, newListName: String?) -> Unit,
    startsWithNewList: Boolean = lists.isEmpty(),
) {
    // Remembered, so that a sync behind the dialog doesn't move the ticks.
    val originalIds = remember { bookLists.map { it.id }.toSet() }
    var toggledIds by remember { mutableStateOf(emptySet<Int>()) }
    var showNewList by remember { mutableStateOf(startsWithNewList) }
    var newListName by remember { mutableStateOf("") }

    val (listsToRemove, listsToAdd) = lists.filter { it.id in toggledIds }.partition { it.id in originalIds }
    val trimmedName = newListName.trim().ifEmpty { null }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lists_choose_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                if (lists.isEmpty()) {
                    Text(stringResource(R.string.lists_empty))
                }
                lists.forEach { list ->
                    ListRow(
                        name = list.name,
                        checked = (list.id in originalIds) != (list.id in toggledIds),
                        onToggle = { toggledIds = if (list.id in toggledIds) toggledIds - list.id else toggledIds + list.id },
                    )
                }
                if (showNewList) {
                    NewListField(name = newListName, onNameChange = { newListName = it }, takesFocus = !startsWithNewList)
                } else {
                    TextButton(onClick = { showNewList = true }) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.list_new))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(listsToAdd, listsToRemove, trimmedName) },
                enabled = listsToAdd.isNotEmpty() || listsToRemove.isNotEmpty() || trimmedName != null,
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun ListRow(
    name: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
                .heightIn(min = 48.dp),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun NewListField(
    name: String,
    onNameChange: (String) -> Unit,
    takesFocus: Boolean,
) {
    val focusRequester = remember { FocusRequester() }

    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text(stringResource(R.string.list_new_name)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
    )

    if (takesFocus) {
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
    }
}

@Preview(showBackground = true)
@Composable
private fun ListsDialogPreview() {
    BooklineTheme(dynamicColor = false) {
        ListsDialog(
            lists = PreviewData.lists,
            bookLists = PreviewData.bookRead.lists,
            onDismiss = {},
            onSave = { _, _, _ -> },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ListsDialogNewListPreview() {
    BooklineTheme(dynamicColor = false) {
        ListsDialog(
            lists = PreviewData.lists,
            bookLists = PreviewData.bookRead.lists,
            onDismiss = {},
            onSave = { _, _, _ -> },
            startsWithNewList = true,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ListsDialogNoListsPreview() {
    BooklineTheme(dynamicColor = false) {
        ListsDialog(
            lists = emptyList(),
            bookLists = emptyList(),
            onDismiss = {},
            onSave = { _, _, _ -> },
        )
    }
}
