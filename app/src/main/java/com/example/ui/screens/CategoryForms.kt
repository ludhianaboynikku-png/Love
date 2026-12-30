package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.i18n.LocalizedStrings
import com.example.model.AariAreas
import com.example.model.BuyRequest
import com.example.model.ConditionChoice
import com.example.model.CustomOrder
import com.example.model.FlowAction
import com.example.model.MachineType
import com.example.model.MainCategory
import com.example.model.PartsCategories
import com.example.model.PricingEngine
import com.example.model.SellListing
import com.example.ui.components.CustomerAreaInput
import com.example.ui.components.CustomerFinalDetailsSection
import com.example.ui.components.MachineTypeChipRow
import com.example.ui.components.SignInForSubmitBanner
import com.example.util.LocalAiVoiceGuide

@Composable
private fun CategoryHeadsSelector(
    category: MainCategory,
    headsText: String,
    onHeadsChange: (String) -> Unit
) {
    val aiVoiceGuide = LocalAiVoiceGuide.current
    val maxHeads = if (category == MainCategory.AARI) 39 else 24
    val options = if (category == MainCategory.AARI) AariAreas.aariHeadOptions else AariAreas.multiHeadOptions
    val selected = headsText.toIntOrNull()
    val isOutOfRange = selected != null && (selected < 1 || selected > maxHeads)
    LaunchedEffect(selected, maxHeads) {
        if (isOutOfRange) {
            delay(500L)
            aiVoiceGuide("heads:$maxHeads")
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (category == MainCategory.AARI) "Head (Aari: 1 – 39) *" else "Head (Multi: 1 – 24) *",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { h ->
                FilterChip(
                    selected = selected == h,
                    onClick = { onHeadsChange(h.toString()) },
                    label = { Text("${h}H") },
                    modifier = Modifier.testTag("cat_head_chip_$h")
                )
            }
        }
        OutlinedTextField(
            value = headsText,
            onValueChange = { raw ->
                onHeadsChange(raw.filter(Char::isDigit).take(2))
            },
            label = { Text("Enter Head (1–$maxHeads) *") },
            isError = isOutOfRange,
            supportingText = if (isOutOfRange) {
                { Text("Enter only 1 to $maxHeads") }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cat_heads_input")
        )
    }
}

private fun validateFinalDetails(
    address: String,
    email: String,
    mobile: String,
    location: String
): Boolean =
    address.trim().length >= 2 &&
        email.trim().length >= 3 &&
        mobile.trim().length >= 6 &&
        location.trim().length >= 2

@Composable
fun NewMachineCategoryForm(
    category: MainCategory,
    strings: LocalizedStrings,
    currentUserId: String,
    defaultEmail: String,
    isSignedIn: Boolean,
    isSaving: Boolean,
    onRequireSignIn: () -> Unit,
    onSubmit: (CustomOrder, () -> Unit) -> Unit,
    onSubmitted: (String) -> Unit
) {
    val aiVoiceGuide = LocalAiVoiceGuide.current
    val maxHeads = if (category == MainCategory.AARI) 39 else 24
    var company by remember(category) { mutableStateOf("") }
    var multiSubType by remember(category) { mutableStateOf(MachineType.MULTI) }
    val activeType = if (category == MainCategory.AARI) MachineType.AARI else multiSubType
    var headsText by remember(category) { mutableStateOf("") }
    var needlesText by remember(category) { mutableStateOf("") }
    var lengthText by remember(category) { mutableStateOf("") }
    var widthText by remember(category) { mutableStateOf("") }
    var altLengthText by remember(category) { mutableStateOf("") }
    var altWidthText by remember(category) { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var email by remember(defaultEmail) { mutableStateOf(defaultEmail) }
    var mobile by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "New ${category.displayLabel} Order",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = company,
                onValueChange = { company = it },
                label = { Text("Company / Brand (Any)") },
                placeholder = { Text("Enter company name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cat_company_input")
            )

            if (category == MainCategory.MULTI) {
                Text("Multi Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                MachineTypeChipRow(
                    types = MachineType.multiOnlyTypes,
                    selected = multiSubType,
                    strings = strings,
                    onSelect = { multiSubType = it }
                )
            }

            CategoryHeadsSelector(
                category = category,
                headsText = headsText,
                onHeadsChange = { headsText = it; errorMsg = null }
            )

            if (category == MainCategory.MULTI) {
                OutlinedTextField(
                    value = needlesText,
                    onValueChange = { needlesText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Needles (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            CustomerAreaInput(
                lengthText = lengthText,
                widthText = widthText,
                onLengthChange = { lengthText = it; errorMsg = null },
                onWidthChange = { widthText = it; errorMsg = null },
                lengthTag = "cat_area_length",
                widthTag = "cat_area_width",
                altLengthText = altLengthText,
                altWidthText = altWidthText,
                onAltLengthChange = { altLengthText = it; errorMsg = null },
                onAltWidthChange = { altWidthText = it; errorMsg = null }
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Extra Requirement (Optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            CustomerFinalDetailsSection(
                email = email,
                mobile = mobile,
                address = address,
                location = location,
                onEmailChange = { email = it; errorMsg = null },
                onMobileChange = { mobile = it; errorMsg = null },
                onAddressChange = { address = it; errorMsg = null },
                onLocationChange = { location = it; errorMsg = null },
                strings = strings
            )

            if (!isSignedIn) {
                SignInForSubmitBanner(onSignInClick = onRequireSignIn)
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("cat_form_error")
                )
            }

            Button(
                onClick = {
                    val heads = headsText.toIntOrNull()
                    if (heads == null || heads < 1 || heads > maxHeads) {
                        errorMsg = "Please enter valid heads (1 to $maxHeads)."
                        aiVoiceGuide("heads:$maxHeads")
                        return@Button
                    }
                    if (lengthText.isBlank() || widthText.isBlank()) {
                        errorMsg = "Please enter your required Area Length and Width."
                        aiVoiceGuide("area_missing")
                        return@Button
                    }
                    if (!email.contains("@") && email.isNotBlank()) {
                        errorMsg = "Please enter a valid Gmail ID with @."
                        aiVoiceGuide("email_invalid")
                        return@Button
                    }
                    if (mobile.filter(Char::isDigit).length < 10 && mobile.isNotBlank()) {
                        errorMsg = "Please enter a valid 10-digit mobile number."
                        aiVoiceGuide("mobile_invalid")
                        return@Button
                    }
                    if (!validateFinalDetails(address, email, mobile, location)) {
                        errorMsg = "Please enter Address, Gmail ID, Mobile Number, and Location."
                        aiVoiceGuide("address_required")
                        return@Button
                    }
                    if (!isSignedIn) {
                        onRequireSignIn()
                        return@Button
                    }
                    errorMsg = null
                    val brand = company.trim().ifBlank { "Any Brand" }
                    val area = buildString {
                        append("${lengthText.trim()} × ${widthText.trim()} mm")
                        if (altLengthText.isNotBlank() && altWidthText.isNotBlank()) {
                            append(" (Alt: ${altLengthText.trim()} × ${altWidthText.trim()} mm)")
                        }
                    }.take(120)
                    val needles = needlesText.toIntOrNull()?.coerceIn(1, 24) ?: if (category == MainCategory.AARI) 6 else 9
                    val estPrice = PricingEngine.estimateNewMachinePrice(activeType, heads, needles, area)
                    val title = "NEW ${category.displayLabel} • $brand ${heads}H"
                    val order = CustomOrder(
                        userId = currentUserId,
                        orderKind = "NEW_MACHINE",
                        company = brand,
                        machineType = activeType.code,
                        heads = heads.toLong(),
                        areaSize = area,
                        condition = "NEW",
                        itemTitle = title,
                        quantity = 1L,
                        estimatedRate = estPrice,
                        contactEmail = email.trim(),
                        contactMobile = mobile.trim(),
                        contactAddress = "${address.trim()} | Location: ${location.trim()}",
                        notes = notes.trim(),
                        status = "OPEN"
                    )
                    onSubmit(order) { onSubmitted(title) }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_category_new_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("Submit to Owner", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun OldBuyCategoryForm(
    category: MainCategory,
    strings: LocalizedStrings,
    currentUserId: String,
    defaultName: String,
    defaultEmail: String,
    isSignedIn: Boolean,
    isSaving: Boolean,
    onRequireSignIn: () -> Unit,
    onSubmit: (BuyRequest, () -> Unit) -> Unit,
    onSubmitted: (String) -> Unit
) {
    val aiVoiceGuide = LocalAiVoiceGuide.current
    val maxHeads = if (category == MainCategory.AARI) 39 else 24
    var company by remember(category) { mutableStateOf("") }
    var multiSubType by remember(category) { mutableStateOf(MachineType.MULTI) }
    val activeType = if (category == MainCategory.AARI) MachineType.AARI else multiSubType
    var headsText by remember(category) { mutableStateOf("") }
    var lengthText by remember(category) { mutableStateOf("") }
    var widthText by remember(category) { mutableStateOf("") }
    var altLengthText by remember(category) { mutableStateOf("") }
    var altWidthText by remember(category) { mutableStateOf("") }
    var budgetMaxText by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var email by remember(defaultEmail) { mutableStateOf(defaultEmail) }
    var mobile by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Buy Old ${category.displayLabel}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = company,
                onValueChange = { company = it },
                label = { Text("Preferred Company / Brand (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (category == MainCategory.MULTI) {
                Text("Multi Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                MachineTypeChipRow(
                    types = MachineType.multiOnlyTypes,
                    selected = multiSubType,
                    strings = strings,
                    onSelect = { multiSubType = it }
                )
            }

            CategoryHeadsSelector(
                category = category,
                headsText = headsText,
                onHeadsChange = { headsText = it; errorMsg = null }
            )

            CustomerAreaInput(
                lengthText = lengthText,
                widthText = widthText,
                onLengthChange = { lengthText = it; errorMsg = null },
                onWidthChange = { widthText = it; errorMsg = null },
                lengthTag = "cat_area_length",
                widthTag = "cat_area_width",
                altLengthText = altLengthText,
                altWidthText = altWidthText,
                onAltLengthChange = { altLengthText = it; errorMsg = null },
                onAltWidthChange = { altWidthText = it; errorMsg = null }
            )

            OutlinedTextField(
                value = budgetMaxText,
                onValueChange = { budgetMaxText = it.filter(Char::isDigit).take(10) },
                label = { Text("Your Budget (₹ Optional)") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Requirement Note (Optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            CustomerFinalDetailsSection(
                email = email,
                mobile = mobile,
                address = address,
                location = location,
                onEmailChange = { email = it; errorMsg = null },
                onMobileChange = { mobile = it; errorMsg = null },
                onAddressChange = { address = it; errorMsg = null },
                onLocationChange = { location = it; errorMsg = null },
                strings = strings
            )

            if (!isSignedIn) {
                SignInForSubmitBanner(onSignInClick = onRequireSignIn)
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("cat_form_error")
                )
            }

            Button(
                onClick = {
                    val heads = headsText.toIntOrNull()
                    if (heads == null || heads < 1 || heads > maxHeads) {
                        errorMsg = "Please enter valid heads (1 to $maxHeads)."
                        aiVoiceGuide("heads:$maxHeads")
                        return@Button
                    }
                    if (lengthText.isBlank() || widthText.isBlank()) {
                        errorMsg = "Please enter your required Area Length and Width."
                        aiVoiceGuide("area_missing")
                        return@Button
                    }
                    if (!email.contains("@") && email.isNotBlank()) {
                        errorMsg = "Please enter a valid Gmail ID with @."
                        aiVoiceGuide("email_invalid")
                        return@Button
                    }
                    if (mobile.filter(Char::isDigit).length < 10 && mobile.isNotBlank()) {
                        errorMsg = "Please enter a valid 10-digit mobile number."
                        aiVoiceGuide("mobile_invalid")
                        return@Button
                    }
                    if (!validateFinalDetails(address, email, mobile, location)) {
                        errorMsg = "Please enter Address, Gmail ID, Mobile Number, and Location."
                        aiVoiceGuide("address_required")
                        return@Button
                    }
                    if (!isSignedIn) {
                        onRequireSignIn()
                        return@Button
                    }
                    errorMsg = null
                    val brand = company.trim().ifBlank { "Any Brand" }
                    val area = buildString {
                        append("${lengthText.trim()} × ${widthText.trim()} mm")
                        if (altLengthText.isNotBlank() && altWidthText.isNotBlank()) {
                            append(" (Alt: ${altLengthText.trim()} × ${altWidthText.trim()} mm)")
                        }
                    }.take(120)
                    val budget = budgetMaxText.toLongOrNull() ?: 0L
                    val req = BuyRequest(
                        userId = currentUserId,
                        preferredCompany = brand,
                        machineType = activeType.code,
                        aariArea = area,
                        preferredArea = location.trim(),
                        headsRequired = heads.toLong(),
                        budgetMin = 0L,
                        budgetMax = budget,
                        estimatedCommission = PricingEngine.calculateCommission(budget),
                        buyerName = defaultName.ifBlank { email.substringBefore("@") },
                        buyerEmail = email.trim(),
                        buyerMobile = mobile.trim(),
                        buyerAddress = address.trim(),
                        notes = notes.trim(),
                        status = "OPEN"
                    )
                    onSubmit(req) { onSubmitted("OLD BUY ${category.displayLabel} • ${heads}H") }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_category_old_buy_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("Submit to Owner", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun OldSellCategoryForm(
    category: MainCategory,
    strings: LocalizedStrings,
    currentUserId: String,
    defaultName: String,
    defaultEmail: String,
    isSignedIn: Boolean,
    isSaving: Boolean,
    onRequireSignIn: () -> Unit,
    onSubmit: (SellListing, () -> Unit) -> Unit,
    onSubmitted: (String) -> Unit
) {
    val aiVoiceGuide = LocalAiVoiceGuide.current
    val context = LocalContext.current
    val maxHeads = if (category == MainCategory.AARI) 39 else 24
    var company by remember(category) { mutableStateOf("") }
    var model by remember(category) { mutableStateOf("") }
    var multiSubType by remember(category) { mutableStateOf(MachineType.MULTI) }
    val activeType = if (category == MainCategory.AARI) MachineType.AARI else multiSubType
    var headsText by remember(category) { mutableStateOf("") }
    var needlesText by remember(category) { mutableStateOf("") }
    var yearText by remember(category) { mutableStateOf("") }
    var lengthText by remember(category) { mutableStateOf("") }
    var widthText by remember(category) { mutableStateOf("") }
    var altLengthText by remember(category) { mutableStateOf("") }
    var altWidthText by remember(category) { mutableStateOf("") }
    var askingRateText by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var address by remember { mutableStateOf("") }
    var email by remember(defaultEmail) { mutableStateOf(defaultEmail) }
    var mobile by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) photoUri = uri }
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) videoUri = uri }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Sell Old ${category.displayLabel}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = company,
                onValueChange = { company = it },
                label = { Text("Company / Brand") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Model Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cat_sell_model_input")
            )

            if (category == MainCategory.MULTI) {
                Text("Multi Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                MachineTypeChipRow(
                    types = MachineType.multiOnlyTypes,
                    selected = multiSubType,
                    strings = strings,
                    onSelect = { multiSubType = it }
                )
            }

            CategoryHeadsSelector(
                category = category,
                headsText = headsText,
                onHeadsChange = { headsText = it; errorMsg = null }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = yearText,
                    onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Year *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = needlesText,
                    onValueChange = { needlesText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Needles") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            CustomerAreaInput(
                lengthText = lengthText,
                widthText = widthText,
                onLengthChange = { lengthText = it; errorMsg = null },
                onWidthChange = { widthText = it; errorMsg = null },
                lengthTag = "cat_area_length",
                widthTag = "cat_area_width",
                altLengthText = altLengthText,
                altWidthText = altWidthText,
                onAltLengthChange = { altLengthText = it; errorMsg = null },
                onAltWidthChange = { altWidthText = it; errorMsg = null }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(if (photoUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (photoUri != null) strings.photoSelected else strings.pickPhoto, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(if (videoUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (videoUri != null) strings.videoSelected else strings.pickVideo, maxLines = 1)
                }
            }

            if (photoUri != null) {
                val req = remember(photoUri, context) {
                    ImageRequest.Builder(context).data(photoUri).size(720).precision(Precision.INEXACT).crossfade(false).build()
                }
                AsyncImage(
                    model = req,
                    contentDescription = strings.photoSelected,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            OutlinedTextField(
                value = askingRateText,
                onValueChange = { askingRateText = it.filter(Char::isDigit).take(10) },
                label = { Text("Asking Price (₹)") },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Condition / Details (Optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            CustomerFinalDetailsSection(
                email = email,
                mobile = mobile,
                address = address,
                location = location,
                onEmailChange = { email = it; errorMsg = null },
                onMobileChange = { mobile = it; errorMsg = null },
                onAddressChange = { address = it; errorMsg = null },
                onLocationChange = { location = it; errorMsg = null },
                strings = strings
            )

            if (!isSignedIn) {
                SignInForSubmitBanner(onSignInClick = onRequireSignIn)
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("cat_form_error")
                )
            }

            Button(
                onClick = {
                    val heads = headsText.toIntOrNull()
                    if (heads == null || heads < 1 || heads > maxHeads) {
                        errorMsg = "Please enter valid heads (1 to $maxHeads)."
                        aiVoiceGuide("heads:$maxHeads")
                        return@Button
                    }
                    if (lengthText.isBlank() || widthText.isBlank()) {
                        errorMsg = "Please enter your machine Area Length and Width."
                        aiVoiceGuide("area_missing")
                        return@Button
                    }
                    if (!email.contains("@") && email.isNotBlank()) {
                        errorMsg = "Please enter a valid Gmail ID with @."
                        aiVoiceGuide("email_invalid")
                        return@Button
                    }
                    if (mobile.filter(Char::isDigit).length < 10 && mobile.isNotBlank()) {
                        errorMsg = "Please enter a valid 10-digit mobile number."
                        aiVoiceGuide("mobile_invalid")
                        return@Button
                    }
                    if (!validateFinalDetails(address, email, mobile, location)) {
                        errorMsg = "Please enter Address, Gmail ID, Mobile Number, and Location."
                        aiVoiceGuide("address_required")
                        return@Button
                    }
                    if (!isSignedIn) {
                        onRequireSignIn()
                        return@Button
                    }
                    errorMsg = null
                    val yearInt = (yearText.toIntOrNull() ?: 2022).coerceIn(1995, 2026)
                    val needlesInt = (needlesText.toIntOrNull() ?: if (category == MainCategory.AARI) 6 else 9).coerceIn(1, 24)
                    val area = buildString {
                        append("${lengthText.trim()} × ${widthText.trim()} mm")
                        if (altLengthText.isNotBlank() && altWidthText.isNotBlank()) {
                            append(" (Alt: ${altLengthText.trim()} × ${altWidthText.trim()} mm)")
                        }
                    }.take(120)
                    val customRate = askingRateText.toLongOrNull()
                    val quote = PricingEngine.calculateQuote(activeType, heads, needlesInt, (2026 - yearInt).coerceAtLeast(0), area, customRate)
                    val resolvedModel = model.trim().ifBlank { "${heads}H ${category.displayLabel}" }
                    val listing = SellListing(
                        userId = currentUserId,
                        company = company.trim(),
                        model = resolvedModel,
                        machineType = activeType.code,
                        aariArea = area,
                        heads = heads.toLong(),
                        needles = needlesInt.toLong(),
                        year = yearInt.toLong(),
                        state = location.trim(),
                        country = "India",
                        address = address.trim(),
                        estimatedRate = quote.depreciatedRate,
                        askingRate = quote.effectiveRate,
                        commissionAmount = quote.commissionAmount,
                        netPayout = quote.netSellerPayout,
                        sellerName = defaultName.ifBlank { email.substringBefore("@") },
                        sellerEmail = email.trim(),
                        sellerMobile = mobile.trim(),
                        notes = notes.trim(),
                        photoRef = photoUri?.toString().orEmpty(),
                        videoRef = videoUri?.toString().orEmpty(),
                        status = "ACTIVE"
                    )
                    onSubmit(listing) { onSubmitted("OLD SELL ${category.displayLabel} • ${heads}H") }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_category_old_sell_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("Submit to Owner", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private enum class PartKind(val code: String, val label: String) {
    ELECTRONIC("ELECTRONIC", "Electronic Part"),
    MECHANICAL("MECHANICAL", "Mechanical Part")
}

private val electronicPartCategories = listOf(
    "Main Board / Computer Panel",
    "Servo Motor / XY Drive",
    "Power Supply / PCB Card",
    "Display / Touch / Keypad",
    "Sensor / Wiring / Harness",
    "Other Electronic Part"
)

private val mechanicalPartCategories = listOf(
    "Rotary Hook / Shuttle / Bobbin",
    "Belt / Gear / Bearing",
    "Frame / Pantograph / Clamp",
    "Tension / Needle Bar / Foot",
    "Thread / Zari / Sequins",
    "Other Mechanical Part"
)

@Composable
fun PartsCategoryForm(
    condition: ConditionChoice,
    action: FlowAction = FlowAction.BUY,
    strings: LocalizedStrings,
    currentUserId: String,
    defaultEmail: String,
    isSignedIn: Boolean,
    isSaving: Boolean,
    onRequireSignIn: () -> Unit,
    onSubmit: (CustomOrder, () -> Unit) -> Unit,
    onSubmitted: (String) -> Unit
) {
    val aiVoiceGuide = LocalAiVoiceGuide.current
    val context = LocalContext.current
    var partKind by remember { mutableStateOf<PartKind?>(null) }
    var saleMode by remember { mutableStateOf("WHOLESALE") } // WHOLESALE or RETAIL
    val categoryOptions = when (partKind) {
        PartKind.ELECTRONIC -> electronicPartCategories
        PartKind.MECHANICAL -> mechanicalPartCategories
        null -> PartsCategories.all
    }
    var selectedCategory by remember(partKind) { mutableStateOf(categoryOptions.first()) }
    var brandName by remember { mutableStateOf("") }
    var itemTitle by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf(if (action == FlowAction.SELL) "10" else "1") }
    var rateText by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var address by remember { mutableStateOf("") }
    var email by remember(defaultEmail) { mutableStateOf(defaultEmail) }
    var mobile by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showPartKindConfirmDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) photoUri = uri }

    fun submitWithKind(chosenKind: PartKind) {
        val title = itemTitle.trim()
        val qty = (qtyText.toLongOrNull() ?: 1L).coerceIn(1L, 1000L)
        val rate = (rateText.toLongOrNull() ?: 0L).coerceIn(0L, 500_000_000L)
        val validCats = if (chosenKind == PartKind.ELECTRONIC) electronicPartCategories else mechanicalPartCategories
        val finalSubCat = if (selectedCategory in validCats) selectedCategory else validCats.first()
        val modeTag = if (action == FlowAction.SELL) "[${saleMode} SELL]" else "[BUY]"
        val finalNotes = buildString {
            append(notes.trim())
            if (photoUri != null) {
                if (isNotEmpty()) append("\n")
                append("[Product photo attached]")
            }
        }.take(1000)
        val order = CustomOrder(
            userId = currentUserId,
            orderKind = "PARTS",
            condition = condition.code,
            company = brandName.trim().take(100),
            category = "${chosenKind.code} • $finalSubCat".take(100),
            itemTitle = "$modeTag ${condition.displayLabel} • ${chosenKind.label} • $title".take(160),
            quantity = qty,
            estimatedRate = rate,
            contactEmail = email.trim(),
            contactMobile = mobile.trim(),
            contactAddress = "${address.trim()} | Location: ${location.trim()}".take(400),
            notes = finalNotes,
            status = "OPEN"
        )
        onSubmit(order) {
            onSubmitted("${chosenKind.code} • ${condition.displayLabel} Saman • $title")
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Prominent top banner showing Electronics Part vs Mechanical Part status immediately
            val bannerBg = when (partKind) {
                PartKind.ELECTRONIC -> MaterialTheme.colorScheme.primaryContainer
                PartKind.MECHANICAL -> MaterialTheme.colorScheme.secondaryContainer
                null -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
            }
            val bannerFg = when (partKind) {
                PartKind.ELECTRONIC -> MaterialTheme.colorScheme.onPrimaryContainer
                PartKind.MECHANICAL -> MaterialTheme.colorScheme.onSecondaryContainer
                null -> MaterialTheme.colorScheme.onTertiaryContainer
            }
            val bannerIcon = when (partKind) {
                PartKind.ELECTRONIC -> Icons.Rounded.Bolt
                PartKind.MECHANICAL -> Icons.Rounded.Build
                null -> Icons.Rounded.Bolt
            }
            val bannerTitle = when (partKind) {
                PartKind.ELECTRONIC -> "Electronics Part"
                PartKind.MECHANICAL -> "Mechanical Part"
                null -> "Electronic / Mechanical Part?"
            }
            val bannerSubtitle = when (partKind) {
                PartKind.ELECTRONIC -> "Will be submitted under the ELECTRONIC option"
                PartKind.MECHANICAL -> "Will be submitted under the MECHANICAL option"
                null -> "Tap below or choose before submitting"
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bannerBg,
                border = BorderStroke(1.dp, bannerFg.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("parts_type_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(bannerIcon, contentDescription = null, tint = bannerFg, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bannerTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = bannerFg
                        )
                        Text(
                            text = bannerSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = bannerFg.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Text(
                text = if (action == FlowAction.SELL) {
                    "Sell ${condition.displayLabel} Saman / Parts"
                } else {
                    "Buy ${condition.displayLabel} Saman / Parts"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Part Kind Selector: Electronic vs Mechanical
            Text(
                text = "Part Type (Electronic / Mechanical) *",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { partKind = PartKind.ELECTRONIC; errorMsg = null },
                    shape = RoundedCornerShape(12.dp),
                    color = if (partKind == PartKind.ELECTRONIC) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(
                        if (partKind == PartKind.ELECTRONIC) 2.dp else 1.dp,
                        if (partKind == PartKind.ELECTRONIC) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("parts_kind_electronic")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (partKind == PartKind.ELECTRONIC) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Electronic",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    onClick = { partKind = PartKind.MECHANICAL; errorMsg = null },
                    shape = RoundedCornerShape(12.dp),
                    color = if (partKind == PartKind.MECHANICAL) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(
                        if (partKind == PartKind.MECHANICAL) 2.dp else 1.dp,
                        if (partKind == PartKind.MECHANICAL) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("parts_kind_mechanical")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.Build,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (partKind == PartKind.MECHANICAL) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Mechanical",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (action == FlowAction.SELL) {
                Text("Sale Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = saleMode == "WHOLESALE",
                        onClick = { saleMode = "WHOLESALE" },
                        label = { Text("Wholesale") },
                        modifier = Modifier.testTag("parts_sale_wholesale")
                    )
                    FilterChip(
                        selected = saleMode == "RETAIL",
                        onClick = { saleMode = "RETAIL" },
                        label = { Text("Single / Retail") },
                        modifier = Modifier.testTag("parts_sale_retail")
                    )
                }
            }

            Text("Part Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                categoryOptions.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { cat ->
                            val selected = selectedCategory == cat
                            Surface(
                                onClick = { selectedCategory = cat },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Product Image Picker (zero-permission Android Photo Picker)
            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("parts_pick_photo_button")
            ) {
                Icon(
                    imageVector = if (photoUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (photoUri != null) "Product Photo Added (Change)" else "Add Product Photo (Optional)")
            }
            photoUri?.let { uri ->
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(uri)
                        .crossfade(true)
                        .precision(Precision.INEXACT)
                        .size(800, 480)
                        .build(),
                    contentDescription = "Selected product photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            OutlinedTextField(
                value = brandName,
                onValueChange = { brandName = it },
                label = { Text("Brand / Company (Optional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cat_parts_brand_input")
            )
            OutlinedTextField(
                value = itemTitle,
                onValueChange = { itemTitle = it; errorMsg = null },
                label = { Text("Model / Part / Saman Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cat_parts_name_input")
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Quantity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cat_parts_qty_input")
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter(Char::isDigit).take(9) },
                    label = { Text(if (action == FlowAction.SELL) "Price / Rate (₹)" else "Budget (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cat_parts_rate_input")
                )
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Details (Optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            CustomerFinalDetailsSection(
                email = email,
                mobile = mobile,
                address = address,
                location = location,
                onEmailChange = { email = it; errorMsg = null },
                onMobileChange = { mobile = it; errorMsg = null },
                onAddressChange = { address = it; errorMsg = null },
                onLocationChange = { location = it; errorMsg = null },
                strings = strings
            )

            if (!isSignedIn) {
                SignInForSubmitBanner(onSignInClick = onRequireSignIn)
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("cat_form_error")
                )
            }

            Button(
                onClick = {
                    val title = itemTitle.trim()
                    if (title.isBlank()) {
                        errorMsg = "Please enter the model / part name."
                        aiVoiceGuide("part name missing")
                        return@Button
                    }
                    if (!email.contains("@") && email.isNotBlank()) {
                        errorMsg = "Please enter a valid Gmail ID with @."
                        aiVoiceGuide("email_invalid")
                        return@Button
                    }
                    if (mobile.filter(Char::isDigit).length < 10 && mobile.isNotBlank()) {
                        errorMsg = "Please enter a valid 10-digit mobile number."
                        aiVoiceGuide("mobile_invalid")
                        return@Button
                    }
                    if (!validateFinalDetails(address, email, mobile, location)) {
                        errorMsg = "Please enter Address, Gmail ID, Mobile Number, and Location."
                        aiVoiceGuide("address_required")
                        return@Button
                    }
                    if (!isSignedIn) {
                        onRequireSignIn()
                        return@Button
                    }
                    errorMsg = null
                    val currentKind = partKind
                    if (currentKind == null) {
                        aiVoiceGuide("part_kind_confirm")
                        showPartKindConfirmDialog = true
                    } else {
                        submitWithKind(currentKind)
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_category_parts_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("Submit to Owner", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showPartKindConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showPartKindConfirmDialog = false },
            title = { Text("Electronic or Mechanical?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Before submitting, please confirm whether this is an Electronic part or a Mechanical part. Electronic parts are submitted directly under the ELECTRONIC option."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPartKindConfirmDialog = false
                        partKind = PartKind.ELECTRONIC
                        submitWithKind(PartKind.ELECTRONIC)
                    },
                    modifier = Modifier.testTag("parts_confirm_electronic")
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Electronic")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { showPartKindConfirmDialog = false }) {
                        Text("Cancel")
                    }
                    OutlinedButton(
                        onClick = {
                            showPartKindConfirmDialog = false
                            partKind = PartKind.MECHANICAL
                            submitWithKind(PartKind.MECHANICAL)
                        },
                        colors = ButtonDefaults.outlinedButtonColors(),
                        modifier = Modifier.testTag("parts_confirm_mechanical")
                    ) {
                        Text("Mechanical")
                    }
                }
            },
            modifier = Modifier.testTag("parts_kind_prompt_dialog")
        )
    }
}

