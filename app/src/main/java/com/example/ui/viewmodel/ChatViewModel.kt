package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.FirestorePage
import com.example.data.model.UiState
import com.example.data.repository.MessagingRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(
    private val messagingRepository: MessagingRepository,
    private val conversationId: String,
    val currentUserId: String
) : ViewModel() {

    private val _sendError = MutableStateFlow<String?>(null)
    val sendError: StateFlow<String?> = _sendError.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _extraOlderMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val _extraMessagesCursor = MutableStateFlow<DocumentSnapshot?>(null)
    private val _extraMessagesHasMore = MutableStateFlow<Boolean?>(null)
    private val _isLoadingMoreMessages = MutableStateFlow(false)
    val isLoadingMoreMessages: StateFlow<Boolean> = _isLoadingMoreMessages.asStateFlow()

    val conversationState: StateFlow<UiState<Conversation?>> =
        messagingRepository.observeConversation(conversationId, currentUserId)
            .map<Conversation?, UiState<Conversation?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("ChatViewModel", "Error observing conversation", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load conversation"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val firstMessagesPageState: StateFlow<UiState<FirestorePage<ChatMessage>>> =
        messagingRepository.observeMessagesPage(conversationId, currentUserId)
            .map<FirestorePage<ChatMessage>, UiState<FirestorePage<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("ChatViewModel", "Error observing messages", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load messages"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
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
            messagingRepository.loadMoreMessages(
                conversationId = conversationId,
                userId = currentUserId,
                cursor = cursor
            ).onSuccess { nextPage ->
                _extraOlderMessages.value = (_extraOlderMessages.value + nextPage.items)
                    .distinctBy { it.id }
                _extraMessagesCursor.value = nextPage.lastVisible
                _extraMessagesHasMore.value = nextPage.hasMore
            }.onFailure { err ->
                _sendError.value = err.localizedMessage ?: "Failed to load earlier messages"
            }
            _isLoadingMoreMessages.value = false
        }
    }

    fun sendMessage(senderName: String, text: String, onSent: () -> Unit = {}) {
        val conv = (conversationState.value as? UiState.Success)?.data ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isSending.value) return
        _isSending.value = true
        _sendError.value = null
        viewModelScope.launch {
            val result = messagingRepository.sendMessage(
                conversationId = conversationId,
                senderName = senderName,
                participantIds = conv.participantIds,
                text = trimmed
            )
            _isSending.value = false
            if (result.isSuccess) {
                onSent()
            } else {
                _sendError.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to send message"
            }
        }
    }

    fun clearSendError() {
        _sendError.value = null
    }
}
