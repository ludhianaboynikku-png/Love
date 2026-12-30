package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.i18n.LocalizedStrings
import com.example.model.AariAreas
import com.example.model.MachineType
import com.example.model.PricingEngine
import com.example.model.SellListing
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
fun SellScreen(
    strings: LocalizedStrings,
    currentUserId: String,
    defaultName: String,
    defaultEmail: String,
    isSignedIn: Boolean = true,
    onRequireSignIn: () -> Unit = {},
    listingsState: UiState<List<SellListing>>,
    isSaving: Boolean,
    onSubmitListing: (SellListing, () -> Unit) -> Unit,
    onDeleteListing: (String) -> Unit,
    onShowCommissionSummary: (CommissionSummaryData) -> Unit
) {
    val aiVoiceGuide = LocalAiVoiceGuide.current
    var mode by remember { mutableIntStateOf(0) } // 0 = Post Form, 1 = My Listings

    var company by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var machineType by remember { mutableStateOf(MachineType.MULTI_SEQUENCE) }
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
    var heads by remember { mutableIntStateOf(12) }
    var needlesText by remember { mutableStateOf("9") }
    var yearText by remember { mutableStateOf("2023") }
    var stateText by remember { mutableStateOf("") }
    var countryText by remember { mutableStateOf("India") }
    var addressText by remember { mutableStateOf("") }
    var askingRateText by remember { mutableStateOf("") }
    var sellerName by remember { mutableStateOf(defaultName) }
    var sellerEmail by remember { mutableStateOf(defaultEmail) }
    var sellerMobile by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) photoUri = uri }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) videoUri = uri }

    val inferredHeads by remember(model, heads) {
        derivedStateOf { PricingEngine.inferHeadsFromModel(model, heads) }
    }
    val needles = needlesText.toIntOrNull()?.coerceIn(1, 24) ?: 9
    val yearInt = yearText.toIntOrNull()?.coerceIn(1995, 2026) ?: 2023
    val ageYears = (2026 - yearInt).coerceAtLeast(0)
    val context = LocalContext.current
    val customAsking = remember(askingRateText) {
        askingRateText.filter(Char::isDigit).toLongOrNull()
    }

    val quote by remember(machineType, inferredHeads, needles, ageYears, aariArea, customAsking) {
        derivedStateOf {
            PricingEngine.calculateQuote(
                machineType = machineType,
                heads = inferredHeads,
                needles = needles,
                ageYears = ageYears,
                aariArea = if (machineType == MachineType.AARI) aariArea else "",
                customRateOverride = customAsking
            )
        }
    }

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
                    ) { Text(strings.quickSell, maxLines = 1) }
                    SegmentedButton(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text(strings.myListings, maxLines = 1) }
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
                                value = company,
                                onValueChange = { company = it },
                                label = { Text(strings.companyOptionalLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = model,
                                onValueChange = { model = it },
                                label = { Text(strings.modelLabel) },
                                placeholder = { Text("e.g. 12H Seq Coding Model") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sell_model_input")
                            )

                            Text(strings.machineTypeLabel, style = MaterialTheme.typography.labelLarge)
                            MachineTypeChipRow(
                                types = MachineType.sellAndQuoteTypes,
                                selected = machineType,
                                strings = strings,
                                onSelect = { machineType = it }
                            )

                            CustomerAreaInput(
                                lengthText = areaLengthText,
                                widthText = areaWidthText,
                                onLengthChange = { areaLengthText = it },
                                onWidthChange = { areaWidthText = it },
                                lengthTag = "sell_area_length",
                                widthTag = "sell_area_width",
                                altLengthText = altAreaLengthText,
                                altWidthText = altAreaWidthText,
                                onAltLengthChange = { altAreaLengthText = it },
                                onAltWidthChange = { altAreaWidthText = it }
                            )

                            Text("${strings.headsLabel}: $inferredHeads", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AariAreas.headOptions.forEach { h ->
                                    FilterChip(
                                        selected = heads == h,
                                        onClick = { heads = h },
                                        label = { Text("${h}H") }
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = yearText,
                                    onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                                    label = { Text(strings.yearLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = needlesText,
                                    onValueChange = { v ->
                                        needlesText = v.filter(Char::isDigit).take(2)
                                    },
                                    label = { Text(strings.needlesLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sell_pick_photo_button")
                                ) {
                                    Icon(
                                        if (photoUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (photoUri != null) strings.photoSelected else strings.pickPhoto, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        videoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sell_pick_video_button")
                                ) {
                                    Icon(
                                        if (videoUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.Videocam,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (videoUri != null) strings.videoSelected else strings.pickVideo, maxLines = 1)
                                }
                            }

                            if (photoUri != null) {
                                val photoRequest = remember(photoUri, context) {
                                    ImageRequest.Builder(context)
                                        .data(photoUri)
                                        .size(720)
                                        .precision(Precision.INEXACT)
                                        .crossfade(false)
                                        .build()
                                }
                                AsyncImage(
                                    model = photoRequest,
                                    contentDescription = strings.photoSelected,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = stateText,
                                    onValueChange = { stateText = it },
                                    label = { Text(strings.stateLabel) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = countryText,
                                    onValueChange = { countryText = it },
                                    label = { Text(strings.countryLabel) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = addressText,
                                onValueChange = { addressText = it },
                                label = { Text(strings.addressLabel) },
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = askingRateText,
                                onValueChange = { askingRateText = it.filter(Char::isDigit).take(10) },
                                label = { Text(strings.customRateLabel) },
                                prefix = { Text("₹ ") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    MoneyStatRow(strings.calculatedRateLabel, quote.depreciatedRate, MaterialTheme.colorScheme.primary, true)
                                    if (customAsking != null && customAsking > 0L) {
                                        MoneyStatRow(strings.customRateLabel, customAsking, MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = sellerName,
                                onValueChange = { sellerName = it },
                                label = { Text(strings.nameLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = sellerEmail,
                                onValueChange = { sellerEmail = it },
                                label = { Text(strings.emailLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = sellerMobile,
                                onValueChange = { sellerMobile = it.take(20) },
                                label = { Text(strings.mobileLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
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
                                    if (addressText.trim().length < 2 || sellerName.isBlank() ||
                                        sellerEmail.trim().length < 3 || sellerMobile.trim().length < 6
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
                                    val resolvedModel = model.trim().ifBlank {
                                        "${inferredHeads}H ${strings.machineTypeName(machineType)}"
                                    }
                                    val resolvedState = stateText.trim().ifBlank { "India" }
                                    val resolvedCountry = countryText.trim().ifBlank { "India" }
                                    val listing = SellListing(
                                        userId = currentUserId,
                                        company = company,
                                        model = resolvedModel,
                                        machineType = machineType.code,
                                        aariArea = if (machineType == MachineType.AARI) aariArea else "",
                                        heads = inferredHeads.toLong(),
                                        needles = needles.toLong(),
                                        year = yearInt.toLong(),
                                        state = resolvedState,
                                        country = resolvedCountry,
                                        address = addressText.trim(),
                                        estimatedRate = quote.depreciatedRate,
                                        askingRate = quote.effectiveRate,
                                        commissionAmount = quote.commissionAmount,
                                        netPayout = quote.netSellerPayout,
                                        sellerName = sellerName.trim(),
                                        sellerEmail = sellerEmail.trim(),
                                        sellerMobile = sellerMobile.trim(),
                                        notes = notesText.trim(),
                                        photoRef = photoUri?.toString().orEmpty(),
                                        videoRef = videoUri?.toString().orEmpty(),
                                        status = "ACTIVE"
                                    )
                                    val summary = CommissionSummaryData(
                                        source = CommissionSummarySource.SELL,
                                        referenceTitle = "${listing.company.ifBlank { "Embroidery" }} ${listing.model}",
                                        machineAmount = listing.askingRate,
                                        commissionAmount = listing.commissionAmount,
                                        details = listOf(
                                            strings.machineTypeLabel to strings.machineTypeName(machineType),
                                            strings.headsLabel to "${listing.heads}H / ${listing.needles}N",
                                            strings.yearLabel to listing.year.toString(),
                                            strings.stateLabel to "${listing.state}, ${listing.country}",
                                            strings.nameLabel to listing.sellerName,
                                            strings.mobileLabel to listing.sellerMobile,
                                            strings.emailLabel to listing.sellerEmail
                                        )
                                    )
                                    onSubmitListing(listing) {
                                        model = ""
                                        askingRateText = ""
                                        notesText = ""
                                        photoUri = null
                                        videoUri = null
                                        mode = 1
                                        onShowCommissionSummary(summary)
                                    }
                                },
                                enabled = !isSaving,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(vertical = 15.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("publish_sell_button")
                            ) {
                                if (isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Rounded.Publish, contentDescription = null)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.submitSell, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                when (listingsState) {
                    is UiState.Loading -> item { Text("Loading...", modifier = Modifier.padding(16.dp)) }
                    is UiState.Error -> item { EmptyRecordCard(listingsState.message) }
                    is UiState.Success -> {
                        val itemsList = listingsState.data
                        if (itemsList.isEmpty()) {
                            item { EmptyRecordCard(strings.emptyState) }
                        } else {
                            itemsIndexed(
                                items = itemsList,
                                key = { idx, item -> item.id.ifBlank { "sell_local_$idx" } }
                            ) { _, item ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    "${item.company.ifBlank { "Embroidery" }} ${item.model}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    "${strings.machineTypeName(MachineType.fromCode(item.machineType))} • ${item.heads}H / ${item.needles}N • ${item.year}" +
                                                        if (item.videoRef.isNotBlank()) " • Video" else if (item.photoRef.isNotBlank()) " • Photo" else "",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onDeleteListing(item.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteLabel)
                                            }
                                        }
                                        MoneyStatRow(strings.calculatedRateLabel, item.estimatedRate)
                                        MoneyStatRow(strings.customRateLabel, item.askingRate, MaterialTheme.colorScheme.primary, true)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedButton(
                                            onClick = {
                                                onShowCommissionSummary(
                                                    CommissionSummaryData(
                                                        source = CommissionSummarySource.SELL,
                                                        referenceTitle = "${item.company.ifBlank { "Embroidery" }} ${item.model}",
                                                        machineAmount = item.askingRate,
                                                        commissionAmount = item.commissionAmount,
                                                        details = listOf(
                                                            strings.machineTypeLabel to strings.machineTypeName(MachineType.fromCode(item.machineType)),
                                                            strings.headsLabel to "${item.heads}H / ${item.needles}N",
                                                            strings.yearLabel to item.year.toString()
                                                        )
                                                    )
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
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
