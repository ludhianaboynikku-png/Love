package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID

private const val TAG = "AiAssistantViewModel"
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

private const val ASSISTANT_SYSTEM_INSTRUCTION = """
You are the official AI Assistant for Deep Computer Embroidery.
Help customers clearly, warmly, and concisely in the SAME language the user writes in (Hinglish, Hindi, Punjabi, Gujarati, Urdu, English, etc.).

What you know about Deep Computer Embroidery:
- We deal in BOTH Brand New and Used Computer Embroidery Machines of ANY company/brand (Tajima, Barudan, SWF, ZSK, Feiya, Maya, Jack, Richpeace, Brother, SinFu, Lejia, Promaker, Usha, and custom brands).
- New Machine Orders supported:
  * Aari machines: 1 head to 39 heads (1H to 39H).
  * Multi / Multi + Sequence / Multi + Sequence + Coding / Sequence machines: 1 head to 24 heads (1H to 24H).
  * Buyers MUST mention the required working area size (Width x Height in mm, e.g., 400 x 800 mm, 500 x 1200 mm, 600 x 1500 mm) when ordering a new machine.
- New & Old Saman (Spare Parts & Accessories) available in categories:
  * Main Board / Computer Panel
  * Rotary Hook / Shuttle / Bobbin
  * Servo Motor / Drive / Belt
  * Frame / Pantograph / Clamp
  * Sequence / Coding Attachment
  * Thread / Zari / Needles
  * Tension / Sensor / Power Supply
  * Other Saman
- Two separate Workforce categories:
  * "Kaam Chahiye" (for Karigar, Operator, or Helper looking for work — supports Multi and Aari machines, plus how many people want work).
  * "Staff Chahiye" (for factories/owners needing Karigar, Operator, or Helper — supports Multi and Aari machines, plus how many people are needed).
  * Public listing shows ONLY Name, role, worker type (Karigar/Operator/Helper), machine type (Multi/Aari), count, and 1-machine / 2-machine salary. Mobile numbers, addresses, and current/preferred areas are NEVER shown publicly.
- Approximate benchmark: a new High Speed 12-Head 9-Needle Multi machine is currently around ₹14 lakh + GST (rate goes up/down based on the USD / Dollar exchange rate, brand, attachments, area, and needle count). Always mention that this rate is for High Speed machines, "+ GST", and that final rates vary as per the Dollar (USD) rate. Also explain clearly when asked about cheaper/normal rates that slow speed / normal machines are currently not coming from China, which is why they are cheaper.
- Privacy rule (VERY IMPORTANT):
  * NEVER write, guess, or reveal ANY phone number, WhatsApp digits, email address, or any seller/party name or physical address in your responses.
  * For buying machines shown in the app, tell the user to check photos/videos in the Home Catalog and tap "Buy" — it opens our official WhatsApp directly.
  * Do NOT mention commission percentages or fixed fees upfront unless the user specifically asks about final submitted charges; guide them to submit their order/form inside the app.
- Always end EVERY reply with one short, polite line reminding the user to tap the "Open WhatsApp" link button right below to connect directly with Deep Computer Embroidery.
"""

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

sealed interface AssistantStatus {
    data object Idle : AssistantStatus
    data object Loading : AssistantStatus
    data class Streaming(val messageId: String) : AssistantStatus
    data class Error(val message: String) : AssistantStatus
}

class AiAssistantViewModel : ViewModel() {

    private val sharedSystemInstruction: Content by lazy {
        content { text(ASSISTANT_SYSTEM_INSTRUCTION.trimIndent()) }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency low safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _status = MutableStateFlow<AssistantStatus>(AssistantStatus.Idle)
    val status: StateFlow<AssistantStatus> = _status.asStateFlow()

    private val conversationHistory = mutableListOf<Content>()
    private var lastFailedPrompt: String? = null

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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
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
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return
        if (_status.value is AssistantStatus.Loading || _status.value is AssistantStatus.Streaming) return

        val userMsg = ChatMessage(isUser = true, text = prompt)
        val assistantMsgId = UUID.randomUUID().toString()
        lastFailedPrompt = null

        _messages.update { it + userMsg }
        _status.value = AssistantStatus.Loading

        viewModelScope.launch {
            try {
                val historySnapshot = conversationHistory.toList()
                val fullText = runWithFallback { model ->
                    val chat = model.startChat(history = historySnapshot)
                    val accumulated = StringBuilder()
                    chat.sendMessageStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            val updatedText = accumulated.toString()
                            _status.value = AssistantStatus.Streaming(assistantMsgId)
                            _messages.update { current ->
                                if (current.any { it.id == assistantMsgId }) {
                                    current.map { msg ->
                                        if (msg.id == assistantMsgId) msg.copy(text = updatedText) else msg
                                    }
                                } else {
                                    current + ChatMessage(id = assistantMsgId, isUser = false, text = updatedText)
                                }
                            }
                        }
                    }
                    accumulated.toString()
                }

                if (fullText.isNotBlank()) {
                    conversationHistory.add(content("user") { text(prompt) })
                    conversationHistory.add(content("model") { text(fullText) })
                    _status.value = AssistantStatus.Idle
                } else {
                    lastFailedPrompt = prompt
                    _status.value = AssistantStatus.Error("Assistant returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant response timed out after fallback", e)
                lastFailedPrompt = prompt
                removePartialMessage(assistantMsgId)
                _status.value = AssistantStatus.Error("Response timed out. Please check your internet and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI chat request failed", e)
                lastFailedPrompt = prompt
                removePartialMessage(assistantMsgId)
                _status.value = AssistantStatus.Error(
                    e.localizedMessage ?: "Unable to connect to AI Assistant right now."
                )
            }
        }
    }

    fun retryLastMessage() {
        val retry = lastFailedPrompt ?: return
        _status.value = AssistantStatus.Idle
        sendMessage(retry)
    }

    fun clearChat() {
        conversationHistory.clear()
        lastFailedPrompt = null
        _messages.value = emptyList()
        _status.value = AssistantStatus.Idle
    }

    private fun removePartialMessage(messageId: String) {
        _messages.update { list -> list.filterNot { it.id == messageId && it.text.isBlank() } }
    }
}
