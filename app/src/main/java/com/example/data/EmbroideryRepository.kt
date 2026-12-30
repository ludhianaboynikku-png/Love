package com.example.data

import android.content.Context
import com.example.R
import com.example.model.BuyRequest
import com.example.model.CustomOrder
import com.example.model.Inquiry
import com.example.model.KarigarSubmission
import com.example.model.PaymentRecord
import com.example.model.PublicKarigarItem
import com.example.model.PublicMachineItem
import com.example.model.Quotation
import com.example.model.SellListing
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class EmbroideryRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> observeCollection(
        uid: String,
        subCollection: String,
        mapper: (Query) -> Query = { it.orderBy("createdAt", Query.Direction.DESCENDING) },
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val path = "users/$uid/$subCollection"
        val query = mapper(db.collection("users").document(uid).collection(subCollection))
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSellListings(userId: String): Flow<List<SellListing>> =
        observeCollection(userId, "sell_listings", clazz = SellListing::class.java)

    fun observeBuyRequests(userId: String): Flow<List<BuyRequest>> =
        observeCollection(userId, "buy_requests", clazz = BuyRequest::class.java)

    fun observeQuotations(userId: String): Flow<List<Quotation>> =
        observeCollection(userId, "quotations", clazz = Quotation::class.java)

    fun observeInquiries(userId: String): Flow<List<Inquiry>> =
        observeCollection(userId, "inquiries", clazz = Inquiry::class.java)

    fun observePayments(userId: String): Flow<List<PaymentRecord>> =
        observeCollection(userId, "payments", clazz = PaymentRecord::class.java)

    fun observeCustomOrders(userId: String): Flow<List<CustomOrder>> =
        observeCollection(userId, "custom_orders", clazz = CustomOrder::class.java)

    fun observePublicMachines(): Flow<List<PublicMachineItem>> = flow {
        val query = db.collection("public_machines")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(80)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PublicMachineItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    fun observePublicKarigar(): Flow<List<PublicKarigarItem>> = flow {
        val query = db.collection("public_karigar")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PublicKarigarItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun upsertUserProfile(profile: UserProfile): Result<Unit> {
        val pathBase = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            withTimeout(PROFILE_TIMEOUT_MS) {
                val snap = docRef.get().await()
                val safeName = profile.displayName.trim().ifBlank { "Deep Embroidery User" }.take(120)
                val safeEmail = profile.email.trim().ifBlank { "user@example.com" }.take(200)
                if (snap.exists()) {
                    val updates = mutableMapOf<String, Any>(
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (profile.mobile.isNotBlank()) updates["mobile"] = profile.mobile.trim().take(30)
                    if (profile.address.isNotBlank()) updates["address"] = profile.address.trim().take(300)
                    if (profile.preferredLanguage.isNotBlank()) updates["preferredLanguage"] = profile.preferredLanguage.take(16)
                    docRef.update(updates).await()
                } else {
                    val createMap = buildMap<String, Any> {
                        put("userId", uid)
                        put("displayName", safeName)
                        put("email", safeEmail)
                        if (profile.mobile.isNotBlank()) put("mobile", profile.mobile.trim().take(30))
                        if (profile.address.isNotBlank()) put("address", profile.address.trim().take(300))
                        put("preferredLanguage", profile.preferredLanguage.ifBlank { "en" }.take(16))
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    docRef.set(createMap).await()
                }
            }
            Result.success(Unit)
        } catch (_: TimeoutCancellationException) {
            Result.failure(Exception("Network is slow. Please check your connection."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, pathBase)
            Result.failure(e)
        }
    }

    suspend fun addSellListing(listing: SellListing): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sell_listings"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("sell_listings").document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                if (listing.company.isNotBlank()) put("company", listing.company.trim().take(100))
                put("model", listing.model.trim().take(120))
                put("machineType", listing.machineType)
                if (listing.aariArea.isNotBlank()) put("aariArea", listing.aariArea.trim().take(120))
                put("heads", listing.heads.coerceIn(1L, 60L))
                put("needles", listing.needles.coerceIn(1L, 24L))
                put("year", listing.year.coerceIn(1995L, 2030L))
                put("state", listing.state.trim().take(100))
                put("country", listing.country.trim().take(100))
                put("address", listing.address.trim().take(400))
                put("estimatedRate", listing.estimatedRate.coerceIn(0L, 500_000_000L))
                put("askingRate", listing.askingRate.coerceIn(0L, 500_000_000L))
                put("commissionAmount", listing.commissionAmount.coerceIn(0L, 50_000_000L))
                put("netPayout", listing.netPayout.coerceIn(0L, 500_000_000L))
                put("sellerName", listing.sellerName.trim().take(120))
                put("sellerEmail", listing.sellerEmail.trim().take(200))
                put("sellerMobile", listing.sellerMobile.trim().take(30))
                if (listing.notes.isNotBlank()) put("notes", listing.notes.trim().take(1000))
                if (listing.photoRef.isNotBlank()) put("photoRef", listing.photoRef.trim().take(500))
                if (listing.videoRef.isNotBlank()) put("videoRef", listing.videoRef.trim().take(500))
                put("status", "ACTIVE")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            withTimeout(WRITE_TIMEOUT_MS) {
                docRef.set(payload).await()
                val categoryCode = if (listing.machineType == "AARI") "AARI" else "MULTI"
                val safeArea = listing.aariArea.trim().take(120).ifBlank { "Custom" }
                val safeTitle = "${listing.company.trim()} ${listing.model.trim()}".trim()
                    .ifBlank { "${listing.heads}H $categoryCode" }
                    .take(160)
                val publicPayload = buildMap<String, Any> {
                    put("ownerUid", uid)
                    put("category", categoryCode)
                    put("machineType", listing.machineType)
                    put("condition", "OLD")
                    put("title", safeTitle)
                    if (listing.company.isNotBlank()) put("company", listing.company.trim().take(100))
                    put("heads", listing.heads.coerceIn(1L, if (categoryCode == "AARI") 39L else 24L))
                    put("needles", listing.needles.coerceIn(1L, 24L))
                    put("year", listing.year.coerceIn(1995L, 2030L))
                    put("areaSize", safeArea)
                    put("rateInr", listing.askingRate.coerceIn(0L, 500_000_000L))
                    if (listing.photoRef.isNotBlank()) put("photoRef", listing.photoRef.trim().take(500))
                    if (listing.videoRef.isNotBlank()) put("videoRef", listing.videoRef.trim().take(500))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                runCatching {
                    db.collection("public_machines").document(docRef.id).set(publicPayload).await()
                }
            }
            Result.success(Unit)
        } catch (_: TimeoutCancellationException) {
            Result.failure(Exception("Connection timed out. Please check internet and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSellListing(listingId: String): Result<Unit> {
        runCatching { db.collection("public_machines").document(listingId).delete().await() }
        return deleteDoc("sell_listings", listingId)
    }

    suspend fun addBuyRequest(request: BuyRequest): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/buy_requests"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("buy_requests").document()
            docPath = docRef.path
            val safeMin = request.budgetMin.coerceIn(0L, 500_000_000L)
            val safeMax = request.budgetMax.coerceIn(safeMin, 500_000_000L)
            val payload = buildMap<String, Any> {
                put("userId", uid)
                if (request.preferredCompany.isNotBlank()) put("preferredCompany", request.preferredCompany.trim().take(100))
                put("machineType", request.machineType)
                if (request.aariArea.isNotBlank()) put("aariArea", request.aariArea.trim().take(120))
                put("preferredArea", request.preferredArea.trim().take(160))
                put("headsRequired", request.headsRequired.coerceIn(0L, 60L))
                put("budgetMin", safeMin)
                put("budgetMax", safeMax)
                put("estimatedCommission", request.estimatedCommission.coerceIn(0L, 50_000_000L))
                put("buyerName", request.buyerName.trim().take(120))
                put("buyerEmail", request.buyerEmail.trim().take(200))
                put("buyerMobile", request.buyerMobile.trim().take(30))
                put("buyerAddress", request.buyerAddress.trim().take(400))
                if (request.notes.isNotBlank()) put("notes", request.notes.trim().take(1000))
                put("status", "OPEN")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            withTimeout(WRITE_TIMEOUT_MS) { docRef.set(payload).await() }
            Result.success(Unit)
        } catch (_: TimeoutCancellationException) {
            Result.failure(Exception("Connection timed out. Please check internet and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBuyRequest(requestId: String): Result<Unit> =
        deleteDoc("buy_requests", requestId)

    suspend fun addQuotation(quote: Quotation): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/quotations"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("quotations").document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("modelLabel", quote.modelLabel.trim().take(140))
                put("machineType", quote.machineType)
                if (quote.aariArea.isNotBlank()) put("aariArea", quote.aariArea.trim().take(120))
                put("heads", quote.heads.coerceIn(1L, 60L))
                put("needles", quote.needles.coerceIn(1L, 24L))
                put("newPriceBase", quote.newPriceBase.coerceIn(0L, 500_000_000L))
                put("machineAgeYears", quote.machineAgeYears.coerceIn(0L, 35L))
                put("calculatedPrice", quote.calculatedPrice.coerceIn(0L, 500_000_000L))
                if (quote.customRate > 0L) put("customRate", quote.customRate.coerceIn(0L, 500_000_000L))
                put("commissionAmount", quote.commissionAmount.coerceIn(0L, 50_000_000L))
                put("totalPayable", quote.totalPayable.coerceIn(0L, 550_000_000L))
                if (quote.customerName.isNotBlank()) put("customerName", quote.customerName.trim().take(120))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            withTimeout(WRITE_TIMEOUT_MS) { docRef.set(payload).await() }
            Result.success(Unit)
        } catch (_: TimeoutCancellationException) {
            Result.failure(Exception("Connection timed out. Please check internet and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteQuotation(quoteId: String): Result<Unit> =
        deleteDoc("quotations", quoteId)

    suspend fun addInquiry(inquiry: Inquiry): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/inquiries"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("inquiries").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to inquiry.name.trim().take(120),
                "email" to inquiry.email.trim().take(200),
                "mobile" to inquiry.mobile.trim().take(30),
                "address" to inquiry.address.trim().take(400),
                "subject" to inquiry.subject.trim().take(160),
                "message" to inquiry.message.trim().take(1500),
                "status" to "SUBMITTED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withTimeout(WRITE_TIMEOUT_MS) { docRef.set(payload).await() }
            Result.success(Unit)
        } catch (_: TimeoutCancellationException) {
            Result.failure(Exception("Connection timed out. Please check internet and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPaymentRecord(record: PaymentRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payments"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("payments").document()
            docPath = docRef.path
            val safeStatus = if (record.status in listOf("INITIATED", "PENDING_VERIFICATION")) {
                record.status
            } else {
                "PENDING_VERIFICATION"
            }
            val payload = mapOf(
                "userId" to uid,
                "referenceTitle" to record.referenceTitle.trim().take(160),
                "machineAmount" to record.machineAmount.coerceIn(0L, 500_000_000L),
                "commissionAmount" to record.commissionAmount.coerceIn(0L, 50_000_000L),
                "paidAmount" to record.paidAmount.coerceIn(1L, 50_000_000L),
                "paymentMethod" to record.paymentMethod,
                "transactionRef" to record.transactionRef.trim().take(120),
                "payerName" to record.payerName.trim().take(120),
                "payerEmail" to record.payerEmail.trim().take(200),
                "payerMobile" to record.payerMobile.trim().take(30),
                "status" to safeStatus,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withTimeout(WRITE_TIMEOUT_MS) { docRef.set(payload).await() }
            Result.success(Unit)
        } catch (_: TimeoutCancellationException) {
            Result.failure(Exception("Connection timed out. Please check internet and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addCustomOrder(order: CustomOrder): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/custom_orders"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("custom_orders").document()
            docPath = docRef.path
            val safeCondition = if (order.condition in listOf("NEW", "OLD", "ANY")) order.condition else "NEW"
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("orderKind", if (order.orderKind == "PARTS") "PARTS" else "NEW_MACHINE")
                if (order.company.isNotBlank()) put("company", order.company.trim().take(100))
                if (order.machineType.isNotBlank()) put("machineType", order.machineType.trim().take(40))
                if (order.orderKind == "NEW_MACHINE") {
                    val maxHeads = if (order.machineType == "AARI") 39L else 24L
                    put("heads", order.heads.coerceIn(1L, maxHeads))
                    put("areaSize", order.areaSize.trim().take(120))
                } else {
                    if (order.heads > 0L) put("heads", order.heads.coerceIn(0L, 39L))
                    if (order.areaSize.isNotBlank()) put("areaSize", order.areaSize.trim().take(120))
                }
                put("condition", safeCondition)
                if (order.category.isNotBlank()) put("category", order.category.trim().take(100))
                put("itemTitle", order.itemTitle.trim().take(160))
                put("quantity", order.quantity.coerceIn(1L, 1000L))
                if (order.estimatedRate > 0L) put("estimatedRate", order.estimatedRate.coerceIn(0L, 500_000_000L))
                if (order.contactEmail.isNotBlank()) put("contactEmail", order.contactEmail.trim().take(200))
                if (order.contactMobile.isNotBlank()) put("contactMobile", order.contactMobile.trim().take(30))
                if (order.contactAddress.isNotBlank()) put("contactAddress", order.contactAddress.trim().take(400))
                if (order.notes.isNotBlank()) put("notes", order.notes.trim().take(1000))
                put("status", "OPEN")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            withTimeout(WRITE_TIMEOUT_MS) { docRef.set(payload).await() }
            Result.success(Unit)
        } catch (_: TimeoutCancellationException) {
            Result.failure(Exception("Connection timed out. Please check internet and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomOrder(orderId: String): Result<Unit> =
        deleteDoc("custom_orders", orderId)

    suspend fun addKarigarSubmission(submission: KarigarSubmission): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/karigar_submissions"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("karigar_submissions").document()
            docPath = docRef.path
            val safeRole = if (submission.role == "HIRING") "HIRING" else "SEEKING_WORK"
            val safeWorkerType = when (submission.workerType.uppercase()) {
                "OPERATOR" -> "OPERATOR"
                "HELPER" -> "HELPER"
                else -> "KARIGAR"
            }
            val safeCategory = if (submission.machineCategory == "AARI") "AARI" else "MULTI"
            val safeCount = submission.personCount.coerceIn(1L, 100L)
            val safeName = submission.name.trim().take(120)
            val safeSalary1 = submission.salaryOneMachineInr.coerceIn(1L, 5_000_000L)
            val safeSalary2 = submission.salaryTwoMachinesInr.coerceIn(1L, 5_000_000L)
            val privatePayload = buildMap<String, Any> {
                put("userId", uid)
                put("role", safeRole)
                put("workerType", safeWorkerType)
                put("machineCategory", safeCategory)
                put("personCount", safeCount)
                put("name", safeName)
                put("currentArea", submission.currentArea.trim().take(200))
                put("preferredArea", submission.preferredArea.trim().take(200))
                put("salaryOneMachineInr", safeSalary1)
                put("salaryTwoMachinesInr", safeSalary2)
                put("mobile", submission.mobile.trim().take(30))
                put("address", submission.address.trim().take(400))
                if (submission.notes.isNotBlank()) put("notes", submission.notes.trim().take(1000))
                put("status", "OPEN")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val publicPayload = mapOf(
                "ownerUid" to uid,
                "role" to safeRole,
                "workerType" to safeWorkerType,
                "machineCategory" to safeCategory,
                "personCount" to safeCount,
                "displayName" to safeName,
                "salaryOneMachineInr" to safeSalary1,
                "salaryTwoMachinesInr" to safeSalary2,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withTimeout(WRITE_TIMEOUT_MS) {
                docRef.set(privatePayload).await()
                runCatching {
                    db.collection("public_karigar").document(docRef.id).set(publicPayload).await()
                }
            }
            Result.success(Unit)
        } catch (_: TimeoutCancellationException) {
            Result.failure(Exception("Connection timed out. Please check internet and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteKarigarSubmission(submissionId: String): Result<Unit> {
        runCatching { db.collection("public_karigar").document(submissionId).delete().await() }
        return deleteDoc("karigar_submissions", submissionId)
    }

    private suspend fun deleteDoc(subCollection: String, docId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$subCollection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            val ref = db.collection("users").document(uid).collection(subCollection).document(docId)
            docPath = ref.path
            withTimeout(WRITE_TIMEOUT_MS) { ref.delete().await() }
            Result.success(Unit)
        } catch (_: TimeoutCancellationException) {
            Result.failure(Exception("Connection timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private companion object {
        const val PROFILE_TIMEOUT_MS = 8_000L
        const val WRITE_TIMEOUT_MS = 12_000L
    }
}
