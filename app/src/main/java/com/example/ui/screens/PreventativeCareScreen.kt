package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ZimbabweVetSeedData
import com.example.data.model.AnimalSpecies
import com.example.data.model.PreventativeGuideSection
import com.example.ui.CarePlanUiState
import com.example.ui.components.ConnectivityStatusPill
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SpeciesSelectorRow

@Composable
fun PreventativeCareScreen(
    isOnline: Boolean,
    carePlanState: CarePlanUiState,
    onGeneratePlan: (AnimalSpecies, String, String, String) -> Unit,
    modifier: Modifier = Modifier,
    bottomClearance: Dp = 96.dp,
    onCopyPlan: (String) -> Unit = {},
    cachedGuideCount: Int? = null,
    pendingSyncCount: Int? = null
) {
    val haptics = LocalHapticFeedback.current
    var selectedSpecies by remember { mutableStateOf(AnimalSpecies.CATTLE) }
    var province by remember { mutableStateOf("Mashonaland West") }
    var selectedSeason by remember { mutableStateOf("Rainy Season (Nov–Apr)") }
    var herdNotes by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(ZimbabweVetSeedData.preventativeSections.first().id) }

    val seasons = listOf(
        "Rainy Season (Nov–Apr)",
        "Cold Dry Winter (May–Aug)",
        "Hot Dry (Sep–Oct)"
    )

    val provinces = listOf(
        "Harare",
        "Bulawayo",
        "Mashonaland East",
        "Mashonaland West",
        "Mashonaland Central",
        "Manicaland",
        "Masvingo",
        "Midlands",
        "Matabeleland North",
        "Matabeleland South"
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isNarrowPhone = maxWidth < 360.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 14.dp,
                bottom = bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ConnectivityStatusPill(
                    isOnline = isOnline,
                    cachedGuideCount = cachedGuideCount,
                    pendingSyncCount = pendingSyncCount
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Preventative Care & Schedules",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Offline Zimbabwe dipping, vaccination, and pet wellness guides—plus tailored planning.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                if (isNarrowPhone) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CareVisualCard(
                            imageRes = R.drawable.img_livestock_care,
                            contentDescription = stringResource(R.string.cd_livestock_banner),
                            title = "Livestock",
                            subtitle = "Dip, drench & vaccinate",
                            modifier = Modifier.fillMaxWidth()
                        )
                        CareVisualCard(
                            imageRes = R.drawable.img_pet_care,
                            contentDescription = stringResource(R.string.cd_pet_banner),
                            title = "Dogs & Cats",
                            subtitle = "Rabies, Parvo & tick control",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CareVisualCard(
                            imageRes = R.drawable.img_livestock_care,
                            contentDescription = stringResource(R.string.cd_livestock_banner),
                            title = "Livestock",
                            subtitle = "Dip, drench & vaccinate",
                            modifier = Modifier.weight(1f)
                        )
                        CareVisualCard(
                            imageRes = R.drawable.img_pet_care,
                            contentDescription = stringResource(R.string.cd_pet_banner),
                            title = "Dogs & Cats",
                            subtitle = "Rabies, Parvo & tick control",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            items(ZimbabweVetSeedData.preventativeSections, key = { it.id }) { section ->
                OfflineCareSectionCard(
                    section = section,
                    isExpanded = expandedId == section.id,
                    onToggle = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        expandedId = if (expandedId == section.id) null else section.id
                    }
                )
            }

            item {
                LiquidGlassCard(
                    shape = RoundedCornerShape(26.dp),
                    strong = true,
                    elevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Custom Seasonal Care Plan",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }

                        SpeciesSelectorRow(
                            selected = selectedSpecies,
                            onSelect = { selectedSpecies = it }
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            seasons.forEach { season ->
                                FilterChip(
                                    selected = selectedSeason == season,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedSeason = season
                                    },
                                    modifier = Modifier.height(48.dp),
                                    label = { Text(season, style = MaterialTheme.typography.bodySmall) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            provinces.forEach { prov ->
                                FilterChip(
                                    selected = province.equals(prov, ignoreCase = true),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        province = prov
                                    },
                                    modifier = Modifier.height(48.dp),
                                    label = { Text(prov, style = MaterialTheme.typography.bodySmall) }
                                )
                            }
                        }

                        val careFieldColors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.56f)
                        )
                        OutlinedTextField(
                            value = province,
                            onValueChange = { province = it },
                            label = { Text("Province or District") },
                            shape = RoundedCornerShape(18.dp),
                            colors = careFieldColors,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("care_province_input")
                        )

                        OutlinedTextField(
                            value = herdNotes,
                            onValueChange = { herdNotes = it },
                            label = { Text("Herd size, ages, or pet details") },
                            placeholder = { Text("e.g. 12 Mashona cattle + 6 Boer goats, communal grazing") },
                            shape = RoundedCornerShape(18.dp),
                            colors = careFieldColors,
                            minLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("care_herd_notes_input")
                        )

                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onGeneratePlan(selectedSpecies, province, selectedSeason, herdNotes)
                            },
                            enabled = isOnline && carePlanState !is CarePlanUiState.Loading,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("generate_care_plan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isOnline) "Build Tailored Seasonal Plan"
                                else "Connect to Internet for Custom Plan"
                            )
                        }

                        AnimatedContent(
                            targetState = carePlanState,
                            transitionSpec = {
                                fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                            },
                            label = "care_plan_state_transition"
                        ) { state ->
                            when (state) {
                                is CarePlanUiState.Idle -> Box(Modifier.fillMaxWidth())
                                is CarePlanUiState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                        Text(
                                            text = "Preparing Zimbabwe preventative schedule...",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                is CarePlanUiState.Streaming -> {
                                    FormattedPlanBox(
                                        rawText = state.text,
                                        testTagName = "care_plan_streaming_text",
                                        showCopyButton = false,
                                        onCopy = {}
                                    )
                                }
                                is CarePlanUiState.Success -> {
                                    FormattedPlanBox(
                                        rawText = state.text,
                                        testTagName = "care_plan_result_text",
                                        showCopyButton = true,
                                        onCopy = onCopyPlan
                                    )
                                }
                                is CarePlanUiState.Error -> {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormattedPlanBox(
    rawText: String,
    testTagName: String,
    showCopyButton: Boolean,
    onCopy: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val lines = remember(rawText) {
        rawText.lines().map { line ->
            line.replace("**", "")
                .replace("### ", "")
                .replace("## ", "")
                .replace("# ", "")
                .trimEnd()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTagName)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            lines.forEach { line ->
                when {
                    line.isBlank() -> Spacer(Modifier.height(2.dp))
                    line.firstOrNull()?.isDigit() == true && line.contains(".") -> {
                        Text(
                            text = line,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    else -> {
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            if (showCopyButton) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        clipboardManager.setText(AnnotatedString(lines.joinToString("\n")))
                        onCopy("Seasonal care plan copied")
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("copy_care_plan_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Copy Care Plan")
                }
            }
        }
    }
}

@Composable
private fun CareVisualCard(
    imageRes: Int,
    contentDescription: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        elevation = 6.dp
    ) {
        Column {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OfflineCareSectionCard(
    section: PreventativeGuideSection,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "chevron_rotation"
    )

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onToggle)
            .testTag("care_section_${section.id}"),
        shape = RoundedCornerShape(22.dp),
        elevation = 5.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "${section.seasonTag} • ${section.audience}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = section.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse section" else "Expand section",
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    section.bullets.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
