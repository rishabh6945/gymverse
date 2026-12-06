package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateTenantDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, city: String, tagline: String, gstin: String, tier: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Pune") }
    var tagline by remember { mutableStateOf("Strength, Conditioning & Recovery") }
    var gstin by remember { mutableStateOf("27AABCG1234M1Z8") }
    var tier by remember { mutableStateOf("GROWTH") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Onboard Gym Business") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Gym Business Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tenant_name_input"),
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("Headquarters City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Brand Tagline") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = gstin,
                    onValueChange = { gstin = it },
                    label = { Text("GSTIN (India)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("SaaS Plan Tier")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("STARTER", "GROWTH", "ENTERPRISE").forEach { item ->
                        FilterChip(
                            selected = tier == item,
                            onClick = { tier = item },
                            label = { Text(item) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length >= 2 && city.trim().length >= 2) {
                        onCreate(name, city, tagline, gstin, tier)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("confirm_create_tenant_button"),
            ) { Text("Onboard") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun CreateBranchDialog(
    defaultCity: String,
    onDismiss: () -> Unit,
    onCreate: (name: String, address: String, city: String, hours: String, cap: Long, manager: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(defaultCity.ifBlank { "Bengaluru" }) }
    var hours by remember { mutableStateOf("05:30 - 22:30 IST") }
    var capText by remember { mutableStateOf("100") }
    var manager by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Gym Branch") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Branch Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Street Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = capText,
                        onValueChange = { capText = it.filter(Char::isDigit) },
                        label = { Text("Capacity") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = hours,
                    onValueChange = { hours = it },
                    label = { Text("Opening Hours (IST)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = manager,
                    onValueChange = { manager = it },
                    label = { Text("Branch Manager Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cap = capText.toLongOrNull() ?: 100L
                    if (name.trim().length >= 2 && address.trim().length >= 2 && city.trim().length >= 2) {
                        onCreate(name, address, city, hours, cap, manager)
                        onDismiss()
                    }
                },
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePlanDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, tier: String, priceInr: Long, days: Long, multiBranch: Boolean, desc: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var tier by remember { mutableStateOf("QUARTERLY") }
    var priceText by remember { mutableStateOf("9999") }
    var daysText by remember { mutableStateOf("90") }
    var multiBranch by remember { mutableStateOf(false) }
    var desc by remember { mutableStateOf("Strength floor, locker & group studio classes.") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish INR Plan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Plan Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("MONTHLY", "QUARTERLY", "HALF_YEARLY", "ANNUAL", "VIP").forEach { item ->
                        FilterChip(
                            selected = tier == item,
                            onClick = { tier = item },
                            label = { Text(item) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter(Char::isDigit) },
                        label = { Text("Price (₹)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { daysText = it.filter(Char::isDigit) },
                        label = { Text("Days") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Benefits Summary") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("All-Branch Access")
                    Switch(checked = multiBranch, onCheckedChange = { multiBranch = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toLongOrNull() ?: 2999L
                    val days = (daysText.toLongOrNull() ?: 30L).coerceAtLeast(1L)
                    if (name.trim().length >= 2) {
                        onCreate(name, tier, price, days, multiBranch, desc)
                        onDismiss()
                    }
                },
            ) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddStaffDialog(
    onDismiss: () -> Unit,
    onAdd: (fullName: String, roleTitle: String, specialty: String) -> Unit,
) {
    var fullName by remember { mutableStateOf("") }
    var roleTitle by remember { mutableStateOf("TRAINER") }
    var specialty by remember { mutableStateOf("Strength & Conditioning") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Studio Staff") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("TRAINER", "BRANCH_MANAGER", "RECEPTIONIST", "NUTRITIONIST").forEach { item ->
                        FilterChip(
                            selected = roleTitle == item,
                            onClick = { roleTitle = item },
                            label = { Text(item.replace("_", " ")) },
                        )
                    }
                }
                OutlinedTextField(
                    value = specialty,
                    onValueChange = { specialty = it },
                    label = { Text("Specialty / Desk") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.trim().length >= 2) {
                        onAdd(fullName, roleTitle, specialty)
                        onDismiss()
                    }
                },
            ) { Text("Add Staff") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
fun AddMemberCrmDialog(
    defaultPlanName: String,
    onDismiss: () -> Unit,
    onAdd: (fullName: String, phoneMasked: String, planName: String) -> Unit,
) {
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+91 98*** **512") }
    var planName by remember { mutableStateOf(defaultPlanName.ifBlank { "Copper Quarterly" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enroll Member in CRM") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Member Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Masked Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = planName,
                    onValueChange = { planName = it },
                    label = { Text("Plan Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.trim().length >= 2) {
                        onAdd(fullName, phone, planName)
                        onDismiss()
                    }
                },
            ) { Text("Enroll") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
