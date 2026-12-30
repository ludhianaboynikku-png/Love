package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BuyRequest
import com.example.model.CustomOrder
import com.example.model.Inquiry
import com.example.model.KarigarRole
import com.example.model.KarigarSubmission
import com.example.model.KarigarWorkerType
import com.example.model.SellListing
import com.example.ui.components.EmptyRecordCard
import com.example.util.ExternalIntents
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Private Owner-Only Inbox loaded strictly via Firestore collectionGroup queries.
 * Firestore security rules block every account except verified ludhiana.boy.nikku@gmail.com.
 * Shows ALL private party details (Gmail, Mobile, Address, Location, Asking Rate, Budget, Media status).
 */
@Composable
fun OwnerInboxScreen() {
    val context = LocalContext.current
    var section by remember { mutableIntStateOf(0) } // 0=New/Saman, 1=Old Buy, 2=Old Sell, 3=Inquiries, 4=Karigar
    var reloadKey by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var orders by remember { mutableStateOf<List<CustomOrder>>(emptyList()) }
    var buys by remember { mutableStateOf<List<BuyRequest>>(emptyList()) }
    var sells by remember { mutableStateOf<List<SellListing>>(emptyList()) }
    var inquiries by remember { mutableStateOf<List<Inquiry>>(emptyList()) }
    var karigarList by remember { mutableStateOf<List<KarigarSubmission>>(emptyList()) }

    LaunchedEffect(reloadKey) {
        isLoading = true
        errorMsg = null
        runCatching {
            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val oSnap = db.collectionGroup("custom_orders").get().await()
            val bSnap = db.collectionGroup("buy_requests").get().await()
            val sSnap = db.collectionGroup("sell_listings").get().await()
            val iSnap = db.collectionGroup("inquiries").get().await()
            val kSnap = db.collectionGroup("karigar_submissions").get().await()
            orders = oSnap.toObjects(CustomOrder::class.java)
            buys = bSnap.toObjects(BuyRequest::class.java)
            sells = sSnap.toObjects(SellListing::class.java)
            inquiries = iSnap.toObjects(Inquiry::class.java)
            karigarList = kSnap.toObjects(KarigarSubmission::class.java)
        }.onFailure { err ->
            errorMsg = err.message ?: "Unable to load submissions."
        }
        isLoading = false
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Owner Inbox (Only You)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "All party mobile, Gmail, address & location stay strictly inside your inbox.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { reloadKey++ },
                        modifier = Modifier.testTag("owner_inbox_refresh")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh inbox")
                    }
                }
            }
            item {
                val labels = listOf(
                    "New (${orders.size})",
                    "Buy (${buys.size})",
                    "Sell (${sells.size})",
                    "Msg (${inquiries.size})",
                    "Karigar (${karigarList.size})"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    labels.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = section == idx,
                            onClick = { section = idx },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("owner_inbox_tab_$idx")
                        )
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (errorMsg != null) {
                item { EmptyRecordCard(errorMsg ?: "") }
            } else when (section) {
                0 -> if (orders.isEmpty()) {
                    item { EmptyRecordCard("No submitted New / Saman orders yet.") }
                } else items(orders, key = { it.id.ifBlank { it.hashCode().toString() } }) { o ->
                    val rateLabel = if (o.estimatedRate > 0L) " • Rate: ${ExternalIntents.formatInr(o.estimatedRate)}" else ""
                    val partBadge = when {
                        o.category.startsWith("ELECTRONIC", ignoreCase = true) -> "ELECTRONIC"
                        o.category.startsWith("MECHANICAL", ignoreCase = true) -> "MECHANICAL"
                        else -> null
                    }
                    val metaText = if (o.orderKind == "PARTS") {
                        val brandPart = if (o.company.isNotBlank()) " • Brand: ${o.company}" else ""
                        "PARTS • ${o.condition} • Qty: ${o.quantity}$brandPart • ${o.category}$rateLabel"
                    } else {
                        "${o.orderKind} • ${o.condition} • ${o.machineType} • ${o.heads}H • Area: ${o.areaSize.ifBlank { "-" }}$rateLabel"
                    }
                    OwnerSubmissionCard(
                        title = o.itemTitle,
                        meta = metaText,
                        contact = "Gmail: ${o.contactEmail}\nMobile: ${o.contactMobile}\nAddress: ${o.contactAddress}",
                        note = o.notes,
                        badge = partBadge
                    )
                }
                1 -> if (buys.isEmpty()) {
                    item { EmptyRecordCard("No submitted Buy requests yet.") }
                } else items(buys, key = { it.id.ifBlank { it.hashCode().toString() } }) { b ->
                    val budgetLabel = if (b.budgetMax > 0L) " • Budget: ${ExternalIntents.formatInr(b.budgetMax)}" else ""
                    OwnerSubmissionCard(
                        title = "Buy • ${b.machineType} • ${b.headsRequired}H",
                        meta = "Brand: ${b.preferredCompany} • Area: ${b.aariArea} • Location: ${b.preferredArea}$budgetLabel",
                        contact = "Name: ${b.buyerName}\nGmail: ${b.buyerEmail}\nMobile: ${b.buyerMobile}\nAddress: ${b.buyerAddress}",
                        note = b.notes
                    )
                }
                2 -> if (sells.isEmpty()) {
                    item { EmptyRecordCard("No submitted Sell listings yet.") }
                } else items(sells, key = { it.id.ifBlank { it.hashCode().toString() } }) { s ->
                    val mediaStatus = buildString {
                        if (s.photoRef.isNotBlank()) append("Photo attached")
                        if (s.videoRef.isNotBlank()) {
                            if (isNotEmpty()) append(" • ")
                            append("Video attached")
                        }
                    }
                    OwnerSubmissionCard(
                        title = "Sell • ${s.company} ${s.model} (${s.heads}H)",
                        meta = "Type: ${s.machineType} • Year: ${s.year} • Area: ${s.aariArea} • Rate: ${ExternalIntents.formatInr(s.askingRate)} • Location: ${s.state}",
                        contact = "Name: ${s.sellerName}\nGmail: ${s.sellerEmail}\nMobile: ${s.sellerMobile}\nAddress: ${s.address}" +
                            if (mediaStatus.isNotBlank()) "\nMedia: $mediaStatus" else "",
                        note = s.notes
                    )
                }
                3 -> if (inquiries.isEmpty()) {
                    item { EmptyRecordCard("No submitted inquiries yet.") }
                } else items(inquiries, key = { it.id.ifBlank { it.hashCode().toString() } }) { i ->
                    OwnerSubmissionCard(
                        title = i.subject,
                        meta = "Status: ${i.status}",
                        contact = "Name: ${i.name}\nGmail: ${i.email}\nMobile: ${i.mobile}\nAddress: ${i.address}",
                        note = i.message
                    )
                }
                else -> if (karigarList.isEmpty()) {
                    item { EmptyRecordCard("No submitted Staff / Kaam entries yet.") }
                } else items(karigarList, key = { it.id.ifBlank { it.hashCode().toString() } }) { k ->
                    val roleTag = if (k.role == KarigarRole.HIRING.code) "STAFF CHAHIYE" else "KAAM CHAHIYE"
                    val wType = KarigarWorkerType.fromCode(k.workerType)
                    val cnt = k.personCount.coerceAtLeast(1L)
                    OwnerSubmissionCard(
                        title = "${k.name.ifBlank { wType.label }} ($cnt ${wType.label})",
                        meta = "$roleTag • ${wType.label.uppercase()} • ${k.machineCategory} • Count: $cnt • 1M: ${ExternalIntents.formatInr(k.salaryOneMachineInr)}/mo • 2M: ${ExternalIntents.formatInr(k.salaryTwoMachinesInr)}/mo",
                        contact = "Current Area: ${k.currentArea}\nPreferred Area: ${k.preferredArea}\nMobile: ${k.mobile}\nAddress: ${k.address}",
                        note = k.notes,
                        badge = k.machineCategory
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnerSubmissionCard(
    title: String,
    meta: String,
    contact: String,
    note: String,
    badge: String? = null
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (badge != null) {
                    androidx.compose.material3.Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (badge == "ELECTRONIC") {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (badge == "ELECTRONIC") {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            Text(contact, style = MaterialTheme.typography.bodySmall)
            if (note.isNotBlank()) {
                Text("Note: $note", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
