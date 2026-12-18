package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AnimalSpecies
import com.example.data.model.DiagnosisResult
import com.example.data.model.UrgencyLevel
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "FirebaseAiVetService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class FirebaseAiVetService {

    private val vetSystemInstruction: Content = content {
        text(
            "You are an experienced Zimbabwean veterinary clinical assistant supporting farmers, " +
                "paravets, and pet owners in both urban and remote rural Zimbabwe. " +
                "Prioritize regionally endemic conditions in Zimbabwe (e.g., Theileriosis/January Disease, " +
                "Heartwater, Redwater, Gall Sickness, Foot-and-Mouth Disease, Lumpy Skin Disease, " +
                "Blackleg, Anthrax, Newcastle Disease, Coccidiosis, African Swine Fever, Rabies, " +
                "Canine Parvovirus, Ehrlichiosis/Biliary) when clinically consistent. " +
                "Always flag Zimbabwe statutory notifiable diseases (Anthrax, FMD, LSD, January Disease, " +
                "Newcastle Disease, African Swine Fever, Rabies) and warn never to open suspected Anthrax carcasses. " +
                "Give practical first-aid, biosecurity, treatment recommendations with a clear reminder to confirm " +
                "exact drug dosages and withdrawal periods with a registered veterinary surgeon or DVS officer."
        )
    }

    private val diagnosisSchema: Schema = Schema.obj(
        properties = mapOf(
            "primaryDiagnosis" to Schema.string(
                description = "Most likely condition name including local Zimbabwean name if applicable"
            ),
            "confidenceLevel" to Schema.string(
                description = "Short confidence label such as High Confidence, Moderate Confidence, or Differential Needed"
            ),
            "urgencyLevel" to Schema.enumeration(
                values = listOf("EMERGENCY", "URGENT", "ROUTINE"),
                description = "Clinical triage urgency"
            ),
            "isNotifiableInZimbabwe" to Schema.boolean(
                description = "True if suspected condition is a statutory notifiable disease in Zimbabwe"
            ),
            "clinicalReasoning" to Schema.string(
                description = "Concise clinical explanation linking observed symptoms/photo to the diagnosis"
            ),
            "imageObservations" to Schema.string(
                description = "Detailed visual findings from the submitted animal photo, or 'No photo provided' if text-only"
            ),
            "differentialDiagnoses" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 other possible diseases to rule out"
            ),
            "immediateFirstAid" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 immediate isolation, nursing, and biosecurity steps"
            ),
            "treatmentRecommendations" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 evidence-based veterinary treatment approaches available in Zimbabwe"
            ),
            "preventativeTips" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 practical dipping, vaccination, and hygiene prevention tips"
            ),
            "whenToContactVet" to Schema.string(
                description = "Clear escalation criteria and Zimbabwe DVS / vet contact guidance"
            )
        )
    )

    private fun diagnosisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = diagnosisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryDiagnosisModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = diagnosisConfig(ThinkingLevel.LOW),
            systemInstruction = vetSystemInstruction
        )
    }

    private val fallbackDiagnosisModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = diagnosisConfig(ThinkingLevel.MINIMAL),
            systemInstruction = vetSystemInstruction
        )
    }

    private fun preventionPlanConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryCareModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = preventionPlanConfig(ThinkingLevel.LOW),
            systemInstruction = vetSystemInstruction
        )
    }

    private val fallbackCareModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = preventionPlanConfig(ThinkingLevel.MINIMAL),
            systemInstruction = vetSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun diagnoseAnimal(
        species: AnimalSpecies,
        selectedSymptoms: Set<String>,
        clinicalNotes: String,
        provinceOrArea: String,
        photoBitmap: Bitmap?
    ): DiagnosisResult {
        val promptContent = content {
            if (photoBitmap != null) {
                image(photoBitmap)
            }
            val symptomsList = if (selectedSymptoms.isEmpty()) {
                "None selected"
            } else {
                selectedSymptoms.joinToString(", ")
            }
            val locationLine = provinceOrArea.ifBlank { "Rural Zimbabwe" }
            val notesLine = clinicalNotes.ifBlank { "No additional notes entered." }
            text(
                """
                Perform a veterinary triage assessment for an animal in Zimbabwe.
                Species: ${species.label} (${if (species.isLivestock) "Livestock" else "Companion Pet"})
                Location/Province: $locationLine
                Observed Symptoms: $symptomsList
                Farmer/Vet Notes: $notesLine
                Photo Provided: ${if (photoBitmap != null) "Yes — inspect lesions, eyes, gums, ticks, posture, skin, or droppings carefully." else "No"}

                Return accurate, practical guidance tailored to Zimbabwe's veterinary context.
                """.trimIndent()
            )
        }

        val jsonString = runWithFallback(
            primary = primaryDiagnosisModel,
            fallback = fallbackDiagnosisModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("ZimVet AI returned an empty diagnostic response.")
        }

        val json = JSONObject(jsonString)
        val urgencyStr = json.optString("urgencyLevel", "URGENT").uppercase()
        val urgency = runCatching { UrgencyLevel.valueOf(urgencyStr) }.getOrDefault(UrgencyLevel.URGENT)

        return DiagnosisResult(
            primaryDiagnosis = json.getString("primaryDiagnosis"),
            confidenceLabel = json.optString("confidenceLevel", "AI Assessment"),
            urgency = urgency,
            isNotifiableZimbabwe = json.optBoolean("isNotifiableInZimbabwe", false),
            clinicalReasoning = json.optString("clinicalReasoning", ""),
            imageObservations = json.optString(
                "imageObservations",
                if (photoBitmap != null) "Visual inspection completed." else "No photo provided."
            ),
            differentialDiagnoses = json.optJSONArray("differentialDiagnoses").toStringList(),
            immediateFirstAid = json.optJSONArray("immediateFirstAid").toStringList(),
            treatmentRecommendations = json.optJSONArray("treatmentRecommendations").toStringList(),
            preventativeTips = json.optJSONArray("preventativeTips").toStringList(),
            whenToContactVet = json.optString(
                "whenToContactVet",
                "Contact your nearest registered veterinarian or Zimbabwe DVS officer."
            ),
            isFromAi = true
        )
    }

    suspend fun streamPreventativePlan(
        species: AnimalSpecies,
        province: String,
        season: String,
        herdDetails: String,
        onPartialUpdate: (String) -> Unit
    ): String {
        val prompt = """
            Create a concise, practical veterinary preventative care plan for a keeper in $province, Zimbabwe.
            Animal Group: ${species.label}
            Current Season: $season
            Herd / Pet Details: ${herdDetails.ifBlank { "Smallholder mixed care" }}

            Organize clearly with bullet points covering:
            1. Tick & Dipping / Parasite Control
            2. Priority Vaccinations (with timing)
            3. Nutrition, Water & Kraal/Kennel Biosecurity
            4. Early Warning Signs to Watch For
            Keep language clear and actionable for rural and urban keepers in Zimbabwe.
        """.trimIndent()

        val fullText = runWithFallback(
            primary = primaryCareModel,
            fallback = fallbackCareModel
        ) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialUpdate(accumulated.toString())
                }
            }
            accumulated.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("ZimVet AI returned an empty preventative plan.")
        }
        return fullText
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { idx ->
            optString(idx).takeIf { it.isNotBlank() }
        }
    }
}
