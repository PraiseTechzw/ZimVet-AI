package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diseases")
data class DiseaseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val localNameHint: String,
    val speciesCsv: String,
    val category: String,
    val urgency: String,
    val isNotifiable: Boolean,
    val isZoonotic: Boolean,
    val summary: String,
    val keySymptomsPipe: String,
    val visualSigns: String,
    val immediateAction: String,
    val treatmentProtocol: String,
    val preventativeCare: String,
    val zimbabweDvsNote: String,
    val seasonality: String
)

@Entity(tableName = "case_logs")
data class CaseLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val species: String,
    val animalLabel: String,
    val symptomsEntered: String,
    val additionalNotes: String,
    val primaryDiagnosis: String,
    val confidenceLabel: String,
    val urgency: String,
    val isNotifiable: Boolean,
    val isAiDiagnosis: Boolean,
    val clinicalReasoning: String,
    val imageObservations: String,
    val treatmentSummary: String,
    val preventionSummary: String,
    val localPhotoPath: String?,
    val followUpNotes: String,
    val isPendingSync: Boolean = !isAiDiagnosis,
    val createdAtMillis: Long = System.currentTimeMillis()
)
