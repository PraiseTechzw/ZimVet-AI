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

    @Test
    fun goatWithBottleJawAndPaleGums_matchesWireworm() {
        val result = OfflineDiagnosticEngine.diagnoseOffline(
            species = AnimalSpecies.GOAT,
            selectedSymptoms = setOf("Pale gums / bottle jaw"),
            freeTextNotes = "Weak ewe lagging behind with white inner eyelids",
            hasPhotoAttached = false,
            catalog = ZimbabweVetSeedData.diseases
        )

        assertTrue(result.primaryDiagnosis.contains("Wireworm", ignoreCase = true))
        assertEquals(UrgencyLevel.URGENT, result.urgency)
        assertFalse(result.isFromAi)
    }

    @Test
    fun catWithSneezingAndMouthUlcers_matchesFelineCatFlu() {
        val result = OfflineDiagnosticEngine.diagnoseOffline(
            species = AnimalSpecies.CAT,
            selectedSymptoms = setOf("Sneezing & eye/nose discharge", "Mouth ulcers & drooling"),
            freeTextNotes = "Sticky yellow eye crusts and sneezing",
            hasPhotoAttached = false,
            catalog = ZimbabweVetSeedData.diseases
        )

        assertTrue(result.primaryDiagnosis.contains("Cat Flu", ignoreCase = true))
        assertEquals(UrgencyLevel.URGENT, result.urgency)
    }

    @Test
    fun pigWithPurpleSkinBlotches_matchesAfricanSwineFever() {
        val result = OfflineDiagnosticEngine.diagnoseOffline(
            species = AnimalSpecies.PIG,
            selectedSymptoms = setOf("High fever & huddled together", "Red/purple skin blotches on ears/belly"),
            freeTextNotes = "Fed untreated swill, sudden deaths",
            hasPhotoAttached = false,
            catalog = ZimbabweVetSeedData.diseases
        )

        assertTrue(result.primaryDiagnosis.contains("African Swine Fever", ignoreCase = true))
        assertTrue(result.isNotifiableZimbabwe)
        assertEquals(UrgencyLevel.EMERGENCY, result.urgency)
    }

    @Test
    fun poultryWithTwistedNeckAndGreenDiarrhea_matchesNewcastle() {
        val result = OfflineDiagnosticEngine.diagnoseOffline(
            species = AnimalSpecies.POULTRY,
            selectedSymptoms = setOf("Twisted neck / paralysis", "Greenish watery diarrhea"),
            freeTextNotes = "Gasping and high flock deaths",
            hasPhotoAttached = false,
            catalog = ZimbabweVetSeedData.diseases
        )

        assertTrue(result.primaryDiagnosis.contains("Newcastle", ignoreCase = true))
        assertTrue(result.isNotifiableZimbabwe)
        assertEquals(UrgencyLevel.EMERGENCY, result.urgency)
    }

    @Test
    fun seedCatalog_coversAllSevenSpeciesAndHasUniqueIds() {
        val diseases = ZimbabweVetSeedData.diseases
        assertEquals(diseases.size, diseases.map { it.id }.toSet().size)
        AnimalSpecies.entries.forEach { species ->
            val count = diseases.count { entity ->
                entity.speciesCsv.split(",").any { it.trim() == species.name }
            }
            assertTrue("Expected >= 2 offline diseases for ${species.name}, got $count", count >= 2)
        }
    }
}
