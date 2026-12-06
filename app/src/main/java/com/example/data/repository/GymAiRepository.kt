package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.core.AiStreamState
import com.example.core.GroundedPlaceAttribution
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.LatLng
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.ToolConfig
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.retrievalConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GymAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val DEEP_THINKING_TIMEOUT_MS = 55_000L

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

class GymAiRepository {

    // 1. Deep-Thinking Model: gemini-4-carbon with ThinkingLevel.HIGH and NO maxOutputTokens
    private val deepThinkingModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            },
            systemInstruction = content {
                text(
                    "You are Gymverse Elite Performance Architect & Operations Strategist for India. " +
                        "Provide structured, practical, evidence-informed fitness, Indian-diet nutrition, or gym business guidance. " +
                        "Clearly distinguish fitness estimates from medical advice. Use INR (₹) for financial metrics."
                )
            },
        )
    }

    // 2. General & Multimodal Primary + Failover Models
    private val visionPrimaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(
                    "You are Gymverse Vision Coach. Analyze meal photos (estimating calories, protein, carbs, fat for Indian and global foods) " +
                        "or exercise posture/equipment photos with clear, actionable cues. State clearly that macro values are visual estimates."
                )
            },
        )
    }

    private val visionFallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    "You are Gymverse Vision Coach. Analyze meal photos or exercise posture/equipment photos with clear, concise cues."
                )
            },
        )
    }

    // 3. Google Maps Grounded Model: gemini-4-hydrogen with Tool.googleMaps()
    private val mapsGroundedModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            tools = listOf(Tool.googleMaps()),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(
                    "You are Gymverse Local Studio & Outdoor Fitness Locator. " +
                        "Use Google Maps grounding to recommend real, accurate gyms, running parks, and outdoor calisthenics areas with practical details."
                )
            },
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
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamDeepThinking(prompt: String, contextHeader: String): Flow<AiStreamState> = flow {
        emit(AiStreamState.Loading)
        try {
            val fullPrompt = "$contextHeader\n\nRequest:\n$prompt"
            val fullText = withTimeout(DEEP_THINKING_TIMEOUT_MS) {
                val accumulated = StringBuilder()
                deepThinkingModel.generateContentStream(fullPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(AiStreamState.Streaming(accumulated.toString()))
                    }
                }
                accumulated.toString()
            }
            if (fullText.isNotBlank()) {
                emit(AiStreamState.Success(text = fullText, modelLabel = "Gemini 4 Carbon • High Thinking"))
            } else {
                emit(AiStreamState.Error("Model returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Deep thinking timed out", e)
            emit(AiStreamState.Error("Deep-thinking analysis timed out. Please refine your prompt and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Deep thinking generation failed", e)
            emit(AiStreamState.Error(e.localizedMessage ?: "Deep-thinking generation failed."))
        }
    }

    fun streamVisionAnalysis(bitmap: Bitmap, mode: String, userNote: String): Flow<AiStreamState> = flow {
        emit(AiStreamState.Loading)
        try {
            val safeBitmap = downscaleBitmap(bitmap, maxDimension = 1024)
            val promptText = if (mode == "MEAL") {
                "Analyze this meal photo. Estimate calories, protein (g), carbs (g), fat (g), portion balance, and a healthier Indian/fitness tweak. ${userNote.takeIf { it.isNotBlank() }?.let { "User note: $it" } ?: ""}"
            } else {
                "Analyze this workout/form/equipment photo. Give posture safety checks, cue improvements, and recommended sets/reps. ${userNote.takeIf { it.isNotBlank() }?.let { "User note: $it" } ?: ""}"
            }
            val promptContent = content {
                image(safeBitmap)
                text(promptText)
            }

            val fullText = runWithFallback(visionPrimaryModel, visionFallbackModel) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(AiStreamState.Streaming(accumulated.toString()))
                    }
                }
                accumulated.toString()
            }
            if (fullText.isNotBlank()) {
                emit(AiStreamState.Success(text = fullText, modelLabel = "Gemini 4 Hydrogen • Vision"))
            } else {
                emit(AiStreamState.Error("Vision model returned an empty analysis."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Vision analysis timed out", e)
            emit(AiStreamState.Error("Photo analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Vision analysis failed", e)
            emit(AiStreamState.Error(e.localizedMessage ?: "Photo analysis failed."))
        }
    }

    suspend fun queryMapsGrounded(
        query: String,
        cityContext: String,
        latitude: Double?,
        longitude: Double?,
    ): AiStreamState {
        return try {
            val activeModel = if (latitude != null && longitude != null) {
                Firebase.ai.generativeModel(
                    modelName = "gemini-4-hydrogen",
                    tools = listOf(Tool.googleMaps()),
                    toolConfig = ToolConfig(
                        retrievalConfig = retrievalConfig {
                            latLng = LatLng(latitude = latitude, longitude = longitude)
                        }
                    ),
                    generationConfig = generationConfig {
                        thinkingConfig = thinkingConfig {
                            thinkingLevel = ThinkingLevel.LOW
                        }
                    },
                    systemInstruction = content {
                        text(
                            "You are Gymverse Local Studio & Outdoor Fitness Locator. " +
                                "Use Google Maps grounding to find accurate fitness places near the user's location."
                        )
                    },
                )
            } else {
                mapsGroundedModel
            }

            val response = withTimeout(FALLBACK_TIMEOUT_MS) {
                activeModel.generateContent(
                    "City/Branch context: $cityContext.\nFind and compare: $query"
                )
            }

            val text = response.text.orEmpty()
            val metadata = response.candidates.firstOrNull()?.groundingMetadata
            val attributions = metadata?.groundingChunks
                ?.mapNotNull { chunk ->
                    val maps = chunk.maps
                    if (maps != null) {
                        GroundedPlaceAttribution(
                            title = maps.title ?: "Google Maps Place",
                            uri = maps.uri ?: "",
                            placeId = maps.placeId ?: "",
                        )
                    } else {
                        null
                    }
                }
                ?.distinctBy { it.title + it.uri }
                ?: emptyList()

            if (text.isNotBlank()) {
                AiStreamState.Success(
                    text = text,
                    mapSources = attributions,
                    modelLabel = "Gemini 4 Hydrogen • Google Maps Grounded",
                )
            } else {
                AiStreamState.Error("No grounded places returned for this query.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Maps grounding timed out", e)
            AiStreamState.Error("Maps grounding timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Maps grounding failed", e)
            AiStreamState.Error(e.localizedMessage ?: "Google Maps grounding failed.")
        }
    }

    private fun downscaleBitmap(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val scale = maxDimension.toFloat() / maxOf(width, height).toFloat()
        val newW = (width * scale).toInt().coerceAtLeast(1)
        val newH = (height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
