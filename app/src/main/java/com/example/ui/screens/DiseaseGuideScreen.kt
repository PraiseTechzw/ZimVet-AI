package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.DiseaseEntity
import com.example.data.model.AnimalSpecies
import com.example.data.model.DiseaseCategory
import com.example.data.model.UrgencyLevel
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.pressScaleEffect
import com.example.ui.components.speciesIconRes
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.AlertOnCrimsonContainer
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldContainer
import com.example.ui.theme.SafeOnEmeraldContainer
import com.example.ui.theme.UrgentAmber
import com.example.ui.theme.UrgentAmberContainer
import com.example.ui.theme.UrgentOnAmberContainer

private enum class GuideFocusMode(val label: String) {
    ALL("All"),
    NOTIFIABLE("DVS Alert"),
    ZOONOTIC("Zoonotic")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiseaseGuideScreen(
    diseases: List<DiseaseEntity>,
    onStartTriageForSpecies: (AnimalSpecies) -> Unit,
    onCopySummary: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottomClearance: Dp = 96.dp
) {
    val haptics = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedSpeciesFilter by remember { mutableStateOf<AnimalSpecies?>(null) }
    var selectedCategoryFilter by remember { mutableStateOf<DiseaseCategory?>(null) }
    var focusMode by remember { mutableStateOf(GuideFocusMode.ALL) }
    var selectedDisease by remember { mutableStateOf<DiseaseEntity?>(null) }

    val notifiableCount = remember(diseases) { diseases.count { it.isNotifiable } }
    val zoonoticCount = remember(diseases) { diseases.count { it.isZoonotic } }

    val hasActiveFilter = searchQuery.isNotBlank() ||
        selectedSpeciesFilter != null ||
        selectedCategoryFilter != null ||
        focusMode != GuideFocusMode.ALL

    val filteredDiseases by remember(
        diseases,
        searchQuery,
        selectedSpeciesFilter,
        selectedCategoryFilter,
        focusMode
    ) {
        derivedStateOf {
            diseases.filter { item ->
                val matchesSpecies = selectedSpeciesFilter == null ||
                    item.speciesCsv.split(",").any { it.trim() == selectedSpeciesFilter?.name }
                val matchesCategory = selectedCategoryFilter == null ||
                    item.category == selectedCategoryFilter?.name
                val matchesFocus = when (focusMode) {
                    GuideFocusMode.ALL -> true
                    GuideFocusMode.NOTIFIABLE -> item.isNotifiable
                    GuideFocusMode.ZOONOTIC -> item.isZoonotic
                }
                val q = searchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    item.name.contains(q, ignoreCase = true) ||
                    item.localNameHint.contains(q, ignoreCase = true) ||
                    item.keySymptomsPipe.contains(q, ignoreCase = true) ||
                    item.summary.contains(q, ignoreCase = true)
                matchesSpecies && matchesCategory && matchesFocus && matchesQuery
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
                .widthIn(max = 980.dp),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 14.dp,
                bottom = bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GuideEditorialHeader(
                    totalCount = diseases.size,
                    notifiableCount = notifiableCount,
                    zoonoticCount = zoonoticCount,
                    focusMode = focusMode,
                    onSelectFocus = { mode ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        focusMode = mode
                    }
                )
            }

            item {
                GlassSearchCapsule(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onClear = { searchQuery = "" }
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassFilterPill(
                            selected = selectedSpeciesFilter == null,
                            label = "All Animals",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedSpeciesFilter = null
                            },
                            modifier = Modifier.testTag("guide_filter_all")
                        )
                        AnimalSpecies.entries.forEach { sp ->
                            GlassFilterPill(
                                selected = selectedSpeciesFilter == sp,
                                label = sp.label,
                                iconRes = speciesIconRes(sp),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedSpeciesFilter = if (selectedSpeciesFilter == sp) null else sp
                                },
                                modifier = Modifier.testTag("guide_filter_${sp.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassFilterPill(
                            selected = selectedCategoryFilter == null,
                            label = "All Types",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedCategoryFilter = null
                            }
                        )
                        DiseaseCategory.entries.forEach { cat ->
                            GlassFilterPill(
                                selected = selectedCategoryFilter == cat,
                                label = cat.label,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${filteredDiseases.size} of ${diseases.size} conditions",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (hasActiveFilter) {
                            TextButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    searchQuery = ""
                                    selectedSpeciesFilter = null
                                    selectedCategoryFilter = null
                                    focusMode = GuideFocusMode.ALL
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("guide_clear_filters_button")
                            ) {
                                Text("Reset Filters")
                            }
                        }
                    }
                }
            }

            if (filteredDiseases.isEmpty()) {
                item {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(26.dp),
                        elevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "No matching condition found",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Clear filters or search another symptom to browse all ${diseases.size} Zimbabwe conditions offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
                        GlassDiseaseCard(
                            disease = pair[0],
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedDisease = pair[0]
                            }
                        )
                        if (pair.size > 1) {
                            GlassDiseaseCard(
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
                    GlassDiseaseCard(
                        disease = disease,
                        modifier = Modifier.animateItem(),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedDisease = disease
                        }
                    )
                }
            }
        }
    }

    selectedDisease?.let { disease ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val firstSpecies = disease.speciesCsv.split(",").firstOrNull()?.let { key ->
            runCatching { AnimalSpecies.valueOf(key.trim()) }.getOrNull()
        } ?: AnimalSpecies.CATTLE

        ModalBottomSheet(
            onDismissRequest = { selectedDisease = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            DiseaseDetailSheetContent(
                disease = disease,
                onCheckSymptoms = {
                    selectedDisease = null
                    onStartTriageForSpecies(firstSpecies)
                },
                onCopySummary = onCopySummary,
                onClose = { selectedDisease = null }
            )
        }
    }
}

@Composable
private fun GuideEditorialHeader(
    totalCount: Int,
    notifiableCount: Int,
    zoonoticCount: Int,
    focusMode: GuideFocusMode,
    onSelectFocus: (GuideFocusMode) -> Unit
) {
    val darkTheme = isSystemInDarkTheme()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassCard(
                shape = CircleShape,
                tintColor = SafeEmerald,
                rimAccentColor = SafeEmerald,
                elevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(SafeEmerald)
                    )
                    Text(
                        text = "OFFLINE FIELD ATLAS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = "$totalCount Verified",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Disease Guide",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Shona & Ndebele names, visual signs, first aid & DVS protocols—always available offline.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Sliding Liquid Glass Segmented Control
        LiquidGlassCard(
            shape = CircleShape,
            elevation = 6.dp
        ) {
            val segments = GuideFocusMode.entries
            val selectedIndex = segments.indexOf(focusMode)
            val pillBrush = if (darkTheme) {
                Brush.linearGradient(
                    listOf(Color(0xFF28694D).copy(alpha = 0.85f), Color(0xFF17412F).copy(alpha = 0.72f))
                )
            } else {
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.96f), Color(0xFFE0F4E8).copy(alpha = 0.90f))
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            ) {
                val segWidth = maxWidth / segments.size
                val offset by animateDpAsState(
                    targetValue = segWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.8f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "segment_pill_offset"
                )

                Box(
                    modifier = Modifier
                        .offset(x = offset)
                        .width(segWidth)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(pillBrush)
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = if (darkTheme) 0.25f else 0.95f),
                            shape = CircleShape
                        )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    segments.forEach { mode ->
                        val selected = mode == focusMode
                        val label = when (mode) {
                            GuideFocusMode.ALL -> "All ($totalCount)"
                            GuideFocusMode.NOTIFIABLE -> "DVS ($notifiableCount)"
                            GuideFocusMode.ZOONOTIC -> "Zoonotic ($zoonoticCount)"
                        }
                        val testTagName = when (mode) {
                            GuideFocusMode.ALL -> "guide_focus_all"
                            GuideFocusMode.NOTIFIABLE -> "guide_banner_notifiable_toggle"
                            GuideFocusMode.ZOONOTIC -> "guide_focus_zoonotic"
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable { onSelectFocus(mode) }
                                .testTag(testTagName),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassSearchCapsule(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit
) {
    LiquidGlassCard(
        shape = CircleShape,
        strong = true,
        elevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search e.g. January disease, ticks, parvo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guide_search_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.testTag("clear_guide_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassFilterPill(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: Int? = null
) {
    val darkTheme = isSystemInDarkTheme()
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
            darkTheme -> Color(0xFF1A2822).copy(alpha = 0.68f)
            else -> Color.White.copy(alpha = 0.72f)
        },
        animationSpec = tween(200),
        label = "pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "pill_fg"
    )
    val borderColor = when {
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        darkTheme -> Color.White.copy(alpha = 0.16f)
        else -> Color.White.copy(alpha = 0.90f)
    }

    Surface(
        color = bgColor,
        contentColor = contentColor,
        shape = CircleShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlassDiseaseCard(
    disease: DiseaseEntity,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val darkTheme = isSystemInDarkTheme()
    val interaction = remember { MutableInteractionSource() }
    val urgency = runCatching { UrgencyLevel.valueOf(disease.urgency) }
        .getOrDefault(UrgencyLevel.URGENT)

    val (urgencyDot, urgencyBg, urgencyFg) = when (urgency) {
        UrgencyLevel.EMERGENCY -> Triple(AlertCrimson, AlertCrimsonContainer, AlertOnCrimsonContainer)
        UrgencyLevel.URGENT -> Triple(UrgentAmber, UrgentAmberContainer, UrgentOnAmberContainer)
        UrgencyLevel.ROUTINE -> Triple(SafeEmerald, SafeEmeraldContainer, SafeOnEmeraldContainer)
    }

    val primarySpecies = disease.speciesCsv.split(",").firstOrNull()?.let { key ->
        runCatching { AnimalSpecies.valueOf(key.trim()) }.getOrNull()
    } ?: AnimalSpecies.CATTLE

    val speciesLabels = remember(disease.speciesCsv) {
        disease.speciesCsv.split(",").mapNotNull { key ->
            runCatching { AnimalSpecies.valueOf(key.trim()).label }.getOrNull()
        }.joinToString(" · ")
    }

    val symptomTags = remember(disease.keySymptomsPipe) {
        disease.keySymptomsPipe.split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(3)
    }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .pressScaleEffect(interaction)
            .clip(RoundedCornerShape(26.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .testTag("disease_card_${disease.id}"),
        shape = RoundedCornerShape(26.dp),
        tintColor = if (disease.isNotifiable) AlertCrimson else null,
        rimAccentColor = if (disease.isNotifiable) AlertCrimson else urgencyDot,
        elevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Color.White.copy(alpha = if (darkTheme) 0.25f else 0.92f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = speciesIconRes(primarySpecies)),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(23.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = disease.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = disease.localNameHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = urgencyBg.copy(alpha = 0.88f),
                    contentColor = urgencyFg,
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(urgencyDot)
                        )
                        Text(
                            text = urgency.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text(
                text = disease.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (symptomTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    symptomTags.forEach { sign ->
                        Surface(
                            color = if (darkTheme) {
                                Color.White.copy(alpha = 0.08f)
                            } else {
                                Color.White.copy(alpha = 0.72f)
                            },
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = CircleShape,
                            border = BorderStroke(
                                1.dp,
                                Color.White.copy(alpha = if (darkTheme) 0.14f else 0.90f)
                            )
                        ) {
                            Text(
                                text = sign,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = speciesLabels,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = disease.seasonality,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (disease.isNotifiable) {
                        Surface(
                            color = AlertCrimson,
                            contentColor = Color.White,
                            shape = CircleShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReportProblem,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "DVS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (darkTheme) Color.White.copy(alpha = 0.12f)
                                else Color.White.copy(alpha = 0.85f)
                            )
                            .border(
                                1.dp,
                                Color.White.copy(alpha = if (darkTheme) 0.2f else 0.95f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open disease details",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
