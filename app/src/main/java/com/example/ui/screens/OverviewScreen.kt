package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Site
import com.example.data.model.SiteOverviewMetrics
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatCurrency
import com.example.ui.components.siteStatusColors
import com.example.ui.theme.AmberWarning100
import com.example.ui.theme.AmberWarning700
import com.example.ui.theme.CrimsonError100
import com.example.ui.theme.CrimsonError700
import com.example.ui.theme.EmeraldSuccess100
import com.example.ui.theme.EmeraldSuccess700
import com.example.ui.theme.InfoBlue100
import com.example.ui.theme.InfoBlue700
import com.example.ui.theme.SafetyOrange100
import com.example.ui.theme.SafetyOrange600
import com.example.ui.theme.SafetyOrange700
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateGray600
import com.example.ui.theme.SlateNavy900
import com.example.ui.theme.SlateNavy950

@Composable
fun OverviewScreen(
    site: Site?,
    metrics: SiteOverviewMetrics,
    onCreateSite: () -> Unit,
    onJoinSite: () -> Unit,
    onNavigateToTasks: () -> Unit,
    onNavigateToField: () -> Unit,
    onNavigateToResources: () -> Unit,
    onNavigateToBudget: () -> Unit,
    onOpenTeam: () -> Unit,
    onOpenAiRisk: () -> Unit = {}
) {
    if (site == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyStateCard(
                icon = Icons.Default.Construction,
                title = "Henüz Şantiye Yok",
                description = "İlk şantiyenizi oluşturarak görev, günlük rapor, ekip, İSG, stok ve bütçe takibine başlayın ya da davet koduyla bir projeye katılın.",
                actionLabel = "Yeni Şantiye Oluştur",
                onAction = onCreateSite
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onJoinSite,
                border = BorderStroke(1.dp, SlateNavy900),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_join_site_button")
            ) {
                Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Davet Kodu ile Ekibe Katıl")
            }
        }
        return
    }

    val (statusBg, statusFg) = siteStatusColors(site.statusEnum())
    val budgetUsedRatio = if (site.totalBudget > 0.0) {
        (metrics.totalSpent / site.totalBudget).toFloat().coerceIn(0f, 1f)
    } else 0f
    val isOverBudget = site.totalBudget > 0.0 && metrics.totalSpent > site.totalBudget
    val effectiveProgress = if (metrics.totalTasks > 0) metrics.computedProgress else site.progressPercent.toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Site Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_site_hero),
                    contentDescription = "Aktif şantiye görünümü",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.2f),
                                    SlateNavy950.copy(alpha = 0.9f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(site.statusEnum().label, statusBg, statusFg)
                        Surface(
                            onClick = onOpenTeam,
                            color = Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Groups, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${site.memberUids.size} üye · ${site.inviteCode}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    Text(
                        text = site.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 1
                    )
                    if (site.location.isNotBlank() || site.clientName.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = SafetyOrange600, modifier = Modifier.size(15.dp))
                            Text(
                                text = listOf(site.location, site.clientName)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { effectiveProgress / 100f },
                            color = SafetyOrange600,
                            trackColor = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = "%$effectiveProgress",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Priority Alert Strip (when actionable issues exist)
        if (metrics.criticalSafetyIssues > 0 || metrics.blockedTasks > 0 || metrics.lowStockCount > 0) {
            item {
                Surface(
                    color = CrimsonError100,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CrimsonError700.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "Dikkat gerektiren durum",
                            tint = CrimsonError700,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dikkat Gerektiren Kayıtlar",
                                style = MaterialTheme.typography.titleSmall,
                                color = CrimsonError700,
                                fontWeight = FontWeight.Bold
                            )
                            val notes = buildList {
                                if (metrics.criticalSafetyIssues > 0) add("${metrics.criticalSafetyIssues} kritik İSG")
                                if (metrics.blockedTasks > 0) add("${metrics.blockedTasks} engellenen görev")
                                if (metrics.lowStockCount > 0) add("${metrics.lowStockCount} kritik stok")
                            }
                            Text(
                                text = notes.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateNavy900
                            )
                        }
                    }
                }
            }
        }

        // AI Risk Analysis Shortcut
        item {
            Surface(
                onClick = onOpenAiRisk,
                color = SlateNavy900,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("overview_ai_risk_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(SafetyOrange700, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Risk Analizi",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Risk Analizi",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Bütçe, kritik stok, geciken görev ve İSG özeti al",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Text(
                        text = "Başlat",
                        style = MaterialTheme.typography.labelLarge,
                        color = SafetyOrange600,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Modül Özeti")
        }

        // 2x2 KPI Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    title = "Görevler",
                    value = "${metrics.doneTasks}/${metrics.totalTasks}",
                    subtitle = if (metrics.blockedTasks > 0) "${metrics.blockedTasks} engellendi" else "İlerleme %$effectiveProgress",
                    icon = Icons.Default.AssignmentTurnedIn,
                    accentColor = InfoBlue700,
                    accentBackground = InfoBlue100,
                    onClick = onNavigateToTasks,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "İSG & Eksik",
                    value = "${metrics.openSafetyIssues}",
                    subtitle = if (metrics.criticalSafetyIssues > 0) "${metrics.criticalSafetyIssues} kritik açık" else "Açık bildirim",
                    icon = Icons.Default.HealthAndSafety,
                    accentColor = if (metrics.openSafetyIssues > 0) CrimsonError700 else EmeraldSuccess700,
                    accentBackground = if (metrics.openSafetyIssues > 0) CrimsonError100 else EmeraldSuccess100,
                    onClick = onNavigateToField,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    title = "Bugünkü Ekip",
                    value = "${metrics.todayPresentCount}/${metrics.activeWorkers}",
                    subtitle = "Aktif personel puantajı",
                    icon = Icons.Default.Groups,
                    accentColor = EmeraldSuccess700,
                    accentBackground = EmeraldSuccess100,
                    onClick = onNavigateToResources,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Kritik Stok",
                    value = "${metrics.lowStockCount}",
                    subtitle = "Eşik altı malzeme",
                    icon = Icons.Default.Inventory2,
                    accentColor = if (metrics.lowStockCount > 0) AmberWarning700 else SlateNavy900,
                    accentBackground = if (metrics.lowStockCount > 0) AmberWarning100 else MaterialTheme.colorScheme.surfaceVariant,
                    onClick = onNavigateToResources,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Budget Summary Card
        item {
            Surface(
                onClick = onNavigateToBudget,
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(SafetyOrange100, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = SafetyOrange700, modifier = Modifier.size(18.dp))
                            }
                            Text("Bütçe Durumu", style = MaterialTheme.typography.titleMedium, color = SlateNavy900)
                        }
                        if (isOverBudget) {
                            StatusBadge("Bütçe Aşıldı", CrimsonError100, CrimsonError700)
                        } else if (site.totalBudget > 0.0) {
                            StatusBadge("%${(budgetUsedRatio * 100).toInt()} Kullanıldı", SafetyOrange100, SafetyOrange700)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Harcanan", style = MaterialTheme.typography.bodySmall, color = SlateGray600)
                            Text(
                                text = formatCurrency(metrics.totalSpent),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (isOverBudget) CrimsonError700 else SlateNavy900
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Toplam Bütçe", style = MaterialTheme.typography.bodySmall, color = SlateGray600)
                            Text(
                                text = if (site.totalBudget > 0) formatCurrency(site.totalBudget) else "Tanımsız",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                color = SlateGray600
                            )
                        }
                    }
                    if (site.totalBudget > 0) {
                        LinearProgressIndicator(
                            progress = { budgetUsedRatio },
                            color = if (isOverBudget) CrimsonError700 else SafetyOrange700,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                        )
                    }
                }
            }
        }

        // Daily Log Banner
        item {
            Surface(
                onClick = onNavigateToField,
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, tint = SlateNavy900)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Günlük Saha Raporu", style = MaterialTheme.typography.titleMedium, color = SlateNavy900)
                        Text(
                            text = if (metrics.recentLogDate != null) "Son kayıt: ${metrics.recentLogDate}" else "Henüz günlük rapor girilmedi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateGray600
                        )
                    }
                    Text("Aç", style = MaterialTheme.typography.labelLarge, color = SafetyOrange700, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Quick Action Buttons
        item {
            SectionHeader(title = "Hızlı Erişim")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCreateSite,
                    colors = ButtonDefaults.buttonColors(containerColor = SlateNavy900),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Yeni Şantiye", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onJoinSite,
                    border = BorderStroke(1.dp, SlateNavy900),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Koda Katıl", maxLines = 1)
                }
            }
        }
    }
}
