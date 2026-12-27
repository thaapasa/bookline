package fi.pomeranssi.bookline.ui.settings

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.ui.components.syncErrorText
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

/** What the query of `HardcoverApi` needs. */
private val TOKEN_PERMISSIONS = listOf("read:catalog", "read:library", "read:lists", "read:me:content")

/** The form for a new token, with the permissions already selected. */
private val NEW_TOKEN_URL = "https://hardcover.app/account/api/keys/new?scope=" + TOKEN_PERMISSIONS.joinToString("+")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isConnected by viewModel.isConnected.collectAsState()
    val tokenField by viewModel.tokenField.collectAsState()
    val saveState by viewModel.saveState.collectAsState()
    val booksDeleted by viewModel.booksDeleted.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
        modifier = modifier,
    ) { innerPadding ->
        val context = LocalContext.current
        SettingsContent(
            isConnected = isConnected,
            tokenField = tokenField,
            onTokenChanged = viewModel::onTokenChanged,
            saveState = saveState,
            onSaveToken = viewModel::saveToken,
            onRemoveToken = viewModel::removeToken,
            onDeleteBooks = viewModel::deleteBooks,
            booksDeleted = booksDeleted,
            currentLanguageTag =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    currentAppLanguageTag(context)
                } else {
                    null
                },
            onLanguageSelected = { tag ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    setAppLanguage(context, tag)
                }
            },
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
private fun SettingsContent(
    isConnected: Boolean,
    tokenField: String,
    onTokenChanged: (String) -> Unit,
    saveState: TokenSaveState,
    onSaveToken: () -> Unit,
    onRemoveToken: () -> Unit,
    onDeleteBooks: () -> Unit,
    booksDeleted: Boolean,
    currentLanguageTag: String?,
    onLanguageSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClearConfirmation by remember { mutableStateOf(false) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        if (currentLanguageTag != null) {
            LanguageDropdown(
                currentLanguageTag = currentLanguageTag,
                onLanguageSelected = onLanguageSelected,
            )

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))
        }

        TokenSection(
            isConnected = isConnected,
            tokenField = tokenField,
            onTokenChanged = onTokenChanged,
            saveState = saveState,
            onSaveToken = onSaveToken,
            onRemoveToken = onRemoveToken,
        )

        Spacer(modifier = Modifier.height(32.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.settings_data_section),
            style = MaterialTheme.typography.titleMedium,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.settings_clear_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = { showClearConfirmation = true },
            colors =
                ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.settings_clear_all_data))
        }

        AnimatedVisibility(
            visible = booksDeleted,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Text(
                text = stringResource(R.string.settings_database_cleared),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }

    if (showClearConfirmation) {
        ConfirmationDialog(
            title = stringResource(R.string.clear_dialog_title),
            text = stringResource(R.string.clear_dialog_text),
            confirmLabel = stringResource(R.string.action_clear),
            onDismiss = { showClearConfirmation = false },
            onConfirm = {
                showClearConfirmation = false
                onDeleteBooks()
            },
        )
    }
}

@Composable
private fun TokenSection(
    isConnected: Boolean,
    tokenField: String,
    onTokenChanged: (String) -> Unit,
    saveState: TokenSaveState,
    onSaveToken: () -> Unit,
    onRemoveToken: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val isSaving = saveState == TokenSaveState.Saving
    var showRemoveConfirmation by remember { mutableStateOf(false) }

    Text(
        text = stringResource(R.string.settings_token_section),
        style = MaterialTheme.typography.titleMedium,
    )

    Spacer(modifier = Modifier.height(4.dp))

    Text(
        text = stringResource(if (isConnected) R.string.settings_token_connected else R.string.settings_token_not_set),
        style = MaterialTheme.typography.bodyMedium,
        color = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = stringResource(R.string.settings_token_description),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = stringResource(R.string.settings_token_permissions, TOKEN_PERMISSIONS.joinToString(", ")),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    TextButton(onClick = { uriHandler.openUri(NEW_TOKEN_URL) }) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.settings_token_create))
    }

    OutlinedTextField(
        value = tokenField,
        onValueChange = onTokenChanged,
        label = { Text(stringResource(R.string.settings_token_label)) },
        singleLine = true,
        enabled = !isSaving,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
    )

    Spacer(modifier = Modifier.height(16.dp))

    Button(
        onClick = onSaveToken,
        enabled = tokenField.isNotBlank() && !isSaving,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.action_save))
    }

    when (saveState) {
        TokenSaveState.Idle -> {}

        TokenSaveState.Saving -> {
            LinearProgressIndicator(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
            )
        }

        TokenSaveState.Saved -> {
            Text(
                text = stringResource(R.string.settings_saved),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        is TokenSaveState.Failed -> {
            Text(
                text =
                    if (saveState.error == SyncError.InvalidToken) {
                        stringResource(R.string.settings_token_refused)
                    } else {
                        syncErrorText(saveState.error)
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }

    if (isConnected) {
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = { showRemoveConfirmation = true },
            enabled = !isSaving,
            colors =
                ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.settings_token_remove))
        }
    }

    if (showRemoveConfirmation) {
        ConfirmationDialog(
            title = stringResource(R.string.remove_token_dialog_title),
            text = stringResource(R.string.remove_token_dialog_text),
            confirmLabel = stringResource(R.string.action_remove),
            onDismiss = { showRemoveConfirmation = false },
            onConfirm = {
                showRemoveConfirmation = false
                onRemoveToken()
            },
        )
    }
}

/**
 * In-app language selection reads/writes the same per-app locale store as the
 * Android 13+ system language settings, so both stay in sync.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun currentAppLanguageTag(context: Context): String {
    val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
    return if (locales.isEmpty) "" else locales[0].language
}

/** Empty [tag] resets the app to follow the system language. */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun setAppLanguage(
    context: Context,
    tag: String,
) {
    context.getSystemService(LocaleManager::class.java).applicationLocales =
        if (tag.isEmpty()) {
            LocaleList.getEmptyLocaleList()
        } else {
            LocaleList.forLanguageTags(tag)
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageDropdown(
    currentLanguageTag: String,
    onLanguageSelected: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val options =
        listOf(
            "" to stringResource(R.string.settings_language_system),
            "en" to stringResource(R.string.language_english),
            "fi" to stringResource(R.string.language_finnish),
        )
    val currentLabel =
        options.firstOrNull { (tag, _) -> tag == currentLanguageTag }?.second
            ?: options.first().second

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
    ) {
        OutlinedTextField(
            value = currentLabel,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(stringResource(R.string.settings_language_section)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { (tag, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        expanded = false
                        onLanguageSelected(tag)
                    },
                )
            }
        }
    }
}

@Composable
private fun ConfirmationDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors =
                    ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun SettingsContentRefusedTokenPreview() {
    BooklineTheme(dynamicColor = false) {
        SettingsContent(
            isConnected = false,
            tokenField = "token",
            onTokenChanged = {},
            saveState = TokenSaveState.Failed(SyncError.InvalidToken),
            onSaveToken = {},
            onRemoveToken = {},
            onDeleteBooks = {},
            booksDeleted = false,
            currentLanguageTag = "",
            onLanguageSelected = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun SettingsContentConnectedPreview() {
    BooklineTheme(dynamicColor = false) {
        SettingsContent(
            isConnected = true,
            tokenField = "",
            onTokenChanged = {},
            saveState = TokenSaveState.Saved,
            onSaveToken = {},
            onRemoveToken = {},
            onDeleteBooks = {},
            booksDeleted = false,
            currentLanguageTag = "fi",
            onLanguageSelected = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ConfirmationDialogPreview() {
    BooklineTheme(dynamicColor = false) {
        ConfirmationDialog(
            title = stringResource(R.string.remove_token_dialog_title),
            text = stringResource(R.string.remove_token_dialog_text),
            confirmLabel = stringResource(R.string.action_remove),
            onDismiss = {},
            onConfirm = {},
        )
    }
}
