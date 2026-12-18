package com.example.data.local

import com.example.data.model.AnimalSpecies
import com.example.data.model.DiagnosisResult
import com.example.data.model.UrgencyLevel

object OfflineDiagnosticEngine {

    private val keywordBoosts: Map<String, List<String>> = mapOf(
        "january_disease_theileriosis" to listOf("ear", "lymph", "froth", "foam", "brown tick", "january", "chibububu", "cloudy eye", "breathing"),
        "heartwater_cowdriosis" to listOf("circling", "paddle", "paddling", "nervous", "shiver", "bont", "convuls", "head press", "stiff", "high step"),
        "redwater_babesiosis" to listOf("red urine", "coffee", "tea", "blood urine", "blue tick", "pale", "yellow", "wetso", "jaundice"),
        "anaplasmosis_gall_sickness" to listOf("yellow", "constipat", "hard dung", "gall", "nyongo", "pale", "anemia"),
        "foot_and_mouth_disease" to listOf("drool", "saliva", "blister", "mouth", "tongue", "hoof", "hooves", "lame", "limp", "fmd", "matama"),
        "lumpy_skin_disease" to listOf("lump", "nodule", "bump", "skin", "mapundu", "fly", "flies", "scab"),
        "blackleg_quarter_evil" to listOf("crackl", "thigh", "shoulder", "hot leg", "swollen leg", "lame", "young", "chibere"),
        "anthrax" to listOf("sudden death", "bleed", "blood from nose", "anus", "bloat", "carcass", "chiropa", "tarry"),
        "mastitis" to listOf("udder", "teat", "milk", "clot", "flake", "zamu", "kick"),
        "pulpy_kidney_enterotoxaemia" to listOf("kid", "lamb", "sudden death", "lush", "grain", "diarrhea", "convuls"),
        "orf_contagious_ecthyma" to listOf("crust", "scab", "lip", "mouth", "muzzle", "teat", "mavara"),
        "newcastle_disease" to listOf("twist", "neck", "green", "gasp", "rattl", "chibhebhe", "paralys", "die", "mortality"),
        "coccidiosis" to listOf("bloody dropping", "bloody diarrhea", "huddle", "ruffle", "wet litter", "chick"),
        "fowl_pox" to listOf("wart", "comb", "wattle", "scab", "mosquito", "eye"),
        "african_swine_fever" to listOf("purple", "blotch", "ear", "belly", "swill", "pig", "bloody", "huddle"),
        "canine_parvovirus" to listOf("bloody", "vomit", "puppy", "smell", "foul", "dehydrat", "parvo"),
        "canine_biliary_ehrlichia" to listOf("tick", "pale gum", "yellow gum", "biliary", "ehrlichia", "orange urine", "nosebleed", "letharg"),
        "rabies" to listOf("aggress", "bite", "drool", "jaw", "paralys", "chimbwambwa", "rabies", "bellow", "swallow"),
        "haemonchosis_wireworm" to listOf("bottle jaw", "pale gum", "wireworm", "haemonchus", "famacha", "eyelid", "anemia", "worm"),
        "sarcoptic_mange" to listOf("mange", "hair loss", "itch", "crust", "ear mite", "scratch", "scaly", "kukwenya"),
        "feline_upper_respiratory" to listOf("sneez", "cat flu", "eye discharge", "nose discharge", "mouth ulcer", "squint", "crusted eye"),
        "feline_panleukopenia" to listOf("kitten", "vomit", "diarrhea", "panleukopenia", "feline", "dehydrat")
    )

    fun diagnoseOffline(
        species: AnimalSpecies,
        selectedSymptoms: Set<String>,
        freeTextNotes: String,
        hasPhotoAttached: Boolean,
        catalog: List<DiseaseEntity>
    ): DiagnosisResult {
        val speciesCatalog = catalog.filter { entity ->
            entity.speciesCsv.split(",").any { it.trim() == species.name }
        }.ifEmpty { catalog }

        val normalizedQueryTokens = (selectedSymptoms.joinToString(" ") + " " + freeTextNotes)
            .lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 }
            .toSet()

        val combinedText = (selectedSymptoms.joinToString(" ") + " " + freeTextNotes).lowercase()

        val scored = speciesCatalog.map { disease ->
            var score = 0
            val symptoms = disease.keySymptomsPipe.split("|")
            symptoms.forEach { symptom ->
                val lowerSymptom = symptom.lowercase()
                if (selectedSymptoms.any { it.equals(symptom, ignoreCase = true) }) {
                    score += 12
                } else {
                    val symptomWords = lowerSymptom.split(Regex("[^a-z0-9]+")).filter { it.length >= 4 }
                    val overlap = symptomWords.count { it in normalizedQueryTokens }
                    score += overlap * 4
                }
            }

            keywordBoosts[disease.id].orEmpty().forEach { keyword ->
                if (keyword in combinedText) {
                    score += 8
                }
            }

            disease to score
        }.sortedByDescending { it.second }

        val topPair = scored.firstOrNull()
        val topDisease = topPair?.first
        val topScore = topPair?.second ?: 0

        if (topDisease == null || topScore == 0) {
            return DiagnosisResult(
                primaryDiagnosis = "Insufficient Offline Symptom Match (${species.label})",
                confidenceLabel = "Low Confidence (Offline)",
                urgency = UrgencyLevel.URGENT,
                isNotifiableZimbabwe = false,
                clinicalReasoning = "No strong match was found in the offline Zimbabwe disease database for the entered notes. Select specific symptom chips above or connect to the internet for Smart Vet AI photo and clinical analysis.",
                imageObservations = if (hasPhotoAttached) {
                    "Photo saved locally. Visual AI inspection requires an internet connection; attach or re-run when mobile data returns."
                } else {
                    "No photo attached."
                },
                differentialDiagnoses = speciesCatalog.take(3).map { it.name },
                immediateFirstAid = listOf(
                    "Isolate the sick ${species.label.lowercase()} in a shaded, clean area with fresh drinking water.",
                    "Check body temperature, gums/eyes for paleness or jaundice, and inspect ears/groin for ticks.",
                    "Prevent herd movement until a veterinary officer or paravet examines the animal."
                ),
                treatmentRecommendations = listOf(
                    "Avoid giving random leftover antibiotics without confirming the cause.",
                    "Provide oral electrolytes/clean water if dehydrated or scouring."
                ),
                preventativeTips = listOf(
                    "Keep up with weekly summer / fortnightly winter dipping and annual core vaccinations.",
                    "Consult your local DVS Veterinary Extension Officer or Vet clinic."
                ),
                whenToContactVet = "Contact a vet immediately if there is high fever, severe breathing difficulty, inability to stand, or multiple animals affected.",
                isFromAi = false
            )
        }

        val confidence = when {
            topScore >= 24 -> "High Match (Offline Engine)"
            topScore >= 12 -> "Moderate Match (Offline Engine)"
            else -> "Possible Match (Offline Engine)"
        }

        val differentials = scored.drop(1).filter { it.second > 0 }.take(3).map {
            "${it.first.name} (${it.first.localNameHint})"
        }.ifEmpty {
            speciesCatalog.filter { it.id != topDisease.id }.take(2).map { it.name }
        }

        val urgency = runCatching { UrgencyLevel.valueOf(topDisease.urgency) }
            .getOrDefault(UrgencyLevel.URGENT)

        return DiagnosisResult(
            primaryDiagnosis = "${topDisease.name} (${topDisease.localNameHint})",
            confidenceLabel = confidence,
            urgency = urgency,
            isNotifiableZimbabwe = topDisease.isNotifiable,
            clinicalReasoning = "${topDisease.summary} Visual signs to check: ${topDisease.visualSigns}",
            imageObservations = if (hasPhotoAttached) {
                "Photo attached and stored locally. Offline Rural Mode cannot inspect pixels visually—verify physical signs above or re-run Smart Vet AI when signal is available."
            } else {
                "Evaluated via offline symptom engine (no photo attached)."
            },
            differentialDiagnoses = differentials,
            immediateFirstAid = topDisease.immediateAction.split(". ").map { it.trim().trimEnd('.') }.filter { it.isNotBlank() },
            treatmentRecommendations = topDisease.treatmentProtocol.split(". ").map { it.trim().trimEnd('.') }.filter { it.isNotBlank() },
            preventativeTips = topDisease.preventativeCare.split(". ").map { it.trim().trimEnd('.') }.filter { it.isNotBlank() },
            whenToContactVet = topDisease.zimbabweDvsNote,
            isFromAi = false
        )
    }
}
