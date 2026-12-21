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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.MaterialItem
import com.example.data.model.UiState
import com.example.data.model.Worker
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatQuantity
import com.example.ui.theme.AmberWarning100
import com.example.ui.theme.AmberWarning700
import com.example.ui.theme.CrimsonError100
import com.example.ui.theme.CrimsonError700
import com.example.ui.theme.EmeraldSuccess100
import com.example.ui.theme.EmeraldSuccess700
import com.example.ui.theme.SafetyOrange700
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateDivider
import com.example.ui.theme.SlateGray600
import com.example.ui.theme.SlateNavy900

@Composable
fun ResourcesScreen(
    materialsState: UiState<List<MaterialItem>>,
    workersState: UiState<List<Worker>>,
    attendanceState: UiState<List<AttendanceRecord>>,
    selectedDateKey: String,
    hasSite: Boolean,
    activeSubTab: Int,
    onSubTabChange: (Int) -> Unit,
    showAddDialog: Boolean,
    onDismissAddDialog: () -> Unit,
    onOpenAddDialog: () -> Unit,
    onSaveMaterial: (editingId: String?, name: String, category: String, unit: String, qty: Double, min: Double, cost: Double, note: String) -> Unit,
    onAdjustStock: (MaterialItem, Double) -> Unit,
    onDeleteMaterial: (String) -> Unit,
    onSaveWorker: (editingId: String?, name: String, role: String, trade: String, rate: Double, phone: String, active: Boolean) -> Unit,
    onDeleteWorker: (String) -> Unit,
    onMarkAttendance: (Worker, AttendanceStatus) -> Unit
) {
    var editingMaterial by remember { mutableStateOf<MaterialItem?>(null) }
    var pendingDeleteMaterial by remember { mutableStateOf<MaterialItem?>(null) }
    var editingWorker by remember { mutableStateOf<Worker?>(null) }
    var pendingDeleteWorker by remember { mutableStateOf<Worker?>(null) }

    if (!hasSite) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
            EmptyStateCard(
                icon = Icons.Default.Inventory2,
                title = "Önce Bir Şantiye Seçin",
                description = "Malzeme stok ve ekip puantaj yönetimi için aktif bir şantiye seçin."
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
            listOf("Malzeme & Stok", "Ekip & Puantaj").forEachIndexed { index, label ->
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

        if (activeSubTab == 0) {
            when (materialsState) {
                UiState.Loading -> LoadingStateBox("Stok listesi yükleniyor...")
                is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(materialsState.message) }
                is UiState.Success -> {
                    if (materialsState.data.isEmpty()) {
                        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                            EmptyStateCard(
                                icon = Icons.Default.Inventory2,
                                title = "Stok Listesi Boş",
                                description = "Çimento, demir, tuğla ve diğer malzemeleri kritik stok eşiğiyle ekleyin.",
                                actionLabel = "Malzeme Ekle",
                                onAction = onOpenAddDialog
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(materialsState.data, key = { it.id }) { mat ->
                                MaterialCard(
                                    item = mat,
                                    onAdd = { onAdjustStock(mat, 10.0) },
                                    onRemove = { onAdjustStock(mat, -10.0) },
                                    onEdit = { editingMaterial = mat },
                                    onDelete = { pendingDeleteMaterial = mat }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            when (workersState) {
                UiState.Loading -> LoadingStateBox("Ekip listesi yükleniyor...")
                is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(workersState.message) }
                is UiState.Success -> {
                    val todayRecords = remember(attendanceState, selectedDateKey) {
                        ((attendanceState as? UiState.Success)?.data.orEmpty())
                            .filter { it.dateKey == selectedDateKey }
                            .associateBy { it.workerId }
                    }
                    val dailyWageSum = todayRecords.values.sumOf { it.dailyWage }
                    val presentCount = todayRecords.values.count {
                        it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.HALF_DAY.name
                    }

                    if (workersState.data.isEmpty()) {
                        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                            EmptyStateCard(
                                icon = Icons.Default.Groups,
                                title = "Ekip Listesi Boş",
                                description = "Usta ve işçileri ekleyerek günlük puantaj ve yevmiye hesabını takip edin.",
                                actionLabel = "Personel Ekle",
                                onAction = onOpenAddDialog
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Surface(
                                    color = SlateNavy900,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Puantaj · $selectedDateKey", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primaryContainer)
                                            Text(
                                                text = "$presentCount / ${workersState.data.count { it.active }} Mevcut",
                                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("Günlük Yevmiye", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primaryContainer)
                                            Text(
                                                text = formatCurrency(dailyWageSum),
                                                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                            }
                            items(workersState.data, key = { it.id }) { worker ->
                                val record = todayRecords[worker.id]
                                WorkerAttendanceCard(
                                    worker = worker,
                                    currentStatus = record?.statusEnum(),
                                    onMark = { status -> onMarkAttendance(worker, status) },
                                    onEdit = { editingWorker = worker },
                                    onDelete = { pendingDeleteWorker = worker }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if ((showAddDialog && activeSubTab == 0) || editingMaterial != null) {
        MaterialFormDialog(
            initial = editingMaterial,
            onSave = { name, cat, unit, qty, min, cost, note ->
                onSaveMaterial(editingMaterial?.id, name, cat, unit, qty, min, cost, note)
                editingMaterial = null
                onDismissAddDialog()
            },
            onDismiss = {
                editingMaterial = null
                onDismissAddDialog()
            }
        )
    }

    if ((showAddDialog && activeSubTab == 1) || editingWorker != null) {
        WorkerFormDialog(
            initial = editingWorker,
            onSave = { name, role, trade, rate, phone, active ->
                onSaveWorker(editingWorker?.id, name, role, trade, rate, phone, active)
                editingWorker = null
                onDismissAddDialog()
            },
            onDismiss = {
                editingWorker = null
                onDismissAddDialog()
            }
        )
    }

    pendingDeleteMaterial?.let { m ->
        ConfirmDeleteDialog(
            title = "Malzemeyi Sil",
            message = "\"${m.name}\" kaydını silmek istediğinize emin misiniz?",
            onConfirm = { onDeleteMaterial(m.id); pendingDeleteMaterial = null },
            onDismiss = { pendingDeleteMaterial = null }
        )
    }

    pendingDeleteWorker?.let { w ->
        ConfirmDeleteDialog(
            title = "Personeli Sil",
            message = "\"${w.fullName}\" kaydını silmek istediğinize emin misiniz?",
            onConfirm = { onDeleteWorker(w.id); pendingDeleteWorker = null },
            onDismiss = { pendingDeleteWorker = null }
        )
    }
}

@Composable
private fun MaterialCard(
    item: MaterialItem,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (item.isLowStock) AmberWarning700 else SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (item.isLowStock) {
                        StatusBadge("Kritik Stok", AmberWarning100, AmberWarning700)
                    } else {
                        StatusBadge(item.category.ifBlank { "Genel" }, SlateDivider, SlateNavy900)
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Malzemeyi düzenle", tint = SlateGray600, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Malzemeyi sil", tint = CrimsonError700, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Eşik: ${formatQuantity(item.minThreshold)} ${item.unit}" +
                            if (item.unitCost > 0) " · Birim: ${formatCurrency(item.unitCost)}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateGray600
                    )
                }
                Text(
                    text = "${formatQuantity(item.quantity)} ${item.unit}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    color = if (item.isLowStock) AmberWarning700 else SlateNavy900
                )
            }
            if (item.lastMovementNote.isNotBlank()) {
                Text(item.lastMovementNote, style = MaterialTheme.typography.bodySmall, color = SlateGray600)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRemove,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("-10 ${item.unit}", maxLines = 1)
                }
                Button(
                    onClick = onAdd,
                    colors = ButtonDefaults.buttonColors(containerColor = SlateNavy900),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+10 ${item.unit}", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun WorkerAttendanceCard(
    worker: Worker,
    currentStatus: AttendanceStatus?,
    onMark: (AttendanceStatus) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(worker.fullName, style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
                        if (!worker.active) StatusBadge("Pasif", SlateDivider, SlateGray600)
                    }
                    Text(
                        text = listOf(worker.trade, worker.role, if (worker.dailyRate > 0) "${formatCurrency(worker.dailyRate)}/gün" else "")
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateGray600
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Personeli düzenle", tint = SlateGray600, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Personeli sil", tint = CrimsonError700, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AttendanceStatus.entries.forEach { st ->
                    val selected = currentStatus == st
                    val selectedColor = when (st) {
                        AttendanceStatus.PRESENT -> EmeraldSuccess100
                        AttendanceStatus.HALF_DAY -> AmberWarning100
                        AttendanceStatus.ABSENT -> CrimsonError100
                        AttendanceStatus.LEAVE -> SlateDivider
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { onMark(st) },
                        label = { Text(st.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = selectedColor
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun MaterialFormDialog(
    initial: MaterialItem?,
    onSave: (String, String, String, Double, Double, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Kaba Malzeme") }
    var unit by remember { mutableStateOf(initial?.unit ?: "Torba") }
    var qtyText by remember { mutableStateOf(initial?.quantity?.let { formatQuantity(it) } ?: "") }
    var minText by remember { mutableStateOf(initial?.minThreshold?.let { formatQuantity(it) } ?: "20") }
    var costText by remember { mutableStateOf(initial?.unitCost?.takeIf { it > 0 }?.toLong()?.toString() ?: "") }
    var note by remember { mutableStateOf(initial?.lastMovementNote.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Malzeme Ekle" else "Malzemeyi Düzenle", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Malzeme Adı *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("material_name_input")
                )
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategori") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Birim (Torba, Ton, Adet)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                    label = { Text("Mevcut Miktar") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = minText,
                    onValueChange = { minText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                    label = { Text("Kritik Stok Eşiği") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                    label = { Text("Birim Fiyat (₺)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Not / Son Hareket") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error.orEmpty(), color = CrimsonError700, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length < 2) {
                        error = "Malzeme adı en az 2 karakter olmalıdır."
                        return@Button
                    }
                    onSave(
                        name, category, unit,
                        qtyText.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        minText.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        costText.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        note
                    )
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
private fun WorkerFormDialog(
    initial: Worker?,
    onSave: (String, String, String, Double, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.fullName.orEmpty()) }
    var trade by remember { mutableStateOf(initial?.trade ?: "Kalıpçı") }
    var role by remember { mutableStateOf(initial?.role ?: "Usta") }
    var rateText by remember { mutableStateOf(initial?.dailyRate?.takeIf { it > 0 }?.toLong()?.toString() ?: "") }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Personel Ekle" else "Personeli Düzenle", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Ad Soyad *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("worker_name_input")
                )
                OutlinedTextField(value = trade, onValueChange = { trade = it }, label = { Text("Branş (Kalıpçı, Demirci vb.)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Görev (Usta, Kalfa, Formen)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                    label = { Text("Günlük Yevmiye (₺)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(30) },
                    label = { Text("Telefon (İsteğe Bağlı)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                if (initial != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Aktif Personel", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
                if (error != null) Text(error.orEmpty(), color = CrimsonError700, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length < 2) {
                        error = "Ad soyad en az 2 karakter olmalıdır."
                        return@Button
                    }
                    onSave(name, role, trade, rateText.replace(',', '.').toDoubleOrNull() ?: 0.0, phone, active)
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
