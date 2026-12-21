package com.example.ai

import com.example.data.model.AttendanceRecord
import com.example.data.model.AttendanceStatus
import com.example.data.model.DailyLog
import com.example.data.model.ExpenseRecord
import com.example.data.model.IssueStatus
import com.example.data.model.MaterialItem
import com.example.data.model.SafetyIssue
import com.example.data.model.Site
import com.example.data.model.SiteTask
import com.example.data.model.TaskStatus
import com.example.data.model.Worker
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatQuantity

object SiteContextBuilder {
    fun buildSummary(
        site: Site?,
        tasks: List<SiteTask>,
        logs: List<DailyLog>,
        issues: List<SafetyIssue>,
        workers: List<Worker>,
        attendance: List<AttendanceRecord>,
        materials: List<MaterialItem>,
        expenses: List<ExpenseRecord>,
        todayDateKey: String
    ): String {
        if (site == null) return "Aktif şantiye seçili değil."

        val doneTasks = tasks.count { it.status == TaskStatus.DONE.name }
        val blockedTasks = tasks.filter { it.status == TaskStatus.BLOCKED.name }
        val openTasks = tasks.filter { it.status != TaskStatus.DONE.name }
        val openIssues = issues.filter { it.status != IssueStatus.RESOLVED.name }
        val lowStock = materials.filter { it.isLowStock }
        val activeWorkers = workers.filter { it.active }
        val todayPresent = attendance.filter {
            it.dateKey == todayDateKey &&
                (it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.HALF_DAY.name)
        }
        val totalSpent = expenses.sumOf { it.amount }
        val remaining = site.totalBudget - totalSpent
        val avgProgress = if (tasks.isEmpty()) site.progressPercent.toInt()
        else tasks.map { it.progress.toInt() }.average().toInt()

        val expenseByCategory = expenses.groupBy { it.categoryEnum().label }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.joinToString(", ") { "${it.key}: ${formatCurrency(it.value)}" }
            .ifBlank { "Gider kaydı yok" }

        return buildString {
            appendLine("=== AKTİF ŞANTİYE VERİSİ ===")
            appendLine("Adı: ${site.name}")
            if (site.location.isNotBlank()) appendLine("Konum: ${site.location}")
            if (site.clientName.isNotBlank()) appendLine("İşveren: ${site.clientName}")
            appendLine("Durum: ${site.statusEnum().label} | Genel İlerleme: %$avgProgress")
            appendLine("Bütçe: ${formatCurrency(site.totalBudget)} | Harcanan: ${formatCurrency(totalSpent)} | Kalan: ${formatCurrency(remaining)}")
            appendLine("Kategori Harcamaları: $expenseByCategory")
            appendLine("Görevler: Toplam ${tasks.size}, Tamamlanan $doneTasks, Engellenen ${blockedTasks.size}")
            if (blockedTasks.isNotEmpty()) {
                appendLine("Engellenen Görevler: " + blockedTasks.take(8).joinToString("; ") { "${it.title} (${it.assigneeName})" })
            }
            if (openTasks.isNotEmpty()) {
                appendLine("Açık Görev Örnekleri: " + openTasks.take(10).joinToString("; ") {
                    "${it.title} [${it.priorityEnum().label}, %${it.progress}, ${it.dueDateText}]"
                })
            }
            appendLine("İSG ve Eksik Kayıtları: Açık ${openIssues.size}")
            if (openIssues.isNotEmpty()) {
                appendLine("Açık Riskler: " + openIssues.take(10).joinToString("; ") {
                    "${it.title} (${it.zone}, ${it.severityEnum().label})"
                })
            }
            appendLine("Ekip: Aktif ${activeWorkers.size} personel | Bugün ($todayDateKey) mevcut: ${todayPresent.size}")
            appendLine("Malzemeler: Toplam ${materials.size} kalem | Kritik stok: ${lowStock.size}")
            if (lowStock.isNotEmpty()) {
                appendLine("Kritik Stoklar: " + lowStock.take(12).joinToString("; ") {
                    "${it.name}: ${formatQuantity(it.quantity)}/${formatQuantity(it.minThreshold)} ${it.unit}"
                })
            }
            val lastLog = logs.firstOrNull()
            if (lastLog != null) {
                appendLine("Son Günlük Rapor (${lastLog.dateKey}): ${lastLog.weatherEnum().label}, ${lastLog.workerCount} kişi - ${lastLog.summary}")
            }
            appendLine("Bugünün Tarihi: $todayDateKey")
        }
    }
}
