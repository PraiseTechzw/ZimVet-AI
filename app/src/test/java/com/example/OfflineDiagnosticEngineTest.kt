package com.example

import com.example.data.local.OfflineDiagnosticEngine
import com.example.data.local.ZimbabweVetSeedData
import com.example.data.model.AnimalSpecies
import com.example.data.model.UrgencyLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineDiagnosticEngineTest {

    @Test
    fun cattleWithSwollenLymphNodesAndBrownTicks_matchesJanuaryDisease() {
        val result = OfflineDiagnosticEngine.diagnoseOffline(
            species = AnimalSpecies.CATTLE,
            selectedSymptoms = setOf("High fever & dullness", "Swollen lymph nodes", "Heavy tick infestation"),
            freeTextNotes = "Brown ticks inside ears and frothy nasal discharge",
            hasPhotoAttached = false,
            catalog = ZimbabweVetSeedData.diseases
        )

        assertTrue(result.primaryDiagnosis.contains("Theileriosis", ignoreCase = true))
        assertEquals(UrgencyLevel.EMERGENCY, result.urgency)
        assertTrue(result.isNotifiableZimbabwe)
        assertFalse(result.isFromAi)
    }

    @Test
    fun puppyWithBloodyDiarrheaAndVomiting_matchesParvo() {
        val result = OfflineDiagnosticEngine.diagnoseOffline(
            species = AnimalSpecies.DOG,
            selectedSymptoms = setOf("Bloody foul-smelling diarrhea", "Severe vomiting & dehydration"),
            freeTextNotes = "3 month old unvaccinated puppy",
            hasPhotoAttached = true,
            catalog = ZimbabweVetSeedData.diseases
        )

        assertTrue(result.primaryDiagnosis.contains("Parvovirus", ignoreCase = true))
        assertEquals(UrgencyLevel.EMERGENCY, result.urgency)
        assertTrue(result.imageObservations.contains("Offline", ignoreCase = true))
    }

    @Test
    fun cattleSuddenDeathWithUnclottedBlood_flagsAnthraxNotifiable() {
        val result = OfflineDiagnosticEngine.diagnoseOffline(
            species = AnimalSpecies.CATTLE,
            selectedSymptoms = setOf("Sudden death / bleeding"),
            freeTextNotes = "Dark tarry blood oozing from nose and anus",
            hasPhotoAttached = false,
            catalog = ZimbabweVetSeedData.diseases
        )

        assertTrue(result.primaryDiagnosis.contains("Anthrax", ignoreCase = true))
        assertTrue(result.isNotifiableZimbabwe)
        assertEquals(UrgencyLevel.EMERGENCY, result.urgency)
    }
}
