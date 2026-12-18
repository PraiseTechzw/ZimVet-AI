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

        var cases = caseLogDao.observeAllCases().first()
        assertEquals(1, cases.size)
        assertEquals("Heifer #12", cases.first().animalLabel)

        caseLogDao.updateFollowUpNotes(insertedId, "Dipped and gave Butalex 10ml IM")
        cases = caseLogDao.observeAllCases().first()
        assertEquals("Dipped and gave Butalex 10ml IM", cases.first().followUpNotes)

        caseLogDao.deleteCaseById(insertedId)
        cases = caseLogDao.observeAllCases().first()
        assertTrue(cases.isEmpty())
    }
}
