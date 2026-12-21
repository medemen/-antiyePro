package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.IssueSeverity
import com.example.data.model.IssueStatus
import com.example.data.model.SiteStatus
import com.example.data.model.TaskPriority
import com.example.data.model.TaskStatus
import com.example.ui.theme.AmberWarning100
import com.example.ui.theme.AmberWarning700
import com.example.ui.theme.CrimsonError100
import com.example.ui.theme.CrimsonError700
import com.example.ui.theme.EmeraldSuccess100
import com.example.ui.theme.EmeraldSuccess700
import com.example.ui.theme.InfoBlue100
import com.example.ui.theme.InfoBlue700
import com.example.ui.theme.SafetyOrange100
import com.example.ui.theme.SafetyOrange700
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateDivider
import com.example.ui.theme.SlateGray600
import com.example.ui.theme.SlateNavy900
import java.text.NumberFormat
import java.util.Locale

private val trLocale = Locale("tr", "TR")

fun formatCurrency(amount: Double): String {
    val nf = NumberFormat.getCurrencyInstance(trLocale).apply {
        maximumFractionDigits = 0
    }
    return nf.format(amount)
}

fun formatQuantity(qty: Double): String =
    if (qty % 1.0 == 0.0) qty.toLong().toString()
    else String.format(trLocale, "%.1f", qty)

@Composable
fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

fun siteStatusColors(status: SiteStatus): Pair<Color, Color> = when (status) {
    SiteStatus.ACTIVE -> EmeraldSuccess100 to EmeraldSuccess700
    SiteStatus.PLANNING -> InfoBlue100 to InfoBlue700
    SiteStatus.PAUSED -> AmberWarning100 to AmberWarning700
    SiteStatus.COMPLETED -> SlateDivider to SlateNavy900
}

fun taskStatusColors(status: TaskStatus): Pair<Color, Color> = when (status) {
    TaskStatus.TODO -> SlateDivider to SlateGray600
    TaskStatus.IN_PROGRESS -> InfoBlue100 to InfoBlue700
    TaskStatus.BLOCKED -> CrimsonError100 to CrimsonError700
    TaskStatus.DONE -> EmeraldSuccess100 to EmeraldSuccess700
}

fun taskPriorityColors(priority: TaskPriority): Pair<Color, Color> = when (priority) {
    TaskPriority.LOW -> SlateDivider to SlateGray600
    TaskPriority.MEDIUM -> InfoBlue100 to InfoBlue700
    TaskPriority.HIGH -> AmberWarning100 to AmberWarning700
    TaskPriority.CRITICAL -> CrimsonError100 to CrimsonError700
}

fun issueSeverityColors(severity: IssueSeverity): Pair<Color, Color> = when (severity) {
    IssueSeverity.LOW -> SlateDivider to SlateGray600
    IssueSeverity.MEDIUM -> InfoBlue100 to InfoBlue700
    IssueSeverity.HIGH -> SafetyOrange100 to SafetyOrange700
    IssueSeverity.CRITICAL -> CrimsonError100 to CrimsonError700
}

fun issueStatusColors(status: IssueStatus): Pair<Color, Color> = when (status) {
    IssueStatus.OPEN -> CrimsonError100 to CrimsonError700
    IssueStatus.IN_PROGRESS -> AmberWarning100 to AmberWarning700
    IssueStatus.RESOLVED -> EmeraldSuccess100 to EmeraldSuccess700
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    accentBackground: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier,
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SlateBorder)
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
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = SlateGray600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(accentBackground, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                color = SlateNavy900,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = SlateGray600,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = SlateNavy900,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = SafetyOrange700,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun LoadingStateBox(message: String = "Bulut verileri yükleniyor...") {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(color = SlateNavy900, strokeWidth = 3.dp)
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateGray600
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(SafetyOrange100, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SafetyOrange700,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = SlateNavy900,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateGray600,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange700),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(text = actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CrimsonError100,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CrimsonError700.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = CrimsonError700
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CrimsonError700,
                    modifier = Modifier.weight(1f)
                )
            }
            if (onRetry != null) {
                OutlinedButton(
                    onClick = onRetry,
                    border = BorderStroke(1.dp, CrimsonError700),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError700),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tekrar Dene")
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonError700),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Sil")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Vazgeç")
            }
        }
    )
}
