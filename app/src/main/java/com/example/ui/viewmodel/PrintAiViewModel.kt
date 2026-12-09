package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.PrintJobSpec
import com.example.data.PrintShop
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "PrintAiViewModel"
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

data class PrintRecommendation(
    val colorMode: String,
    val paperSize: String,
    val duplex: Boolean,
    val orientation: String,
    val bindingType: String,
    val lamination: Boolean,
    val rationale: String,
    val proTip: String
)

sealed interface AiRecommendUiState {
    data object Idle : AiRecommendUiState
    data object Loading : AiRecommendUiState
    data class Streaming(val statusLabel: String) : AiRecommendUiState
    data class Success(val recommendation: PrintRecommendation) : AiRecommendUiState
    data class Error(val message: String) : AiRecommendUiState
}

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object Loading : AiChatUiState
    data class Streaming(val partialReply: String) : AiChatUiState
    data object Ready : AiChatUiState
    data class Error(val message: String) : AiChatUiState
}

class PrintAiViewModel : ViewModel() {

    private val advisorSystemInstruction = content {
        text(
            "You are PaprGo Print Advisor, a concise, practical printing and document finishing expert for an Indian pickup Xerox & print-shop app in Chennai. " +
                "Help students, job seekers, and professionals choose cost-effective, high-quality print specs (B&W vs Colour, A4/A3/LEGAL, Portrait vs Landscape, " +
                "double-sided duplex vs single-sided, Spiral or Soft Cover binding, and Lamination). Respect the capabilities of the selected shop when recommending options. " +
                "Keep explanations crisp, helpful, and tailored to Indian campus and office printing standards."
        )
    }

    private val recommendationSchema = Schema.obj(
        properties = mapOf(
            "colorMode" to Schema.enumeration(
                values = listOf("BW", "COLOR"),
                description = "Recommended color mode: BW for black and white text, COLOR for charts, photos, or resumes needing color."
            ),
            "paperSize" to Schema.enumeration(
                values = listOf("A4", "A3", "LEGAL"),
                description = "Standard paper size supported by the shop."
            ),
            "duplex" to Schema.boolean(
                description = "True for double-sided printing to save paper and 8% cost; false for single-sided formal/resumes/certificates."
            ),
            "orientation" to Schema.enumeration(
                values = listOf("PORTRAIT", "LANDSCAPE"),
                description = "Recommended page orientation."
            ),
            "bindingType" to Schema.enumeration(
                values = listOf("NONE", "SPIRAL", "SOFT_COVER"),
                description = "NONE for loose sheets, SPIRAL for notes/records, SOFT_COVER for formal project/thesis reports."
            ),
            "lamination" to Schema.boolean(
                description = "True only for covers, posters, IDs, or certificates needing durability."
            ),
            "rationale" to Schema.string(
                description = "2-3 sentence explanation of why these settings best fit the document and shop capabilities."
            ),
            "proTip" to Schema.string(
                description = "1 short actionable pre-print check or savings tip (e.g. margins, PDF embed, or promo code STUDENT15)."
            )
        )
    )

    private fun recommendationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recommendationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryRecommendModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = recommendationConfig(ThinkingLevel.LOW),
            systemInstruction = advisorSystemInstruction
        )
    }

    private val fallbackRecommendModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = recommendationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = advisorSystemInstruction
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = advisorSystemInstruction
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = advisorSystemInstruction
        )
    }

    private val _recommendState = MutableStateFlow<AiRecommendUiState>(AiRecommendUiState.Idle)
    val recommendState: StateFlow<AiRecommendUiState> = _recommendState.asStateFlow()

    private val _chatState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    val chatState: StateFlow<AiChatUiState> = _chatState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val sdkHistory = mutableListOf<Content>()
    private var activeRecommendJob: Job? = null
    private var activeChatJob: Job? = null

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

    fun recommendPrintSettings(
        purpose: String,
        currentSpec: PrintJobSpec,
        shop: PrintShop
    ) {
        val cleanedPurpose = purpose.trim()
        if (cleanedPurpose.isEmpty()) return

        activeRecommendJob?.cancel()
        activeRecommendJob = viewModelScope.launch {
            _recommendState.value = AiRecommendUiState.Loading
            try {
                val prompt = buildString {
                    appendLine("User print goal: \"$cleanedPurpose\"")
                    appendLine("Attached file metadata: ${currentSpec.documentName} (${currentSpec.documentFormat}, ${currentSpec.pageCount} pages, ${currentSpec.copies} copies)")
                    appendLine("Selected shop: ${shop.name} (${shop.area})")
                    appendLine("Shop supported services: ${shop.supportedServices.joinToString(", ")}")
                    appendLine("Shop supported sizes: ${shop.supportedSizes.joinToString(", ")}")
                    appendLine("Shop duplex supported: ${shop.supportsDuplex}")
                    appendLine("Shop rates (INR): B&W=${shop.bwPricePerSide}/side, Color=${shop.colorPricePerSide}/side, Spiral=${shop.spiralBindingPrice}, Lamination=${shop.laminationPrice}")
                    appendLine("Recommend the best print configuration respecting only capabilities this shop supports.")
                }

                val jsonString = runWithFallback(
                    primary = primaryRecommendModel,
                    fallback = fallbackRecommendModel
                ) { model ->
                    _recommendState.value = AiRecommendUiState.Loading
                    val buffer = StringBuilder()
                    var receivedFirstText = false
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            if (!receivedFirstText) {
                                receivedFirstText = true
                                _recommendState.value = AiRecommendUiState.Streaming("Crafting tailored print specs...")
                            }
                        }
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _recommendState.value = AiRecommendUiState.Error("Gemini returned an empty recommendation.")
                    return@launch
                }

                val json = JSONObject(jsonString)
                val rawColor = json.optString("colorMode", "BW")
                val rawSize = json.optString("paperSize", "A4")
                val rawDuplex = json.optBoolean("duplex", true)
                val rawOrientation = json.optString("orientation", "PORTRAIT")
                val rawBinding = json.optString("bindingType", "NONE")
                val rawLamination = json.optBoolean("lamination", false)
                val rationale = json.optString("rationale", "Balanced print settings for clarity and cost efficiency.")
                val proTip = json.optString("proTip", "Check page margins in PDF preview before confirming pickup.")

                val safeColor = if (rawColor == "COLOR" && shop.supportedServices.contains("COLOR_PRINT")) "COLOR" else "BW"
                val safeSize = if (shop.supportedSizes.contains(rawSize)) rawSize else shop.supportedSizes.firstOrNull() ?: "A4"
                val safeDuplex = rawDuplex && shop.supportsDuplex
                val safeOrientation = if (rawOrientation == "LANDSCAPE") "LANDSCAPE" else "PORTRAIT"
                val safeBinding = if (rawBinding != "NONE" && shop.supportedServices.contains("SPIRAL_BINDING")) rawBinding else "NONE"
                val safeLamination = rawLamination && shop.supportedServices.contains("LAMINATION")

                _recommendState.value = AiRecommendUiState.Success(
                    PrintRecommendation(
                        colorMode = safeColor,
                        paperSize = safeSize,
                        duplex = safeDuplex,
                        orientation = safeOrientation,
                        bindingType = safeBinding,
                        lamination = safeLamination,
                        rationale = rationale,
                        proTip = proTip
                    )
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Print recommendation timed out after fallback attempt", e)
                _recommendState.value = AiRecommendUiState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate print recommendation", e)
                _recommendState.value = AiRecommendUiState.Error(
                    e.localizedMessage ?: "Failed to get print recommendation."
                )
            }
        }
    }

    fun sendChatMessage(
        question: String,
        currentSpec: PrintJobSpec,
        shop: PrintShop
    ) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return

        activeChatJob?.cancel()
        val userBubble = AiChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = trimmed
        )
        _chatMessages.value = _chatMessages.value + userBubble

        val contextualPrompt = if (sdkHistory.isEmpty()) {
            "[Context: File '${currentSpec.documentName}', ${currentSpec.pageCount} pages, ${currentSpec.copies} copies, " +
                "current mode ${currentSpec.colorMode} ${currentSpec.paperSize}, duplex=${currentSpec.duplex}, binding=${currentSpec.bindingType}; " +
                "Shop '${shop.name}' B&W ₹${shop.bwPricePerSide}, Color ₹${shop.colorPricePerSide}, services=${shop.supportedServices.joinToString("/")}]\n" +
                trimmed
        } else {
            trimmed
        }

        activeChatJob = viewModelScope.launch {
            _chatState.value = AiChatUiState.Loading
            try {
                val replyText = runWithFallback(
                    primary = primaryChatModel,
                    fallback = fallbackChatModel
                ) { model ->
                    _chatState.value = AiChatUiState.Loading
                    val chat = model.startChat(history = sdkHistory.toList())
                    val accumulated = StringBuilder()
                    chat.sendMessageStream(contextualPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _chatState.value = AiChatUiState.Streaming(accumulated.toString())
                        }
                    }
                    accumulated.toString()
                }

                if (replyText.isNotBlank()) {
                    sdkHistory.add(content("user") { text(contextualPrompt) })
                    sdkHistory.add(content("model") { text(replyText) })
                    _chatMessages.value = _chatMessages.value + AiChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        isUser = false,
                        text = replyText.trim()
                    )
                    _chatState.value = AiChatUiState.Ready
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Received chat reply (${replyText.length} chars)")
                    }
                } else {
                    _chatState.value = AiChatUiState.Error("Gemini returned an empty reply.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Print chat timed out after fallback attempt", e)
                _chatState.value = AiChatUiState.Error("Response timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Print chat generation failed", e)
                _chatState.value = AiChatUiState.Error(
                    e.localizedMessage ?: "Failed to generate response."
                )
            }
        }
    }

    fun clearChat() {
        activeChatJob?.cancel()
        sdkHistory.clear()
        _chatMessages.value = emptyList()
        _chatState.value = AiChatUiState.Idle
    }

    fun clearRecommendation() {
        activeRecommendJob?.cancel()
        _recommendState.value = AiRecommendUiState.Idle
    }
}
