package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.KarigarRole
import com.example.model.KarigarSubmission
import com.example.model.KarigarWorkerType
import com.example.model.PublicKarigarItem
import com.example.ui.components.EmptyRecordCard
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExternalIntents
import com.example.util.LocalAiVoiceGuide

/**
 * Separate dedicated Workforce screen strictly scoped to ONE role:
 * - KarigarRole.SEEKING_WORK ("Kaam Chahiye" — Karigar / Operator / Helper looking for work)
 * - KarigarRole.HIRING ("Karigar / Helper Chahiye" — Factory looking to hire staff)
 *
 * BOTH separate categories support:
 * - Worker Type: Karigar, Operator, Helper
 * - Machine Type: Multi AND Aari
 * - Person Count: Kitne bande kaam karna chahte hain / kitne chahiye (1–100)
 *
 * STRICT PRIVACY:
 * Public cards show ONLY Worker Type, Machine (Multi/Aari), Count, Name, and 1/2-machine Salary.
 * Mobile number, current area, preferred area, and address stay strictly private in Owner Inbox.
 */
@Composable
fun KarigarScreen(
    fixedRole: KarigarRole,
    publicKarigar: List<PublicKarigarItem>,
    currentUserId: String,
    defaultName: String,
    isSignedIn: Boolean,
    isSaving: Boolean,
    onRequireSignIn: () -> Unit,
    onSubmitKarigar: (KarigarSubmission, () -> Unit) -> Unit,
    onAskAi: (String) -> Unit,
    onBack: () -> Unit
) {
    val isHiring = fixedRole == KarigarRole.HIRING
    var activeTab by remember(fixedRole) { mutableIntStateOf(0) } // 0=Public List, 1=Submit Form
    var workerFilter by remember(fixedRole) { mutableStateOf("ALL") } // ALL, KARIGAR, OPERATOR, HELPER
    var machineFilter by remember(fixedRole) { mutableStateOf("ALL") } // ALL, MULTI, AARI

    val roleItems = remember(publicKarigar, fixedRole) {
        publicKarigar.filter { it.role == fixedRole.code }
    }
    val filteredList = remember(roleItems, workerFilter, machineFilter) {
        roleItems.filter { item ->
            val typeOk = workerFilter == "ALL" || item.workerType.ifBlank { "KARIGAR" }.equals(workerFilter, ignoreCase = true)
            val machineOk = machineFilter == "ALL" || item.machineCategory == machineFilter
            typeOk && machineOk
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag(if (isHiring) "staff_hiring_screen" else "kaam_seeking_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("karigar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isHiring) MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.secondaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isHiring) Icons.Rounded.Groups else Icons.Rounded.Engineering,
                            contentDescription = null,
                            tint = if (isHiring) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isHiring) "Staff Chahiye" else "Kaam Chahiye",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Karigar • Operator • Helper (Multi & Aari)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Strict privacy banner
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("karigar_privacy_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Privacy Protected: Public list shows ONLY Name, Type, Count & Salary. Mobile, area & address stay strictly private.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            item {
                val tabLabels = if (isHiring) {
                    listOf("List (${roleItems.size})", "Post Staff Need")
                } else {
                    listOf("List (${roleItems.size})", "Submit Work Form")
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabLabels.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, tabLabels.size),
                            modifier = Modifier.testTag(
                                if (idx == 0) "karigar_tab_list" else "karigar_tab_form"
                            )
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            if (activeTab == 0) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Worker Type filter: Karigar / Operator / Helper
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = workerFilter == "ALL",
                                onClick = { workerFilter = "ALL" },
                                label = { Text("All (${roleItems.size})") },
                                modifier = Modifier.testTag("karigar_worker_filter_all")
                            )
                            KarigarWorkerType.entries.forEach { wt ->
                                FilterChip(
                                    selected = workerFilter == wt.code,
                                    onClick = { workerFilter = wt.code },
                                    label = { Text(wt.label) },
                                    modifier = Modifier.testTag("karigar_worker_filter_${wt.code.lowercase()}")
                                )
                            }
                        }
                        // Machine Type filter: Multi + Aari
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = machineFilter == "ALL",
                                onClick = { machineFilter = "ALL" },
                                label = { Text("Multi + Aari") },
                                modifier = Modifier.testTag("karigar_machine_filter_all")
                            )
                            FilterChip(
                                selected = machineFilter == "MULTI",
                                onClick = { machineFilter = "MULTI" },
                                label = { Text("Multi") },
                                leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("karigar_machine_filter_multi")
                            )
                            FilterChip(
                                selected = machineFilter == "AARI",
                                onClick = { machineFilter = "AARI" },
                                label = { Text("Aari") },
                                leadingIcon = { Icon(Icons.Rounded.PrecisionManufacturing, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("karigar_machine_filter_aari")
                            )
                        }
                    }
                }

                if (filteredList.isEmpty()) {
                    item {
                        EmptyRecordCard(
                            if (isHiring) {
                                "No staff requirements listed yet. Tap \"Post Staff Need\" to submit how many Karigar, Operator, or Helper you need (Multi / Aari)."
                            } else {
                                "No workers listed yet. Tap \"Submit Work Form\" to add how many Karigar, Operator, or Helper want work (Multi / Aari)."
                            }
                        )
                    }
                    item {
                        Button(
                            onClick = { activeTab = 1 },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("karigar_empty_open_form_btn")
                        ) {
                            Text(if (isHiring) "Post Staff Need" else "Submit Work Form")
                        }
                    }
                } else {
                    items(
                        items = filteredList,
                        key = { it.id.ifBlank { "${it.role}_${it.workerType}_${it.displayName}_${it.hashCode()}" } }
                    ) { item ->
                        PublicKarigarCard(item = item)
                    }
                }
            } else {
                item {
                    KarigarSubmissionForm(
                        role = fixedRole,
                        currentUserId = currentUserId,
                        defaultName = defaultName,
                        isSignedIn = isSignedIn,
                        isSaving = isSaving,
                        onRequireSignIn = onRequireSignIn,
                        onSubmit = { submission, done ->
                            onSubmitKarigar(submission) {
                                done()
                                activeTab = 0
                            }
                        },
                        onAskAi = onAskAi
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(148.dp)) }
        }
    }
}

/**
 * Strictly zero-PII public card.
 * Shows ONLY:
 * - Role pill (Kaam Chahiye / Staff Chahiye)
 * - Worker type badge (KARIGAR / OPERATOR / HELPER)
 * - Machine type badge (MULTI / AARI)
 * - Count (e.g. "2 Bande Available" / "3 Bande Chahiye")
 * - Name
 * - 1 Machine Salary & 2 Machine Salary
 * - WhatsApp Connect button (never shows raw digits, phone, address, or area!)
 */
@Composable
fun PublicKarigarCard(item: PublicKarigarItem) {
    val context = LocalContext.current
    val isHiring = item.role == KarigarRole.HIRING.code
    val roleLabel = if (isHiring) "STAFF CHAHIYE" else "KAAM CHAHIYE"
    val workerType = KarigarWorkerType.fromCode(item.workerType)
    val machineLabel = if (item.machineCategory == "AARI") "AARI" else "MULTI"
    val count = item.personCount.coerceAtLeast(1L)
    val countLabel = if (isHiring) "$count ${workerType.label} Chahiye" else "$count ${workerType.label} Available"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("public_karigar_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isHiring) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = roleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isHiring) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = workerType.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = machineLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayName.ifBlank { workerType.label },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = "1 Machine Salary",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${ExternalIntents.formatInr(item.salaryOneMachineInr)} / mo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = "2 Machine Salary",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${ExternalIntents.formatInr(item.salaryTwoMachinesInr)} / mo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Phone & Area Hidden",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        val msg = "Namaste Deep Computer Embroidery, I saw listing: " +
                            "$roleLabel • $countLabel • $machineLabel • Name: ${item.displayName} • " +
                            "1 Machine: ${ExternalIntents.formatInr(item.salaryOneMachineInr)} • " +
                            "2 Machine: ${ExternalIntents.formatInr(item.salaryTwoMachinesInr)}."
                        ExternalIntents.openWhatsApp(context, msg)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("karigar_whatsapp_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Chat,
                        contentDescription = "Connect on WhatsApp",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Connect", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun KarigarSubmissionForm(
    role: KarigarRole,
    currentUserId: String,
    defaultName: String,
    isSignedIn: Boolean,
    isSaving: Boolean,
    onRequireSignIn: () -> Unit,
    onSubmit: (KarigarSubmission, () -> Unit) -> Unit,
    onAskAi: (String) -> Unit
) {
    val isHiring = role == KarigarRole.HIRING
    val voiceGuide = LocalAiVoiceGuide.current

    var workerType by remember(role) { mutableStateOf(KarigarWorkerType.KARIGAR) }
    var machineCategory by remember(role) { mutableStateOf("MULTI") } // MULTI or AARI
    var countText by remember(role) { mutableStateOf("1") }
    var name by remember(role, defaultName) { mutableStateOf(defaultName) }
    var currentArea by remember(role) { mutableStateOf("") }
    var preferredArea by remember(role) { mutableStateOf("") }
    var salaryOneText by remember(role) { mutableStateOf("") }
    var salaryTwoText by remember(role) { mutableStateOf("") }
    var mobile by remember(role) { mutableStateOf("") }
    var address by remember(role) { mutableStateOf("") }
    var notes by remember(role) { mutableStateOf("") }
    var errorMsg by remember(role) { mutableStateOf<String?>(null) }

    val parsedCount = countText.toIntOrNull()?.coerceIn(1, 100) ?: 1

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("karigar_form_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isHiring) "Staff Chahiye Form" else "Kaam Chahiye Form",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Select Karigar / Operator / Helper and Multi or Aari. Public list shows ONLY Name, Type, Count & Salary — Mobile, Area & Address stay strictly private.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Worker Type selector: Karigar / Operator / Helper
            Text(
                text = if (isHiring) "Kya chahiye? (Karigar / Operator / Helper)*" else "Aapka kaam? (Karigar / Operator / Helper)*",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KarigarWorkerType.entries.forEach { wt ->
                    FilterChip(
                        selected = workerType == wt,
                        onClick = { workerType = wt },
                        label = { Text(wt.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("karigar_form_worker_${wt.code.lowercase()}")
                    )
                }
            }

            // Machine Category selector (BOTH Multi and Aari prominently in BOTH categories!)
            Text(
                text = "Machine Type (Select Multi or Aari)*",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = machineCategory == "MULTI",
                    onClick = { machineCategory = "MULTI" },
                    label = { Text("Multi Machine") },
                    leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("karigar_form_machine_multi")
                )
                FilterChip(
                    selected = machineCategory == "AARI",
                    onClick = { machineCategory = "AARI" },
                    label = { Text("Aari Machine") },
                    leadingIcon = { Icon(Icons.Rounded.PrecisionManufacturing, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("karigar_form_machine_aari")
                )
            }

            // Kitne Bande (Headcount) stepper + direct number box
            Text(
                text = if (isHiring) {
                    "Kitne ${workerType.label} chahiye?*"
                } else {
                    "Kitne ${workerType.label} kaam karna chahte hain?*"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val next = (parsedCount - 1).coerceAtLeast(1)
                        countText = next.toString()
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("karigar_count_minus")
                ) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease count")
                }
                OutlinedTextField(
                    value = countText,
                    onValueChange = { raw ->
                        val digits = raw.filter(Char::isDigit).take(3)
                        val num = digits.toIntOrNull()
                        countText = when {
                            digits.isEmpty() -> ""
                            num != null && num > 100 -> "100"
                            else -> digits
                        }
                    },
                    label = { Text("Count (1–100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("karigar_count_input")
                )
                OutlinedButton(
                    onClick = {
                        val next = (parsedCount + 1).coerceAtMost(100)
                        countText = next.toString()
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("karigar_count_plus")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase count")
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = {
                    Text(
                        if (isHiring) "Name / Factory Name (Shown Publicly)*"
                        else "${workerType.label} Full Name (Shown Publicly)*"
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("karigar_name_input")
            )

            OutlinedTextField(
                value = currentArea,
                onValueChange = { currentArea = it },
                label = {
                    Text(
                        if (isHiring) "Current Factory Area (Private)*"
                        else "Kis area me kaam karte ho (Private)*"
                    )
                },
                placeholder = { Text("e.g., Surat Ring Road / Ludhiana / Bhiwandi") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("karigar_current_area_input")
            )

            OutlinedTextField(
                value = preferredArea,
                onValueChange = { preferredArea = it },
                label = {
                    Text(
                        if (isHiring) "Kaha ${workerType.label} chahiye / Work Area (Private)*"
                        else "Kaha kaam karna hai / Preferred Area (Private)*"
                    )
                },
                placeholder = { Text("e.g., Ludhiana Industrial Area / Any") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("karigar_preferred_area_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = salaryOneText,
                    onValueChange = { salaryOneText = it.filter(Char::isDigit).take(7) },
                    label = { Text("1 Machine ₹/mo*") },
                    placeholder = { Text("e.g. 18000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("karigar_salary_1_input")
                )
                OutlinedTextField(
                    value = salaryTwoText,
                    onValueChange = { salaryTwoText = it.filter(Char::isDigit).take(7) },
                    label = { Text("2 Machine ₹/mo*") },
                    placeholder = { Text("e.g. 28000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("karigar_salary_2_input")
                )
            }

            // Private contact notice
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Private Contact (Hidden from public • Owner Inbox only)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            OutlinedTextField(
                value = mobile,
                onValueChange = { mobile = it.filter(Char::isDigit).take(15) },
                label = { Text("Mobile Number (Private)*") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("karigar_mobile_input")
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Full Address / Location (Private)*") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("karigar_address_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Experience / Extra Notes (Optional, Private)") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("karigar_notes_input")
            )

            errorMsg?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("karigar_form_error")
                )
            }

            Button(
                onClick = {
                    val countVal = countText.toLongOrNull() ?: 0L
                    val s1 = salaryOneText.toLongOrNull() ?: 0L
                    val s2 = salaryTwoText.toLongOrNull() ?: 0L
                    val errKey: String? = when {
                        countVal !in 1L..100L -> {
                            errorMsg = "Please enter how many people (1 to 100)."
                            "person_count"
                        }
                        name.isBlank() -> {
                            errorMsg = "Please enter name (shown publicly)."
                            "karigar_name"
                        }
                        currentArea.isBlank() || preferredArea.isBlank() -> {
                            errorMsg = "Please enter both current area and preferred work area."
                            "location"
                        }
                        s1 <= 0L || s2 <= 0L -> {
                            errorMsg = "Please enter salary for both 1 machine and 2 machines (₹/month)."
                            "salary"
                        }
                        mobile.filter(Char::isDigit).length < 10 -> {
                            errorMsg = "Please enter a valid 10-digit mobile number."
                            "mobile"
                        }
                        address.trim().length < 2 -> {
                            errorMsg = "Please enter your full address / location."
                            "address"
                        }
                        else -> null
                    }
                    if (errKey != null) {
                        voiceGuide(errKey)
                    } else if (!isSignedIn) {
                        errorMsg = "Please sign in with Google to submit securely."
                        onRequireSignIn()
                    } else {
                        errorMsg = null
                        onSubmit(
                            KarigarSubmission(
                                userId = currentUserId,
                                role = role.code,
                                workerType = workerType.code,
                                machineCategory = machineCategory,
                                personCount = countVal,
                                name = name.trim(),
                                currentArea = currentArea.trim(),
                                preferredArea = preferredArea.trim(),
                                salaryOneMachineInr = s1,
                                salaryTwoMachinesInr = s2,
                                mobile = mobile.trim(),
                                address = address.trim(),
                                notes = notes.trim(),
                                status = "OPEN"
                            )
                        ) {
                            countText = "1"
                            currentArea = ""
                            preferredArea = ""
                            salaryOneText = ""
                            salaryTwoText = ""
                            mobile = ""
                            address = ""
                            notes = ""
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_karigar_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isHiring) "Submit Staff Requirement" else "Submit Work Form")
                }
            }

            OutlinedButton(
                onClick = {
                    val prompt = if (isHiring) {
                        "I need $parsedCount $machineCategory ${workerType.label}(s). What salary should I offer for 1 machine vs 2 machines?"
                    } else {
                        "We are $parsedCount $machineCategory ${workerType.label}(s) looking for work. How can we get good salary for 1 machine vs 2 machines?"
                    }
                    onAskAi(prompt)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("karigar_ask_ai_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ask AI for ${workerType.label} Help")
            }
        }
    }
}
