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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.CaseLogEntity
import com.example.data.model.AnimalSpecies
import com.example.data.model.UrgencyLevel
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
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var editingCase by remember { mutableStateOf<CaseLogEntity?>(null) }
    var followUpDraft by remember { mutableStateOf("") }
    var deletingCase by remember { mutableStateOf<CaseLogEntity?>(null) }
    var speciesFilter by remember { mutableStateOf<AnimalSpecies?>(null) }

    val filteredCases by remember(caseLogs, speciesFilter) {
        derivedStateOf {
            if (speciesFilter == null) caseLogs
            else caseLogs.filter { it.species == speciesFilter?.name }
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
            contentPadding = PaddingValues(16.dp),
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

            if (caseLogs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = speciesFilter == null,
                            onClick = { speciesFilter = null },
                            modifier = Modifier.height(48.dp),
                            label = { Text("All (${caseLogs.size})") }
                        )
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
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                            modifier = Modifier.weight(1f),
                            onEditFollowUp = {
                                editingCase = pair[0]
                                followUpDraft = pair[0].followUpNotes
                            },
                            onDelete = { deletingCase = pair[0] }
                        )
                        if (pair.size > 1) {
                            CaseLogCard(
                                caseLog = pair[1],
                                modifier = Modifier.weight(1f),
                                onEditFollowUp = {
                                    editingCase = pair[1]
                                    followUpDraft = pair[1].followUpNotes
                                },
                                onDelete = { deletingCase = pair[1] }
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
                        modifier = Modifier.animateItem(),
                        onEditFollowUp = {
                            editingCase = item
                            followUpDraft = item.followUpNotes
                        },
                        onDelete = { deletingCase = item }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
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
    modifier: Modifier = Modifier,
    onEditFollowUp: () -> Unit,
    onDelete: () -> Unit
) {
    val urgency = runCatching { UrgencyLevel.valueOf(caseLog.urgency) }
        .getOrDefault(UrgencyLevel.URGENT)
    val speciesEnum = runCatching { AnimalSpecies.valueOf(caseLog.species) }
        .getOrDefault(AnimalSpecies.CATTLE)
    val speciesLabel = speciesEnum.label
    val dateLabel = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        .format(Date(caseLog.createdAtMillis))

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .testTag("case_log_card_${caseLog.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                isFromAi = caseLog.isAiDiagnosis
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
                    color = MaterialTheme.colorScheme.surfaceContainer,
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

            OutlinedButton(
                onClick = onEditFollowUp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("edit_followup_${caseLog.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (caseLog.followUpNotes.isBlank()) "Add Follow-Up / Dose Note" else "Edit Follow-Up Note",
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
    }
}
