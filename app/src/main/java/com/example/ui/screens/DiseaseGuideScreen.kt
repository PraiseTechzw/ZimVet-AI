package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DiseaseEntity
import com.example.data.model.AnimalSpecies
import com.example.data.model.DiseaseCategory
import com.example.data.model.UrgencyLevel
import com.example.ui.components.UrgencyAndNotifiableRow
import com.example.ui.components.pressScaleEffect
import com.example.ui.components.speciesIconRes
import com.example.ui.theme.SafeEmeraldContainer
import com.example.ui.theme.SafeOnEmeraldContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiseaseGuideScreen(
    diseases: List<DiseaseEntity>,
    onStartTriageForSpecies: (AnimalSpecies) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedSpeciesFilter by remember { mutableStateOf<AnimalSpecies?>(null) }
    var selectedCategoryFilter by remember { mutableStateOf<DiseaseCategory?>(null) }
    var selectedDisease by remember { mutableStateOf<DiseaseEntity?>(null) }

    val filteredDiseases by remember(
        diseases,
        searchQuery,
        selectedSpeciesFilter,
        selectedCategoryFilter
    ) {
        derivedStateOf {
            diseases.filter { item ->
                val matchesSpecies = selectedSpeciesFilter == null ||
                    item.speciesCsv.split(",").any { it.trim() == selectedSpeciesFilter?.name }
                val matchesCategory = selectedCategoryFilter == null ||
                    item.category == selectedCategoryFilter?.name
                val q = searchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    item.name.contains(q, ignoreCase = true) ||
                    item.localNameHint.contains(q, ignoreCase = true) ||
                    item.keySymptomsPipe.contains(q, ignoreCase = true) ||
                    item.summary.contains(q, ignoreCase = true)
                matchesSpecies && matchesCategory && matchesQuery
            }
        }
    }

    if (selectedDisease != null) {
        BackHandler { selectedDisease = null }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val useTwoColumns = maxWidth >= 680.dp
        val rows = remember(filteredDiseases, useTwoColumns) {
            if (useTwoColumns) filteredDiseases.chunked(2) else emptyList()
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Zimbabwe Disease Guide",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = SafeEmeraldContainer,
                            contentColor = SafeOnEmeraldContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "100% OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = "Search symptoms, local Shona/Ndebele names, treatments, and DVS rules with zero signal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search e.g. January disease, ticks, parvo, drooling") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("clear_guide_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guide_search_input")
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedSpeciesFilter == null,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedSpeciesFilter = null
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("guide_filter_all"),
                            label = { Text("All Animals") }
                        )
                        AnimalSpecies.entries.forEach { sp ->
                            FilterChip(
                                selected = selectedSpeciesFilter == sp,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedSpeciesFilter = if (selectedSpeciesFilter == sp) null else sp
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("guide_filter_${sp.name.lowercase()}"),
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(id = speciesIconRes(sp)),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = { Text(sp.label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategoryFilter == null,
                            onClick = { selectedCategoryFilter = null },
                            modifier = Modifier.height(48.dp),
                            label = { Text("All Types") }
                        )
                        DiseaseCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryFilter == cat,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                                },
                                modifier = Modifier.height(48.dp),
                                label = { Text(cat.label) }
                            )
                        }
                    }

                    Text(
                        text = "Showing ${filteredDiseases.size} of ${diseases.size} conditions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (filteredDiseases.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Text(
                            text = "No matching condition found in the offline guide. Try clearing filters or checking another species.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else if (useTwoColumns) {
                items(rows, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DiseaseSummaryCard(
                            disease = pair[0],
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedDisease = pair[0]
                            }
                        )
                        if (pair.size > 1) {
                            DiseaseSummaryCard(
                                disease = pair[1],
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedDisease = pair[1]
                                }
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(filteredDiseases, key = { it.id }) { disease ->
                    DiseaseSummaryCard(
                        disease = disease,
                        modifier = Modifier.animateItem(),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedDisease = disease
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    selectedDisease?.let { disease ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val firstSpecies = disease.speciesCsv.split(",").firstOrNull()?.let { key ->
            runCatching { AnimalSpecies.valueOf(key.trim()) }.getOrNull()
        } ?: AnimalSpecies.CATTLE

        ModalBottomSheet(
            onDismissRequest = { selectedDisease = null },
            sheetState = sheetState
        ) {
            DiseaseDetailSheetContent(
                disease = disease,
                onCheckSymptoms = {
                    selectedDisease = null
                    onStartTriageForSpecies(firstSpecies)
                },
                onClose = { selectedDisease = null }
            )
        }
    }
}

@Composable
private fun DiseaseSummaryCard(
    disease: DiseaseEntity,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val urgency = runCatching { UrgencyLevel.valueOf(disease.urgency) }
        .getOrDefault(UrgencyLevel.URGENT)
    val primarySpecies = disease.speciesCsv.split(",").firstOrNull()?.let { key ->
        runCatching { AnimalSpecies.valueOf(key.trim()) }.getOrNull()
    } ?: AnimalSpecies.CATTLE
    val speciesLabels = disease.speciesCsv.split(",").mapNotNull { key ->
        runCatching { AnimalSpecies.valueOf(key.trim()).label }.getOrNull()
    }.joinToString(" • ")

    Card(
        modifier = modifier
            .fillMaxWidth()
            .pressScaleEffect(interaction)
            .clip(MaterialTheme.shapes.medium)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .testTag("disease_card_${disease.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UrgencyAndNotifiableRow(
                urgency = urgency,
                isNotifiable = disease.isNotifiable
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = speciesIconRes(primarySpecies)),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = disease.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${disease.localNameHint}  |  $speciesLabels",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = disease.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = disease.seasonality,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun DiseaseDetailSheetContent(
    disease: DiseaseEntity,
    onCheckSymptoms: () -> Unit,
    onClose: () -> Unit
) {
    val urgency = runCatching { UrgencyLevel.valueOf(disease.urgency) }
        .getOrDefault(UrgencyLevel.URGENT)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = disease.name,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_disease_detail_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close disease guide details",
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        UrgencyAndNotifiableRow(
            urgency = urgency,
            isNotifiable = disease.isNotifiable
        )

        if (disease.isZoonotic) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Zoonotic Risk: Can transmit to humans. Wear gloves and follow strict hygiene.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        DetailBlock("Overview & Seasonality", "${disease.summary}\n${disease.seasonality}")
        DetailBlock(
            "Key Symptoms",
            disease.keySymptomsPipe.split("|").joinToString("\n") { "• $it" }
        )
        DetailBlock("What to Look For Visually", disease.visualSigns)
        HorizontalDivider()
        DetailBlock("Immediate Action & Isolation", disease.immediateAction)
        DetailBlock("Treatment Guidance", disease.treatmentProtocol)
        DetailBlock("Preventative Care", disease.preventativeCare)
        DetailBlock("Zimbabwe DVS Advisory", disease.zimbabweDvsNote)

        Button(
            onClick = onCheckSymptoms,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("guide_detail_triage_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text("Check Symptoms in Triage")
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DetailBlock(title: String, body: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
