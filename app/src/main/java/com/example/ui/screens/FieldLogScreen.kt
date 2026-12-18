package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CaseLogEntity
import com.example.data.model.AnimalSpecies
import com.example.data.model.UrgencyLevel
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.OfflineDatabaseStatusCard
import com.example.ui.components.UrgencyAndNotifiableRow
import com.example.ui.components.speciesIconRes
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FieldLogScreen(
    caseLogs: List<CaseLogEntity>,
    onUpdateFollowUp: (Long, String) -> Unit,
    onDeleteCase: (Long, String?) -> Unit,
    onStartNewDiagnosis: () -> Unit,
    modifier: Modifier = Modifier,
    bottomClearance: Dp = 96.dp,
    onCopyCase: (String) -> Unit = {},
    isOnline: Boolean = true,
    cachedDiseaseCount: Int = 0,
    isSyncingPending: Boolean = false,
    onSyncAllPending: () -> Unit = {},
    onSyncCaseWithAi: (CaseLogEntity) -> Unit = {},
    onMarkCaseSynced: (Long) -> Unit = {},
    onOpenGuide: () -> Unit = {}
) {
    val haptics = LocalHapticFeedback.current
    var editingCase by remember { mutableStateOf<CaseLogEntity?>(null) }
    var followUpDraft by remember { mutableStateOf("") }
    var deletingCase by remember { mutableStateOf<CaseLogEntity?>(null) }
    var speciesFilter by remember { mutableStateOf<AnimalSpecies?>(null) }
    var pendingOnlyFilter by remember { mutableStateOf(false) }

    val pendingCount by remember(caseLogs) {
        derivedStateOf { caseLogs.count { it.isPendingSync } }
    }

    val filteredCases by remember(caseLogs, speciesFilter, pendingOnlyFilter) {
        derivedStateOf {
            caseLogs.filter { item ->
                val matchesSpecies = speciesFilter == null || item.species == speciesFilter?.name
                val matchesPending = !pendingOnlyFilter || item.isPendingSync
                matchesSpecies && matchesPending
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val useTwoColumns = maxWidth >= 680.dp
        val rows = remember(filteredCases, useTwoColumns) {
            if (useTwoColumns) filteredCases.chunked(2) else emptyList()
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 14.dp,
                bottom = bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Offline Field Case Log",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Saved diagnoses, photos, and treatment follow-ups stored securely on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                OfflineDatabaseStatusCard(
                    cachedDiseaseCount = cachedDiseaseCount,
                    pendingSyncCount = pendingCount,
                    isOnline = isOnline,
                    isSyncingPending = isSyncingPending,
                    onOpenGuide = onOpenGuide,
                    onOpenPendingCases = {
                        if (pendingCount > 0) {
                            pendingOnlyFilter = !pendingOnlyFilter
                        }
                    },
                    onSyncPendingNow = onSyncAllPending
                )
            }

            if (caseLogs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = speciesFilter == null && !pendingOnlyFilter,
                            onClick = {
                                speciesFilter = null
                                pendingOnlyFilter = false
                            },
                            modifier = Modifier.height(48.dp),
                            label = { Text("All (${caseLogs.size})") }
                        )
                        if (pendingCount > 0) {
                            FilterChip(
                                selected = pendingOnlyFilter,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    pendingOnlyFilter = !pendingOnlyFilter
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("filter_pending_sync_chip"),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = { Text("Pending Sync ($pendingCount)") }
                            )
                        }
                        AnimalSpecies.entries.forEach { sp ->
                            val count = caseLogs.count { it.species == sp.name }
                            if (count > 0) {
                                FilterChip(
                                    selected = speciesFilter == sp,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        speciesFilter = if (speciesFilter == sp) null else sp
                                    },
                                    modifier = Modifier.height(48.dp),
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(id = speciesIconRes(sp)),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = { Text("${sp.label} ($count)") }
                                )
                            }
                        }
                    }
                }
            }

            if (filteredCases.isEmpty()) {
                item {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(26.dp),
                        elevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "No saved field cases",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "After running a Smart Vet AI or Offline Rural Diagnosis, tap Save Diagnosis to keep track of treated animals and herd recovery.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onStartNewDiagnosis,
                                shape = CircleShape,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("empty_cases_diagnose_button")
                            ) {
                                Text("Diagnose an Animal")
                            }
                        }
                    }
                }
            } else if (useTwoColumns) {
                items(rows, key = { pair -> pair.joinToString("_") { it.id.toString() } }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        CaseLogCard(
                            caseLog = pair[0],
                            isOnline = isOnline,
                            isSyncingPending = isSyncingPending,
                            modifier = Modifier.weight(1f),
                            onEditFollowUp = {
                                editingCase = pair[0]
                                followUpDraft = pair[0].followUpNotes
                            },
                            onCopy = {
                                onCopyCase("Case report copied")
                            },
                            onDelete = { deletingCase = pair[0] },
                            onSyncWithAi = { onSyncCaseWithAi(pair[0]) },
                            onMarkSynced = { onMarkCaseSynced(pair[0].id) }
                        )
                        if (pair.size > 1) {
                            CaseLogCard(
                                caseLog = pair[1],
                                isOnline = isOnline,
                                isSyncingPending = isSyncingPending,
                                modifier = Modifier.weight(1f),
                                onEditFollowUp = {
                                    editingCase = pair[1]
                                    followUpDraft = pair[1].followUpNotes
                                },
                                onCopy = {
                                    onCopyCase("Case report copied")
                                },
                                onDelete = { deletingCase = pair[1] },
                                onSyncWithAi = { onSyncCaseWithAi(pair[1]) },
                                onMarkSynced = { onMarkCaseSynced(pair[1].id) }
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(filteredCases, key = { it.id }) { item ->
                    CaseLogCard(
                        caseLog = item,
                        isOnline = isOnline,
                        isSyncingPending = isSyncingPending,
                        modifier = Modifier.animateItem(),
                        onEditFollowUp = {
                            editingCase = item
                            followUpDraft = item.followUpNotes
                        },
                        onCopy = {
                            onCopyCase("Case report copied")
                        },
                        onDelete = { deletingCase = item },
                        onSyncWithAi = { onSyncCaseWithAi(item) },
                        onMarkSynced = { onMarkCaseSynced(item.id) }
                    )
                }
            }
        }
    }

    editingCase?.let { target ->
        AlertDialog(
            onDismissRequest = { editingCase = null },
            title = { Text("Vet Follow-Up Notes") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${target.animalLabel} • ${target.primaryDiagnosis}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = followUpDraft,
                        onValueChange = { followUpDraft = it },
                        label = { Text("Treatment given, dose date, recovery status") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUpdateFollowUp(target.id, followUpDraft.trim())
                        editingCase = null
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Save Note")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingCase = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    deletingCase?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingCase = null },
            title = { Text("Delete Field Case?") },
            text = {
                Text(
                    text = "Remove ${target.animalLabel} (${target.primaryDiagnosis}) from your offline field log? This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDeleteCase(target.id, target.localPhotoPath)
                        deletingCase = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingCase = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Keep")
                }
            }
        )
    }
}

@Composable
private fun CaseLogCard(
    caseLog: CaseLogEntity,
    isOnline: Boolean,
    isSyncingPending: Boolean,
    modifier: Modifier = Modifier,
    onEditFollowUp: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onSyncWithAi: () -> Unit,
    onMarkSynced: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val urgency = runCatching { UrgencyLevel.valueOf(caseLog.urgency) }
        .getOrDefault(UrgencyLevel.URGENT)
    val speciesEnum = runCatching { AnimalSpecies.valueOf(caseLog.species) }
        .getOrDefault(AnimalSpecies.CATTLE)
    val speciesLabel = speciesEnum.label
    val dateLabel = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        .format(Date(caseLog.createdAtMillis))

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .testTag("case_log_card_${caseLog.id}"),
        shape = RoundedCornerShape(24.dp),
        elevation = 6.dp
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
                    Icon(
                        painter = painterResource(id = speciesIconRes(speciesEnum)),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$speciesLabel • $dateLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_case_${caseLog.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete case log",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            UrgencyAndNotifiableRow(
                urgency = urgency,
                isNotifiable = caseLog.isNotifiable,
                isFromAi = caseLog.isAiDiagnosis,
                isPendingSync = caseLog.isPendingSync
            )

            Text(
                text = "${caseLog.animalLabel}: ${caseLog.primaryDiagnosis}",
                style = MaterialTheme.typography.titleMedium
            )

            if (!caseLog.localPhotoPath.isNullOrBlank() && File(caseLog.localPhotoPath).exists()) {
                AsyncImage(
                    model = File(caseLog.localPhotoPath),
                    contentDescription = "Saved photo for ${caseLog.animalLabel}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            }

            if (caseLog.symptomsEntered.isNotBlank()) {
                Text(
                    text = "Symptoms: ${caseLog.symptomsEntered}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (caseLog.treatmentSummary.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Treatment Plan",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = caseLog.treatmentSummary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (caseLog.followUpNotes.isNotBlank()) {
                Text(
                    text = "Follow-up: ${caseLog.followUpNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditFollowUp,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_followup_${caseLog.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (caseLog.followUpNotes.isBlank()) "Follow-Up" else "Edit Note",
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }

                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val summary = buildString {
                            appendLine("ZimVet AI Case: ${caseLog.animalLabel} ($speciesLabel)")
                            appendLine("Date: $dateLabel")
                            appendLine("Diagnosis: ${caseLog.primaryDiagnosis} (${urgency.label})")
                            if (caseLog.symptomsEntered.isNotBlank()) appendLine("Symptoms: ${caseLog.symptomsEntered}")
                            if (caseLog.treatmentSummary.isNotBlank()) appendLine("Treatment:\n${caseLog.treatmentSummary}")
                            if (caseLog.followUpNotes.isNotBlank()) append("Follow-up: ${caseLog.followUpNotes}")
                        }
                        clipboardManager.setText(AnnotatedString(summary))
                        onCopy()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("copy_case_${caseLog.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy case summary",
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Copy",
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }

            if (caseLog.isPendingSync) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSyncWithAi()
                        },
                        enabled = isOnline && !isSyncingPending,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sync_case_ai_${caseLog.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isOnline) "Review with Vet AI" else "Needs Signal",
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMarkSynced()
                        },
                        enabled = !isSyncingPending,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("mark_synced_${caseLog.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircleOutline,
                            contentDescription = "Mark case synced",
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Mark Synced",
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
