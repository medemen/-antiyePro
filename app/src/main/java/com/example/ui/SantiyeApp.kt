package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import com.example.R
import com.example.ai.AiTool
import com.example.ai.SiteContextBuilder
import com.example.auth.signOut
import com.example.data.OperationsRepository
import com.example.data.ResourcesRepository
import com.example.data.SiteRepository
import com.example.data.model.IssueStatus
import com.example.data.model.SiteStatus
import com.example.data.model.TaskStatus
import com.example.data.model.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JoinSiteDialog
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SiteFormDialog
import com.example.ui.components.SiteSwitcherSheet
import com.example.ui.components.TeamAndSettingsSheet
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.FieldScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ResourcesScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.SafetyOrange100
import com.example.ui.theme.SafetyOrange700
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateDivider
import com.example.ui.theme.SlateGray600
import com.example.ui.theme.SlateNavy900
import com.example.ui.viewmodel.SantiyeAiViewModel
import com.example.ui.viewmodel.SantiyeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    OVERVIEW("Özet", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_overview"),
    TASKS("Görev", Icons.Filled.AssignmentTurnedIn, Icons.Outlined.AssignmentTurnedIn, "nav_tasks"),
    FIELD("Saha", Icons.Filled.Description, Icons.Outlined.Description, "nav_field"),
    RESOURCES("Kaynak", Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_resources"),
    BUDGET("Bütçe", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_budget"),
    ASSISTANT("Asistan", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_assistant")
}

@Composable
fun SantiyeApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val user = currentUser!!
        key(user.uid) {
            AuthenticatedSiteShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Saha Yöneticisi",
                userEmail = user.email
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedSiteShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SantiyeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
                SantiyeViewModel(
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    siteRepository = SiteRepository(db),
                    opsRepository = OperationsRepository(db),
                    resRepository = ResourcesRepository(db)
                )
            }
        }
    )

    val sitesState by viewModel.sitesState.collectAsStateWithLifecycle()
    val activeSite by viewModel.activeSite.collectAsStateWithLifecycle()
    val metrics by viewModel.overviewMetrics.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val dailyLogsState by viewModel.dailyLogsState.collectAsStateWithLifecycle()
    val safetyIssuesState by viewModel.safetyIssuesState.collectAsStateWithLifecycle()
    val workersState by viewModel.workersState.collectAsStateWithLifecycle()
    val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
    val materialsState by viewModel.materialsState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val aiViewModel: SantiyeAiViewModel = viewModel(
        key = "${currentUserId}_${activeSite?.id ?: "none"}_ai",
        factory = viewModelFactory {
            initializer { SantiyeAiViewModel() }
        }
    )

    val chatMessages by aiViewModel.chatMessages.collectAsStateWithLifecycle()
    val chatBusy by aiViewModel.chatBusy.collectAsStateWithLifecycle()
    val chatError by aiViewModel.chatError.collectAsStateWithLifecycle()
    val aiTasksResult by aiViewModel.tasksResult.collectAsStateWithLifecycle()
    val aiLogResult by aiViewModel.logResult.collectAsStateWithLifecycle()
    val aiSafetyResult by aiViewModel.safetyResult.collectAsStateWithLifecycle()
    val aiRiskResult by aiViewModel.riskResult.collectAsStateWithLifecycle()

    val siteContext = remember(
        activeSite,
        tasksState,
        dailyLogsState,
        safetyIssuesState,
        workersState,
        attendanceState,
        materialsState,
        expensesState,
        selectedDateKey
    ) {
        SiteContextBuilder.buildSummary(
            site = activeSite,
            tasks = (tasksState as? UiState.Success)?.data.orEmpty(),
            logs = (dailyLogsState as? UiState.Success)?.data.orEmpty(),
            issues = (safetyIssuesState as? UiState.Success)?.data.orEmpty(),
            workers = (workersState as? UiState.Success)?.data.orEmpty(),
            attendance = (attendanceState as? UiState.Success)?.data.orEmpty(),
            materials = (materialsState as? UiState.Success)?.data.orEmpty(),
            expenses = (expensesState as? UiState.Success)?.data.orEmpty(),
            todayDateKey = selectedDateKey
        )
    }

    var currentTab by remember { mutableStateOf(MainTab.OVERVIEW) }
    var activeAiTool by remember { mutableStateOf(AiTool.CHAT) }
    var fieldSubTab by remember { mutableIntStateOf(0) }
    var resourcesSubTab by remember { mutableIntStateOf(0) }

    val openAiTool: (AiTool, Boolean) -> Unit = { tool, autoRunRisk ->
        activeAiTool = tool
        currentTab = MainTab.ASSISTANT
        if (autoRunRisk && activeSite != null) {
            aiViewModel.runRiskAnalysis(siteContext)
        }
    }

    var showSiteSwitcher by remember { mutableStateOf(false) }
    var showTeamSheet by remember { mutableStateOf(false) }
    var showCreateSiteDialog by remember { mutableStateOf(false) }
    var showEditSiteDialog by remember { mutableStateOf(false) }
    var showJoinSiteDialog by remember { mutableStateOf(false) }
    var showDeleteSiteConfirm by remember { mutableStateOf(false) }
    var showAddItemDialog by remember { mutableStateOf(false) }

    if (currentTab != MainTab.OVERVIEW) {
        BackHandler { currentTab = MainTab.OVERVIEW }
    }

    val fabLabel = when (currentTab) {
        MainTab.OVERVIEW -> null
        MainTab.TASKS -> "Görev Ekle"
        MainTab.FIELD -> if (fieldSubTab == 0) "Rapor Ekle" else "Kayıt Aç"
        MainTab.RESOURCES -> if (resourcesSubTab == 0) "Malzeme Ekle" else "Personel Ekle"
        MainTab.BUDGET -> "Gider Ekle"
        MainTab.ASSISTANT -> null
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = SlateNavy900
                        ),
                        title = {
                            Surface(
                                onClick = { showSiteSwitcher = true },
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, SlateBorder),
                                modifier = Modifier.testTag("site_switcher_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f, fill = false)) {
                                        Text(
                                            text = "ŞantiyePro",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SafetyOrange700,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = activeSite?.name ?: "Şantiye Seçin",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SlateNavy900,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Şantiye değiştir",
                                        tint = SlateNavy900,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showTeamSheet = true },
                                modifier = Modifier.testTag("team_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = "Ekip ve hesap ayarları",
                                    tint = SlateNavy900
                                )
                            }
                        }
                    )
                    if (isBusy) {
                        LinearProgressIndicator(
                            color = SafetyOrange700,
                            trackColor = SlateDivider,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        HorizontalDivider(color = SlateDivider, thickness = 1.dp)
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp
                    ) {
                        MainTab.entries.forEach { tab ->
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
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SafetyOrange700,
                                    selectedTextColor = SlateNavy900,
                                    indicatorColor = SafetyOrange100,
                                    unselectedIconColor = SlateGray600,
                                    unselectedTextColor = SlateGray600
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (fabLabel != null && activeSite != null) {
                    ExtendedFloatingActionButton(
                        onClick = { showAddItemDialog = true },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text(fabLabel, fontWeight = FontWeight.Bold) },
                        containerColor = SafetyOrange700,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("primary_add_fab")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        MainTab.entries.forEach { tab ->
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
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = SafetyOrange700,
                                    selectedTextColor = SlateNavy900,
                                    indicatorColor = SafetyOrange100,
                                    unselectedIconColor = SlateGray600,
                                    unselectedTextColor = SlateGray600
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val st = sitesState) {
                        UiState.Loading -> LoadingStateBox("Şantiyeler yükleniyor...")
                        is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(st.message) }
                        is UiState.Success -> {
                            when (currentTab) {
                                MainTab.OVERVIEW -> OverviewScreen(
                                    site = activeSite,
                                    metrics = metrics,
                                    onCreateSite = { showCreateSiteDialog = true },
                                    onJoinSite = { showJoinSiteDialog = true },
                                    onNavigateToTasks = { currentTab = MainTab.TASKS },
                                    onNavigateToField = { currentTab = MainTab.FIELD },
                                    onNavigateToResources = { currentTab = MainTab.RESOURCES },
                                    onNavigateToBudget = { currentTab = MainTab.BUDGET },
                                    onOpenTeam = { showTeamSheet = true },
                                    onOpenAiRisk = { openAiTool(AiTool.RISK_ANALYSIS, true) }
                                )

                                MainTab.TASKS -> TasksScreen(
                                    tasksState = tasksState,
                                    hasSite = activeSite != null,
                                    showAddDialog = showAddItemDialog,
                                    onDismissAddDialog = { showAddItemDialog = false },
                                    onOpenAddDialog = { showAddItemDialog = true },
                                    onSaveTask = viewModel::saveTask,
                                    onQuickStatusChange = viewModel::updateTaskStatus,
                                    onDeleteTask = viewModel::deleteTask,
                                    onOpenAiExtractTasks = { openAiTool(AiTool.EXTRACT_TASKS, false) }
                                )

                                MainTab.FIELD -> FieldScreen(
                                    dailyLogsState = dailyLogsState,
                                    safetyIssuesState = safetyIssuesState,
                                    hasSite = activeSite != null,
                                    activeSubTab = fieldSubTab,
                                    onSubTabChange = { fieldSubTab = it },
                                    showAddDialog = showAddItemDialog,
                                    onDismissAddDialog = { showAddItemDialog = false },
                                    onOpenAddDialog = { showAddItemDialog = true },
                                    onSaveLog = viewModel::saveDailyLog,
                                    onDeleteLog = viewModel::deleteDailyLog,
                                    onSaveIssue = viewModel::saveSafetyIssue,
                                    onUpdateIssueStatus = viewModel::updateSafetyStatus,
                                    onDeleteIssue = viewModel::deleteSafetyIssue,
                                    onOpenAiDailyLog = { openAiTool(AiTool.DAILY_LOG, false) },
                                    onOpenAiPhotoSafety = { openAiTool(AiTool.PHOTO_SAFETY, false) }
                                )

                                MainTab.RESOURCES -> ResourcesScreen(
                                    materialsState = materialsState,
                                    workersState = workersState,
                                    attendanceState = attendanceState,
                                    selectedDateKey = selectedDateKey,
                                    hasSite = activeSite != null,
                                    activeSubTab = resourcesSubTab,
                                    onSubTabChange = { resourcesSubTab = it },
                                    showAddDialog = showAddItemDialog,
                                    onDismissAddDialog = { showAddItemDialog = false },
                                    onOpenAddDialog = { showAddItemDialog = true },
                                    onSaveMaterial = viewModel::saveMaterial,
                                    onAdjustStock = viewModel::adjustStock,
                                    onDeleteMaterial = viewModel::deleteMaterial,
                                    onSaveWorker = viewModel::saveWorker,
                                    onDeleteWorker = viewModel::deleteWorker,
                                    onMarkAttendance = viewModel::markAttendance
                                )

                                MainTab.BUDGET -> BudgetScreen(
                                    site = activeSite,
                                    expensesState = expensesState,
                                    showAddDialog = showAddItemDialog,
                                    onDismissAddDialog = { showAddItemDialog = false },
                                    onOpenAddDialog = { showAddItemDialog = true },
                                    onSaveExpense = viewModel::saveExpense,
                                    onDeleteExpense = viewModel::deleteExpense,
                                    onOpenAiBudgetRisk = { openAiTool(AiTool.RISK_ANALYSIS, true) }
                                )

                                MainTab.ASSISTANT -> AssistantScreen(
                                    hasSite = activeSite != null,
                                    siteName = activeSite?.name,
                                    activeTool = activeAiTool,
                                    onToolChange = { activeAiTool = it },
                                    chatMessages = chatMessages,
                                    chatBusy = chatBusy,
                                    chatError = chatError,
                                    tasksResult = aiTasksResult,
                                    logResult = aiLogResult,
                                    safetyResult = aiSafetyResult,
                                    riskResult = aiRiskResult,
                                    onSendChat = { msg -> aiViewModel.sendChatMessage(siteContext, msg) },
                                    onClearChat = aiViewModel::clearChat,
                                    onExtractTasks = { txt -> aiViewModel.extractTasks(siteContext, txt) },
                                    onSaveTaskDraft = { draft ->
                                        viewModel.saveTask(
                                            editingId = null,
                                            title = draft.title,
                                            description = draft.description,
                                            phase = draft.phase,
                                            assigneeName = draft.assigneeName,
                                            priority = draft.priority,
                                            status = TaskStatus.TODO,
                                            progress = 0,
                                            dueDateText = draft.dueDateText
                                        )
                                        aiViewModel.markTaskDraftSaved(draft.id)
                                    },
                                    onSaveAllTaskDrafts = { drafts ->
                                        drafts.forEach { draft ->
                                            viewModel.saveTask(
                                                editingId = null,
                                                title = draft.title,
                                                description = draft.description,
                                                phase = draft.phase,
                                                assigneeName = draft.assigneeName,
                                                priority = draft.priority,
                                                status = TaskStatus.TODO,
                                                progress = 0,
                                                dueDateText = draft.dueDateText
                                            )
                                            aiViewModel.markTaskDraftSaved(draft.id)
                                        }
                                    },
                                    onGenerateDailyLog = { notes ->
                                        aiViewModel.draftDailyLog(siteContext, notes, selectedDateKey)
                                    },
                                    onSaveDailyLogDraft = { draft ->
                                        viewModel.saveDailyLog(
                                            editingId = null,
                                            dateKey = draft.dateKey,
                                            weather = draft.weather,
                                            workerCount = draft.workerCount,
                                            summary = draft.summary,
                                            notes = draft.notes
                                        )
                                        aiViewModel.markDailyLogDraftSaved()
                                    },
                                    onAnalyzePhoto = { bmp, note ->
                                        aiViewModel.analyzeSafetyPhoto(siteContext, bmp, note)
                                    },
                                    onSaveSafetyFinding = { finding ->
                                        viewModel.saveSafetyIssue(
                                            editingId = null,
                                            title = finding.title,
                                            zone = finding.zone,
                                            category = finding.category,
                                            severity = finding.severity,
                                            status = IssueStatus.OPEN,
                                            description = finding.description
                                        )
                                        aiViewModel.markSafetyFindingSaved(finding.id)
                                    },
                                    onRunRiskAnalysis = {
                                        aiViewModel.runRiskAnalysis(siteContext)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSiteSwitcher) {
        val list = (sitesState as? UiState.Success)?.data.orEmpty()
        SiteSwitcherSheet(
            sites = list,
            activeSiteId = activeSite?.id,
            onSelectSite = { viewModel.selectSite(it) },
            onCreateClick = { showCreateSiteDialog = true },
            onJoinClick = { showJoinSiteDialog = true },
            onDismiss = { showSiteSwitcher = false }
        )
    }

    if (showTeamSheet) {
        TeamAndSettingsSheet(
            site = activeSite,
            currentUserId = currentUserId,
            userDisplayName = userDisplayName,
            userEmail = userEmail,
            onEditSite = { showEditSiteDialog = true },
            onDeleteSite = { showDeleteSiteConfirm = true },
            onSyncTeam = { viewModel.syncTeamRecords() },
            onCopiedCode = {
                scope.launch { snackbarHostState.showSnackbar("Davet kodu kopyalandı!") }
            },
            onSignOut = {
                signOut(credentialManager = credentialManager, scope = scope)
            },
            onDismiss = { showTeamSheet = false }
        )
    }

    if (showCreateSiteDialog) {
        SiteFormDialog(
            initialSite = null,
            onSave = { name, location, client, budget, status, _ ->
                viewModel.createSite(name, location, client, budget, status)
            },
            onDismiss = { showCreateSiteDialog = false }
        )
    }

    if (showEditSiteDialog && activeSite != null) {
        SiteFormDialog(
            initialSite = activeSite,
            onSave = { name, location, client, budget, status, progress ->
                viewModel.updateActiveSite(name, location, client, budget, status, progress)
            },
            onDismiss = { showEditSiteDialog = false }
        )
    }

    if (showJoinSiteDialog) {
        JoinSiteDialog(
            onJoin = { code -> viewModel.joinSiteByCode(code) },
            onDismiss = { showJoinSiteDialog = false }
        )
    }

    if (showDeleteSiteConfirm && activeSite != null) {
        ConfirmDeleteDialog(
            title = "Şantiyeyi Sil",
            message = "\"${activeSite!!.name}\" şantiyesini silmek istediğinize emin misiniz?",
            onConfirm = {
                viewModel.deleteActiveSite()
                showDeleteSiteConfirm = false
            },
            onDismiss = { showDeleteSiteConfirm = false }
        )
    }
}
