package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CaseLogEntity
import com.example.data.model.AnimalSpecies
import com.example.data.model.UrgencyLevel
import com.example.ui.components.ConnectivityStatusPill
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.OfflineDatabaseStatusCard
import com.example.ui.components.UrgencyAndNotifiableRow
import com.example.ui.components.pressScaleEffect
import com.example.ui.components.speciesIconRes
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.ForestPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    isOnline: Boolean,
    recentCases: List<CaseLogEntity>,
    diseaseCount: Int,
    onStartDiagnosis: (AnimalSpecies?) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenCare: () -> Unit,
    onOpenCases: () -> Unit,
    modifier: Modifier = Modifier,
    bottomClearance: Dp = 96.dp,
    isSyncingPending: Boolean = false,
    onSyncPendingCases: () -> Unit = {}
) {
    val haptics = LocalHapticFeedback.current
    val pendingSyncCount = remember(recentCases) { recentCases.count { it.isPendingSync } }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 640.dp
        val isCompactNarrow = maxWidth < 360.dp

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ConnectivityStatusPill(
                    isOnline = isOnline,
                    cachedGuideCount = diseaseCount,
                    pendingSyncCount = pendingSyncCount
                )
            }

            item {
                HeroBannerCard(
                    isOnline = isOnline,
                    onStartDiagnosis = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStartDiagnosis(null)
                    },
                    onOpenGuide = onOpenGuide
                )
            }

            item {
                OfflineDatabaseStatusCard(
                    cachedDiseaseCount = diseaseCount,
                    pendingSyncCount = pendingSyncCount,
                    isOnline = isOnline,
                    isSyncingPending = isSyncingPending,
                    onOpenGuide = onOpenGuide,
                    onOpenPendingCases = onOpenCases,
                    onSyncPendingNow = onSyncPendingCases
                )
            }

            item {
                ClinicSnapshotStrip(
                    diseaseCount = diseaseCount,
                    savedCount = recentCases.size,
                    isOnline = isOnline,
                    onOpenGuide = onOpenGuide,
                    onOpenCases = onOpenCases,
                    onOpenDiagnose = { onStartDiagnosis(null) }
                )
            }

            item {
                val primarySpecies = listOf(
                    AnimalSpecies.CATTLE to "January Disease, FMD, Heartwater",
                    AnimalSpecies.GOAT to "Heartwater, Orf, Pulpy Kidney",
                    AnimalSpecies.POULTRY to "Newcastle, Coccidiosis, Fowl Pox",
                    AnimalSpecies.DOG to "Parvo, Biliary, Rabies"
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Quick Triage by Animal",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            primarySpecies.forEach { (species, subtitle) ->
                                QuickSpeciesCard(
                                    species = species,
                                    subtitle = subtitle,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onStartDiagnosis(species)
                                    }
                                )
                            }
                        }
                    } else {
                        primarySpecies.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { (species, subtitle) ->
                                    QuickSpeciesCard(
                                        species = species,
                                        subtitle = subtitle,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStartDiagnosis(species)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val darkTheme = isSystemInDarkTheme()
                        listOf(AnimalSpecies.SHEEP, AnimalSpecies.PIG, AnimalSpecies.CAT).forEach { sp ->
                            Surface(
                                shape = CircleShape,
                                color = if (darkTheme) Color(0xFF1A2822).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.76f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                border = BorderStroke(
                                    1.dp,
                                    Color.White.copy(alpha = if (darkTheme) 0.18f else 0.92f)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onStartDiagnosis(sp)
                                    }
                                    .testTag("quick_chip_${sp.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = speciesIconRes(sp)),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = "${sp.label} Triage",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                if (isCompactNarrow) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FeatureTileCard(
                            title = "Offline Library",
                            subtitle = "$diseaseCount Zim diseases",
                            icon = Icons.Rounded.MenuBook,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_open_guide_card"),
                            onClick = onOpenGuide
                        )
                        FeatureTileCard(
                            title = "Care & Dipping",
                            subtitle = "Seasonal schedules",
                            icon = Icons.Rounded.Vaccines,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_open_care_card"),
                            onClick = onOpenCare
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FeatureTileCard(
                            title = "Offline Library",
                            subtitle = "$diseaseCount Zim diseases",
                            icon = Icons.Rounded.MenuBook,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_open_guide_card"),
                            onClick = onOpenGuide
                        )
                        FeatureTileCard(
                            title = "Care & Dipping",
                            subtitle = "Seasonal schedules",
                            icon = Icons.Rounded.Vaccines,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_open_care_card"),
                            onClick = onOpenCare
                        )
                    }
                }
            }

            item {
                LiquidGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    tintColor = AlertCrimson,
                    rimAccentColor = AlertCrimson,
                    elevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReportProblem,
                            contentDescription = "Zimbabwe DVS emergency alert",
                            tint = AlertCrimson,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Zimbabwe DVS Biosecurity Alert",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AlertCrimson
                            )
                            Text(
                                text = stringResource(R.string.dvs_emergency_banner),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Field Log",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (recentCases.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onOpenCases,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_view_all_cases_button")
                        ) {
                            Text("View All (${recentCases.size})")
                        }
                    }
                }
            }

            if (recentCases.isEmpty()) {
                item {
                    LiquidGlassCard(
                        shape = RoundedCornerShape(24.dp),
                        elevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "No field cases logged yet",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Diagnose an animal with a photo or offline symptom check and save it here for farm follow-up.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(recentCases.take(3), key = { it.id }) { item ->
                    RecentCaseRow(caseLog = item, onClick = onOpenCases)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroBannerCard(
    isOnline: Boolean,
    onStartDiagnosis: () -> Unit,
    onOpenGuide: () -> Unit
) {
    val ctaInteraction = remember { MutableInteractionSource() }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = ForestPrimary),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 228.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_zimvet),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF10281E).copy(alpha = 0.96f),
                                Color(0xFF1B4332).copy(alpha = 0.84f),
                                Color(0xFF1B4332).copy(alpha = 0.25f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = Color(0xFFDDA15E).copy(alpha = 0.22f),
                        contentColor = Color(0xFFFBE2B4),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "ZIMBABWE VET COMPANION",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "ZimVet AI",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color(0xFFFAF7F2)
                    )
                    Text(
                        text = "Livestock & Pet Disease Triage — Photo AI online & full vet engine offline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE6EFE9),
                        modifier = Modifier.fillMaxWidth(0.88f)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onStartDiagnosis,
                        interactionSource = ctaInteraction,
                        modifier = Modifier
                            .height(48.dp)
                            .pressScaleEffect(ctaInteraction)
                            .testTag("home_start_diagnosis_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFDDA15E),
                            contentColor = Color(0xFF1F1606)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isOnline) "Photo & AI Check" else "Offline Check",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenGuide,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_hero_guide_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFFAF7F2)
                        ),
                        border = BorderStroke(1.dp, Color(0xFFFAF7F2).copy(alpha = 0.65f))
                    ) {
                        Text("Guide")
                    }
                }
            }
        }
    }
}

@Composable
private fun ClinicSnapshotStrip(
    diseaseCount: Int,
    savedCount: Int,
    isOnline: Boolean,
    onOpenGuide: () -> Unit,
    onOpenCases: () -> Unit,
    onOpenDiagnose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SnapshotStatCard(
            value = "$diseaseCount",
            label = "Offline Diseases",
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenGuide)
        )
        SnapshotStatCard(
            value = "$savedCount",
            label = "Saved Cases",
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenCases)
        )
        SnapshotStatCard(
            value = if (isOnline) "AI + Local" else "Local Only",
            label = "Triage Engine",
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenDiagnose)
        )
    }
}

@Composable
private fun SnapshotStatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        elevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickSpeciesCard(
    species: AnimalSpecies,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val darkTheme = isSystemInDarkTheme()
    val interaction = remember { MutableInteractionSource() }
    LiquidGlassCard(
        modifier = modifier
            .pressScaleEffect(interaction)
            .clip(RoundedCornerShape(24.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .testTag("quick_species_${species.name.lowercase()}"),
        shape = RoundedCornerShape(24.dp),
        elevation = 6.dp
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
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Color.White.copy(alpha = if (darkTheme) 0.24f else 0.9f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = speciesIconRes(species)),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = species.label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FeatureTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        tintColor = containerColor,
        rimAccentColor = containerColor,
        elevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = containerColor.copy(alpha = 0.85f),
                contentColor = contentColor,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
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
private fun RecentCaseRow(
    caseLog: CaseLogEntity,
    onClick: () -> Unit
) {
    val urgency = runCatching { UrgencyLevel.valueOf(caseLog.urgency) }
        .getOrDefault(UrgencyLevel.URGENT)
    val dateLabel = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        .format(Date(caseLog.createdAtMillis))

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        elevation = 5.dp
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UrgencyAndNotifiableRow(
                urgency = urgency,
                isNotifiable = caseLog.isNotifiable,
                isFromAi = caseLog.isAiDiagnosis,
                isPendingSync = caseLog.isPendingSync
            )
            Text(
                text = "${caseLog.animalLabel}: ${caseLog.primaryDiagnosis}",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
