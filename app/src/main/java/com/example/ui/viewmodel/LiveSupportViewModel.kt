package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.FirestorePage
import com.example.data.model.SupportMessage
import com.example.data.model.UiState
import com.example.data.repository.SupportRepository
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

class LiveSupportViewModel(
    private val supportRepository: SupportRepository,
    val currentUserId: String
) : ViewModel() {

    private val supportModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(SUPPORT_SYSTEM_PROMPT)
            }
        )
    }

    private val _extraOlderMessages = MutableStateFlow<List<SupportMessage>>(emptyList())
    private val _extraMessagesCursor = MutableStateFlow<DocumentSnapshot?>(null)
    private val _extraMessagesHasMore = MutableStateFlow<Boolean?>(null)
    private val _isLoadingMoreMessages = MutableStateFlow(false)
    val isLoadingMoreMessages: StateFlow<Boolean> = _isLoadingMoreMessages.asStateFlow()

    private val firstMessagesPageState: StateFlow<UiState<FirestorePage<SupportMessage>>> =
        supportRepository.observeSupportMessagesPage(currentUserId)
            .map<FirestorePage<SupportMessage>, UiState<FirestorePage<SupportMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing support messages", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load support history"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val messagesState: StateFlow<UiState<List<SupportMessage>>> =
        combine(firstMessagesPageState, _extraOlderMessages) { pageState, older ->
            when (pageState) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> pageState
                is UiState.Success -> {
                    val merged = (pageState.data.items + older)
                        .distinctBy { it.id }
                        .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
                    UiState.Success(merged)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val hasMoreMessages: StateFlow<Boolean> =
        combine(firstMessagesPageState, _extraMessagesHasMore) { pageState, extraHasMore ->
            when (pageState) {
                is UiState.Success -> {
                    val hasMoreFlag = extraHasMore ?: pageState.data.hasMore
                    hasMoreFlag && (_extraMessagesCursor.value != null || pageState.data.lastVisible != null)
                }
                else -> false
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    fun loadEarlierMessages() {
        if (_isLoadingMoreMessages.value || !hasMoreMessages.value) return
        val cursor = _extraMessagesCursor.value
            ?: (firstMessagesPageState.value as? UiState.Success)?.data?.lastVisible
            ?: return
        _isLoadingMoreMessages.value = true
        viewModelScope.launch {
            supportRepository.loadMoreSupportMessages(
                userId = currentUserId,
                cursor = cursor
            ).onSuccess { nextPage ->
                _extraOlderMessages.value = (_extraOlderMessages.value + nextPage.items)
                    .distinctBy { it.id }
                _extraMessagesCursor.value = nextPage.lastVisible
                _extraMessagesHasMore.value = nextPage.hasMore
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Failed to load earlier support messages"
            }
            _isLoadingMoreMessages.value = false
        }
    }

    private val _isResponding = MutableStateFlow(false)
    val isResponding: StateFlow<Boolean> = _isResponding.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _selectedTopic = MutableStateFlow("General")
    val selectedTopic: StateFlow<String> = _selectedTopic.asStateFlow()

    fun selectTopic(topic: String) {
        _selectedTopic.value = topic
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun sendMessage(rawText: String, topicOverride: String? = null, onSent: () -> Unit = {}) {
        val cleanText = rawText.trim().take(2000)
        if (cleanText.isEmpty() || _isResponding.value) return

        val topic = topicOverride ?: _selectedTopic.value
        val existingHistory = (messagesState.value as? UiState.Success)?.data.orEmpty()

        _errorMessage.value = null
        _isResponding.value = true
        _streamingReply.value = ""

        viewModelScope.launch {
            try {
                val saveUserResult = supportRepository.addSupportMessage(
                    role = "user",
                    text = cleanText,
                    topic = topic
                )
                if (saveUserResult.isFailure) {
                    _errorMessage.value = saveUserResult.exceptionOrNull()?.localizedMessage
                        ?: "Could not send support message."
                    return@launch
                }
                onSent()

                val chatHistory = normalizeSupportHistory(existingHistory)
                val chat = supportModel.startChat(history = chatHistory)
                val buffer = StringBuilder()

                withTimeout(60_000L) {
                    chat.sendMessageStream(cleanText).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            buffer.append(chunkText)
                            _streamingReply.value = buffer.toString()
                        }
                    }
                }

                val finalReply = buffer.toString().trim().take(4000)
                if (finalReply.isNotEmpty()) {
                    val saveSupportResult = supportRepository.addSupportMessage(
                        role = "support",
                        text = finalReply,
                        topic = topic
                    )
                    if (saveSupportResult.isFailure) {
                        _errorMessage.value = saveSupportResult.exceptionOrNull()?.localizedMessage
                            ?: "Reply received but could not be saved."
                    }
                } else {
                    _errorMessage.value = "Live support returned an empty reply. Please try again."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Live support response timed out", e)
                _errorMessage.value = "Live support timed out after 60 seconds. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live support reply failed", e)
                _errorMessage.value = e.localizedMessage
                    ?: "Unable to reach live support right now. Please try again."
            } finally {
                _streamingReply.value = null
                _isResponding.value = false
            }
        }
    }

    fun clearHistory() {
        if (_isResponding.value) return
        viewModelScope.launch {
            val result = supportRepository.clearSupportHistory()
            if (result.isFailure) {
                _errorMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Failed to start a new support session."
            } else {
                _extraOlderMessages.value = emptyList()
                _extraMessagesCursor.value = null
                _extraMessagesHasMore.value = null
                _errorMessage.value = null
            }
        }
    }

    companion object {
        private const val TAG = "LiveSupportViewModel"

        val SUPPORT_TOPICS = listOf(
            "General",
            "VIN Lookup",
            "Payments & Schedules",
            "Safety & Meetups",
            "Reviews & Chat"
        )

        internal fun normalizeSupportHistory(messages: List<SupportMessage>): List<Content> {
            val recent = messages.takeLast(16)
            val result = mutableListOf<Content>()
            for (msg in recent) {
                val role = if (msg.role == "user") "user" else "model"
                if (result.isEmpty() && role != "user") continue
                val lastRole = result.lastOrNull()?.role
                if (lastRole == role) continue
                result += content(role = role) { text(msg.text) }
            }
            if (result.lastOrNull()?.role == "user") {
                result.removeAt(result.lastIndex)
            }
            return result
        }

        private val SUPPORT_SYSTEM_PROMPT = """
            You are Local Lemon Car Live Support, a friendly, practical marketplace concierge helping buyers and private sellers on the Local Lemon Car local car marketplace app.
            Be concise, clear, and action-oriented (usually 2 to 5 short sentences or clean bullet points).

            What you know about Local Lemon Car:
            - Explore & Filters: Buyers can search by city or live GPS (including San Francisco, Oakland, San Mateo, Palo Alto, San Jose, Richardson TX, Plano TX, Dallas TX, Denton TX, Collin County TX, Dallas County TX, Austin TX, Marksville LA, Los Angeles, Seattle, and New York), adjust search radius (5-250 mi), filter by body type, transmission (Automatic/Manual), fuel type (Gasoline/Hybrid/Electric/Diesel), exterior color, payment method, and max price, and save search alerts.
            - Listing a Car: Sellers can tap "+ Sell Car" (or Profile -> Post Your Car), enter a 17-character VIN and tap Lookup to auto-fill Year, Make, Model, Body Type, Fuel Type, and Transmission via NHTSA VIN decoding, take photos directly with the device camera or pick from Gallery, select city location, color, and accepted payment methods.
            - Payment Methods & Flexible Schedule Estimator: Sellers specify which offline/bank meetup payment options they accept (Cash, Cashier's Check, Checking / ACH At Bank, Bank Wire, Certified Escrow, Pre-Approved Loan, Debit / Card). Listings may also show a Payment Schedule Estimator for Weekly, Every 2 Weeks, or Monthly schedules including a $0 deposit / No Credit Check informational split option. Always remind users that Local Lemon Car does not originate loans, pull credit reports, collect recurring payments, or process funds—buyers and sellers coordinate payment directly in person or at a bank branch.
            - Messaging & Reviews: Buyers and sellers communicate in real time via the Messages tab. Buyers can also leave 1-to-5 star seller ratings & written reviews on vehicle detail pages after a test drive, inspection, or purchase.
            - Safety Best Practices: Recommend meeting during daylight at a public bank branch or police Safe Exchange Zone, inspecting the vehicle and matching the 17-char VIN on the dashboard/door jamb against the title, running an independent pre-purchase inspection, and verifying funds at a teller window before signing over the title.

            If asked about account-specific disputes or offline emergencies, guide the user clearly on safe next steps and never fabricate facts or invent policies.
        """.trimIndent()
    }
}
