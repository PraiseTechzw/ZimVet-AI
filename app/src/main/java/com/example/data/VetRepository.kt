package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.example.data.local.CaseLogDao
import com.example.data.local.CaseLogEntity
import com.example.data.local.DiseaseDao
import com.example.data.local.DiseaseEntity
import com.example.data.local.OfflineDiagnosticEngine
import com.example.data.local.ZimbabweVetSeedData
import com.example.data.model.AnimalSpecies
import com.example.data.model.DiagnosisResult
import com.example.data.remote.FirebaseAiVetService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class VetRepository(
    private val context: Context,
    private val diseaseDao: DiseaseDao,
    private val caseLogDao: CaseLogDao,
    private val aiService: FirebaseAiVetService
) {
    val diseasesFlow: Flow<List<DiseaseEntity>> = diseaseDao.observeAllDiseases()
    val caseLogsFlow: Flow<List<CaseLogEntity>> = caseLogDao.observeAllCases()

    suspend fun ensureSeeded() {
        withContext(Dispatchers.IO) {
            if (diseaseDao.countDiseases() < ZimbabweVetSeedData.diseases.size) {
                diseaseDao.insertAll(ZimbabweVetSeedData.diseases)
            }
        }
    }

    suspend fun diagnoseWithAi(
        species: AnimalSpecies,
        selectedSymptoms: Set<String>,
        clinicalNotes: String,
        provinceOrArea: String,
        photoUri: Uri?
    ): DiagnosisResult {
        val bitmap = withContext(Dispatchers.IO) {
            photoUri?.let { decodeScaledBitmap(it, maxDimension = 1024) }
        }
        return aiService.diagnoseAnimal(
            species = species,
            selectedSymptoms = selectedSymptoms,
            clinicalNotes = clinicalNotes,
            provinceOrArea = provinceOrArea,
            photoBitmap = bitmap
        )
    }

    suspend fun diagnoseOffline(
        species: AnimalSpecies,
        selectedSymptoms: Set<String>,
        clinicalNotes: String,
        hasPhotoAttached: Boolean
    ): DiagnosisResult {
        val catalog = withContext(Dispatchers.IO) {
            ensureSeeded()
            diseaseDao.getAllDiseasesOnce()
        }
        return OfflineDiagnosticEngine.diagnoseOffline(
            species = species,
            selectedSymptoms = selectedSymptoms,
            freeTextNotes = clinicalNotes,
            hasPhotoAttached = hasPhotoAttached,
            catalog = catalog
        )
    }

    suspend fun streamPreventativePlan(
        species: AnimalSpecies,
        province: String,
        season: String,
        herdDetails: String,
        onPartialUpdate: (String) -> Unit
    ): String {
        return aiService.streamPreventativePlan(
            species = species,
            province = province,
            season = season,
            herdDetails = herdDetails,
            onPartialUpdate = onPartialUpdate
        )
    }

    suspend fun saveCaseLog(
        species: AnimalSpecies,
        animalLabel: String,
        selectedSymptoms: Set<String>,
        additionalNotes: String,
        result: DiagnosisResult,
        photoUri: Uri?
    ): Long {
        return withContext(Dispatchers.IO) {
            val savedPhotoPath = photoUri?.let { persistCompressedPhoto(it) }
            val entity = CaseLogEntity(
                species = species.name,
                animalLabel = animalLabel.ifBlank { "${species.label} Case" },
                symptomsEntered = selectedSymptoms.joinToString(", "),
                additionalNotes = additionalNotes,
                primaryDiagnosis = result.primaryDiagnosis,
                confidenceLabel = result.confidenceLabel,
                urgency = result.urgency.name,
                isNotifiable = result.isNotifiableZimbabwe,
                isAiDiagnosis = result.isFromAi,
                clinicalReasoning = result.clinicalReasoning,
                imageObservations = result.imageObservations,
                treatmentSummary = result.treatmentRecommendations.joinToString("\n• ", prefix = "• "),
                preventionSummary = result.preventativeTips.joinToString("\n• ", prefix = "• "),
                localPhotoPath = savedPhotoPath,
                followUpNotes = "",
                isPendingSync = !result.isFromAi
            )
            caseLogDao.insertCase(entity)
        }
    }

    suspend fun syncPendingCaseWithAi(caseLog: CaseLogEntity): CaseLogEntity {
        val species = runCatching { AnimalSpecies.valueOf(caseLog.species) }
            .getOrDefault(AnimalSpecies.CATTLE)
        val symptoms = caseLog.symptomsEntered
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        val bitmap = withContext(Dispatchers.IO) {
            caseLog.localPhotoPath?.takeIf { File(it).exists() }?.let { path ->
                runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
            }
        }

        val updatedResult = try {
            aiService.diagnoseAnimal(
                species = species,
                selectedSymptoms = symptoms,
                clinicalNotes = caseLog.additionalNotes,
                provinceOrArea = "Rural Zimbabwe",
                photoBitmap = bitmap
            )
        } finally {
            bitmap?.recycle()
        }

        val updatedEntity = caseLog.copy(
            primaryDiagnosis = updatedResult.primaryDiagnosis,
            confidenceLabel = updatedResult.confidenceLabel,
            urgency = updatedResult.urgency.name,
            isNotifiable = updatedResult.isNotifiableZimbabwe,
            isAiDiagnosis = true,
            clinicalReasoning = updatedResult.clinicalReasoning,
            imageObservations = updatedResult.imageObservations,
            treatmentSummary = updatedResult.treatmentRecommendations.joinToString("\n• ", prefix = "• "),
            preventionSummary = updatedResult.preventativeTips.joinToString("\n• ", prefix = "• "),
            isPendingSync = false
        )

        withContext(Dispatchers.IO) {
            caseLogDao.updateCase(updatedEntity)
        }
        return updatedEntity
    }

    suspend fun updateSyncStatus(caseId: Long, isPending: Boolean) {
        withContext(Dispatchers.IO) {
            caseLogDao.updateSyncStatus(caseId, isPending)
        }
    }

    suspend fun updateFollowUpNotes(caseId: Long, notes: String) {
        withContext(Dispatchers.IO) {
            caseLogDao.updateFollowUpNotes(caseId, notes)
        }
    }

    suspend fun deleteCase(caseId: Long, localPhotoPath: String?) {
        withContext(Dispatchers.IO) {
            caseLogDao.deleteCaseById(caseId)
            if (!localPhotoPath.isNullOrBlank()) {
                runCatching { File(localPhotoPath).delete() }
            }
        }
    }

    private fun decodeScaledBitmap(uri: Uri, maxDimension: Int): Bitmap? {
        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return null

            var sampleSize = 1
            while (origW / sampleSize > maxDimension * 2 || origH / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val rotated = applyExifOrientation(uri, decoded)
            val maxEdge = maxOf(rotated.width, rotated.height)
            if (maxEdge <= maxDimension) {
                rotated
            } else {
                val scale = maxDimension.toFloat() / maxEdge.toFloat()
                val targetW = (rotated.width * scale).toInt().coerceAtLeast(1)
                val targetH = (rotated.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(rotated, targetW, targetH, true).also {
                    if (it !== rotated) rotated.recycle()
                }
            }
        }.getOrNull()
    }

    private fun applyExifOrientation(uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap

        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
            if (it !== bitmap) bitmap.recycle()
        }
    }

    private fun persistCompressedPhoto(uri: Uri): String? {
        return runCatching {
            val bitmap = decodeScaledBitmap(uri, maxDimension = 1280) ?: return null
            val dir = File(context.filesDir, "case_photos").apply { mkdirs() }
            val file = File(dir, "case_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            bitmap.recycle()
            file.absolutePath
        }.getOrNull()
    }
}
