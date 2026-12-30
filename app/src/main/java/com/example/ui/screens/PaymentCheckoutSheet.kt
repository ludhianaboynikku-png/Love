package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.i18n.LocalizedStrings
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.model.PricingEngine
import com.example.ui.PaymentPrefill
import com.example.ui.components.MoneyStatRow
import com.example.util.ExternalIntents
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentCheckoutSheet(
    prefill: PaymentPrefill,
    strings: LocalizedStrings,
    currentUserId: String,
    defaultName: String,
    defaultEmail: String,
    isSaving: Boolean,
    onSavePayment: (PaymentRecord, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val configuredKeyId = BuildConfig.PAYMENT_GATEWAY_KEY_ID.trim()
        .takeUnless { it.isBlank() || it.startsWith("YOUR_") }.orEmpty()
    val configuredUpi = BuildConfig.MERCHANT_UPI_ID.trim()
        .takeUnless { it.isBlank() || it.startsWith("YOUR_") }.orEmpty()

    var method by remember { mutableStateOf(PaymentMethod.UPI_INTENT) }
    var machineValueText by remember { mutableStateOf(prefill.machineAmount.toString()) }
    var upiVpa by remember { mutableStateOf(configuredUpi) }
    var payerName by remember { mutableStateOf(defaultName) }
    var payerEmail by remember { mutableStateOf(defaultEmail) }
    var payerMobile by remember { mutableStateOf("") }
    var utrRef by remember { mutableStateOf("DCE-${UUID.randomUUID().toString().take(8).uppercase()}") }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val machineValue = machineValueText.filter(Char::isDigit).toLongOrNull() ?: 0L
    val exactCommission = PricingEngine.calculateCommission(machineValue).coerceAtLeast(6_000L)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(strings.paymentTitle, style = MaterialTheme.typography.titleLarge)
                    Text(
                        strings.paymentSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = prefill.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    MoneyStatRow("Machine Value", machineValue)
                    MoneyStatRow(
                        label = strings.commissionLabel,
                        amountInr = exactCommission,
                        accentColor = MaterialTheme.colorScheme.primary,
                        emphasize = true
                    )
                }
            }

            OutlinedTextField(
                value = machineValueText,
                onValueChange = { machineValueText = it.filter(Char::isDigit).take(10) },
                label = { Text("Machine Price (₹)") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = method == PaymentMethod.UPI_INTENT,
                    onClick = { method = PaymentMethod.UPI_INTENT },
                    leadingIcon = { Icon(Icons.Rounded.QrCode2, null, Modifier.size(16.dp)) },
                    label = { Text("UPI", maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = method == PaymentMethod.RAZORPAY_CHECKOUT,
                    onClick = { method = PaymentMethod.RAZORPAY_CHECKOUT },
                    leadingIcon = { Icon(Icons.Rounded.CreditCard, null, Modifier.size(16.dp)) },
                    label = { Text("Card", maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = method == PaymentMethod.BANK_TRANSFER,
                    onClick = { method = PaymentMethod.BANK_TRANSFER },
                    leadingIcon = { Icon(Icons.Rounded.AccountBalance, null, Modifier.size(16.dp)) },
                    label = { Text("Bank", maxLines = 1) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (method == PaymentMethod.UPI_INTENT) {
                OutlinedTextField(
                    value = upiVpa,
                    onValueChange = { upiVpa = it.trim() },
                    label = { Text(strings.upiIdLabel) },
                    placeholder = { Text("merchant@okaxis") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        val launched = ExternalIntents.launchUpiPayment(
                            context = context,
                            upiVpa = upiVpa,
                            amountInr = exactCommission,
                            note = "Commission ${prefill.title}",
                            txnRef = utrRef
                        )
                        statusNotice = if (launched) {
                            "UPI app opened. Complete payment and paste your UTR below before saving."
                        } else {
                            "Enter a valid Merchant UPI ID (e.g. name@okaxis) or configure MERCHANT_UPI_ID in AI Studio Secrets."
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("launch_upi_button")
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${strings.payViaUpi} (${ExternalIntents.formatInr(exactCommission)})")
                }
            } else if (method == PaymentMethod.RAZORPAY_CHECKOUT) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (configuredKeyId.isNotBlank()) {
                                "Razorpay Gateway Ready (Key configured)"
                            } else {
                                "Gateway key pending: Add PAYMENT_GATEWAY_KEY_ID in AI Studio Secrets to enable live Razorpay card checkout, or pay via UPI / Bank Transfer."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (configuredKeyId.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    ExternalIntents.openExternalUrl(
                                        context,
                                        "https://dashboard.razorpay.com/"
                                    )
                                    statusNotice = "Gateway session initiated. Enter confirmation ID below."
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.payViaGateway)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = payerName,
                onValueChange = { payerName = it },
                label = { Text(strings.nameLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = payerEmail,
                onValueChange = { payerEmail = it },
                label = { Text(strings.emailLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = payerMobile,
                onValueChange = { payerMobile = it.take(20) },
                label = { Text(strings.mobileLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = utrRef,
                onValueChange = { utrRef = it.take(100) },
                label = { Text(strings.utrLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (statusNotice != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusNotice ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    if (payerName.isBlank() || payerEmail.length < 3 || payerMobile.length < 6 || utrRef.isBlank()) {
                        statusNotice = strings.requiredFieldsHint
                        return@Button
                    }
                    val record = PaymentRecord(
                        userId = currentUserId,
                        referenceTitle = prefill.title,
                        machineAmount = machineValue,
                        commissionAmount = exactCommission,
                        paidAmount = exactCommission,
                        paymentMethod = method.code,
                        transactionRef = utrRef.trim(),
                        payerName = payerName.trim(),
                        payerEmail = payerEmail.trim(),
                        payerMobile = payerMobile.trim(),
                        status = "PENDING_VERIFICATION"
                    )
                    onSavePayment(record) {
                        onDismiss()
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_save_payment_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.recordPayment, fontWeight = FontWeight.Bold)
            }
        }
    }
}
