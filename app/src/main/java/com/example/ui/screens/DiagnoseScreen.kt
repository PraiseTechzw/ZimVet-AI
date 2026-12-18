package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AnimalSpecies
import com.example.ui.DiagnoseDraft
import com.example.ui.DiagnoseUiState
import com.example.ui.components.ConnectivityStatusPill
import com.example.ui.components.DiagnosisResultCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SpeciesSelectorRow
import com.example.ui.components.pressScaleEffect
import java.io.File
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiagnoseScreen(
    isOnline: Boolean,
    draft: DiagnoseDraft,
    uiState: DiagnoseUiState,
    onSelectSpecies: (AnimalSpecies) -> Unit,
    onUpdateAnimalLabel: (String) -> Unit,
    onUpdateProvince: (String) -> Unit,
    onToggleSymptom: (String) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onPhotoSelected: (Uri?) -> Unit,
    onRunAiDiagnosis: () -> Unit,
    onRunOfflineDiagnosis: () -> Unit,
    onSaveCase: () -> Unit,
    onCopySummary: (String) -> Unit,
    onClearForm: () -> Unit,
    onResetResult: () -> Unit,
    modifier: Modifier = Modifier,
    bottomClearance: Dp = 96.dp,
    cachedGuideCount: Int? = null,
    pendingSyncCount: Int? = null
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var cameraPermissionDeniedMessage by remember { mutableStateOf<String?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            onPhotoSelected(pendingCameraUri)
            cameraPermissionDeniedMessage = null
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionDeniedMessage = null
            runCatching {
                val uri = createTempCaptureUri(context)
                pendingCameraUri = uri
                takePictureLauncher.launch(uri)
            }.onFailure {
                cameraPermissionDeniedMessage =
                    "Camera is unavailable on this device. You can still pick a photo from Gallery or run symptom triage."
            }
        } else {
            cameraPermissionDeniedMessage =
                "Camera access was denied. You can still attach a photo using Gallery or enter symptoms below."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            cameraPermissionDeniedMessage = null
            onPhotoSelected(uri)
        }
    }

    val hasDraftContent = draft.selectedSymptoms.isNotEmpty() ||
        draft.clinicalNotes.isNotBlank() ||
        draft.animalLabel.isNotBlank() ||
        draft.photoUri != null ||
        uiState !is DiagnoseUiState.Idle

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isFieldRowCapable = maxWidth >= 440.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp),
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
                    cachedGuideCount = cachedGuideCount,
                    pendingSyncCount = pendingSyncCount
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Animal Disease Triage",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Attach a photo of lesions, eyes, ticks, or droppings and select observed symptoms.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (hasDraftContent) {
                        TextButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClearForm()
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("clear_diagnose_form_button")
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StepHeader(stepNumber = "1", title = "Animal Species")
                    SpeciesSelectorRow(
                        selected = draft.selectedSpecies,
                        onSelect = onSelectSpecies
                    )
                }
            }

            item {
                PhotoCaptureCard(
                    photoUri = draft.photoUri,
                    isOnline = isOnline,
                    permissionMessage = cameraPermissionDeniedMessage,
                    onTakePhoto = {
                        val hasCameraPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasCameraPerm) {
                            runCatching {
                                val uri = createTempCaptureUri(context)
                                pendingCameraUri = uri
                                takePictureLauncher.launch(uri)
                            }.onFailure {
                                cameraPermissionDeniedMessage =
                                    "Camera is unavailable on this device. Try picking a photo from Gallery instead."
                            }
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onPickFromGallery = {
                        runCatching {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }.onFailure {
                            cameraPermissionDeniedMessage =
                                "Photo picker is unavailable on this device."
                        }
                    },
                    onRemovePhoto = { onPhotoSelected(null) }
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StepHeader(
                            stepNumber = "2",
                            title = "Observed Symptoms (${draft.selectedSpecies.label})"
                        )
                        if (draft.selectedSymptoms.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "${draft.selectedSymptoms.size} selected",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        draft.selectedSpecies.quickSymptoms.forEach { symptom ->
                            val isSelected = symptom in draft.selectedSymptoms
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSymptom(symptom)
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("symptom_chip_${symptom.hashCode()}"),
                                label = {
                                    Text(
                                        text = symptom,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StepHeader(stepNumber = "3", title = "Field Details")
                    val glassFieldColors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f)
                    )
                    val fieldShape = RoundedCornerShape(18.dp)
                    if (isFieldRowCapable) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = draft.animalLabel,
                                onValueChange = onUpdateAnimalLabel,
                                label = { Text("Animal ID / Name") },
                                placeholder = { Text("e.g. Heifer #14") },
                                shape = fieldShape,
                                colors = glassFieldColors,
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("animal_label_input")
                            )
                            OutlinedTextField(
                                value = draft.provinceOrArea,
                                onValueChange = onUpdateProvince,
                                label = { Text("District / Province") },
                                placeholder = { Text("e.g. Masvingo") },
                                shape = fieldShape,
                                colors = glassFieldColors,
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("province_input")
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = draft.animalLabel,
                            onValueChange = onUpdateAnimalLabel,
                            label = { Text("Animal ID / Name") },
                            placeholder = { Text("e.g. Heifer #14") },
                            shape = fieldShape,
                            colors = glassFieldColors,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("animal_label_input")
                        )
                        OutlinedTextField(
                            value = draft.provinceOrArea,
                            onValueChange = onUpdateProvince,
                            label = { Text("District / Province") },
                            placeholder = { Text("e.g. Masvingo") },
                            shape = fieldShape,
                            colors = glassFieldColors,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("province_input")
                        )
                    }
                    OutlinedTextField(
                        value = draft.clinicalNotes,
                        onValueChange = onUpdateNotes,
                        label = { Text("Additional signs, duration, or herd count") },
                        placeholder = { Text("e.g. Started 2 days ago, 3 cows affected, brown ticks in ears") },
                        shape = fieldShape,
                        colors = glassFieldColors,
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clinical_notes_input")
                    )
                }
            }

            item {
                val aiInteraction = remember { MutableInteractionSource() }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRunAiDiagnosis()
                        },
                        enabled = isOnline && uiState !is DiagnoseUiState.Loading,
                        interactionSource = aiInteraction,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .pressScaleEffect(aiInteraction)
                            .testTag("diagnose_ai_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isOnline) "Run Smart Vet AI Diagnosis" else "Smart Vet AI Unavailable Offline",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRunOfflineDiagnosis()
                        },
                        enabled = uiState !is DiagnoseUiState.Loading,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("diagnose_offline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Run Offline Rural Diagnosis (No Signal Needed)")
                    }
                }
            }

            item {
                AnimatedContent(
                    targetState = uiState,
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { it / 10 }) togetherWith fadeOut(tween(150))
                    },
                    label = "diagnose_state_transition"
                ) { state ->
                    when (state) {
                        is DiagnoseUiState.Idle -> Box(Modifier.fillMaxWidth())
                        is DiagnoseUiState.Loading -> {
                            LiquidGlassCard(
                                shape = RoundedCornerShape(24.dp),
                                elevation = 8.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                    Column {
                                        Text(
                                            text = state.modeLabel,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Evaluating Zimbabwe clinical signs & treatment protocols...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        is DiagnoseUiState.Error -> {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = "Could Not Complete Check",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = onRunOfflineDiagnosis,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("error_fallback_offline_button")
                                        ) {
                                            Text("Use Offline Engine")
                                        }
                                        OutlinedButton(
                                            onClick = onResetResult,
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Dismiss")
                                        }
                                    }
                                }
                            }
                        }

                        is DiagnoseUiState.Success -> {
                            DiagnosisResultCard(
                                result = state.result,
                                isSaved = state.savedCaseId != null,
                                onSaveCase = onSaveCase,
                                onCopySummary = onCopySummary
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StepHeader(stepNumber: String, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = MaterialTheme.shapes.small
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall
        )
    }
}

@Composable
private fun PhotoCaptureCard(
    photoUri: Uri?,
    isOnline: Boolean,
    permissionMessage: String?,
    onTakePhoto: () -> Unit,
    onPickFromGallery: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier.animateContentSize(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ),
        shape = RoundedCornerShape(24.dp),
        elevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Photo Identification (Optional)",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = if (isOnline) {
                        "ZimVet AI inspects wounds, lumps, ticks, eyes, or droppings."
                    } else {
                        "Offline mode saves photos in your field log until signal returns."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (photoUri != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(MaterialTheme.shapes.medium)
                ) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = stringResource(R.string.cd_captured_photo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = if (isOnline) "Ready for AI visual inspection" else "Saved for offline field log",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                    ) {
                        IconButton(
                            onClick = onRemovePhoto,
                            modifier = Modifier.testTag("remove_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove attached photo",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddAPhoto,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Take a clear close-up photo in natural daylight for faster visual screening.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!permissionMessage.isNullOrBlank()) {
                Text(
                    text = permissionMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onTakePhoto,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("take_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Take Photo")
                }

                OutlinedButton(
                    onClick = onPickFromGallery,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_gallery_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery")
                }
            }
        }
    }
}

private fun createTempCaptureUri(context: Context): Uri {
    val dir = File(context.cacheDir, "captures").apply { mkdirs() }
    val file = File(dir, "capture_${UUID.randomUUID()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
}
