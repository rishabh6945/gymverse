package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AiStreamState
import com.example.core.GymFormatter
import com.example.data.model.AppRole
import com.example.ui.components.CopperSurfaceCard
import com.example.ui.components.GymSectionHeader
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.WorkspaceBundle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceScreen(
    bundle: WorkspaceBundle,
    ownerInsightsState: AiStreamState,
    isBusy: Boolean,
    onSwitchRole: (AppRole) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onSelectTenant: (String) -> Unit,
    onCreateTenant: (name: String, city: String, tagline: String, gstin: String, tier: String) -> Unit,
    onCreateBranch: (name: String, address: String, city: String, hours: String, cap: Long, manager: String) -> Unit,
    onCreatePlan: (name: String, tier: String, priceInr: Long, days: Long, multiBranch: Boolean, desc: String) -> Unit,
    onAddStaff: (fullName: String, roleTitle: String, specialty: String) -> Unit,
    onAddMember: (fullName: String, phoneMasked: String, planName: String) -> Unit,
    onUpdateTenantStatusAndTier: (tenantId: String, ownerUid: String, status: String, tier: String) -> Unit,
    onManualReceptionCheckIn: () -> Unit,
    onRunOwnerInsights: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateTenant by remember { mutableStateOf(false) }
    var showCreateBranch by remember { mutableStateOf(false) }
    var showCreatePlan by remember { mutableStateOf(false) }
    var showAddStaff by remember { mutableStateOf(false) }
    var showAddMember by remember { mutableStateOf(false) }
    var opsPrompt by remember { mutableStateOf("") }

    val tenant = bundle.activeTenant
    val branch = bundle.activeBranch
    val darkEnabled = bundle.profile?.darkThemeEnabled ?: true

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Account, Theme & Role Switcher
        item {
            CopperSurfaceCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bundle.profile?.displayName ?: "Member",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = bundle.profile?.email ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.sign_out))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (darkEnabled) "Warm Charcoal Studio (Dark)" else "Architectural Linen (Light)",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    Switch(
                        checked = darkEnabled,
                        onCheckedChange = onToggleTheme,
                        modifier = Modifier.testTag("theme_toggle_switch"),
                    )
                }
            }
        }

        // 2. Unified Role Mode Switcher
        item {
            CopperSurfaceCard {
                GymSectionHeader(
                    title = "Role Workspace Mode",
                    subtitle = bundle.activeRole.subtitle,
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppRole.entries.forEach { role ->
                        FilterChip(
                            selected = bundle.activeRole == role,
                            onClick = { onSwitchRole(role) },
                            label = { Text(role.label) },
                            modifier = Modifier.testTag("role_chip_${role.name}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }
            }
        }

        // 3. Role-Specific Workspace Content
        when (bundle.activeRole) {
            AppRole.CUSTOMER -> {
                item {
                    CopperSurfaceCard {
                        GymSectionHeader(
                            title = "Member Workspace Summary",
                            subtitle = "${tenant?.name ?: "Studio"} • ${branch?.name ?: "Branch"}",
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "You are browsing in Customer Mode. Use the role chips above to switch into Trainer, Branch Manager, Gym Owner, or SaaS Super Admin operations.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile(
                                label = "GYM TENANTS",
                                value = "${bundle.tenants.size}",
                                caption = "Isolated workspaces",
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                label = "ACTIVE PASS",
                                value = bundle.activeMembership?.tier ?: "NONE",
                                caption = bundle.activeMembership?.status ?: "Inactive",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            AppRole.TRAINER -> {
                item {
                    GymSectionHeader(
                        title = "Trainer Coaching Desk",
                        subtitle = "${bundle.sessions.size} scheduled classes & PT slots at ${tenant?.name ?: "Studio"}",
                    )
                }
                items(bundle.sessions, key = { it.id }) { session ->
                    CopperSurfaceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${session.trainerName} • ${session.scheduleLabel}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    "${session.branchName} • ${session.durationMinutes} min",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StatusPill("${session.bookedCount}/${session.capacity}", "ACTIVE")
                        }
                    }
                }
            }

            AppRole.BRANCH_MANAGER, AppRole.GYM_OWNER -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricTile(
                            label = "MONTHLY REV",
                            value = GymFormatter.formatInr(tenant?.monthlyRevenueInr ?: 0L),
                            caption = tenant?.saasPlanTier ?: "GROWTH",
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "MEMBERS",
                            value = "${tenant?.activeMemberCount ?: bundle.crmMembers.size}",
                            caption = "${bundle.branches.size} branches",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Receptionist / Branch Check-In Desk
                item {
                    CopperSurfaceCard(highlighted = true) {
                        GymSectionHeader(
                            title = "Branch Operations & Front Desk",
                            subtitle = branch?.let {
                                "${it.name} • Occupancy ${it.activeCheckIns}/${it.capacity}"
                            } ?: "Select a branch on the Studio tab",
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onManualReceptionCheckIn,
                            enabled = !isBusy && branch != null && tenant != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_reception_checkin_button"),
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Front-Desk Check-In Active Member")
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { showCreateBranch = true },
                                modifier = Modifier.testTag("open_create_branch_button"),
                            ) {
                                Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Branch")
                            }
                            OutlinedButton(
                                onClick = { showCreatePlan = true },
                                modifier = Modifier.testTag("open_create_plan_button"),
                            ) {
                                Text("Add INR Plan")
                            }
                            OutlinedButton(
                                onClick = { showAddStaff = true },
                                modifier = Modifier.testTag("open_add_staff_button"),
                            ) {
                                Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Staff")
                            }
                            OutlinedButton(
                                onClick = { showAddMember = true },
                                modifier = Modifier.testTag("open_add_member_button"),
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Member")
                            }
                        }
                    }
                }

                // AI Gym Operations Insights
                item {
                    CopperSurfaceCard {
                        GymSectionHeader(
                            title = "AI Operations & Churn Insights",
                            subtitle = "Gemini 4 Carbon • ThinkingLevel.HIGH",
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = opsPrompt,
                            onValueChange = { opsPrompt = it },
                            label = { Text("Ask about branch utilization, churn, or INR pricing") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { onRunOwnerInsights(opsPrompt) },
                            enabled = ownerInsightsState !is AiStreamState.Loading && ownerInsightsState !is AiStreamState.Streaming,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("run_owner_insights_button"),
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Analyze Business Metrics")
                        }
                    }
                }

                if (ownerInsightsState !is AiStreamState.Idle) {
                    item {
                        AiResponseCard(
                            state = ownerInsightsState,
                            emptyTitle = "",
                            emptyBody = "",
                        )
                    }
                }

                // Staff Directory
                item {
                    GymSectionHeader(
                        title = "Staff Roster (${bundle.staff.size})",
                        subtitle = tenant?.name ?: "",
                    )
                }
                items(bundle.staff, key = { it.id }) { person ->
                    CopperSurfaceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(person.fullName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${person.roleTitle.replace("_", " ")} • ${person.branchName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    person.specialty,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StatusPill(if (person.active) "ACTIVE" else "INACTIVE", if (person.active) "ACTIVE" else "PENDING")
                        }
                    }
                }

                // Member CRM
                item {
                    GymSectionHeader(
                        title = "Tenant Member CRM (${bundle.crmMembers.size})",
                        subtitle = "Isolated to ${tenant?.name ?: "Tenant"}",
                    )
                }
                items(bundle.crmMembers, key = { it.id }) { mem ->
                    CopperSurfaceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mem.fullName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${mem.planName} • ${mem.branchName} • ${mem.phoneMasked}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                StatusPill(mem.status, mem.status)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    GymFormatter.formatInr(mem.totalPaidInr),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            AppRole.SUPER_ADMIN -> {
                val platformMrr = bundle.tenants.sumOf { it.monthlyRevenueInr }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricTile(
                            label = "PLATFORM MRR",
                            value = GymFormatter.formatInr(platformMrr),
                            caption = "${bundle.tenants.size} tenants",
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "ACTIVE GYMS",
                            value = "${bundle.tenants.count { it.status == "ACTIVE" }}",
                            caption = "INR SaaS Grid",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item {
                    CopperSurfaceCard(highlighted = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("SaaS Super Admin Console", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "Onboard gym brands, manage subscription tiers, and audit logs",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { showCreateTenant = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_onboard_tenant_button"),
                        ) {
                            Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Onboard New Gym Tenant")
                        }
                    }
                }

                items(bundle.tenants, key = { it.id }) { t ->
                    CopperSurfaceCard(highlighted = t.id == tenant?.id) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(t.name, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "${t.city} • GSTIN ${t.gstin.ifBlank { "Pending" }}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "MRR ${GymFormatter.formatInr(t.monthlyRevenueInr)} • ${t.activeMemberCount} members • Cap ${t.branchLimit} branches",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            StatusPill(t.status, t.status)
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TextButton(onClick = { onSelectTenant(t.id) }) {
                                Text(if (t.id == tenant?.id) "Selected" else "Inspect")
                            }
                            val nextStatus = if (t.status == "SUSPENDED") "ACTIVE" else "SUSPENDED"
                            OutlinedButton(
                                onClick = { onUpdateTenantStatusAndTier(t.id, t.ownerUid, nextStatus, t.saasPlanTier) },
                            ) {
                                Text(if (t.status == "SUSPENDED") "Activate" else "Suspend")
                            }
                            listOf("STARTER", "GROWTH", "ENTERPRISE").forEach { tier ->
                                FilterChip(
                                    selected = t.saasPlanTier == tier,
                                    onClick = { onUpdateTenantStatusAndTier(t.id, t.ownerUid, t.status, tier) },
                                    label = { Text(tier) },
                                )
                            }
                        }
                    }
                }

                item {
                    GymSectionHeader(
                        title = "Immutable Audit Trail",
                        subtitle = tenant?.name ?: "Selected Tenant",
                    )
                }
                items(bundle.auditLogs, key = { it.id }) { log ->
                    CopperSurfaceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                            }
                            StatusPill(log.actorRole, "NEUTRAL")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showCreateTenant) {
        CreateTenantDialog(
            onDismiss = { showCreateTenant = false },
            onCreate = onCreateTenant,
        )
    }
    if (showCreateBranch) {
        CreateBranchDialog(
            defaultCity = tenant?.city ?: "Bengaluru",
            onDismiss = { showCreateBranch = false },
            onCreate = onCreateBranch,
        )
    }
    if (showCreatePlan) {
        CreatePlanDialog(
            onDismiss = { showCreatePlan = false },
            onCreate = onCreatePlan,
        )
    }
    if (showAddStaff) {
        AddStaffDialog(
            onDismiss = { showAddStaff = false },
            onAdd = onAddStaff,
        )
    }
    if (showAddMember) {
        AddMemberCrmDialog(
            defaultPlanName = bundle.plans.firstOrNull()?.name ?: "Copper Quarterly",
            onDismiss = { showAddMember = false },
            onAdd = onAddMember,
        )
    }
}
