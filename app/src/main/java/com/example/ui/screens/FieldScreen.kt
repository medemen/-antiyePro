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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyLog
import com.example.data.model.IssueCategory
import com.example.data.model.IssueSeverity
import com.example.data.model.IssueStatus
import com.example.data.model.SafetyIssue
import com.example.data.model.UiState
import com.example.data.model.WeatherType
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.StatusBadge
import com.example.ui.components.issueSeverityColors
import com.example.ui.components.issueStatusColors
import com.example.ui.theme.CrimsonError700
import com.example.ui.theme.EmeraldSuccess700
import com.example.ui.theme.InfoBlue100
import com.example.ui.theme.InfoBlue700
import com.example.ui.theme.SafetyOrange100
import com.example.ui.theme.SafetyOrange700
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateDivider
import com.example.ui.theme.SlateGray600
import com.example.ui.theme.SlateNavy900
import com.example.ui.viewmodel.SantiyeViewModel

@Composable
fun FieldScreen(
    dailyLogsState: UiState<List<DailyLog>>,
    safetyIssuesState: UiState<List<SafetyIssue>>,
    hasSite: Boolean,
    activeSubTab: Int,
    onSubTabChange: (Int) -> Unit,
    showAddDialog: Boolean,
    onDismissAddDialog: () -> Unit,
    onOpenAddDialog: () -> Unit,
    onSaveLog: (editingId: String?, dateKey: String, weather: WeatherType, workerCount: Int, summary: String, notes: String) -> Unit,
    onDeleteLog: (String) -> Unit,
    onSaveIssue: (editingId: String?, title: String, zone: String, category: IssueCategory, severity: IssueSeverity, status: IssueStatus, description: String) -> Unit,
    onUpdateIssueStatus: (String, IssueStatus) -> Unit,
    onDeleteIssue: (String) -> Unit,
    onOpenAiDailyLog: () -> Unit = {},
    onOpenAiPhotoSafety: () -> Unit = {}
) {
    var editingLog by remember { mutableStateOf<DailyLog?>(null) }
    var editingIssue by remember { mutableStateOf<SafetyIssue?>(null) }
    var pendingDeleteLog by remember { mutableStateOf<DailyLog?>(null) }
    var pendingDeleteIssue by remember { mutableStateOf<SafetyIssue?>(null) }

    if (!hasSite) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
            EmptyStateCard(
                icon = Icons.Default.Description,
                title = "Önce Bir Şantiye Seçin",
                description = "Günlük saha raporları ve İSG/eksik bildirimleri için aktif bir şantiye seçin."
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            listOf("Günlük Rapor", "İSG / Eksikler").forEachIndexed { index, label ->
                SegmentedButton(
                    selected = activeSubTab == index,
                    onClick = { onSubTabChange(index) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(label, maxLines = 1)
                }
            }
        }

        // Contextual AI Shortcut
        Surface(
            onClick = { if (activeSubTab == 0) onOpenAiDailyLog() else onOpenAiPhotoSafety() },
            color = SafetyOrange100,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, SafetyOrange700.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag(if (activeSubTab == 0) "field_ai_log_button" else "field_ai_photo_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (activeSubTab == 0) Icons.Default.AutoAwesome else Icons.Default.AddPhotoAlternate,
                    contentDescription = if (activeSubTab == 0) "AI Rapor Taslağı" else "Fotoğraftan İSG Analizi",
                    tint = SafetyOrange700,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (activeSubTab == 0) "AI Rapor Taslağı Oluştur" else "Fotoğraftan İSG Analizi",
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

        if (activeSubTab == 0) {
            when (dailyLogsState) {
                UiState.Loading -> LoadingStateBox("Raporlar yükleniyor...")
                is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(dailyLogsState.message) }
                is UiState.Success -> {
                    if (dailyLogsState.data.isEmpty()) {
                        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                            EmptyStateCard(
                                icon = Icons.Default.Description,
                                title = "Günlük Rapor Yok",
                                description = "Hava durumu, çalışan sayısı ve gün içi imalat özetini kaydedin.",
                                actionLabel = "Rapor Ekle",
                                onAction = onOpenAddDialog
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(dailyLogsState.data, key = { it.id }) { log ->
                                DailyLogCard(
                                    log = log,
                                    onEdit = { editingLog = log },
                                    onDelete = { pendingDeleteLog = log }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            when (safetyIssuesState) {
                UiState.Loading -> LoadingStateBox("İSG kayıtları yükleniyor...")
                is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(safetyIssuesState.message) }
                is UiState.Success -> {
                    if (safetyIssuesState.data.isEmpty()) {
                        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                            EmptyStateCard(
                                icon = Icons.Default.HealthAndSafety,
                                title = "Açık İSG / Eksik Yok",
                                description = "Saha risklerini ve teslim öncesi eksik (punch) maddelerini anlık bildirin.",
                                actionLabel = "Kayıt Aç",
                                onAction = onOpenAddDialog
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(safetyIssuesState.data, key = { it.id }) { issue ->
                                SafetyIssueCard(
                                    issue = issue,
                                    onEdit = { editingIssue = issue },
                                    onDelete = { pendingDeleteIssue = issue },
                                    onToggleResolve = {
                                        val next = if (issue.statusEnum() == IssueStatus.RESOLVED) {
                                            IssueStatus.OPEN
                                        } else {
                                            IssueStatus.RESOLVED
                                        }
                                        onUpdateIssueStatus(issue.id, next)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if ((showAddDialog && activeSubTab == 0) || editingLog != null) {
        DailyLogFormDialog(
            initial = editingLog,
            onSave = { dateKey, weather, count, summary, notes ->
                onSaveLog(editingLog?.id, dateKey, weather, count, summary, notes)
                editingLog = null
                onDismissAddDialog()
            },
            onDismiss = {
                editingLog = null
                onDismissAddDialog()
            }
        )
    }

    if ((showAddDialog && activeSubTab == 1) || editingIssue != null) {
        SafetyIssueFormDialog(
            initial = editingIssue,
            onSave = { title, zone, cat, sev, st, desc ->
                onSaveIssue(editingIssue?.id, title, zone, cat, sev, st, desc)
                editingIssue = null
                onDismissAddDialog()
            },
            onDismiss = {
                editingIssue = null
                onDismissAddDialog()
            }
        )
    }

    pendingDeleteLog?.let { log ->
        ConfirmDeleteDialog(
            title = "Raporu Sil",
            message = "${log.dateKey} tarihli günlük raporu silmek istediğinize emin misiniz?",
            onConfirm = { onDeleteLog(log.id); pendingDeleteLog = null },
            onDismiss = { pendingDeleteLog = null }
        )
    }

    pendingDeleteIssue?.let { issue ->
        ConfirmDeleteDialog(
            title = "Kaydı Sil",
            message = "\"${issue.title}\" kaydını silmek istediğinize emin misiniz?",
            onConfirm = { onDeleteIssue(issue.id); pendingDeleteIssue = null },
            onDismiss = { pendingDeleteIssue = null }
        )
    }
}

@Composable
private fun DailyLogCard(log: DailyLog, onEdit: () -> Unit, onDelete: () -> Unit) {
    val weather = log.weatherEnum()
    val weatherIcon = when (weather) {
        WeatherType.SUNNY -> Icons.Default.WbSunny
        WeatherType.CLOUDY -> Icons.Default.Cloud
        WeatherType.RAINY -> Icons.Default.Grain
        WeatherType.WINDY -> Icons.Default.Air
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusBadge(log.dateKey, SlateDivider, SlateNavy900)
                    Surface(color = InfoBlue100, shape = RoundedCornerShape(6.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(weatherIcon, contentDescription = null, tint = InfoBlue700, modifier = Modifier.size(14.dp))
                            Text(weather.label, style = MaterialTheme.typography.labelMedium, color = InfoBlue700)
                        }
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Raporu düzenle", tint = SlateGray600, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Raporu sil", tint = CrimsonError700, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Text(log.summary, style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
            if (log.notes.isNotBlank()) {
                Text(log.notes, style = MaterialTheme.typography.bodySmall, color = SlateGray600)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = SafetyOrange700, modifier = Modifier.size(15.dp))
                    Text("${log.workerCount} kişi", style = MaterialTheme.typography.labelLarge, color = SlateNavy900)
                }
                Text("Yazan: ${log.authorName}", style = MaterialTheme.typography.bodySmall, color = SlateGray600)
            }
        }
    }
}

@Composable
private fun SafetyIssueCard(
    issue: SafetyIssue,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleResolve: () -> Unit
) {
    val st = issue.statusEnum()
    val sev = issue.severityEnum()
    val (stBg, stFg) = issueStatusColors(st)
    val (sevBg, sevFg) = issueSeverityColors(sev)
    val resolved = st == IssueStatus.RESOLVED

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (sev == IssueSeverity.CRITICAL && !resolved) CrimsonError700 else SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(st.label, stBg, stFg)
                    StatusBadge("${sev.label} · ${issue.categoryEnum().label}", sevBg, sevFg)
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Kaydı düzenle", tint = SlateGray600, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Kaydı sil", tint = CrimsonError700, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Text(issue.title, style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
            if (issue.zone.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = SafetyOrange700, modifier = Modifier.size(15.dp))
                    Text(issue.zone, style = MaterialTheme.typography.bodySmall, color = SlateNavy900)
                }
            }
            if (issue.description.isNotBlank()) {
                Text(issue.description, style = MaterialTheme.typography.bodySmall, color = SlateGray600)
            }
            OutlinedButton(
                onClick = onToggleResolve,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (resolved) SlateBorder else EmeraldSuccess700),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (resolved) SlateGray600 else EmeraldSuccess700,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (resolved) "Tekrar Aç" else "Çözüldü Olarak İşaretle",
                    color = if (resolved) SlateGray600 else EmeraldSuccess700
                )
            }
        }
    }
}

@Composable
private fun DailyLogFormDialog(
    initial: DailyLog?,
    onSave: (String, WeatherType, Int, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var dateKey by remember { mutableStateOf(initial?.dateKey ?: SantiyeViewModel.todayKey()) }
    var weather by remember { mutableStateOf(initial?.weatherEnum() ?: WeatherType.SUNNY) }
    var workersText by remember { mutableStateOf(initial?.workerCount?.toString() ?: "") }
    var summary by remember { mutableStateOf(initial?.summary.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Günlük Saha Raporu" else "Raporu Düzenle", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10); error = null },
                    label = { Text("Tarih (YYYY-AA-GG)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = workersText,
                    onValueChange = { workersText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Sahadaki Kişi Sayısı") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it; error = null },
                    label = { Text("Günlük İmalat Özeti *") },
                    modifier = Modifier.fillMaxWidth().testTag("log_summary_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Detaylı Notlar / Engeller") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Hava Durumu", style = MaterialTheme.typography.labelLarge, color = SlateGray600)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WeatherType.entries.forEach { w ->
                        FilterChip(selected = weather == w, onClick = { weather = w }, label = { Text(w.label) })
                    }
                }
                if (error != null) Text(error.orEmpty(), color = CrimsonError700, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (!dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) {
                        error = "Tarih YYYY-AA-GG formatında olmalıdır."
                        return@Button
                    }
                    if (summary.trim().length < 2) {
                        error = "Özet en az 2 karakter olmalıdır."
                        return@Button
                    }
                    onSave(dateKey, weather, workersText.toIntOrNull() ?: 0, summary, notes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange700),
                modifier = Modifier.height(48.dp)
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Vazgeç") }
        }
    )
}

@Composable
private fun SafetyIssueFormDialog(
    initial: SafetyIssue?,
    onSave: (String, String, IssueCategory, IssueSeverity, IssueStatus, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var zone by remember { mutableStateOf(initial?.zone.orEmpty()) }
    var category by remember { mutableStateOf(initial?.categoryEnum() ?: IssueCategory.SAFETY) }
    var severity by remember { mutableStateOf(initial?.severityEnum() ?: IssueSeverity.HIGH) }
    var status by remember { mutableStateOf(initial?.statusEnum() ?: IssueStatus.OPEN) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "İSG / Eksik Kaydı" else "Kaydı Düzenle", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Başlık *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("issue_title_input")
                )
                OutlinedTextField(
                    value = zone,
                    onValueChange = { zone = it },
                    label = { Text("Bölge / Kat / Blok") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Açıklama / Önlem") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Kategori", style = MaterialTheme.typography.labelLarge, color = SlateGray600)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IssueCategory.entries.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
                    }
                }
                Text("Önem Derecesi", style = MaterialTheme.typography.labelLarge, color = SlateGray600)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IssueSeverity.entries.forEach { s ->
                        FilterChip(selected = severity == s, onClick = { severity = s }, label = { Text(s.label) })
                    }
                }
                if (initial != null) {
                    Text("Durum", style = MaterialTheme.typography.labelLarge, color = SlateGray600)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IssueStatus.entries.forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) })
                        }
                    }
                }
                if (error != null) Text(error.orEmpty(), color = CrimsonError700, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().length < 2) {
                        error = "Başlık en az 2 karakter olmalıdır."
                        return@Button
                    }
                    onSave(title, zone, category, severity, status, description)
                },
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange700),
                modifier = Modifier.height(48.dp)
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Vazgeç") }
        }
    )
}
