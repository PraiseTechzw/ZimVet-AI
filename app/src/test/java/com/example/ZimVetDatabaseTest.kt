package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CaseLogEntity
import com.example.data.local.ZimVetDatabase
import com.example.data.local.ZimbabweVetSeedData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ZimVetDatabaseTest {

    private lateinit var database: ZimVetDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, ZimVetDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun seedDiseasesAndCaseLogCrud_worksEndToEnd() = runBlocking {
        val diseaseDao = database.diseaseDao()
        val caseLogDao = database.caseLogDao()

        diseaseDao.insertAll(ZimbabweVetSeedData.diseases)
        assertEquals(ZimbabweVetSeedData.diseases.size, diseaseDao.countDiseases())

        val insertedId = caseLogDao.insertCase(
            CaseLogEntity(
                species = "CATTLE",
                animalLabel = "Heifer #12",
                symptomsEntered = "Swollen lymph nodes",
                additionalNotes = "Brown ticks in ears",
                primaryDiagnosis = "Theileriosis (January Disease)",
                confidenceLabel = "High Match",
                urgency = "EMERGENCY",
                isNotifiable = true,
                isAiDiagnosis = false,
                clinicalReasoning = "Matches brown ear tick fever.",
                imageObservations = "No photo",
                treatmentSummary = "• Butalex early",
                preventionSummary = "• Weekly dipping",
                localPhotoPath = null,
                followUpNotes = ""
            )
        )

        val aiCaseId = caseLogDao.insertCase(
            CaseLogEntity(
                species = "GOAT",
                animalLabel = "Doe #4",
                symptomsEntered = "Mouth scabs",
                additionalNotes = "",
                primaryDiagnosis = "Orf (Contagious Ecthyma)",
                confidenceLabel = "High Confidence",
                urgency = "ROUTINE",
                isNotifiable = false,
                isAiDiagnosis = true,
                clinicalReasoning = "Characteristic labial scabs.",
                imageObservations = "Crusty lesions around lips",
                treatmentSummary = "• Soft feed & antiseptic",
                preventionSummary = "• Isolate affected kids",
                localPhotoPath = null,
                followUpNotes = ""
            )
        )

        var cases = caseLogDao.observeAllCases().first()
        assertEquals(2, cases.size)
        val offlineCase = cases.first { it.id == insertedId }
        val aiCase = cases.first { it.id == aiCaseId }
        assertEquals("Heifer #12", offlineCase.animalLabel)
        assertTrue(offlineCase.isPendingSync)
        assertFalse(aiCase.isPendingSync)

        caseLogDao.updateFollowUpNotes(insertedId, "Dipped and gave Butalex 10ml IM")
        caseLogDao.updateSyncStatus(insertedId, isPending = false)
        cases = caseLogDao.observeAllCases().first()
        val updatedOffline = cases.first { it.id == insertedId }
        assertEquals("Dipped and gave Butalex 10ml IM", updatedOffline.followUpNotes)
        assertFalse(updatedOffline.isPendingSync)

        caseLogDao.updateCase(
            updatedOffline.copy(
                isAiDiagnosis = true,
                confidenceLabel = "Vet AI Verified",
                isPendingSync = false
            )
        )
        cases = caseLogDao.observeAllCases().first()
        assertTrue(cases.first { it.id == insertedId }.isAiDiagnosis)
        assertEquals("Vet AI Verified", cases.first { it.id == insertedId }.confidenceLabel)

        caseLogDao.deleteCaseById(insertedId)
        caseLogDao.deleteCaseById(aiCaseId)
        cases = caseLogDao.observeAllCases().first()
        assertTrue(cases.isEmpty())
    }
}
