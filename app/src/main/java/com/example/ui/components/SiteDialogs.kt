package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Site
import com.example.data.model.SiteStatus
import com.example.ui.theme.CrimsonError700
import com.example.ui.theme.EmeraldSuccess700
import com.example.ui.theme.SafetyOrange100
import com.example.ui.theme.SafetyOrange700
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateGray600
import com.example.ui.theme.SlateNavy900

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteSwitcherSheet(
    sites: List<Site>,
    activeSiteId: String?,
    onSelectSite: (String) -> Unit,
    onCreateClick: () -> Unit,
    onJoinClick: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Şantiyelerim (${sites.size})",
                style = MaterialTheme.typography.headlineSmall,
                color = SlateNavy900
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sites.forEach { site ->
                    val isSelected = site.id == activeSiteId
                    val (bg, fg) = siteStatusColors(site.statusEnum())
                    Surface(
                        onClick = {
                            onSelectSite(site.id)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) SafetyOrange100.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) SafetyOrange700 else SlateBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = site.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SlateNavy900,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StatusBadge(site.statusEnum().label, bg, fg)
                                }
                                Text(
                                    text = listOf(site.location, "${site.memberUids.size} üye")
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateGray600
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Seçili şantiye",
                                    tint = SafetyOrange700
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onCreateClick()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SlateNavy900),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_create_site_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Yeni Şantiye", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onJoinClick()
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SlateNavy900),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_join_site_button")
                ) {
                    Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Koda Katıl", maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamAndSettingsSheet(
    site: Site?,
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    onEditSite: () -> Unit,
    onDeleteSite: () -> Unit,
    onSyncTeam: () -> Unit,
    onCopiedCode: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val isOwner = site != null && site.ownerId == currentUserId

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Ekip ve Hesap", style = MaterialTheme.typography.headlineSmall, color = SlateNavy900)

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(userDisplayName, style = MaterialTheme.typography.titleMedium, color = SlateNavy900)
                    if (!userEmail.isNullOrBlank()) {
                        Text(userEmail, style = MaterialTheme.typography.bodySmall, color = SlateGray600)
                    }
                }
            }

            if (site != null) {
                Surface(
                    color = SafetyOrange100.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SafetyOrange700.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Şantiye Davet Kodu",
                                style = MaterialTheme.typography.labelLarge,
                                color = SafetyOrange700
                            )
                            Text(
                                text = site.inviteCode,
                                style = MaterialTheme.typography.headlineMedium,
                                color = SlateNavy900,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ekip arkadaşlarınız bu kodla projeye katılabilir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateGray600
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(site.inviteCode))
                                onCopiedCode()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Davet kodunu kopyala",
                                tint = SafetyOrange700
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, tint = SlateNavy900, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Aktif Ekip Üyesi: ${site.memberUids.size} / 25",
                        style = MaterialTheme.typography.titleSmall,
                        color = SlateNavy900
                    )
                }

                if (isOwner) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onEditSite()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Düzenle")
                        }
                        OutlinedButton(
                            onClick = {
                                onSyncTeam()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp), tint = EmeraldSuccess700)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Senkronla", color = EmeraldSuccess700)
                        }
                    }
                    TextButton(
                        onClick = {
                            onDismiss()
                            onDeleteSite()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = CrimsonError700),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bu Şantiyeyi Sil")
                    }
                }
            }

            HorizontalDivider()
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                border = BorderStroke(1.dp, CrimsonError700),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError700),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Çıkış Yap")
            }
        }
    }
}

@Composable
fun SiteFormDialog(
    initialSite: Site? = null,
    onSave: (name: String, location: String, clientName: String, budget: Double, status: SiteStatus, progress: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialSite?.name.orEmpty()) }
    var location by remember { mutableStateOf(initialSite?.location.orEmpty()) }
    var clientName by remember { mutableStateOf(initialSite?.clientName.orEmpty()) }
    var budgetText by remember {
        mutableStateOf(
            if (initialSite != null && initialSite.totalBudget > 0) initialSite.totalBudget.toLong().toString() else ""
        )
    }
    var status by remember { mutableStateOf(initialSite?.statusEnum() ?: SiteStatus.ACTIVE) }
    var progressText by remember { mutableStateOf(initialSite?.progressPercent?.toString() ?: "0") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialSite == null) "Yeni Şantiye Oluştur" else "Şantiyeyi Düzenle",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; validationError = null },
                    label = { Text("Şantiye / Proje Adı *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("site_name_input")
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Konum / İlçe-İl") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("İşveren / Kurum") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' } },
                    label = { Text("Toplam Bütçe (₺)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                if (initialSite != null) {
                    OutlinedTextField(
                        value = progressText,
                        onValueChange = { progressText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Genel İlerleme (%)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Durum", style = MaterialTheme.typography.labelLarge, color = SlateGray600)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SiteStatus.entries.forEach { option ->
                            FilterChip(
                                selected = status == option,
                                onClick = { status = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }
                if (validationError != null) {
                    Text(validationError.orEmpty(), color = CrimsonError700, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.length < 2) {
                        validationError = "Lütfen en az 2 karakterli bir şantiye adı girin."
                        return@Button
                    }
                    val parsedBudget = budgetText.replace(',', '.').toDoubleOrNull() ?: 0.0
                    val parsedProgress = (progressText.toIntOrNull() ?: 0).coerceIn(0, 100)
                    onSave(trimmed, location, clientName, parsedBudget.coerceAtLeast(0.0), status, parsedProgress)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange700),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_site_button")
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

@Composable
fun JoinSiteDialog(
    onJoin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Davet Kodu ile Katıl", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Şantiye sahibinden aldığınız 6 haneli davet kodunu girin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateGray600
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(12)
                        error = null
                    },
                    label = { Text("Davet Kodu") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("invite_code_input")
                )
                if (error != null) {
                    Text(error.orEmpty(), color = CrimsonError700, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (code.length < 6) {
                        error = "Lütfen geçerli 6 haneli kodu girin."
                        return@Button
                    }
                    onJoin(code)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = SlateNavy900),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("confirm_join_site_button")
            ) {
                Text("Katıl")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Vazgeç")
            }
        }
    )
}
