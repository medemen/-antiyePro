package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.OperationsRepository
import com.example.data.ResourcesRepository
import com.example.data.SiteRepository
import com.example.data.friendlyFirestoreMessage
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailyLog
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.IssueCategory
import com.example.data.model.IssueSeverity
import com.example.data.model.IssueStatus
import com.example.data.model.MaterialItem
import com.example.data.model.SafetyIssue
import com.example.data.model.Site
import com.example.data.model.SiteOverviewMetrics
import com.example.data.model.SiteStatus
import com.example.data.model.SiteTask
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.UiState
import com.example.data.model.WeatherType
import com.example.data.model.Worker
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class SantiyeViewModel(
    private val currentUserId: String,
    private val userDisplayName: String,
    private val siteRepository: SiteRepository,
    private val opsRepository: OperationsRepository,
    private val resRepository: ResourcesRepository
) : ViewModel() {

    private val _selectedSiteId = MutableStateFlow<String?>(null)
    private val _selectedDateKey = MutableStateFlow(todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val syncedMemberCounts = mutableMapOf<String, Int>()

    val sitesState: StateFlow<UiState<List<Site>>> = siteRepository.observeSites()
        .map<List<Site>, UiState<List<Site>>> { UiState.Success(it) }
        .catch { error -> unwrapFirestoreError(error, "Şantiyeler yüklenemedi.") { emit(it) } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val activeSite: StateFlow<Site?> = combine(sitesState, _selectedSiteId) { state, selectedId ->
        val sites = (state as? UiState.Success)?.data ?: return@combine null
        if (sites.isEmpty()) return@combine null
        sites.firstOrNull { it.id == selectedId } ?: sites.first()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null
    )

    val tasksState: StateFlow<UiState<List<SiteTask>>> = siteScopedFlow(
        loader = { site -> opsRepository.observeTasks(site.id) },
        fallbackMsg = "Görevler yüklenemedi."
    )

    val dailyLogsState: StateFlow<UiState<List<DailyLog>>> = siteScopedFlow(
        loader = { site -> opsRepository.observeDailyLogs(site.id) },
        fallbackMsg = "Günlük raporlar yüklenemedi."
    )

    val safetyIssuesState: StateFlow<UiState<List<SafetyIssue>>> = siteScopedFlow(
        loader = { site -> opsRepository.observeSafetyIssues(site.id) },
        fallbackMsg = "İSG kayıtları yüklenemedi."
    )

    val workersState: StateFlow<UiState<List<Worker>>> = siteScopedFlow(
        loader = { site -> resRepository.observeWorkers(site.id) },
        fallbackMsg = "Ekip listesi yüklenemedi."
    )

    val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> = siteScopedFlow(
        loader = { site -> resRepository.observeAttendance(site.id) },
        fallbackMsg = "Puantaj kayıtları yüklenemedi."
    )

    val materialsState: StateFlow<UiState<List<MaterialItem>>> = siteScopedFlow(
        loader = { site -> resRepository.observeMaterials(site.id) },
        fallbackMsg = "Stok listesi yüklenemedi."
    )

    val expensesState: StateFlow<UiState<List<ExpenseRecord>>> = siteScopedFlow(
        loader = { site -> resRepository.observeExpenses(site.id) },
        fallbackMsg = "Giderler yüklenemedi."
    )

    val overviewMetrics: StateFlow<SiteOverviewMetrics> = combine(
        tasksState,
        safetyIssuesState,
        materialsState,
        workersState,
        combine(attendanceState, expensesState, dailyLogsState, selectedDateKey) { att, exp, logs, dk ->
            Quadruple(att, exp, logs, dk)
        }
    ) { tasksSt, issuesSt, matsSt, workersSt, rest ->
        val tasks = (tasksSt as? UiState.Success)?.data.orEmpty()
        val issues = (issuesSt as? UiState.Success)?.data.orEmpty()
        val mats = (matsSt as? UiState.Success)?.data.orEmpty()
        val workers = (workersSt as? UiState.Success)?.data.orEmpty()
        val attendance = (rest.first as? UiState.Success)?.data.orEmpty()
        val expenses = (rest.second as? UiState.Success)?.data.orEmpty()
        val logs = (rest.third as? UiState.Success)?.data.orEmpty()
        val dateKey = rest.fourth

        val doneCount = tasks.count { it.status == TaskStatus.DONE.name }
        val blockedCount = tasks.count { it.status == TaskStatus.BLOCKED.name }
        val avgProgress = if (tasks.isEmpty()) 0 else tasks.map { it.progress.toInt() }.average().toInt()
        val openIssues = issues.filter { it.status != IssueStatus.RESOLVED.name }
        val todayPresent = attendance.count {
            it.dateKey == dateKey &&
                (it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.HALF_DAY.name)
        }

        SiteOverviewMetrics(
            totalTasks = tasks.size,
            doneTasks = doneCount,
            blockedTasks = blockedCount,
            openSafetyIssues = openIssues.size,
            criticalSafetyIssues = openIssues.count { it.severity == IssueSeverity.CRITICAL.name },
            lowStockCount = mats.count { it.isLowStock },
            activeWorkers = workers.count { it.active },
            todayPresentCount = todayPresent,
            totalSpent = expenses.sumOf { it.amount },
            recentLogDate = logs.firstOrNull()?.dateKey,
            computedProgress = avgProgress
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SiteOverviewMetrics()
    )

    init {
        viewModelScope.launch {
            siteRepository.ensureUserProfile(userDisplayName)
        }
        viewModelScope.launch {
            siteRepository.observeUserProfile()
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                }
                .collect { profile ->
                    if (_selectedSiteId.value == null && !profile?.activeSiteId.isNullOrBlank()) {
                        _selectedSiteId.value = profile?.activeSiteId
                    }
                }
        }
        viewModelScope.launch {
            activeSite.collect { site ->
                if (site != null && site.ownerId == currentUserId && site.memberUids.size > 1) {
                    val prev = syncedMemberCounts[site.id] ?: 1
                    if (site.memberUids.size > prev) {
                        syncedMemberCounts[site.id] = site.memberUids.size
                        siteRepository.syncMembersToSubcollections(site)
                    }
                }
            }
        }
    }

    private fun <T> siteScopedFlow(
        loader: (Site) -> Flow<List<T>>,
        fallbackMsg: String
    ): StateFlow<UiState<List<T>>> = activeSite
        .flatMapLatest { site ->
            if (site == null) {
                flowOf<UiState<List<T>>>(UiState.Success(emptyList()))
            } else {
                loader(site)
                    .map<List<T>, UiState<List<T>>> { UiState.Success(it) }
                    .catch { error -> unwrapFirestoreError(error, fallbackMsg) { emit(it) } }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private suspend fun unwrapFirestoreError(
        error: Throwable,
        fallback: String,
        emitError: suspend (UiState.Error) -> Unit
    ) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        emitError(UiState.Error(friendlyFirestoreMessage(fsError ?: error).ifBlank { fallback }))
    }

    private fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    fun selectSite(siteId: String) {
        _selectedSiteId.value = siteId
        viewModelScope.launch { siteRepository.saveActiveSiteId(siteId) }
    }

    fun setSelectedDateKey(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun syncTeamRecords() {
        val site = activeSite.value ?: return
        if (site.ownerId != currentUserId) {
            emitMessage("Mevcut kayıtları yalnızca şantiye sahibi senkronize edebilir.")
            return
        }
        runAction("Kayıtlar senkronize edildi.") {
            val res = siteRepository.syncMembersToSubcollections(site)
            res.map { count ->
                if (count > 0) emitMessage("$count kayıt ekip üyeleriyle paylaşıldı.")
            }
        }
    }

    // --- Site Actions ---

    fun createSite(name: String, location: String, clientName: String, totalBudget: Double, status: SiteStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = siteRepository.createSite(name, location, clientName, totalBudget, status)
            _isBusy.value = false
            result.onSuccess { newId ->
                _selectedSiteId.value = newId
                emitMessage("Yeni şantiye oluşturuldu.")
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it))
            }
        }
    }

    fun updateActiveSite(
        name: String,
        location: String,
        clientName: String,
        totalBudget: Double,
        status: SiteStatus,
        progressPercent: Int
    ) {
        val site = activeSite.value ?: return
        runAction("Şantiye bilgileri güncellendi.") {
            siteRepository.updateSite(site.id, name, location, clientName, totalBudget, status, progressPercent)
        }
    }

    fun joinSiteByCode(code: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = siteRepository.joinSiteByCode(code)
            _isBusy.value = false
            result.onSuccess { siteId ->
                _selectedSiteId.value = siteId
                emitMessage("Şantiye ekibine katıldınız!")
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it))
            }
        }
    }

    fun deleteActiveSite() {
        val site = activeSite.value ?: return
        runAction("Şantiye silindi.") {
            siteRepository.deleteSite(site.id)
        }
    }

    // --- Tasks Actions ---

    fun saveTask(
        editingId: String?,
        title: String,
        description: String,
        phase: String,
        assigneeName: String,
        priority: TaskPriority,
        status: TaskStatus,
        progress: Int,
        dueDateText: String
    ) {
        val site = activeSite.value ?: return
        runAction(if (editingId == null) "Görev eklendi." else "Görev güncellendi.") {
            if (editingId == null) {
                opsRepository.addTask(site, title, description, phase, assigneeName, priority, status, progress, dueDateText)
            } else {
                opsRepository.updateTask(site.id, editingId, title, description, phase, assigneeName, priority, status, progress, dueDateText)
            }
        }
    }

    fun updateTaskStatus(task: SiteTask, nextStatus: TaskStatus) {
        val site = activeSite.value ?: return
        val nextProgress = when (nextStatus) {
            TaskStatus.TODO -> 0
            TaskStatus.IN_PROGRESS -> task.progress.toInt().coerceAtLeast(25).coerceAtMost(90)
            TaskStatus.BLOCKED -> task.progress.toInt()
            TaskStatus.DONE -> 100
        }
        runAction("Görev durumu: ${nextStatus.label}") {
            opsRepository.updateTaskStatus(site.id, task.id, nextStatus, nextProgress)
        }
    }

    fun deleteTask(taskId: String) {
        val site = activeSite.value ?: return
        runAction("Görev silindi.") { opsRepository.deleteTask(site.id, taskId) }
    }

    // --- Daily Log Actions ---

    fun saveDailyLog(
        editingId: String?,
        dateKey: String,
        weather: WeatherType,
        workerCount: Int,
        summary: String,
        notes: String
    ) {
        val site = activeSite.value ?: return
        runAction(if (editingId == null) "Günlük rapor kaydedildi." else "Rapor güncellendi.") {
            if (editingId == null) {
                opsRepository.addDailyLog(site, dateKey, weather, workerCount, summary, notes, userDisplayName)
            } else {
                opsRepository.updateDailyLog(site.id, editingId, dateKey, weather, workerCount, summary, notes)
            }
        }
    }

    fun deleteDailyLog(logId: String) {
        val site = activeSite.value ?: return
        runAction("Rapor silindi.") { opsRepository.deleteDailyLog(site.id, logId) }
    }

    // --- Safety / Punch Actions ---

    fun saveSafetyIssue(
        editingId: String?,
        title: String,
        zone: String,
        category: IssueCategory,
        severity: IssueSeverity,
        status: IssueStatus,
        description: String
    ) {
        val site = activeSite.value ?: return
        runAction(if (editingId == null) "İSG/eksik kaydı oluşturuldu." else "Kayıt güncellendi.") {
            if (editingId == null) {
                opsRepository.addSafetyIssue(site, title, zone, category, severity, description, userDisplayName)
            } else {
                opsRepository.updateSafetyIssue(site.id, editingId, title, zone, category, severity, status, description)
            }
        }
    }

    fun updateSafetyStatus(issueId: String, status: IssueStatus) {
        val site = activeSite.value ?: return
        runAction("Durum: ${status.label}") {
            opsRepository.updateSafetyIssueStatus(site.id, issueId, status)
        }
    }

    fun deleteSafetyIssue(issueId: String) {
        val site = activeSite.value ?: return
        runAction("Kayıt silindi.") { opsRepository.deleteSafetyIssue(site.id, issueId) }
    }

    // --- Workers & Attendance ---

    fun saveWorker(
        editingId: String?,
        fullName: String,
        role: String,
        trade: String,
        dailyRate: Double,
        phone: String,
        active: Boolean
    ) {
        val site = activeSite.value ?: return
        runAction(if (editingId == null) "Personel eklendi." else "Personel güncellendi.") {
            if (editingId == null) {
                resRepository.addWorker(site, fullName, role, trade, dailyRate, phone)
            } else {
                resRepository.updateWorker(site.id, editingId, fullName, role, trade, dailyRate, phone, active)
            }
        }
    }

    fun deleteWorker(workerId: String) {
        val site = activeSite.value ?: return
        runAction("Personel silindi.") { resRepository.deleteWorker(site.id, workerId) }
    }

    fun markAttendance(worker: Worker, status: AttendanceStatus) {
        val site = activeSite.value ?: return
        val dateKey = _selectedDateKey.value
        runAction("${worker.fullName}: ${status.label}") {
            resRepository.markAttendance(site, worker, dateKey, status)
        }
    }

    // --- Materials ---

    fun saveMaterial(
        editingId: String?,
        name: String,
        category: String,
        unit: String,
        quantity: Double,
        minThreshold: Double,
        unitCost: Double,
        note: String
    ) {
        val site = activeSite.value ?: return
        runAction(if (editingId == null) "Malzeme eklendi." else "Malzeme güncellendi.") {
            if (editingId == null) {
                resRepository.addMaterial(site, name, category, unit, quantity, minThreshold, unitCost, note)
            } else {
                resRepository.updateMaterial(site.id, editingId, name, category, unit, quantity, minThreshold, unitCost, note)
            }
        }
    }

    fun adjustStock(material: MaterialItem, delta: Double) {
        val site = activeSite.value ?: return
        val next = (material.quantity + delta).coerceAtLeast(0.0)
        val note = if (delta >= 0) "Stok girişi (+${formatStockDelta(delta)})" else "Stok çıkışı (${formatStockDelta(delta)})"
        runAction("${material.name}: $note") {
            resRepository.adjustMaterialQuantity(site.id, material.id, next, note)
        }
    }

    fun deleteMaterial(materialId: String) {
        val site = activeSite.value ?: return
        runAction("Malzeme silindi.") { resRepository.deleteMaterial(site.id, materialId) }
    }

    // --- Expenses ---

    fun saveExpense(
        editingId: String?,
        title: String,
        category: ExpenseCategory,
        amount: Double,
        dateKey: String,
        vendor: String,
        note: String
    ) {
        val site = activeSite.value ?: return
        runAction(if (editingId == null) "Gider kaydedildi." else "Gider güncellendi.") {
            if (editingId == null) {
                resRepository.addExpense(site, title, category, amount, dateKey, vendor, note, userDisplayName)
            } else {
                resRepository.updateExpense(site.id, editingId, title, category, amount, dateKey, vendor, note)
            }
        }
    }

    fun deleteExpense(expenseId: String) {
        val site = activeSite.value ?: return
        runAction("Gider silindi.") { resRepository.deleteExpense(site.id, expenseId) }
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                emitMessage(successMessage)
            }.onFailure {
                emitMessage(friendlyFirestoreMessage(it))
            }
        }
    }

    private fun formatStockDelta(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    companion object {
        fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}
