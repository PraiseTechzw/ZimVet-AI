package com.example.data.model

enum class AnimalSpecies(
    val label: String,
    val isLivestock: Boolean,
    val quickSymptoms: List<String>
) {
    CATTLE(
        label = "Cattle",
        isLivestock = true,
        quickSymptoms = listOf(
            "High fever & dullness",
            "Swollen lymph nodes",
            "Heavy tick infestation",
            "Red/coffee-colored urine",
            "Drooling & mouth/hoof blisters",
            "Skin nodules or lumps",
            "Swollen hot painful leg",
            "Sudden death / bleeding",
            "Watery or bloody diarrhea",
            "Swollen hard udder / clotted milk"
        )
    ),
    GOAT(
        label = "Goats",
        isLivestock = true,
        quickSymptoms = listOf(
            "High fever & shivering",
            "Nervous signs / circling / paddling",
            "Scabby crusts around mouth",
            "Sudden death in kids",
            "Watery or dark diarrhea",
            "Bont tick infestation",
            "Lameness & foot blisters",
            "Labored breathing / coughing",
            "Swollen udder",
            "Pale gums / bottle jaw"
        )
    ),
    SHEEP(
        label = "Sheep",
        isLivestock = true,
        quickSymptoms = listOf(
            "Sudden death in thriving lambs",
            "Nervous twitching / circling",
            "Pale gums / bottle jaw",
            "Swollen hot painful shoulder/thigh",
            "Scabs on lips & muzzle",
            "Bont tick infestation",
            "Diarrhea & weakness",
            "Nasal discharge"
        )
    ),
    POULTRY(
        label = "Poultry",
        isLivestock = true,
        quickSymptoms = listOf(
            "Twisted neck / paralysis",
            "Greenish watery diarrhea",
            "Bloody droppings",
            "Gasping / rattling breath",
            "Swollen face or eyes",
            "Scabs/warts on comb & wattles",
            "Ruffled feathers & huddling",
            "Sudden high flock mortality"
        )
    ),
    PIG(
        label = "Pigs",
        isLivestock = true,
        quickSymptoms = listOf(
            "High fever & huddled together",
            "Red/purple skin blotches on ears/belly",
            "Bloody diarrhea",
            "Sores on snout & hooves",
            "Sudden death",
            "Loss of appetite & vomiting",
            "Itchy crusty skin"
        )
    ),
    DOG(
        label = "Dogs",
        isLivestock = false,
        quickSymptoms = listOf(
            "Bloody foul-smelling diarrhea",
            "Severe vomiting & dehydration",
            "Pale or yellow gums",
            "High fever & lethargy",
            "Heavy tick infestation",
            "Behavior change / aggression / drooling",
            "Hair loss & crusty itchy skin",
            "Persistent dry cough"
        )
    ),
    CAT(
        label = "Cats",
        isLivestock = false,
        quickSymptoms = listOf(
            "Sneezing & eye/nose discharge",
            "Mouth ulcers & drooling",
            "Sudden aggression / paralysis",
            "Vomiting & diarrhea",
            "Hair loss & ear mites/crusts",
            "Lethargy & loss of appetite",
            "Abscess / bite wound"
        )
    )
}

enum class DiseaseCategory(val label: String) {
    TICK_BORNE("Tick-Borne"),
    VIRAL("Viral"),
    BACTERIAL("Bacterial"),
    PARASITIC("Parasitic"),
    METABOLIC("Udder & Other")
}

enum class UrgencyLevel(val label: String) {
    EMERGENCY("Emergency"),
    URGENT("Urgent"),
    ROUTINE("Routine")
}

data class DiagnosisResult(
    val primaryDiagnosis: String,
    val confidenceLabel: String,
    val urgency: UrgencyLevel,
    val isNotifiableZimbabwe: Boolean,
    val clinicalReasoning: String,
    val imageObservations: String,
    val differentialDiagnoses: List<String>,
    val immediateFirstAid: List<String>,
    val treatmentRecommendations: List<String>,
    val preventativeTips: List<String>,
    val whenToContactVet: String,
    val isFromAi: Boolean
)

data class PreventativeGuideSection(
    val id: String,
    val title: String,
    val subtitle: String,
    val audience: String,
    val seasonTag: String,
    val bullets: List<String>
)
