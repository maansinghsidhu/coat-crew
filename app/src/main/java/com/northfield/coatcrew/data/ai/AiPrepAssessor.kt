package com.northfield.coatcrew.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.northfield.coatcrew.domain.model.AiPrepAssessment
import com.northfield.coatcrew.domain.model.PrepTier
import com.northfield.coatcrew.domain.model.SubstrateType
import com.northfield.coatcrew.domain.model.SurfaceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class GeminiTakeoffJson(
    val summary: String = "Interior trim & wall inspection complete.",
    val mode: String = "INTERIOR",
    val substrate: String = "DRYWALL_PRIMED",
    val prepTier: String = "SCRAPE_CAULK",
    val vaultedCeilingDetected: Boolean = false,
    val trimDensityLabel: String = "Medium casing & baseboard",
    val estimatedDoors: Int = 2,
    val estimatedWindows: Int = 2,
    val recommendedFinishCoats: Int = 2,
    val primerRecommended: Boolean = true,
)

class AiPrepAssessor(private val context: Context) {

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun assessPhoto(
        imageUri: Uri?,
        currentMode: SurfaceMode,
    ): AiPrepAssessment = withContext(Dispatchers.IO) {
        val bitmap = imageUri?.let { loadScaledBitmap(it) }
        val firebaseReady = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

        if (!firebaseReady) {
            return@withContext buildOfflinePreview(currentMode, hasPhoto = bitmap != null)
        }

        val liveResult = runCatching {
            val model = Firebase.ai.generativeModel("gemini-2.5-flash")
            val promptText = """
                You are a senior painting estimator. Inspect the photo and return ONLY valid JSON:
                {
                  "summary": "short contractor finding",
                  "mode": "INTERIOR or EXTERIOR",
                  "substrate": "DRYWALL_PRIMED|DRYWALL_RAW|TEXTURED_PLASTER|RAW_WOOD|CLAPBOARD|STUCCO|BRICK",
                  "prepTier": "LIGHT_SAND|SCRAPE_CAULK|FULL_PRIME_SKIM",
                  "vaultedCeilingDetected": true/false,
                  "trimDensityLabel": "Low|Medium|High trim density description",
                  "estimatedDoors": 1,
                  "estimatedWindows": 2,
                  "recommendedFinishCoats": 2,
                  "primerRecommended": true/false
                }
            """.trimIndent()

            val response = if (bitmap != null) {
                model.generateContent(
                    content {
                        image(bitmap)
                        text(promptText)
                    },
                )
            } else {
                model.generateContent(promptText)
            }
            parseJsonResponse(response.text.orEmpty(), currentMode)
        }

        liveResult.getOrElse {
            buildOfflinePreview(currentMode, hasPhoto = bitmap != null)
        }
    }

    private fun parseJsonResponse(rawText: String, fallbackMode: SurfaceMode): AiPrepAssessment {
        val start = rawText.indexOf('{')
        val end = rawText.lastIndexOf('}')
        val jsonBody = if (start >= 0 && end > start) rawText.substring(start, end + 1) else rawText
        val parsed = jsonParser.decodeFromString<GeminiTakeoffJson>(jsonBody)

        val mode = runCatching { SurfaceMode.valueOf(parsed.mode.uppercase()) }.getOrDefault(fallbackMode)
        val substrate = runCatching { SubstrateType.valueOf(parsed.substrate.uppercase()) }
            .getOrDefault(if (mode == SurfaceMode.EXTERIOR) SubstrateType.CLAPBOARD else SubstrateType.DRYWALL_PRIMED)
        val prep = runCatching { PrepTier.valueOf(parsed.prepTier.uppercase()) }
            .getOrDefault(PrepTier.SCRAPE_CAULK)

        return AiPrepAssessment(
            summary = parsed.summary,
            detectedMode = mode,
            suggestedSubstrate = substrate,
            suggestedPrepTier = prep,
            vaultedCeilingDetected = parsed.vaultedCeilingDetected,
            trimDensityLabel = parsed.trimDensityLabel,
            estimatedDoors = parsed.estimatedDoors.coerceIn(0, 12),
            estimatedWindows = parsed.estimatedWindows.coerceIn(0, 20),
            recommendedFinishCoats = parsed.recommendedFinishCoats.coerceIn(1, 3),
            primerRecommended = parsed.primerRecommended,
            confidenceNote = "Live Gemini 2.5 Flash inspection",
            isOfflinePreview = false,
        )
    }

    private fun buildOfflinePreview(mode: SurfaceMode, hasPhoto: Boolean): AiPrepAssessment {
        val photoLabel = if (hasPhoto) "photo buffer" else "studio sample"
        return if (mode == SurfaceMode.EXTERIOR) {
            AiPrepAssessment(
                summary = "Detected weathered clapboard laps with minor chalking near lower trim ($photoLabel).",
                detectedMode = SurfaceMode.EXTERIOR,
                suggestedSubstrate = SubstrateType.CLAPBOARD,
                suggestedPrepTier = PrepTier.SCRAPE_CAULK,
                vaultedCeilingDetected = false,
                trimDensityLabel = "High fascia, soffit & window casing density",
                estimatedDoors = 1,
                estimatedWindows = 3,
                recommendedFinishCoats = 2,
                primerRecommended = true,
                confidenceNote = "Offline deterministic estimator preview (connect online for live Gemini 2.5 Flash)",
                isOfflinePreview = true,
            )
        } else {
            AiPrepAssessment(
                summary = "Detected medium-density casing with light drywall scuffing ($photoLabel).",
                detectedMode = SurfaceMode.INTERIOR,
                suggestedSubstrate = SubstrateType.TEXTURED_PLASTER,
                suggestedPrepTier = PrepTier.SCRAPE_CAULK,
                vaultedCeilingDetected = true,
                trimDensityLabel = "Medium casing + 6-inch baseboard perimeter",
                estimatedDoors = 2,
                estimatedWindows = 2,
                recommendedFinishCoats = 2,
                primerRecommended = true,
                confidenceNote = "Offline deterministic estimator preview (connect online for live Gemini 2.5 Flash)",
                isOfflinePreview = true,
            )
        }
    }

    private fun loadScaledBitmap(uri: Uri): Bitmap? {
        return runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes()
            }
            if (bytes == null || bytes.size > 15 * 1024 * 1024) {
                null
            } else {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                var sample = 1
                while (opts.outWidth / sample > 1024 || opts.outHeight / sample > 1024) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
            }
        }.getOrNull()
    }
}
