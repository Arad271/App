package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ui.screens.ClassScannerScreen
import com.example.ui.screens.CurriculumScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.StudentsScreen
import com.example.ui.viewmodel.AppViewModelFactory
import com.example.ui.viewmodel.CurriculumViewModel
import com.example.ui.viewmodel.ReportsViewModel
import com.example.ui.viewmodel.ScannerViewModel
import com.example.ui.viewmodel.StudentsViewModel

object AppRoutes {
    const val ROUTE_CLASSES = "classes"
    const val ROUTE_STUDENTS = "students"
    const val ROUTE_REPORTS = "reports"
    const val ROUTE_SCANNER = "scanner/{classId}"

    fun scannerRoute(classId: Long): String = "scanner/$classId"
}

private data class TopNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopDestinations = listOf(
    TopNavItem(
        route = AppRoutes.ROUTE_CLASSES,
        labelRes = R.string.nav_classes,
        selectedIcon = Icons.Rounded.School,
        unselectedIcon = Icons.Outlined.School,
        testTag = "nav_classes_tab"
    ),
    TopNavItem(
        route = AppRoutes.ROUTE_STUDENTS,
        labelRes = R.string.nav_students,
        selectedIcon = Icons.Rounded.Badge,
        unselectedIcon = Icons.Outlined.Badge,
        testTag = "nav_students_tab"
    ),
    TopNavItem(
        route = AppRoutes.ROUTE_REPORTS,
        labelRes = R.string.nav_reports,
        selectedIcon = Icons.Rounded.Assessment,
        unselectedIcon = Icons.Outlined.Assessment,
        testTag = "nav_reports_tab"
    )
)

@Composable
fun HozoorNegarApp(
    viewModelFactory: AppViewModelFactory,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevel = TopDestinations.any { it.route == currentRoute }

    val curriculumVm: CurriculumViewModel = viewModel(factory = viewModelFactory)
    val studentsVm: StudentsViewModel = viewModel(factory = viewModelFactory)
    val reportsVm: ReportsViewModel = viewModel(factory = viewModelFactory)
    val scannerVm: ScannerViewModel = viewModel(factory = viewModelFactory)

    val context = LocalContext.current

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (isTopLevel && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.ROUTE_CLASSES,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AppRoutes.ROUTE_CLASSES) {
                        val state by curriculumVm.uiState.collectAsStateWithLifecycle()
                        CurriculumScreen(
                            uiState = state,
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = onToggleTheme,
                            onSelectChapter = curriculumVm::selectChapter,
                            onOpenClassScanner = { classId ->
                                navController.navigate(AppRoutes.scannerRoute(classId))
                            },
                            onAddChapter = curriculumVm::addChapter,
                            onAddSection = curriculumVm::addSection,
                            onAddClass = curriculumVm::addClass,
                            onDeleteClass = curriculumVm::deleteClass
                        )
                    }

                    composable(
                        route = AppRoutes.ROUTE_SCANNER,
                        arguments = listOf(navArgument("classId") { type = NavType.LongType })
                    ) { entry ->
                        val classId = entry.arguments?.getLong("classId") ?: 0L
                        LaunchedEffect(classId) {
                            scannerVm.setActiveClass(classId)
                        }
                        val state by scannerVm.uiState.collectAsStateWithLifecycle()
                        ClassScannerScreen(
                            uiState = state,
                            onBack = { navController.popBackStack() },
                            onToggleTorch = scannerVm::toggleTorch,
                            onQrDetected = scannerVm::onQrDetectedFromCamera,
                            onManualCheckIn = scannerVm::onManualCheckIn,
                            onDeleteRecord = scannerVm::deleteAttendanceRecord
                        )
                    }

                    composable(AppRoutes.ROUTE_STUDENTS) {
                        val state by studentsVm.uiState.collectAsStateWithLifecycle()
                        StudentsScreen(
                            uiState = state,
                            onSearchChange = studentsVm::updateSearch,
                            onGroupSelect = studentsVm::selectGroup,
                            onAddStudent = studentsVm::addStudent,
                            onUpdateStudent = studentsVm::updateStudent,
                            onDeleteStudent = studentsVm::deleteStudent,
                            onImportNames = studentsVm::importNames,
                            onDownloadSingleCardPng = { student ->
                                studentsVm.downloadSingleCardPng(context, student)
                            },
                            onPrintSingleCard = { student ->
                                studentsVm.printSingleCard(context, student)
                            },
                            onExportAllCardsPdf = { students, openPrint ->
                                studentsVm.exportAllCardsPdf(context, students, openPrint)
                            },
                            onDismissStatus = studentsVm::clearStatusMessage
                        )
                    }

                    composable(AppRoutes.ROUTE_REPORTS) {
                        val state by reportsVm.uiState.collectAsStateWithLifecycle()
                        ReportsScreen(
                            uiState = state,
                            suggestedTxtFileName = reportsVm::suggestedTxtFileName,
                            onPreviousWeek = reportsVm::previousWeek,
                            onNextWeek = reportsVm::nextWeek,
                            onSelectClassFilter = reportsVm::selectClassFilter,
                            onDownloadTxt = { reportsVm.downloadWeeklyTxt(context) },
                            onSaveTxtToUri = { uri -> reportsVm.saveWeeklyTxtToUri(context, uri) },
                            onDismissStatus = reportsVm::clearStatusMessage
                        )
                    }
                }
            }
        }
    }
}
