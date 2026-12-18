package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DiseaseEntity
import com.example.data.model.AnimalSpecies
import com.example.data.model.DiseaseCategory
import com.example.data.model.UrgencyLevel
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.UrgencyAndNotifiableRow
import com.example.ui.components.speciesIconRes
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonContainer
import com.example.ui.theme.AlertOnCrimsonContainer
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.UrgentAmber

@Composable
internal fun DiseaseDetailSheetContent(
    disease: DiseaseEntity,
    onCheckSymptoms: () -> Unit,
    onCopySummary: (String) -> Unit,
    onClose: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val clipboardManager = LocalClipboardManager.current
    val darkTheme = isSystemInDarkTheme()

    val urgency = runCatching { UrgencyLevel.valueOf(disease.urgency) }
        .getOrDefault(UrgencyLevel.URGENT)
    val categoryLabel = runCatching { DiseaseCategory.valueOf(disease.category).label }
        .getOrDefault(disease.category)
    val speciesList = remember(disease.speciesCsv) {
        disease.speciesCsv.split(",").mapNotNull { key ->
            runCatching { AnimalSpecies.valueOf(key.trim()) }.getOrNull()
        }
    }
    val primarySpecies = speciesList.firstOrNull() ?: AnimalSpecies.CATTLE
    val speciesNames = speciesList.joinToString(" • ") { it.label }
    val symptoms = remember(disease.keySymptomsPipe) {
        disease.keySymptomsPipe.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    }

    val urgencyTint = when (urgency) {
        UrgencyLevel.EMERGENCY -> AlertCrimson
        UrgencyLevel.URGENT -> UrgentAmber
        UrgencyLevel.ROUTINE -> SafeEmerald
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidGlassCard(
            shape = RoundedCornerShape(26.dp),
            tintColor = urgencyTint,
            rimAccentColor = urgencyTint,
            strong = true,
            elevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                Color.White.copy(alpha = if (darkTheme) 0.28f else 0.9f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = speciesIconRes(primarySpecies)),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = disease.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${disease.localNameHint}  ·  $categoryLabel",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (speciesNames.isNotBlank()) {
                            Text(
                                text = "Affects: $speciesNames",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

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
                    isNotifiable = disease.isNotifiable,
                    isZoonotic = disease.isZoonotic
                )
            }
        }

        if (disease.isZoonotic) {
            Surface(
                color = AlertCrimsonContainer.copy(alpha = 0.85f),
                contentColor = AlertOnCrimsonContainer,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Zoonotic Risk: Can spread to humans. Wear gloves, wash thoroughly, and do not handle carcasses or raw milk unprotected.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        ClinicalGlassSection(
            title = "Overview & Seasonality",
            icon = Icons.Rounded.CalendarMonth,
            accentColor = MaterialTheme.colorScheme.primary
        ) {
            Text(
                text = disease.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = CircleShape
            ) {
                Text(
                    text = "Peak Season: ${disease.seasonality}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        ClinicalGlassSection(
            title = "Key Symptoms to Watch For",
            icon = Icons.Rounded.Checklist,
            accentColor = MaterialTheme.colorScheme.primary
        ) {
            symptoms.forEach { symptom ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = symptom,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        ClinicalGlassSection(
            title = "Visual Signs & Inspection",
            icon = Icons.Rounded.Visibility,
            accentColor = MaterialTheme.colorScheme.tertiary
        ) {
            Text(
                text = disease.visualSigns,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        ClinicalGlassSection(
            title = "Immediate Action & Isolation",
            icon = Icons.Rounded.LocalHospital,
            accentColor = UrgentAmber,
            tintColor = UrgentAmber
        ) {
            Text(
                text = disease.immediateAction,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        ClinicalGlassSection(
            title = "Treatment Guidance",
            icon = Icons.Rounded.Medication,
            accentColor = ForestPrimary,
            tintColor = ForestPrimary
        ) {
            Text(
                text = disease.treatmentProtocol,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        ClinicalGlassSection(
            title = "Preventative Care & Dipping",
            icon = Icons.Rounded.Shield,
            accentColor = SafeEmerald,
            tintColor = SafeEmerald
        ) {
            Text(
                text = disease.preventativeCare,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        ClinicalGlassSection(
            title = "Zimbabwe DVS Advisory",
            icon = Icons.Rounded.ReportProblem,
            accentColor = if (disease.isNotifiable) AlertCrimson else MaterialTheme.colorScheme.secondary,
            tintColor = if (disease.isNotifiable) AlertCrimson else MaterialTheme.colorScheme.secondary
        ) {
            Text(
                text = disease.zimbabweDvsNote,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckSymptoms()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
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

            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    clipboardManager.setText(AnnotatedString(buildDiseaseGuideSummary(disease, speciesNames)))
                    onCopySummary("Disease guide copied — ready to share")
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("guide_detail_copy_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Copy Guide Summary")
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ClinicalGlassSection(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    tintColor: Color? = null,
    content: @Composable () -> Unit
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(22.dp),
        tintColor = tintColor,
        rimAccentColor = accentColor,
        elevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accentColor
                )
            }
            content()
        }
    }
}

private fun buildDiseaseGuideSummary(
    disease: DiseaseEntity,
    speciesNames: String
): String {
    return buildString {
        appendLine("ZimVet AI — ${disease.name} (${disease.localNameHint})")
        if (speciesNames.isNotBlank()) appendLine("Species: $speciesNames")
        appendLine("Urgency: ${disease.urgency}${if (disease.isNotifiable) " | DVS NOTIFIABLE" else ""}")
        appendLine("Overview: ${disease.summary}")
        appendLine("Key Symptoms: ${disease.keySymptomsPipe.split("|").joinToString(", ")}")
        appendLine("Immediate Action: ${disease.immediateAction}")
        appendLine("Treatment: ${disease.treatmentProtocol}")
        appendLine("Prevention: ${disease.preventativeCare}")
        append("DVS Note: ${disease.zimbabweDvsNote}")
    }
}
