package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.DocType
import com.example.data.DocumentEntity
import com.example.data.TemplateId
import com.example.ui.MainViewModel
import com.example.ui.components.A1LogoImage
import com.example.ui.editors.ExcelEditorScreen
import com.example.ui.editors.PptEditorScreen
import com.example.ui.editors.WordEditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.A1Crimson
import com.example.ui.theme.A1ProTheme

private const val ROUTE_HOME = "home"
private const val ROUTE_TEMPLATES = "templates"
private const val ROUTE_TOOLS = "tools"
private const val ROUTE_WORD_EDITOR = "word_editor/{docId}"
private const val ROUTE_EXCEL_EDITOR = "excel_editor/{docId}"
private const val ROUTE_PPT_EDITOR = "ppt_editor/{docId}"

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val topTabs = listOf(
    TopTab(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopTab(ROUTE_TEMPLATES, "Templates", Icons.Filled.DashboardCustomize, Icons.Outlined.DashboardCustomize),
    TopTab(ROUTE_TOOLS, "Tools", Icons.Filled.Tune, Icons.Outlined.Tune),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as A1ProApplication
        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app.container.repository))
            val uiState by vm.uiState.collectAsStateWithLifecycle()

            A1ProTheme(themeMode = uiState.themeMode) {
                A1ProAppShell(vm = vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun A1ProAppShell(vm: MainViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: ROUTE_HOME
    val isTopTab = currentRoute in topTabs.map { it.route }

    var showCreateSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.messages.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    fun openDocument(doc: DocumentEntity) {
        val route = when (doc.docType) {
            DocType.WORD -> "word_editor/${doc.id}"
            DocType.EXCEL -> "excel_editor/${doc.id}"
            DocType.PPT -> "ppt_editor/${doc.id}"
        }
        navController.navigate(route)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.importUri(uri) { doc -> openDocument(doc) }
        }
    }

    fun triggerImport() {
        importLauncher.launch(
            arrayOf(
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                "text/csv",
                "text/plain",
            )
        )
    }

    if (showCreateSheet) {
        ModalBottomSheet(onDismissRequest = { showCreateSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Create new with A1 Pro", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickCreateOption(
                        type = DocType.WORD,
                        label = "Word\nDOC",
                        onClick = {
                            showCreateSheet = false
                            vm.createFromTemplate(TemplateId.WORD_BLANK) { openDocument(it) }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    QuickCreateOption(
                        type = DocType.EXCEL,
                        label = "Excel\nXLS",
                        onClick = {
                            showCreateSheet = false
                            vm.createFromTemplate(TemplateId.EXCEL_BLANK) { openDocument(it) }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    QuickCreateOption(
                        type = DocType.PPT,
                        label = "Slides\nPPT",
                        onClick = {
                            showCreateSheet = false
                            vm.createFromTemplate(TemplateId.PPT_BLANK) { openDocument(it) }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && isTopTab

        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                if (isTopTab && currentRoute == ROUTE_HOME) {
                    FloatingActionButton(
                        onClick = { showCreateSheet = true },
                        containerColor = A1Crimson,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("fab_create_document"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Create new document")
                    }
                }
            },
            bottomBar = {
                if (isTopTab && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = A1Crimson,
                                    selectedTextColor = A1Crimson,
                                    indicatorColor = A1Crimson.copy(alpha = 0.12f),
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(Modifier.height(12.dp))
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                uiState = uiState,
                                onCreateTemplate = { tpl -> vm.createFromTemplate(tpl) { openDocument(it) } },
                                onOpenDocument = { openDocument(it) },
                                onImportFile = { triggerImport() },
                                onFilterChange = { vm.setFilter(it) },
                                onSearchChange = { vm.setSearchQuery(it) },
                                onToggleStar = { vm.toggleStar(it) },
                                onRename = { doc, name -> vm.rename(doc, name) },
                                onDuplicate = { vm.duplicate(it) },
                                onDelete = { vm.delete(it) },
                                onShare = { doc, asPdf -> vm.shareDocument(context, doc, asPdf = asPdf) },
                            )
                        }
                        composable(ROUTE_TEMPLATES) {
                            TemplatesScreen(
                                onSelectTemplate = { tpl ->
                                    vm.createFromTemplate(tpl) { openDocument(it) }
                                },
                            )
                        }
                        composable(ROUTE_TOOLS) {
                            ToolsScreen(
                                uiState = uiState,
                                onImportFile = { triggerImport() },
                                onThemeChange = { vm.setThemeMode(it) },
                            )
                        }
                        composable(
                            route = ROUTE_WORD_EDITOR,
                            arguments = listOf(navArgument("docId") { type = NavType.StringType }),
                        ) { entry ->
                            val docId = entry.arguments?.getString("docId") ?: return@composable
                            WordEditorScreen(
                                docId = docId,
                                repository = vm.repository,
                                onBack = {
                                    vm.refreshStorage()
                                    navController.popBackStack()
                                },
                            )
                        }
                        composable(
                            route = ROUTE_EXCEL_EDITOR,
                            arguments = listOf(navArgument("docId") { type = NavType.StringType }),
                        ) { entry ->
                            val docId = entry.arguments?.getString("docId") ?: return@composable
                            ExcelEditorScreen(
                                docId = docId,
                                repository = vm.repository,
                                onBack = {
                                    vm.refreshStorage()
                                    navController.popBackStack()
                                },
                            )
                        }
                        composable(
                            route = ROUTE_PPT_EDITOR,
                            arguments = listOf(navArgument("docId") { type = NavType.StringType }),
                        ) { entry ->
                            val docId = entry.arguments?.getString("docId") ?: return@composable
                            PptEditorScreen(
                                docId = docId,
                                repository = vm.repository,
                                onBack = {
                                    vm.refreshStorage()
                                    navController.popBackStack()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCreateOption(
    type: DocType,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = type.accent.copy(alpha = 0.08f),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            A1LogoImage(
                resId = type.logoRes,
                contentDescription = type.displayName,
                size = 54.dp,
                cornerRadius = 13.dp,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = type.accent,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
