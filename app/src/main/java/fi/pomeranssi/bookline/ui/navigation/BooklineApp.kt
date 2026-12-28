package fi.pomeranssi.bookline.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import fi.pomeranssi.bookline.R
import fi.pomeranssi.bookline.booklineApp
import fi.pomeranssi.bookline.ui.about.AboutScreen
import fi.pomeranssi.bookline.ui.add.AddBookScreen
import fi.pomeranssi.bookline.ui.add.AddBookViewModel
import fi.pomeranssi.bookline.ui.add.CatalogBookScreen
import fi.pomeranssi.bookline.ui.add.CatalogBookViewModel
import fi.pomeranssi.bookline.ui.common.LibraryEditor
import fi.pomeranssi.bookline.ui.components.changeErrorText
import fi.pomeranssi.bookline.ui.detail.BookDetailScreen
import fi.pomeranssi.bookline.ui.detail.BookDetailViewModel
import fi.pomeranssi.bookline.ui.library.LibraryScreen
import fi.pomeranssi.bookline.ui.library.LibraryUiState
import fi.pomeranssi.bookline.ui.library.LibraryViewModel
import fi.pomeranssi.bookline.ui.series.SeriesDetailScreen
import fi.pomeranssi.bookline.ui.series.SeriesDetailViewModel
import fi.pomeranssi.bookline.ui.series.SeriesListScreen
import fi.pomeranssi.bookline.ui.series.SeriesListUiState
import fi.pomeranssi.bookline.ui.series.SeriesListViewModel
import fi.pomeranssi.bookline.ui.settings.SettingsScreen
import fi.pomeranssi.bookline.ui.settings.SettingsViewModel
import fi.pomeranssi.bookline.ui.shelves.ToReadScreen
import fi.pomeranssi.bookline.ui.shelves.ToReadUiState
import fi.pomeranssi.bookline.ui.shelves.ToReadViewModel
import fi.pomeranssi.bookline.ui.timeline.TimelineScreen
import fi.pomeranssi.bookline.ui.timeline.TimelineUiState
import fi.pomeranssi.bookline.ui.timeline.TimelineViewModel

private const val SETTINGS_ROUTE = "settings"
private const val ABOUT_ROUTE = "about"
private const val ADD_BOOK_ROUTE = "add_book"
private const val CATALOG_BOOK_ROUTE = "catalog_book/{hardcoverBookId}"
private const val BOOK_DETAIL_ROUTE = "book/{bookId}"
private const val SERIES_DETAIL_ROUTE = "series_detail/{seriesId}"

@Composable
private fun timelineViewModel(): TimelineViewModel {
    val app = LocalContext.current.booklineApp
    return viewModel(
        factory =
            viewModelFactory {
                initializer { TimelineViewModel(app.settingsRepository, app.bookRepository, app.syncCoordinator) }
            },
    )
}

@Composable
private fun toReadViewModel(): ToReadViewModel {
    val app = LocalContext.current.booklineApp
    return viewModel(
        factory =
            viewModelFactory {
                initializer { ToReadViewModel(app.settingsRepository, app.bookRepository, app.syncCoordinator, app.libraryEditor) }
            },
    )
}

@Composable
private fun seriesListViewModel(): SeriesListViewModel {
    val app = LocalContext.current.booklineApp
    return viewModel(
        factory =
            viewModelFactory {
                initializer { SeriesListViewModel(app.settingsRepository, app.bookRepository, app.syncCoordinator) }
            },
    )
}

@Composable
private fun libraryViewModel(): LibraryViewModel {
    val app = LocalContext.current.booklineApp
    return viewModel(
        factory =
            viewModelFactory {
                initializer { LibraryViewModel(app.settingsRepository, app.bookRepository, app.syncCoordinator) }
            },
    )
}

@Composable
private fun settingsViewModel(): SettingsViewModel {
    val app = LocalContext.current.booklineApp
    return viewModel(
        factory =
            viewModelFactory {
                initializer { SettingsViewModel(app.settingsRepository, app.syncCoordinator) }
            },
    )
}

@Composable
private fun addBookViewModel(): AddBookViewModel {
    val app = LocalContext.current.booklineApp
    return viewModel(
        factory =
            viewModelFactory {
                initializer { AddBookViewModel(app.bookRepository, app.libraryEditor) }
            },
    )
}

@Composable
private fun catalogBookViewModel(hardcoverBookId: Int): CatalogBookViewModel {
    val app = LocalContext.current.booklineApp
    return viewModel(
        key = "catalog_book_$hardcoverBookId",
        factory =
            viewModelFactory {
                initializer { CatalogBookViewModel(app.bookRepository, app.libraryEditor, hardcoverBookId) }
            },
    )
}

@Composable
private fun bookDetailViewModel(bookId: Int): BookDetailViewModel {
    val app = LocalContext.current.booklineApp
    return viewModel(
        key = "book_$bookId",
        factory =
            viewModelFactory {
                initializer { BookDetailViewModel(app.bookRepository, app.libraryEditor, bookId) }
            },
    )
}

@Composable
private fun seriesDetailViewModel(seriesId: Int): SeriesDetailViewModel {
    val app = LocalContext.current.booklineApp
    return viewModel(
        key = "series_$seriesId",
        factory =
            viewModelFactory {
                initializer { SeriesDetailViewModel(app.bookRepository, seriesId) }
            },
    )
}

// ---------------------------------------------------------------------------
// Main app composable
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BooklineApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val timelineVm = timelineViewModel()
    val toReadVm = toReadViewModel()
    val seriesListVm = seriesListViewModel()
    val libraryVm = libraryViewModel()
    val isTopLevel = TopLevelRoute.entries.any { it.route == currentDestination?.route }
    val isTimelineRoute = currentDestination?.route == TopLevelRoute.Timeline.route
    val allCollapsed by timelineVm.allCollapsed.collectAsState()

    // Collect counts for the top bar subtitle
    val timelineState by timelineVm.uiState.collectAsState()
    val toReadState by toReadVm.uiState.collectAsState()
    val seriesState by seriesListVm.uiState.collectAsState()
    val filteredSeries by seriesListVm.filteredSeries.collectAsState()
    val libraryState by libraryVm.uiState.collectAsState()
    val filteredBooks by libraryVm.filteredBooks.collectAsState()

    val shownToRead = (toReadState as? ToReadUiState.Success)?.takeIf { currentDestination?.route == TopLevelRoute.ToRead.route }
    val isReordering = shownToRead?.isReordering == true
    val canAddBooks =
        when (currentDestination?.route) {
            TopLevelRoute.ToRead.route -> shownToRead != null && !isReordering
            TopLevelRoute.Library.route -> libraryState is LibraryUiState.Success
            else -> false
        }

    val subtitle =
        when (currentDestination?.route) {
            TopLevelRoute.Timeline.route -> {
                val count = (timelineState as? TimelineUiState.Success)?.totalBookCount
                if (count != null && count > 0) {
                    pluralStringResource(R.plurals.book_count, count, count)
                } else {
                    null
                }
            }

            TopLevelRoute.ToRead.route -> {
                val count = (toReadState as? ToReadUiState.Success)?.books?.size ?: 0
                if (count > 0) {
                    pluralStringResource(R.plurals.book_count, count, count)
                } else {
                    null
                }
            }

            TopLevelRoute.Series.route -> {
                val total = (seriesState as? SeriesListUiState.Success)?.series?.size ?: 0
                val filtered = filteredSeries.size
                when {
                    total == 0 -> null
                    filtered < total -> pluralStringResource(R.plurals.filtered_series_count, total, filtered, total)
                    else -> pluralStringResource(R.plurals.series_count, total, total)
                }
            }

            TopLevelRoute.Library.route -> {
                val total = (libraryState as? LibraryUiState.Success)?.books?.size ?: 0
                val filtered = filteredBooks.size
                when {
                    total == 0 -> null
                    filtered < total -> pluralStringResource(R.plurals.filtered_book_count, total, filtered, total)
                    else -> pluralStringResource(R.plurals.book_count, total, total)
                }
            }

            else -> {
                null
            }
        }

    Scaffold(
        topBar = {
            if (isTopLevel) {
                BooklineTopBar(
                    subtitle = subtitle,
                    onSettingsClick = {
                        navController.navigate(SETTINGS_ROUTE) { launchSingleTop = true }
                    },
                    onAboutClick = {
                        navController.navigate(ABOUT_ROUTE) { launchSingleTop = true }
                    },
                    showCollapseToggle = isTimelineRoute,
                    allCollapsed = allCollapsed,
                    onCollapseAll = { timelineVm.collapseAll() },
                    onExpandAll = { timelineVm.expandAll() },
                    showReorderToggle = shownToRead != null && shownToRead.books.size > 1,
                    isReordering = isReordering,
                    onReorderToggle = { toReadVm.setReordering(!isReordering) },
                    showAddBook = canAddBooks,
                    onAddBookClick = {
                        navController.navigate(ADD_BOOK_ROUTE) { launchSingleTop = true }
                    },
                )
            }
        },
        bottomBar = {
            if (isTopLevel) {
                BooklineBottomBar(
                    currentDestination = currentDestination,
                    onTabSelected = { route ->
                        toReadVm.setReordering(false)
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    },
                )
            }
        },
        snackbarHost = { ChangeErrorSnackbar(LocalContext.current.booklineApp.libraryEditor) },
    ) { innerPadding ->
        BooklineNavHost(
            navController = navController,
            innerPadding = innerPadding,
            timelineVm = timelineVm,
            toReadVm = toReadVm,
            seriesListVm = seriesListVm,
            libraryVm = libraryVm,
        )
    }
}

/**
 * Tells that a change to the library failed, until the user dismisses it. It's here and not on the page
 * of the book, because the user can leave the page before the change ends.
 */
@Composable
private fun ChangeErrorSnackbar(libraryEditor: LibraryEditor) {
    val error by libraryEditor.lastError.collectAsState()
    val hostState = remember { SnackbarHostState() }
    val message = error?.let { changeErrorText(it) }
    LaunchedEffect(message) {
        if (message != null) {
            hostState.showSnackbar(message, withDismissAction = true, duration = SnackbarDuration.Indefinite)
            libraryEditor.dismissError()
        }
    }
    SnackbarHost(hostState)
}

// ---------------------------------------------------------------------------
// Bottom navigation bar
// ---------------------------------------------------------------------------

@Composable
private fun BooklineBottomBar(
    currentDestination: NavDestination?,
    onTabSelected: (route: String) -> Unit,
) {
    NavigationBar {
        TopLevelRoute.entries.forEach { destination ->
            val selected =
                currentDestination?.hierarchy?.any {
                    it.route == destination.route
                } == true

            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(destination.route) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = stringResource(destination.labelRes),
                    )
                },
                label = { Text(text = stringResource(destination.labelRes)) },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Navigation host with all routes
// ---------------------------------------------------------------------------

@Composable
private fun BooklineNavHost(
    navController: NavHostController,
    innerPadding: PaddingValues,
    timelineVm: TimelineViewModel,
    toReadVm: ToReadViewModel,
    seriesListVm: SeriesListViewModel,
    libraryVm: LibraryViewModel,
) {
    fun navigateToBook(bookId: Int) {
        navController.navigate("book/$bookId") { launchSingleTop = true }
    }

    fun navigateToSeries(seriesId: Int) {
        navController.navigate("series_detail/$seriesId") { launchSingleTop = true }
    }

    NavHost(
        navController = navController,
        startDestination = TopLevelRoute.Timeline.route,
    ) {
        composable(TopLevelRoute.Timeline.route) {
            TimelineScreen(
                viewModel = timelineVm,
                onBookClick = ::navigateToBook,
                modifier = Modifier.padding(innerPadding),
            )
        }
        composable(TopLevelRoute.ToRead.route) {
            ToReadScreen(
                viewModel = toReadVm,
                onBookClick = ::navigateToBook,
                modifier = Modifier.padding(innerPadding),
            )
        }
        composable(TopLevelRoute.Series.route) {
            SeriesListScreen(
                viewModel = seriesListVm,
                onSeriesClick = ::navigateToSeries,
                modifier = Modifier.padding(innerPadding),
            )
        }
        composable(TopLevelRoute.Library.route) {
            LibraryScreen(
                viewModel = libraryVm,
                onBookClick = ::navigateToBook,
                modifier = Modifier.padding(innerPadding),
            )
        }
        composable(SETTINGS_ROUTE) {
            SettingsScreen(
                viewModel = settingsViewModel(),
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable(ABOUT_ROUTE) {
            AboutScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }
        composable(ADD_BOOK_ROUTE) {
            AddBookScreen(
                viewModel = addBookViewModel(),
                onNavigateBack = { navController.popBackStack() },
                onBookClick = ::navigateToBook,
                onCatalogBookClick = { navController.navigate("catalog_book/$it") { launchSingleTop = true } },
            )
        }
        composable(
            route = CATALOG_BOOK_ROUTE,
            arguments = listOf(navArgument("hardcoverBookId") { type = NavType.IntType }),
        ) { backStackEntry ->
            val hardcoverBookId = backStackEntry.arguments?.getInt("hardcoverBookId") ?: return@composable
            CatalogBookScreen(
                viewModel = catalogBookViewModel(hardcoverBookId),
                onNavigateBack = { navController.popBackStack() },
                onAdded = { bookId ->
                    // The user can have left the page while it was still fading out.
                    if (navController.currentDestination?.route == CATALOG_BOOK_ROUTE) {
                        navController.navigate("book/$bookId") {
                            popUpTo(CATALOG_BOOK_ROUTE) { inclusive = true }
                        }
                    }
                },
                onSeriesClick = ::navigateToSeries,
            )
        }
        composable(
            route = BOOK_DETAIL_ROUTE,
            arguments = listOf(navArgument("bookId") { type = NavType.IntType }),
        ) { backStackEntry ->
            val bookId = backStackEntry.arguments?.getInt("bookId") ?: return@composable
            BookDetailScreen(
                viewModel = bookDetailViewModel(bookId),
                onNavigateBack = { navController.popBackStack() },
                onSeriesClick = ::navigateToSeries,
            )
        }
        composable(
            route = SERIES_DETAIL_ROUTE,
            arguments = listOf(navArgument("seriesId") { type = NavType.IntType }),
        ) { backStackEntry ->
            val seriesId = backStackEntry.arguments?.getInt("seriesId") ?: return@composable
            SeriesDetailScreen(
                viewModel = seriesDetailViewModel(seriesId),
                onNavigateBack = { navController.popBackStack() },
                onBookClick = ::navigateToBook,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Top app bar
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BooklineTopBar(
    subtitle: String? = null,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit,
    showCollapseToggle: Boolean = false,
    allCollapsed: Boolean = false,
    onCollapseAll: () -> Unit = {},
    onExpandAll: () -> Unit = {},
    showReorderToggle: Boolean = false,
    isReordering: Boolean = false,
    onReorderToggle: () -> Unit = {},
    showAddBook: Boolean = false,
    onAddBookClick: () -> Unit = {},
) {
    var menuExpanded by remember { mutableStateOf(false) }

    TopAppBar(
        title = {
            if (subtitle != null) {
                Column {
                    Text(stringResource(R.string.app_name))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Text(stringResource(R.string.app_name))
            }
        },
        actions = {
            if (showCollapseToggle) {
                IconButton(onClick = { if (allCollapsed) onExpandAll() else onCollapseAll() }) {
                    Icon(
                        imageVector = if (allCollapsed) Icons.Default.UnfoldMore else Icons.Default.UnfoldLess,
                        contentDescription =
                            if (allCollapsed) {
                                stringResource(R.string.action_expand_all)
                            } else {
                                stringResource(R.string.action_collapse_all)
                            },
                    )
                }
            }
            if (showReorderToggle) {
                IconButton(onClick = onReorderToggle) {
                    Icon(
                        imageVector = if (isReordering) Icons.Default.Check else Icons.Default.SwapVert,
                        contentDescription = stringResource(if (isReordering) R.string.action_done else R.string.action_reorder),
                    )
                }
            }
            if (showAddBook) {
                IconButton(onClick = onAddBookClick) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.add_book_title),
                    )
                }
            }
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = stringResource(R.string.action_menu),
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_settings)) },
                    onClick = {
                        menuExpanded = false
                        onSettingsClick()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                        )
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_about)) },
                    onClick = {
                        menuExpanded = false
                        onAboutClick()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                        )
                    },
                )
            }
        },
    )
}
