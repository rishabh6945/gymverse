package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.GymFormatter
import com.example.ui.components.CopperSurfaceCard
import com.example.ui.components.GymSectionHeader
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.CharcoalObsidian
import com.example.ui.viewmodel.WorkspaceBundle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerHomeScreen(
    bundle: WorkspaceBundle,
    onSelectTenant: (String) -> Unit,
    onSelectBranch: (String) -> Unit,
    onNavigateToPass: () -> Unit,
    onNavigateToTrain: () -> Unit,
    onNavigateToAi: () -> Unit,
    onSubmitSupport: (category: String, title: String, message: String, rating: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSupportDialog by remember { mutableStateOf(false) }

    val tenant = bundle.activeTenant
    val branch = bundle.activeBranch
    val membership = bundle.activeMembership
    val workoutCount = remember(bundle.fitnessLogs) {
        bundle.fitnessLogs.count { it.logType == "WORKOUT" }
    }
    val caloriesToday = remember(bundle.fitnessLogs) {
        bundle.fitnessLogs.filter { it.logType == "NUTRITION" }.sumOf { it.calories }
    }
    val upcomingBooking = remember(bundle.bookings) {
        bundle.bookings.firstOrNull { it.status == "CONFIRMED" || it.status == "WAITLISTED" }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Studio Hero Banner with Tenant Branding
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(MaterialTheme.shapes.large),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_studio),
                    contentDescription = "Active studio interior",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.2f),
                                    CharcoalObsidian.copy(alpha = 0.88f),
                                )
                            )
                        )
                        .padding(18.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(
                                label = "${bundle.activeRole.label.uppercase()} MODE",
                                tone = "ACTIVE",
                            )
                            StatusPill(
                                label = tenant?.status ?: "ACTIVE",
                                tone = tenant?.status ?: "ACTIVE",
                            )
                        }
                        Column {
                            Text(
                                text = "Welcome, ${bundle.profile?.displayName ?: "Athlete"}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color(0xFFF6EFE6),
                            )
                            Text(
                                text = "${tenant?.name ?: "Gymverse Studio"} • ${branch?.name ?: "Select Branch"}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFFE8D5B7),
                            )
                            Text(
                                text = branch?.openingHours ?: "05:30 - 22:30 IST",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFD4895C),
                            )
                        }
                    }
                }
            }
        }

        // 2. Tenant & Branch Switcher
        if (bundle.tenants.isNotEmpty()) {
            item {
                CopperSurfaceCard {
                    GymSectionHeader(
                        title = "Active Gym & Branch",
                        subtitle = if (membership?.multiBranchAccess == true) {
                            "All-India Multi-Branch Pass unlocked"
                        } else {
                            "Single-branch pass • Switchable with Multi-Branch upgrade"
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(bundle.tenants, key = { it.id }) { t ->
                            FilterChip(
                                selected = t.id == tenant?.id,
                                onClick = { onSelectTenant(t.id) },
                                label = { Text(t.name) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.LocationCity,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                            )
                        }
                    }
                    if (bundle.branches.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            bundle.branches.forEach { br ->
                                val allowed = membership == null ||
                                    membership.multiBranchAccess ||
                                    membership.homeBranchId == br.id ||
                                    membership.tenantId != tenant?.id
                                FilterChip(
                                    selected = br.id == branch?.id,
                                    onClick = { onSelectBranch(br.id) },
                                    label = {
                                        Text(
                                            if (allowed) "${br.name} (${br.city})" else "${br.name} 🔒",
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Membership Status & Quick QR Check-In
        item {
            CopperSurfaceCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = membership?.planName ?: "No Active Plan",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(Modifier.height(4.dp))
                        val daysLeft = membership?.let { GymFormatter.daysRemaining(it.endEpochMillis) } ?: 0L
                        Text(
                            text = if (membership != null) {
                                "Valid until ${GymFormatter.formatShortDateIst(membership.endEpochMillis)} • $daysLeft days left"
                            } else {
                                "Choose a Monthly, Quarterly, or Annual INR plan to unlock QR entry."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    StatusPill(
                        label = membership?.status ?: "INACTIVE",
                        tone = membership?.status ?: "PENDING",
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onNavigateToPass,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_open_qr_pass_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("QR Check-In")
                    }
                    OutlinedButton(
                        onClick = onNavigateToPass,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Plans & Upgrade")
                    }
                }
            }
        }

        // 4. Today's Telemetry Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    label = "CHECK-INS",
                    value = "${bundle.attendance.size}",
                    caption = bundle.attendance.firstOrNull()?.branchName ?: "Ready to scan",
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "WORKOUTS",
                    value = "$workoutCount",
                    caption = "Logged sets",
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "FUEL TODAY",
                    value = "$caloriesToday",
                    caption = "kcal tracked",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // 5. Upcoming Class & Quick Actions
        item {
            CopperSurfaceCard {
                GymSectionHeader(
                    title = "Next Studio Session",
                    actionLabel = "All Classes",
                    onActionClick = onNavigateToTrain,
                )
                Spacer(Modifier.height(8.dp))
                if (upcomingBooking != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(upcomingBooking.sessionTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${upcomingBooking.trainerName} • ${upcomingBooking.scheduleLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(upcomingBooking.status, upcomingBooking.status)
                    }
                } else {
                    val featured = bundle.sessions.firstOrNull()
                    Text(
                        text = featured?.let { "Featured: ${it.title} with ${it.trainerName} (${it.scheduleLabel})" }
                            ?: "No upcoming sessions booked yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onNavigateToTrain,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Book Class")
                    }
                    OutlinedButton(
                        onClick = onNavigateToAi,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI & Maps")
                    }
                }
            }
        }

        // 6. Support & Studio Feedback
        item {
            CopperSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Default.SupportAgent,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Concierge & Reviews", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${bundle.supportTickets.size} ticket(s)/review(s) submitted",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showSupportDialog = true },
                        modifier = Modifier.testTag("open_support_dialog_button"),
                    ) {
                        Text("Write")
                    }
                }
                if (bundle.supportTickets.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    val latest = bundle.supportTickets.first()
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(latest.title, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    latest.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                            StatusPill(latest.category, latest.status)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showSupportDialog) {
        var category by remember { mutableStateOf("REVIEW") }
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        var rating by remember { mutableStateOf(5L) }
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Studio Feedback or Support") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("REVIEW", "SUPPORT").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Message") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (category == "REVIEW") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1L..5L).forEach { star ->
                                FilterChip(
                                    selected = rating == star,
                                    onClick = { rating = star },
                                    label = { Text("${star}★") },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && message.isNotBlank()) {
                            onSubmitSupport(category, title, message, rating)
                            showSupportDialog = false
                        }
                    },
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showSupportDialog = false }) { Text("Cancel") }
            },
        )
    }
}
