package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.signOut
import com.example.model.FirmConstants
import com.example.ui.state.UiState
import com.example.ui.viewmodel.LawFirmViewModel

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("الرئيسية", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    CASES("القضايا", Icons.Filled.Work, Icons.Outlined.WorkOutline, "nav_cases"),
    HEARINGS("الجلسات", Icons.Filled.Gavel, Icons.Outlined.Gavel, "nav_hearings"),
    CONSULTATIONS("الاستشارات", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_consultations")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScaffold(
    viewModel: LawFirmViewModel,
    userDisplayName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val casesState by viewModel.casesState.collectAsStateWithLifecycle()
    val hearingsState by viewModel.hearingsState.collectAsStateWithLifecycle()
    val documentsState by viewModel.documentsState.collectAsStateWithLifecycle()
    val consultationsState by viewModel.consultationsState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var selectedCaseId by remember { mutableStateOf<String?>(null) }
    var showAddCaseSheet by remember { mutableStateOf(false) }
    var showAddHearingSheet by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val allCases = (casesState as? UiState.Success)?.data.orEmpty()
    val allHearings = (hearingsState as? UiState.Success)?.data.orEmpty()
    val allDocuments = (documentsState as? UiState.Success)?.data.orEmpty()

    val openedCase = selectedCaseId?.let { id -> allCases.firstOrNull { it.id == id } }
    if (openedCase != null) {
        CaseDetailScreen(
            legalCase = openedCase,
            hearings = allHearings.filter { it.caseId == openedCase.id },
            documents = allDocuments.filter { it.caseId == openedCase.id },
            isSubmitting = isSubmitting,
            onBack = { selectedCaseId = null },
            onUpdateCase = { updated, done -> viewModel.updateCase(openedCase.id, updated, done) },
            onUpdateCaseStatus = { status -> viewModel.updateCaseStatus(openedCase.id, status) },
            onDeleteCase = { viewModel.deleteCase(openedCase.id) { selectedCaseId = null } },
            onAddHearing = { hearing, done -> viewModel.addHearing(hearing, done) },
            onUpdateHearingStatus = { id, status, decision ->
                viewModel.updateHearingStatus(id, status, decision)
            },
            onDeleteHearing = { id -> viewModel.deleteHearing(id) },
            onAddDocument = { doc, done -> viewModel.addDocument(doc, done) },
            onDeleteDocument = { id -> viewModel.deleteDocument(id) }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Balance,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = FirmConstants.FIRM_NAME,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = currentTab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                                    maxLines = 1
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showProfileDialog = true },
                            modifier = Modifier.testTag("profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountCircle,
                                contentDescription = "حساب المستخدم"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                when (currentTab) {
                    AppTab.CASES -> FloatingActionButton(
                        onClick = { showAddCaseSheet = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_case")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "إضافة قضية جديدة")
                    }
                    AppTab.HEARINGS -> if (allCases.isNotEmpty()) {
                        FloatingActionButton(
                            onClick = { showAddHearingSheet = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_hearing")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "جدولة جلسة جديدة")
                        }
                    }
                    else -> Unit
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                    ) {
                        when (currentTab) {
                            AppTab.HOME -> HomeScreen(
                                casesState = casesState,
                                hearingsState = hearingsState,
                                documentsState = documentsState,
                                consultationsState = consultationsState,
                                onNavigateToCases = { currentTab = AppTab.CASES },
                                onNavigateToHearings = { currentTab = AppTab.HEARINGS },
                                onNavigateToConsultations = { currentTab = AppTab.CONSULTATIONS },
                                onOpenNewCase = { showAddCaseSheet = true },
                                onOpenCaseDetail = { id -> selectedCaseId = id }
                            )
                            AppTab.CASES -> CasesScreen(
                                casesState = casesState,
                                onCaseClick = { id -> selectedCaseId = id },
                                onAddCaseClick = { showAddCaseSheet = true }
                            )
                            AppTab.HEARINGS -> HearingsScreen(
                                hearingsState = hearingsState,
                                cases = allCases,
                                onOpenCaseDetail = { id -> selectedCaseId = id },
                                onAddHearingClick = { showAddHearingSheet = true },
                                onUpdateStatus = { id, status, decision ->
                                    viewModel.updateHearingStatus(id, status, decision)
                                },
                                onDeleteHearing = { id -> viewModel.deleteHearing(id) }
                            )
                            AppTab.CONSULTATIONS -> ConsultationsScreen(
                                consultationsState = consultationsState,
                                isSubmitting = isSubmitting,
                                defaultClientName = userDisplayName,
                                onBookConsultation = { c, done -> viewModel.bookConsultation(c, done) },
                                onUpdateStatus = { id, status -> viewModel.updateConsultationStatus(id, status) },
                                onDeleteConsultation = { id -> viewModel.deleteConsultation(id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCaseSheet) {
        AddEditCaseSheet(
            isSubmitting = isSubmitting,
            onDismiss = { showAddCaseSheet = false },
            onSave = { newCase ->
                viewModel.addCase(newCase) {
                    showAddCaseSheet = false
                    currentTab = AppTab.CASES
                }
            }
        )
    }

    if (showAddHearingSheet && allCases.isNotEmpty()) {
        AddHearingSheet(
            cases = allCases,
            isSubmitting = isSubmitting,
            onDismiss = { showAddHearingSheet = false },
            onSave = { hearing ->
                viewModel.addHearing(hearing) { showAddHearingSheet = false }
            }
        )
    }

    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text(FirmConstants.FIRM_FULL_NAME) },
            text = {
                Column {
                    Text(
                        text = userDisplayName.ifBlank { "مستخدم مسجل" },
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (userEmail.isNotBlank()) {
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = FirmConstants.FIRM_HOURS,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showProfileDialog = false
                        signOut(credentialManager = credentialManager, scope = scope)
                    },
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        Icons.Outlined.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تسجيل الخروج", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }
}
