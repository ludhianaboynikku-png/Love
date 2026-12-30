package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EmbroideryRepository
import com.example.model.BuyRequest
import com.example.model.CustomOrder
import com.example.model.Inquiry
import com.example.model.KarigarSubmission
import com.example.model.PaymentRecord
import com.example.model.Quotation
import com.example.model.SellListing
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class CommissionSummarySource {
    SELL, BUY, QUOTE, NEW_ORDER, PARTS
}

data class CommissionSummaryData(
    val source: CommissionSummarySource,
    val referenceTitle: String,
    val machineAmount: Long,
    val commissionAmount: Long,
    val details: List<Pair<String, String>>
)

data class PaymentPrefill(
    val title: String,
    val machineAmount: Long,
    val commissionAmount: Long
)

class AppViewModel(
    private val repository: EmbroideryRepository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String
) : ViewModel() {

    val sellListings: StateFlow<UiState<List<SellListing>>> =
        repository.observeSellListings(currentUserId).asUiState("sell_listings")

    val buyRequests: StateFlow<UiState<List<BuyRequest>>> =
        repository.observeBuyRequests(currentUserId).asUiState("buy_requests")

    val quotations: StateFlow<UiState<List<Quotation>>> =
        repository.observeQuotations(currentUserId).asUiState("quotations")

    val inquiries: StateFlow<UiState<List<Inquiry>>> =
        repository.observeInquiries(currentUserId).asUiState("inquiries")

    val payments: StateFlow<UiState<List<PaymentRecord>>> =
        repository.observePayments(currentUserId).asUiState("payments")

    val customOrders: StateFlow<UiState<List<CustomOrder>>> =
        repository.observeCustomOrders(currentUserId).asUiState("custom_orders")

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _paymentSheetPrefill = MutableStateFlow<PaymentPrefill?>(null)
    val paymentSheetPrefill: StateFlow<PaymentPrefill?> = _paymentSheetPrefill.asStateFlow()

    private val _commissionSummary = MutableStateFlow<CommissionSummaryData?>(null)
    val commissionSummary: StateFlow<CommissionSummaryData?> = _commissionSummary.asStateFlow()

    private var lastSyncedLanguage: String? = null

    fun openCommissionSummary(data: CommissionSummaryData) {
        _commissionSummary.value = data
    }

    fun closeCommissionSummary() {
        _commissionSummary.value = null
    }

    fun openPaymentSheet(prefill: PaymentPrefill) {
        _paymentSheetPrefill.value = prefill
    }

    fun closePaymentSheet() {
        _paymentSheetPrefill.value = null
    }

    fun syncLanguageToProfile(languageCode: String) {
        if (lastSyncedLanguage == languageCode) return
        lastSyncedLanguage = languageCode
        viewModelScope.launch {
            repository.upsertUserProfile(
                UserProfile(
                    userId = currentUserId,
                    displayName = userDisplayName.ifBlank { "Deep Embroidery Member" },
                    email = userEmail.ifBlank { "member@example.com" },
                    preferredLanguage = languageCode
                )
            )
        }
    }

    fun submitSellListing(listing: SellListing, successMsg: String, onDone: () -> Unit = {}) {
        runMutation(successMsg, onDone) { repository.addSellListing(listing) }
    }

    fun deleteSellListing(id: String) {
        runMutation("Listing deleted") { repository.deleteSellListing(id) }
    }

    fun submitBuyRequest(request: BuyRequest, successMsg: String, onDone: () -> Unit = {}) {
        runMutation(successMsg, onDone) { repository.addBuyRequest(request) }
    }

    fun deleteBuyRequest(id: String) {
        runMutation("Request deleted") { repository.deleteBuyRequest(id) }
    }

    fun saveQuotation(quote: Quotation, successMsg: String, onDone: () -> Unit = {}) {
        runMutation(successMsg, onDone) { repository.addQuotation(quote) }
    }

    fun deleteQuotation(id: String) {
        runMutation("Quotation deleted") { repository.deleteQuotation(id) }
    }

    fun submitInquiry(inquiry: Inquiry, successMsg: String, onDone: () -> Unit = {}) {
        runMutation(successMsg, onDone) { repository.addInquiry(inquiry) }
    }

    fun submitPaymentRecord(record: PaymentRecord, successMsg: String, onDone: () -> Unit = {}) {
        runMutation(successMsg, onDone) { repository.addPaymentRecord(record) }
    }

    fun submitCustomOrder(order: CustomOrder, successMsg: String, onDone: () -> Unit = {}) {
        runMutation(successMsg, onDone) { repository.addCustomOrder(order) }
    }

    fun deleteCustomOrder(id: String) {
        runMutation("Order deleted") { repository.deleteCustomOrder(id) }
    }

    fun submitKarigarSubmission(submission: KarigarSubmission, successMsg: String, onDone: () -> Unit = {}) {
        runMutation(successMsg, onDone) { repository.addKarigarSubmission(submission) }
    }

    fun deleteKarigarSubmission(id: String) {
        runMutation("Karigar entry deleted") { repository.deleteKarigarSubmission(id) }
    }

    private fun runMutation(
        successMsg: String,
        onDone: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = try {
                block()
            } finally {
                _isSaving.value = false
            }
            result
                .onSuccess {
                    _messages.tryEmit(successMsg)
                    onDone()
                }
                .onFailure { err ->
                    Log.w(TAG, "Mutation failed", err)
                    _messages.tryEmit(err.localizedMessage ?: "Operation failed. Please check details.")
                }
        }
    }

    private fun <T> Flow<List<T>>.asUiState(label: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Unable to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "AppViewModel"
    }
}
