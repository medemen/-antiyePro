package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseRecord
import com.example.data.model.Site
import com.example.data.model.UiState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatCurrency
import com.example.ui.theme.AmberWarning700
import com.example.ui.theme.CrimsonError100
import com.example.ui.theme.CrimsonError700
import com.example.ui.theme.EmeraldSuccess700
import com.example.ui.theme.InfoBlue700
import com.example.ui.theme.SafetyOrange100
import com.example.ui.theme.SafetyOrange700
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateDivider
import com.example.ui.theme.SlateGray600
import com.example.ui.theme.SlateNavy900
import com.example.ui.viewmodel.SantiyeViewModel

@Composable
fun BudgetScreen(
    site: Site?,
    expensesState: UiState<List<ExpenseRecord>>,
    showAddDialog: Boolean,
    onDismissAddDialog: () -> Unit,
    onOpenAddDialog: () -> Unit,
    onSaveExpense: (editingId: String?, title: String, category: ExpenseCategory, amount: Double, dateKey: String, vendor: String, note: String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onOpenAiBudgetRisk: () -> Unit = {}
) {
    var categoryFilter by remember { mutableStateOf<ExpenseCategory?>(null) }
    var editingExpense by remember { mutableStateOf<ExpenseRecord?>(null) }
    var pendingDelete by remember { mutableStateOf<ExpenseRecord?>(null) }

    if (site == null) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
            EmptyStateCard(
                icon = Icons.Default.AccountBalanceWallet,
                title = "Önce Bir Şantiye Seçin",
                description = "Bütçe ve gider takibi için aktif bir şantiye seçin."
            )
        }
        return
    }

    when (expensesState) {
        UiState.Loading -> LoadingStateBox("Bütçe verileri yükleniyor...")
        is UiState.Error -> Column(Modifier.padding(16.dp)) { ErrorStateCard(expensesState.message) }
        is UiState.Success -> {
            val allExpenses = expensesState.data
            val totalSpent = remember(allExpenses) { allExpenses.sumOf { it.amount } }
            val remaining = site.totalBudget - totalSpent
            val isOver = site.totalBudget > 0 && remaining < 0
            val ratio = if (site.totalBudget > 0) (totalSpent / site.totalBudget).toFloat().coerceIn(0f, 1f) else 0f

            val byCategory = remember(allExpenses) {
                ExpenseCategory.entries.map { cat ->
                    cat to allExpenses.filter { it.category == cat.name }.sumOf { it.amount }
                }.filter { it.second > 0.0 }
                    .sortedByDescending { it.second }
            }

            val filtered = remember(allExpenses, categoryFilter) {
                if (categoryFilter == null) allExpenses
                else allExpenses.filter { it.category == categoryFilter!!.name }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        color = SlateNavy900,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Toplam Harcama", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.8f))
                                if (isOver) StatusBadge("Bütçe Aşıldı", CrimsonError100, CrimsonError700)
                            }
                            Text(
                                text = formatCurrency(totalSpent),
                                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                                color = Color.White
                            )
                            if (site.totalBudget > 0) {
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = if (isOver) Color(0xFFF87171) else Color(0xFFFB923C),
                                    trackColor = Color.White.copy(alpha = 0.25f),
                                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = "Bütçe: ${formatCurrency(site.totalBudget)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = if (isOver) "Aşım: ${formatCurrency(-remaining)}" else "Kalan: ${formatCurrency(remaining)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (isOver) Color(0xFFFCA5A5) else Color(0xFF86EFAC),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        onClick = onOpenAiBudgetRisk,
                        color = SafetyOrange100,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SafetyOrange700.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("budget_ai_risk_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Bütçe ve Stok Yorumu",
                                tint = SafetyOrange700,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "AI Bütçe & Stok Yorumu",
                                style = MaterialTheme.typography.labelLarge,
                                color = SlateNavy900,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Analiz Et",
                                style = MaterialTheme.typography.labelLarge,
                                color = SafetyOrange700,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (byCategory.isNotEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Kategori Dağılımı", style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
                                byCategory.forEach { (cat, sum) ->
                                    val share = if (totalSpent > 0) (sum / totalSpent).toFloat() else 0f
                                    val barColor = categoryColor(cat)
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(cat.label, style = MaterialTheme.typography.labelLarge, color = SlateNavy900)
                                            Text(
                                                "${formatCurrency(sum)} (%${(share * 100).toInt()})",
                                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                                color = SlateGray600
                                            )
                                        }
                                        Canvas(modifier = Modifier.fillMaxWidth().height(8.dp)) {
                                            drawRoundRect(
                                                color = SlateDivider,
                                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                            )
                                            drawRoundRect(
                                                color = barColor,
                                                size = Size(size.width * share.coerceIn(0f, 1f), size.height),
                                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(title = "Gider Hareketleri")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(selected = categoryFilter == null, onClick = { categoryFilter = null }, label = { Text("Tümü") })
                        ExpenseCategory.entries.forEach { c ->
                            FilterChip(
                                selected = categoryFilter == c,
                                onClick = { categoryFilter = if (categoryFilter == c) null else c },
                                label = { Text(c.label) }
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.AccountBalanceWallet,
                            title = "Gider Kaydı Yok",
                            description = "Malzeme, işçilik, ekipman ve taşeron harcamalarını ekleyerek bütçenizi kontrol altında tutun.",
                            actionLabel = "Gider Ekle",
                            onAction = onOpenAddDialog
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { exp ->
                        ExpenseCard(
                            record = exp,
                            onEdit = { editingExpense = exp },
                            onDelete = { pendingDelete = exp }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog || editingExpense != null) {
        ExpenseFormDialog(
            initial = editingExpense,
            onSave = { title, cat, amount, dateKey, vendor, note ->
                onSaveExpense(editingExpense?.id, title, cat, amount, dateKey, vendor, note)
                editingExpense = null
                onDismissAddDialog()
            },
            onDismiss = {
                editingExpense = null
                onDismissAddDialog()
            }
        )
    }

    pendingDelete?.let { exp ->
        ConfirmDeleteDialog(
            title = "Gideri Sil",
            message = "\"${exp.title}\" (${formatCurrency(exp.amount)}) gider kaydını silmek istediğinize emin misiniz?",
            onConfirm = { onDeleteExpense(exp.id); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}

private fun categoryColor(cat: ExpenseCategory): Color = when (cat) {
    ExpenseCategory.MATERIAL -> SafetyOrange700
    ExpenseCategory.LABOR -> EmeraldSuccess700
    ExpenseCategory.EQUIPMENT -> InfoBlue700
    ExpenseCategory.SUBCONTRACTOR -> AmberWarning700
    ExpenseCategory.OTHER -> SlateNavy900
}

@Composable
private fun ExpenseCard(record: ExpenseRecord, onEdit: () -> Unit, onDelete: () -> Unit) {
    val cat = record.categoryEnum()
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(cat.label, SlateDivider, categoryColor(cat))
                    Text(record.dateKey, style = MaterialTheme.typography.bodySmall, color = SlateGray600)
                }
                Text(record.title, style = MaterialTheme.typography.titleMedium, color = SlateNavy900, fontWeight = FontWeight.Bold)
                if (record.vendor.isNotBlank() || record.note.isNotBlank()) {
                    Text(
                        listOf(record.vendor, record.note).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateGray600,
                        maxLines = 1
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatCurrency(record.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = SlateNavy900,
                    fontWeight = FontWeight.Bold
                )
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Gideri düzenle", tint = SlateGray600, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Gideri sil", tint = CrimsonError700, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseFormDialog(
    initial: ExpenseRecord?,
    onSave: (String, ExpenseCategory, Double, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember { mutableStateOf(initial?.categoryEnum() ?: ExpenseCategory.MATERIAL) }
    var amountText by remember { mutableStateOf(initial?.amount?.takeIf { it > 0 }?.toLong()?.toString() ?: "") }
    var dateKey by remember { mutableStateOf(initial?.dateKey ?: SantiyeViewModel.todayKey()) }
    var vendor by remember { mutableStateOf(initial?.vendor.orEmpty()) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Gider Kaydı Ekle" else "Gideri Düzenle", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = null },
                    label = { Text("Gider Başlığı *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("expense_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }; error = null },
                    label = { Text("Tutar (₺) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
                )
                OutlinedTextField(value = dateKey, onValueChange = { dateKey = it.take(10) }, label = { Text("Tarih (YYYY-AA-GG)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = vendor, onValueChange = { vendor = it }, label = { Text("Tedarikçi / Firma") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Not / Fatura No") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Kategori", style = MaterialTheme.typography.labelLarge, color = SlateGray600)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExpenseCategory.entries.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
                    }
                }
                if (error != null) Text(error.orEmpty(), color = CrimsonError700, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
                    if (title.trim().length < 2) {
                        error = "Başlık en az 2 karakter olmalıdır."
                        return@Button
                    }
                    if (amount <= 0.0) {
                        error = "Tutar sıfırdan büyük olmalıdır."
                        return@Button
                    }
                    if (!dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) {
                        error = "Tarih YYYY-AA-GG formatında olmalıdır."
                        return@Button
                    }
                    onSave(title, category, amount, dateKey, vendor, note)
                },
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange700),
                modifier = Modifier.height(48.dp).testTag("save_expense_button")
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Vazgeç") }
        }
    )
}
