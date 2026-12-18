package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AnimalSpecies
import com.example.data.model.DiagnosisResult
import com.example.data.model.UrgencyLevel
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.AlertOnCrimsonContainer
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.SafeEmeraldContainer
import com.example.ui.theme.SafeOnEmeraldContainer
import com.example.ui.theme.UrgentAmber
import com.example.ui.theme.UrgentAmberContainer
import com.example.ui.theme.UrgentOnAmberContainer

fun speciesIconRes(species: AnimalSpecies): Int = when (species) {
    AnimalSpecies.CATTLE -> R.drawable.ic_species_cattle
    AnimalSpecies.GOAT -> R.drawable.ic_species_goat
    AnimalSpecies.SHEEP -> R.drawable.ic_species_sheep
    AnimalSpecies.POULTRY -> R.drawable.ic_species_poultry
    AnimalSpecies.PIG -> R.drawable.ic_species_pig
    AnimalSpecies.DOG -> R.drawable.ic_species_dog
    AnimalSpecies.CAT -> R.drawable.ic_species_cat
}

fun Modifier.pressScaleEffect(
    interactionSource: MutableInteractionSource
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_scale"
    )
    this.scale(scale)
}

@Composable
fun ConnectivityStatusPill(
    isOnline: Boolean,
    modifier: Modifier = Modifier,
    cachedGuideCount: Int? = null,
    pendingSyncCount: Int? = null
) {
    val accentColor by animateColorAsState(
        targetValue = if (isOnline) SafeEmerald else UrgentAmber,
        animationSpec = tween(300),
        label = "status_accent"
    )
    val fgColor by animateColorAsState(
        targetValue = if (isOnline) SafeOnEmeraldContainer else UrgentOnAmberContainer,
        animationSpec = tween(300),
        label = "status_fg"
    )

    val pulseTransition = rememberInfiniteTransition(label = "status_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val icon = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff
    val text = if (isOnline) {
        stringResource(R.string.online_status_ready)
    } else {
        stringResource(R.string.offline_status_active)
    }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("connectivity_status_pill"),
        shape = CircleShape,
        tintColor = accentColor,
        rimAccentColor = accentColor,
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onSurface else fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (cachedGuideCount != null && pendingSyncCount != null) {
                Surface(
                    color = accentColor.copy(alpha = 0.14f),
                    contentColor = accentColor,
                    shape = CircleShape
                ) {
                    Text(
                        text = "${cachedGuideCount}DB · ${pendingSyncCount}P",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun OfflineDatabaseStatusCard(
    cachedDiseaseCount: Int,
    pendingSyncCount: Int,
    isOnline: Boolean,
    isSyncingPending: Boolean,
    onOpenGuide: () -> Unit,
    onOpenPendingCases: () -> Unit,
    onSyncPendingNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val darkTheme = isSystemInDarkTheme()
    val statusAccent = when {
        isSyncingPending -> MaterialTheme.colorScheme.primary
        pendingSyncCount > 0 -> UrgentAmber
        else -> SafeEmerald
    }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("offline_database_status_card"),
        shape = RoundedCornerShape(24.dp),
        tintColor = if (pendingSyncCount > 0) UrgentAmber else SafeEmerald,
        rimAccentColor = statusAccent,
        elevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = statusAccent.copy(alpha = 0.16f),
                        contentColor = statusAccent,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Offline Rural Database",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isOnline) {
                                "Local cache active · Sync ready"
                            } else {
                                "Zero-signal storage · Safe offline"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = statusAccent.copy(alpha = 0.16f),
                    contentColor = statusAccent,
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(statusAccent)
                        )
                        Text(
                            text = when {
                                isSyncingPending -> "SYNCING"
                                pendingSyncCount > 0 -> "$pendingSyncCount PENDING"
                                else -> "READY"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (darkTheme) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.72f),
                    border = BorderStroke(
                        1.dp,
                        Color.White.copy(alpha = if (darkTheme) 0.14f else 0.92f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenGuide)
                        .testTag("offline_db_cached_guides_tile")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = SafeEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Cached Guides",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "$cachedDiseaseCount",
                            style = MaterialTheme.typography.titleLarge,
                            color = SafeEmerald
                        )
                        Text(
                            text = "Diseases stored offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val pendingColor = if (pendingSyncCount > 0) UrgentAmber else SafeEmerald
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (darkTheme) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.72f),
                    border = BorderStroke(
                        1.dp,
                        if (pendingSyncCount > 0) {
                            UrgentAmber.copy(alpha = 0.35f)
                        } else {
                            Color.White.copy(alpha = if (darkTheme) 0.14f else 0.92f)
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenPendingCases)
                        .testTag("offline_db_pending_sync_tile")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (pendingSyncCount > 0) Icons.Rounded.Sync else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = pendingColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Pending Sync",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "$pendingSyncCount",
                            style = MaterialTheme.typography.titleLarge,
                            color = pendingColor
                        )
                        Text(
                            text = when {
                                pendingSyncCount == 0 -> "All records synced"
                                isOnline -> "Tap to review online"
                                else -> "Queued on device"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (pendingSyncCount > 0 && isOnline) {
                Button(
                    onClick = onSyncPendingNow,
                    enabled = !isSyncingPending,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("offline_db_sync_now_button")
                ) {
                    if (isSyncingPending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Syncing Pending Records...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Review $pendingSyncCount Pending Record(s) with Vet AI")
                    }
                }
            }
        }
    }
}

@Composable
fun SpeciesSelectorRow(
    selected: AnimalSpecies,
    onSelect: (AnimalSpecies) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val darkTheme = isSystemInDarkTheme()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimalSpecies.entries.forEach { species ->
            val isSelected = species == selected
            val bgColor by animateColorAsState(
                targetValue = when {
                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                    darkTheme -> Color(0xFF1A2822).copy(alpha = 0.68f)
                    else -> Color.White.copy(alpha = 0.72f)
                },
                animationSpec = tween(200),
                label = "species_pill_bg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(180),
                label = "species_pill_fg"
            )
            val borderColor = when {
                isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                darkTheme -> Color.White.copy(alpha = 0.16f)
                else -> Color.White.copy(alpha = 0.92f)
            }

            Surface(
                color = bgColor,
                contentColor = contentColor,
                shape = CircleShape,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(species)
                    }
                    .testTag("species_chip_${species.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        painter = painterResource(id = speciesIconRes(species)),
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = species.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UrgencyAndNotifiableRow(
    urgency: UrgencyLevel,
    isNotifiable: Boolean,
    isFromAi: Boolean? = null,
    isZoonotic: Boolean = false,
    isPendingSync: Boolean = false
) {
    val (bg, fg) = when (urgency) {
        UrgencyLevel.EMERGENCY -> AlertCrimsonContainer to AlertOnCrimsonContainer
        UrgencyLevel.URGENT -> UrgentAmberContainer to UrgentOnAmberContainer
        UrgencyLevel.ROUTINE -> SafeEmeraldContainer to SafeOnEmeraldContainer
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            color = bg,
            contentColor = fg,
            shape = MaterialTheme.shapes.small
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (urgency == UrgencyLevel.ROUTINE) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = urgency.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (isNotifiable) {
            Surface(
                color = AlertCrimson,
                contentColor = Color.White,
                shape = MaterialTheme.shapes.small
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReportProblem,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "DVS NOTIFIABLE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (isZoonotic) {
            Surface(
                color = AlertCrimsonContainer,
                contentColor = AlertOnCrimsonContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "ZOONOTIC",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (isFromAi != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isFromAi) Icons.Rounded.AutoAwesome else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isFromAi) "VET AI" else "OFFLINE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (isPendingSync) {
            Surface(
                color = UrgentAmberContainer,
                contentColor = UrgentOnAmberContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "PENDING SYNC",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun DiagnosisResultCard(
    result: DiagnosisResult,
    isSaved: Boolean,
    onSaveCase: () -> Unit,
    onCopySummary: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val clipboardManager = LocalClipboardManager.current

    val headerAccent = when (result.urgency) {
        UrgencyLevel.EMERGENCY -> AlertCrimsonContainer
        UrgencyLevel.URGENT -> UrgentAmberContainer
        UrgencyLevel.ROUTINE -> SafeEmeraldContainer
    }
    val headerContent = when (result.urgency) {
        UrgencyLevel.EMERGENCY -> AlertOnCrimsonContainer
        UrgencyLevel.URGENT -> UrgentOnAmberContainer
        UrgencyLevel.ROUTINE -> SafeOnEmeraldContainer
    }
    val urgencyRim = when (result.urgency) {
        UrgencyLevel.EMERGENCY -> AlertCrimson
        UrgencyLevel.URGENT -> UrgentAmber
        UrgencyLevel.ROUTINE -> SafeEmerald
    }

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .testTag("diagnosis_result_card"),
        shape = RoundedCornerShape(28.dp),
        tintColor = if (result.isNotifiableZimbabwe) AlertCrimson else null,
        rimAccentColor = if (result.isNotifiableZimbabwe) AlertCrimson else urgencyRim,
        strong = true,
        elevation = 10.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(
                color = headerAccent.copy(alpha = 0.55f),
                contentColor = headerContent,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UrgencyAndNotifiableRow(
                        urgency = result.urgency,
                        isNotifiable = result.isNotifiableZimbabwe,
                        isFromAi = result.isFromAi
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = result.primaryDiagnosis,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = result.confidenceLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (result.isNotifiableZimbabwe) {
                    Surface(
                        color = AlertCrimsonContainer,
                        contentColor = AlertOnCrimsonContainer,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReportProblem,
                                contentDescription = "Notifiable disease alert",
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Zimbabwe Statutory Alert: Isolate affected animals immediately, halt movement, and notify your local Department of Veterinary Services (DVS) office.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Text(
                    text = result.clinicalReasoning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (result.imageObservations.isNotBlank() &&
                    !result.imageObservations.equals("No photo provided", ignoreCase = true)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Visual Inspection",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = result.imageObservations,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (result.differentialDiagnoses.isNotEmpty()) {
                    ResultBulletSection(
                        title = "Other Possibilities to Rule Out",
                        icon = Icons.Rounded.HealthAndSafety,
                        tint = MaterialTheme.colorScheme.tertiary,
                        items = result.differentialDiagnoses
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                ResultBulletSection(
                    title = "Immediate First Aid & Isolation",
                    icon = Icons.Rounded.LocalHospital,
                    tint = UrgentAmber,
                    items = result.immediateFirstAid
                )

                ResultBulletSection(
                    title = "Treatment Recommendations",
                    icon = Icons.Rounded.Medication,
                    tint = MaterialTheme.colorScheme.primary,
                    items = result.treatmentRecommendations
                )

                ResultBulletSection(
                    title = "Preventative Care Tips",
                    icon = Icons.Rounded.Shield,
                    tint = SafeEmerald,
                    items = result.preventativeTips
                )

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "Vet Escalation & Dosage Safety: ${result.whenToContactVet} Always verify exact drug dosages and meat/milk withdrawal periods with a registered veterinary professional.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isSaved) {
                        OutlinedButton(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("saved_case_badge")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdded,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Saved to Offline Field Log")
                        }
                    } else {
                        val saveInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSaveCase()
                            },
                            interactionSource = saveInteraction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .pressScaleEffect(saveInteraction)
                                .testTag("save_case_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkBorder,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Save Diagnosis to Field Log")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val summary = buildShareableSummary(result)
                            clipboardManager.setText(AnnotatedString(summary))
                            onCopySummary?.invoke("Report copied — ready to share with a vet or DVS")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("copy_diagnosis_summary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Copy Summary for Vet / DVS")
                    }
                }

                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

private fun buildShareableSummary(result: DiagnosisResult): String {
    return buildString {
        appendLine("ZimVet AI Triage Report")
        appendLine("Condition: ${result.primaryDiagnosis} (${result.urgency.label})")
        if (result.isNotifiableZimbabwe) {
            appendLine("ALERT: Suspected Zimbabwe DVS Notifiable Disease")
        }
        appendLine("Assessment: ${result.clinicalReasoning}")
        if (result.immediateFirstAid.isNotEmpty()) {
            appendLine("Immediate Action: ${result.immediateFirstAid.joinToString("; ")}")
        }
        if (result.treatmentRecommendations.isNotEmpty()) {
            appendLine("Treatment Guidance: ${result.treatmentRecommendations.joinToString("; ")}")
        }
        append("Escalation: ${result.whenToContactVet}")
    }
}

@Composable
private fun ResultBulletSection(
    title: String,
    icon: ImageVector,
    tint: Color,
    items: List<String>
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            items.forEach { item ->
                Text(
                    text = "• $item",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}
