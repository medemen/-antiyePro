package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.SiteTask
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.data.model.UiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.StatusBadge
import com.example.ui.components.taskPriorityColors
import com.example.ui.components.taskStatusColors
import com.example.ui.theme.CrimsonError700
import com.example.ui.theme.EmeraldSuccess700
import com.example.ui.theme.SafetyOrange100
import com.example.ui.theme.SafetyOrange700
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateGray600
import com.example.ui.theme.SlateNavy900
import kotlin.math.roundToInt

@Composable
fun TasksScreen(
    tasksState: UiState<List<SiteTask>>,
    hasSite: Boolean,
    showAddDialog: Boolean,
    onDismissAddDialog: () -> Unit,
    onOpenAddDialog: () -> Unit,
    onSaveTask: (
        editingId: String?,
        title: String,
        description: String,
        phase: String,
        assigneeName: String,
        priority: TaskPriority,
        status: TaskStatus,
        progress: Int,
        dueDateText: String
    ) -> Unit,
    onQuickStatusChange: (SiteTask, TaskStatus) -> Unit,
    onDeleteTask: (String) -> Unit,
    onOpenAiExtractTasks: () -> Unit = {}
) {
    var statusFilter by remember { mutableStateOf<TaskStatus?>(null) }
    var editingTask by remember { mutableStateOf<SiteTask?>(null) }
    var pendingDelete by remember { mutableStateOf<SiteTask?>(null) }

    if (!hasSite) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
            EmptyStateCard(
                icon = Icons.Default.AssignmentTurnedIn,
                title = "Önce Bir Şantiye Seçin",
                description = "Görev ve iş programı takibi için Özet sekmesinden yeni bir şantiye oluşturun veya katılın."
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Filter Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = statusFilter == null,
                onClick = { statusFilter = null },
                label = { Text("Tümü") }
            )
            TaskStatus.entries.forEach { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = if (statusFilter == st) null else st },
                    label = { Text(st.label) }
                )
            }
        }

        // AI Task Extraction Shortcut
        Surface(
            onClick = onOpenAiExtractTasks,
            color = SafetyOrange100,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, SafetyOrange700.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("tasks_ai_extract_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "AI ile görev çıkar",
                    tint = SafetyOrange700,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Metinden AI ile Görev Çıkar",
                    style = MaterialTheme.typography.labelLarge,
                    color = SlateNavy900,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Aç",
                    style = MaterialTheme.typography.labelLarge,
                    color = SafetyOrange700,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        when (tasksState) {
            UiState.Loading -> LoadingStateBox("Görevler yükleniyor...")
            is UiState.Error -> BoxError(tasksState.message)
            is UiState.Success -> {
                val filtered = remember(tasksState.data, statusFilter) {
                    if (statusFilter == null) tasksState.data
                    else tasksState.data.filter { it.status == statusFilter!!.name }
                }
                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        EmptyStateCard(
                            icon = Icons.Default.AssignmentTurnedIn,
                            title = if (statusFilter == null) "Görev Listesi Boş" else "Bu Durumda Görev Yok",
                            description = "İş programı kalemlerini ekleyerek ilerleme yüzdesini ve sorumluları takip edin.",
                            actionLabel = "Görev Ekle",
                            onAction = onOpenAddDialog
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                onEdit = { editingTask = task },
                                onDelete = { pendingDelete = task },
                                onAdvanceStatus = {
                                    val next = when (task.statusEnum()) {
                                        TaskStatus.TODO -> TaskStatus.IN_PROGRESS
                                        TaskStatus.IN_PROGRESS -> TaskStatus.DONE
                                        TaskStatus.BLOCKED -> TaskStatus.IN_PROGRESS
                                        TaskStatus.DONE -> TaskStatus.IN_PROGRESS
                                    }
                                    onQuickStatusChange(task, next)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingTask != null) {
        TaskFormDialog(
            initial = editingTask,
            onSave = { title, desc, phase, assignee, priority, status, progress, due ->
                onSaveTask(editingTask?.id, title, desc, phase, assignee, priority, status, progress, due)
                editingTask = null
                onDismissAddDialog()
            },
            onDismiss = {
                editingTask = null
                onDismissAddDialog()
            }
        )
    }

    pendingDelete?.let { task ->
        ConfirmDeleteDialog(
            title = "Görevi Sil",
            message = "\"${task.title}\" görevini silmek istediğinize emin misiniz?",
            onConfirm = {
                onDeleteTask(task.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun BoxError(msg: String) {
    Column(modifier = Modifier.padding(16.dp)) {
        ErrorStateCard(message = msg)
    }
}

@Composable
private fun TaskCard(
    task: SiteTask,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAdvanceStatus: () -> Unit
) {
    val st = task.statusEnum()
    val pr = task.priorityEnum()
    val (stBg, stFg) = taskStatusColors(st)
    val (prBg, prFg) = taskPriorityColors(pr)
    val isDone = st == TaskStatus.DONE

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(st.label, stBg, stFg)
                    StatusBadge(pr.label, prBg, prFg)
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Görevi düzenle", tint = SlateGray600, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Görevi sil", tint = CrimsonError700, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isDone) SlateGray600 else SlateNavy900,
                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                fontWeight = FontWeight.Bold
            )

            if (task.description.isNotBlank()) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateGray600,
                    maxLines = 2
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (task.phase.isNotBlank()) {
                    Text(task.phase, style = MaterialTheme.typography.labelMedium, color = SafetyOrange700)
                }
                if (task.assigneeName.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = SlateGray600, modifier = Modifier.size(14.dp))
                        Text(task.assigneeName, style = MaterialTheme.typography.bodySmall, color = SlateGray600)
                    }
                }
                if (task.dueDateText.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = SlateGray600, modifier = Modifier.size(13.dp))
                        Text(task.dueDateText, style = MaterialTheme.typography.bodySmall, color = SlateGray600)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { (task.progress.toFloat() / 100f).coerceIn(0f, 1f) },
                    color = if (isDone) EmeraldSuccess700 else SafetyOrange700,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = "%${task.progress}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = SlateNavy900
                )
            }

            OutlinedButton(
                onClick = onAdvanceStatus,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (isDone) SlateBorder else EmeraldSuccess700),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (isDone) SlateGray600 else EmeraldSuccess700,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (st) {
                        TaskStatus.TODO -> "Başlat (Devam Ediyor)"
                        TaskStatus.IN_PROGRESS -> "Tamamlandı İşaretle"
                        TaskStatus.BLOCKED -> "Tekrar Başlat"
                        TaskStatus.DONE -> "Yeniden Aç"
                    },
                    color = if (isDone) SlateGray600 else EmeraldSuccess700
                )
            }
        }
    }
}

@Composable
private fun TaskFormDialog(
    initial: SiteTask?,
    onSave: (String, String, String, String, TaskPriority, TaskStatus, Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var phase by remember { mutableStateOf(initial?.phase ?: "Kaba İnşaat") }
    var assignee by remember { mutableStateOf(initial?.assigneeName.orEmpty()) }
    var dueDate by remember { mutableStateOf(initial?.dueDateText.orEmpty()) }
    var priority by remember { mutableStateOf(initial?.priorityEnum() ?: TaskPriority.MEDIUM) }
    var status by remember { mutableStateOf(initial?.statusEnum() ?: TaskStatus.TODO) }
    var progress by remember { mutableFloatStateOf(initial?.progress?.toFloat() ?: 0f) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Yeni Görev Ekle" else "Görevi Düzenle", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Görev Başlığı *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )
                OutlinedTextField(
                    value = phase,
                    onValueChange = { phase = it },
                    label = { Text("Aşama (ör. Kaba, İnce, Mekanik)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = assignee,
                    onValueChange = { assignee = it },
                    label = { Text("Sorumlu Kişi / Ekip") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it.take(20) },
                    label = { Text("Hedef Tarih (ör. 2026-12-30)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Açıklama") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Öncelik", style = MaterialTheme.typography.labelLarge, color = SlateGray600)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) }
                        )
                    }
                }
                Text("Durum", style = MaterialTheme.typography.labelLarge, color = SlateGray600)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskStatus.entries.forEach { s ->
                        FilterChip(
                            selected = status == s,
                            onClick = {
                                status = s
                                if (s == TaskStatus.DONE) progress = 100f
                            },
                            label = { Text(s.label) }
                        )
                    }
                }
                Text("İlerleme: %${progress.roundToInt()}", style = MaterialTheme.typography.labelLarge, color = SlateNavy900)
                Slider(
                    value = progress,
                    onValueChange = { progress = it },
                    valueRange = 0f..100f
                )
                if (error != null) {
                    Text(error.orEmpty(), color = CrimsonError700, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length < 2) {
                        error = "Görev başlığı en az 2 karakter olmalıdır."
                        return@Button
                    }
                    onSave(title, description, phase, assignee, priority, status, progress.roundToInt(), dueDate)
                },
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange700),
                modifier = Modifier.height(48.dp).testTag("save_task_button")
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Vazgeç")
            }
        }
    )
}
