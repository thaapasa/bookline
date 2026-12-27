package fi.pomeranssi.bookline.ui.settings

import android.app.LocaleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.data.network.SyncError
import fi.pomeranssi.bookline.ui.common.SignInState
import fi.pomeranssi.bookline.ui.components.syncErrorText
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val connection by viewModel.connection.collectAsState()
    val signInState by viewModel.signInState.collectAsState()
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
            connection = connection,
            signInState = signInState,
            onSignIn = { viewModel.signIn { url -> openInBrowser(context, url) } },
            onSignOut = viewModel::signOut,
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
    connection: Connection,
    signInState: SignInState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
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

        ConnectionSection(
            connection = connection,
            signInState = signInState,
            onSignIn = onSignIn,
            onSignOut = onSignOut,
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
private fun ConnectionSection(
    connection: Connection,
    signInState: SignInState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    val isWorking = signInState == SignInState.Working
    var showSignOutConfirmation by remember { mutableStateOf(false) }

    Text(
        text = stringResource(R.string.settings_connection_section),
        style = MaterialTheme.typography.titleMedium,
    )

    Spacer(modifier = Modifier.height(4.dp))

    Text(
        text =
            stringResource(
                when (connection) {
                    Connection.SignedOut -> R.string.settings_signed_out
                    Connection.SignedIn -> R.string.settings_signed_in
                    Connection.Refused -> R.string.settings_sign_in_refused
                },
            ),
        style = MaterialTheme.typography.bodyMedium,
        color =
            when (connection) {
                Connection.SignedOut -> MaterialTheme.colorScheme.onSurfaceVariant
                Connection.SignedIn -> MaterialTheme.colorScheme.primary
                Connection.Refused -> MaterialTheme.colorScheme.error
            },
    )

    if (connection != Connection.SignedIn) {
        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.settings_sign_in_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onSignIn,
            enabled = !isWorking,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.settings_sign_in))
        }
    }

    SignInProgress(signInState)

    if (connection != Connection.SignedOut) {
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = { showSignOutConfirmation = true },
            enabled = !isWorking,
            colors =
                ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.settings_sign_out))
        }
    }

    if (showSignOutConfirmation) {
        ConfirmationDialog(
            title = stringResource(R.string.sign_out_dialog_title),
            text = stringResource(R.string.sign_out_dialog_text),
            confirmLabel = stringResource(R.string.settings_sign_out),
            onDismiss = { showSignOutConfirmation = false },
            onConfirm = {
                showSignOutConfirmation = false
                onSignOut()
            },
        )
    }
}

@Composable
private fun SignInProgress(state: SignInState) {
    when (state) {
        SignInState.Idle -> {}

        SignInState.Working -> {
            LinearProgressIndicator(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
            )
        }

        SignInState.Denied -> {
            SignInFailure(stringResource(R.string.settings_sign_in_denied))
        }

        is SignInState.Failed -> {
            SignInFailure(
                when (val error = state.error) {
                    SyncError.SignInExpired -> stringResource(R.string.settings_sign_in_too_late)
                    is SyncError.Other -> stringResource(R.string.settings_sign_in_failed, error.reason)
                    else -> syncErrorText(error)
                },
            )
        }
    }
}

@Composable
private fun SignInFailure(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(top = 8.dp),
    )
}

/**
 * Opens [url] in the browser, and returns false if there is none. The selector matches only browsers.
 * Without it, the Android app of Hardcover can open the page, because it handles the links of the site.
 */
private fun openInBrowser(
    context: Context,
    url: String,
): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
    intent.selector =
        Intent(Intent.ACTION_VIEW, Uri.fromParts("https", "", null)).addCategory(Intent.CATEGORY_BROWSABLE)
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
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
private fun SettingsContentSignedOutPreview() {
    BooklineTheme(dynamicColor = false) {
        SettingsContent(
            connection = Connection.SignedOut,
            signInState = SignInState.Denied,
            onSignIn = {},
            onSignOut = {},
            onDeleteBooks = {},
            booksDeleted = false,
            currentLanguageTag = "",
            onLanguageSelected = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun SettingsContentSignedInPreview() {
    BooklineTheme(dynamicColor = false) {
        SettingsContent(
            connection = Connection.SignedIn,
            signInState = SignInState.Idle,
            onSignIn = {},
            onSignOut = {},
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
            title = stringResource(R.string.sign_out_dialog_title),
            text = stringResource(R.string.sign_out_dialog_text),
            confirmLabel = stringResource(R.string.settings_sign_out),
            onDismiss = {},
            onConfirm = {},
        )
    }
}
