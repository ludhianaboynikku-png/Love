package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalizedStrings
import com.example.model.AariAreas
import com.example.model.BuyRequest
import com.example.model.MachineType
import com.example.model.PricingEngine
import com.example.ui.CommissionSummaryData
import com.example.ui.CommissionSummarySource
import com.example.ui.UiState
import com.example.ui.components.CustomerAreaInput
import com.example.ui.components.EmptyRecordCard
import com.example.ui.components.MachineTypeChipRow
import com.example.ui.components.MoneyStatRow
import com.example.ui.components.SignInForSubmitBanner
import com.example.util.LocalAiVoiceGuide

@Composable
fun BuyScreen(
    strings: LocalizedStrings,
    currentUserId: String,
    defaultName: String,
    defaultEmail: String,
    isSignedIn: Boolean = true,
    onRequireSignIn: () -> Unit = {},
    requestsState: UiState<List<BuyRequest>>,
    isSaving: Boolean,
    onSubmitRequest: (BuyRequest, () -> Unit) -> Unit,
    onDeleteRequest: (String) -> Unit,
    onShowCommissionSummary: (CommissionSummaryData) -> Unit
) {
    val aiVoiceGuide = LocalAiVoiceGuide.current
    var mode by remember { mutableIntStateOf(0) } // 0 = Form, 1 = My Requests

    var preferredCompany by remember { mutableStateOf("") }
    var machineType by remember { mutableStateOf(MachineType.ANY) }
    var areaLengthText by remember { mutableStateOf("") }
    var areaWidthText by remember { mutableStateOf("") }
    var altAreaLengthText by remember { mutableStateOf("") }
    var altAreaWidthText by remember { mutableStateOf("") }
    val aariArea = remember(areaLengthText, areaWidthText, altAreaLengthText, altAreaWidthText) {
        if (areaLengthText.isNotBlank() && areaWidthText.isNotBlank()) {
            buildString {
                append("${areaLengthText.trim()} × ${areaWidthText.trim()} mm")
                if (altAreaLengthText.isNotBlank() && altAreaWidthText.isNotBlank()) {
                    append(" (Alt: ${altAreaLengthText.trim()} × ${altAreaWidthText.trim()} mm)")
                }
            }.take(120)
        } else {
            ""
        }
    }
    var preferredArea by remember { mutableStateOf("") }
    var headsText by remember { mutableStateOf("") }
    var budgetMinText by remember { mutableStateOf("250000") }
    var budgetMaxText by remember { mutableStateOf("600000") }
    var buyerName by remember { mutableStateOf(defaultName) }
    var buyerEmail by remember { mutableStateOf(defaultEmail) }
    var buyerMobile by remember { mutableStateOf("") }
    var buyerAddress by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val budgetMin = remember(budgetMinText) {
        budgetMinText.filter(Char::isDigit).toLongOrNull() ?: 0L
    }
    val budgetMax = remember(budgetMaxText, budgetMin) {
        (budgetMaxText.filter(Char::isDigit).toLongOrNull() ?: 0L).coerceAtLeast(budgetMin)
    }
    val estCommission = remember(budgetMax) { PricingEngine.calculateCommission(budgetMax) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text(strings.quickBuy, maxLines = 1) }
                    SegmentedButton(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text(strings.myRequests, maxLines = 1) }
                }
            }

            if (mode == 0) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = preferredCompany,
                                onValueChange = { preferredCompany = it },
                                label = { Text(strings.companyOptionalLabel) },
                                placeholder = { Text("Any Brand / Tajima / Feiya") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(strings.machineTypeLabel, style = MaterialTheme.typography.labelLarge)
                            MachineTypeChipRow(
                                types = MachineType.buyerTypes,
                                selected = machineType,
                                strings = strings,
                                onSelect = { machineType = it }
                            )

                            CustomerAreaInput(
                                lengthText = areaLengthText,
                                widthText = areaWidthText,
                                onLengthChange = { areaLengthText = it },
                                onWidthChange = { areaWidthText = it },
                                lengthTag = "buy_area_length",
                                widthTag = "buy_area_width",
                                altLengthText = altAreaLengthText,
                                altWidthText = altAreaWidthText,
                                onAltLengthChange = { altAreaLengthText = it },
                                onAltWidthChange = { altAreaWidthText = it }
                            )

                            OutlinedTextField(
                                value = preferredArea,
                                onValueChange = { preferredArea = it },
                                label = { Text(strings.preferredAreaLabel) },
                                placeholder = { Text("e.g. Ludhiana, Surat, Delhi, Any") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("buy_area_input")
                            )

                            OutlinedTextField(
                                value = headsText,
                                onValueChange = { headsText = it.filter(Char::isDigit).take(2) },
                                label = { Text("${strings.headsLabel} (0 = Any)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = budgetMinText,
                                    onValueChange = { budgetMinText = it.filter(Char::isDigit).take(10) },
                                    label = { Text(strings.budgetMinLabel) },
                                    prefix = { Text("₹ ") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = budgetMaxText,
                                    onValueChange = { budgetMaxText = it.filter(Char::isDigit).take(10) },
                                    label = { Text(strings.budgetMaxLabel) },
                                    prefix = { Text("₹ ") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                value = buyerName,
                                onValueChange = { buyerName = it },
                                label = { Text(strings.nameLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = buyerEmail,
                                onValueChange = { buyerEmail = it },
                                label = { Text(strings.emailLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = buyerMobile,
                                onValueChange = { buyerMobile = it.take(20) },
                                label = { Text(strings.mobileLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = buyerAddress,
                                onValueChange = { buyerAddress = it },
                                label = { Text(strings.addressLabel) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = notesText,
                                onValueChange = { notesText = it },
                                label = { Text(strings.notesLabel) },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (!isSignedIn) {
                                SignInForSubmitBanner(onSignInClick = onRequireSignIn)
                            }

                            if (validationError != null) {
                                Text(
                                    text = validationError ?: "",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Button(
                                onClick = {
                                    if (buyerName.isBlank() ||
                                        buyerEmail.trim().length < 3 || buyerMobile.trim().length < 6 || buyerAddress.trim().length < 2
                                    ) {
                                        validationError = strings.requiredFieldsHint
                                        aiVoiceGuide("address_required")
                                        return@Button
                                    }
                                    if (!isSignedIn) {
                                        onRequireSignIn()
                                        return@Button
                                    }
                                    validationError = null
                                    val req = BuyRequest(
                                        userId = currentUserId,
                                        preferredCompany = preferredCompany.trim().ifBlank { "Any" },
                                        machineType = machineType.code,
                                        aariArea = if (machineType == MachineType.AARI || machineType == MachineType.ANY) aariArea else "",
                                        preferredArea = preferredArea.trim().ifBlank { "Any" },
                                        headsRequired = headsText.toLongOrNull() ?: 0L,
                                        budgetMin = budgetMin,
                                        budgetMax = budgetMax,
                                        estimatedCommission = estCommission,
                                        buyerName = buyerName.trim(),
                                        buyerEmail = buyerEmail.trim(),
                                        buyerMobile = buyerMobile.trim(),
                                        buyerAddress = buyerAddress.trim(),
                                        notes = notesText.trim(),
                                        status = "OPEN"
                                    )
                                    val summary = CommissionSummaryData(
                                        source = CommissionSummarySource.BUY,
                                        referenceTitle = "${strings.machineTypeName(machineType)} • ${req.preferredCompany}",
                                        machineAmount = req.budgetMax,
                                        commissionAmount = req.estimatedCommission,
                                        details = listOf(
                                            strings.preferredAreaLabel to req.preferredArea,
                                            strings.aariAreaLabel to req.aariArea,
                                            strings.nameLabel to req.buyerName,
                                            strings.mobileLabel to req.buyerMobile,
                                            strings.emailLabel to req.buyerEmail
                                        )
                                    )
                                    onSubmitRequest(req) {
                                        notesText = ""
                                        mode = 1
                                        onShowCommissionSummary(summary)
                                    }
                                },
                                enabled = !isSaving,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(vertical = 15.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_buy_button")
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.ShoppingCartCheckout, contentDescription = null)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.submitBuy, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                when (requestsState) {
                    is UiState.Loading -> item { Text("Loading...", modifier = Modifier.padding(16.dp)) }
                    is UiState.Error -> item { EmptyRecordCard(requestsState.message) }
                    is UiState.Success -> {
                        val list = requestsState.data
                        if (list.isEmpty()) {
                            item { EmptyRecordCard(strings.emptyState) }
                        } else {
                            itemsIndexed(
                                items = list,
                                key = { idx, req -> req.id.ifBlank { "buy_local_$idx" } }
                            ) { _, req ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${strings.machineTypeName(MachineType.fromCode(req.machineType))} • ${req.preferredCompany.ifBlank { "Any" }}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    "${req.preferredArea} ${if (req.aariArea.isNotBlank()) "• ${req.aariArea}" else ""}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onDeleteRequest(req.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteLabel)
                                            }
                                        }
                                        MoneyStatRow(strings.budgetMaxLabel, req.budgetMax, MaterialTheme.colorScheme.primary, true)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedButton(
                                            onClick = {
                                                onShowCommissionSummary(
                                                    CommissionSummaryData(
                                                        source = CommissionSummarySource.BUY,
                                                        referenceTitle = "${strings.machineTypeName(MachineType.fromCode(req.machineType))} • ${req.preferredCompany.ifBlank { "Any" }}",
                                                        machineAmount = req.budgetMax,
                                                        commissionAmount = req.estimatedCommission,
                                                        details = listOf(
                                                            strings.preferredAreaLabel to req.preferredArea,
                                                            strings.aariAreaLabel to req.aariArea,
                                                            strings.nameLabel to req.buyerName,
                                                            strings.mobileLabel to req.buyerMobile
                                                        )
                                                    )
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(strings.proceedPayment)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
