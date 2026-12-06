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
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.GymFormatter
import com.example.core.RotatingQrEngine
import com.example.data.model.AttendanceRecord
import com.example.data.model.MembershipPlan
import com.example.data.model.PaymentRecord
import com.example.data.model.UserMembership
import com.example.ui.components.CopperSurfaceCard
import com.example.ui.components.DeterministicQrMatrix
import com.example.ui.components.DigitalInvoiceDialog
import com.example.ui.components.GymSectionHeader
import com.example.ui.components.RazorpaySandboxSheet
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.WorkspaceBundle
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PassAndPlansScreen(
    bundle: WorkspaceBundle,
    userId: String,
    isBusy: Boolean,
    onQrCheckIn: (qrPayload: String) -> Unit,
    onCheckOut: (AttendanceRecord) -> Unit,
    onCheckoutPlan: (plan: MembershipPlan, coupon: String, method: String, simulateFail: Boolean) -> Unit,
    onUpdateMembershipStatus: (UserMembership, String) -> Unit,
    onRefundPayment: (PaymentRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var checkoutPlan by remember { mutableStateOf<MembershipPlan?>(null) }
    var selectedInvoice by remember { mutableStateOf<PaymentRecord?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val tenant = bundle.activeTenant
    val branch = bundle.activeBranch
    val membership = bundle.activeMembership
    val token = remember(userId, tenant?.id, branch?.id, nowMillis / 1000L) {
        RotatingQrEngine.currentToken(
            userId = userId,
            tenantId = tenant?.id ?: "none",
            branchId = branch?.id ?: "none",
            nowMillis = nowMillis,
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            listOf("QR Pass", "Plans", "Invoices").forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) },
                )
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        CopperSurfaceCard(highlighted = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tenant?.name ?: "Gymverse Studio",
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                    Text(
                                        text = branch?.name ?: "No Branch Selected",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StatusPill(
                                    label = membership?.status ?: "NO PASS",
                                    tone = membership?.status ?: "PENDING",
                                )
                            }
                            Spacer(Modifier.height(18.dp))
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                DeterministicQrMatrix(payload = token.payload)
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = "Rotates in ${token.secondsRemaining}s • Nonce ${token.nonce}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { token.progress },
                                    modifier = Modifier
                                        .fillMaxWidth(0.7f)
                                        .height(6.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.outline,
                                )
                                Spacer(Modifier.height(16.dp))
                                Button(
                                    onClick = { onQrCheckIn(token.payload) },
                                    enabled = !isBusy && branch != null && tenant != null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("qr_checkin_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                ) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Validate & Check In (${branch?.name ?: "Branch"})")
                                }
                            }
                        }
                    }

                    val activeSession = bundle.attendance.firstOrNull { it.status == "CHECKED_IN" }
                    if (activeSession != null) {
                        item {
                            CopperSurfaceCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Active Floor Session", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${activeSession.branchName} • In at ${GymFormatter.formatDateTimeIst(activeSession.checkedInEpochMillis)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onCheckOut(activeSession) },
                                        modifier = Modifier.testTag("checkout_attendance_button"),
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Check Out")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        GymSectionHeader(
                            title = "Attendance Audit Trail",
                            subtitle = "Server-validated anti-replay check-ins",
                        )
                    }

                    if (bundle.attendance.isEmpty()) {
                        item {
                            CopperSurfaceCard {
                                Text(
                                    "No check-ins recorded yet. Tap Validate & Check In above to test the rotating QR pass.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(bundle.attendance, key = { it.id }) { record ->
                            CopperSurfaceCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(record.branchName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${GymFormatter.formatDateTimeIst(record.checkedInEpochMillis)} • ${record.method}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            "Token ${record.tokenNonce} • Window ${record.windowEpoch}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    StatusPill(record.status, record.status)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (membership != null) {
                        item {
                            CopperSurfaceCard(highlighted = true) {
                                GymSectionHeader(
                                    title = "Current Membership Lifecycle",
                                    subtitle = "${membership.tenantName} • ${membership.planName}",
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        "Freeze Days Left: ${membership.freezeDaysRemaining}",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    StatusPill(membership.status, membership.status)
                                }
                                Spacer(Modifier.height(12.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (membership.status == "ACTIVE") {
                                        OutlinedButton(
                                            onClick = { onUpdateMembershipStatus(membership, "FROZEN") },
                                            enabled = membership.freezeDaysRemaining > 0L,
                                        ) {
                                            Icon(Icons.Default.AcUnit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Freeze (+7d)")
                                        }
                                    } else if (membership.status == "FROZEN") {
                                        Button(
                                            onClick = { onUpdateMembershipStatus(membership, "ACTIVE") },
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Unfreeze")
                                        }
                                    }
                                    if (membership.status != "CANCELLED") {
                                        TextButton(
                                            onClick = { onUpdateMembershipStatus(membership, "CANCELLED") },
                                        ) {
                                            Text("Cancel Pass", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        GymSectionHeader(
                            title = "Available INR Plans",
                            subtitle = "Purchase, renew, or upgrade via Razorpay India Sandbox",
                        )
                    }

                    items(bundle.plans, key = { it.id }) { plan ->
                        CopperSurfaceCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(plan.name, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "${plan.tier} • ${plan.durationDays} days",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    GymFormatter.formatInr(plan.priceInr),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                plan.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                StatusPill(
                                    if (plan.multiBranchAccess) "ALL-BRANCH" else "SINGLE-BRANCH",
                                    if (plan.multiBranchAccess) "ACTIVE" else "NEUTRAL",
                                )
                                StatusPill("+${plan.gstPercent}% GST", "NEUTRAL")
                                if (plan.ptSessionsIncluded > 0) {
                                    StatusPill("${plan.ptSessionsIncluded} PT SESSIONS", "NEUTRAL")
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { checkoutPlan = plan },
                                enabled = tenant != null && branch != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("select_plan_${plan.id}"),
                            ) {
                                Icon(Icons.Default.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Checkout with Razorpay")
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        GymSectionHeader(
                            title = "Payments & Tax Receipts",
                            subtitle = "Immutable INR transaction ledger",
                        )
                    }
                    if (bundle.payments.isEmpty()) {
                        item {
                            CopperSurfaceCard {
                                Text(
                                    "No payments recorded yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(bundle.payments, key = { it.id }) { payment ->
                            CopperSurfaceCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(payment.purpose, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${payment.invoiceNumber} • ${payment.method}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            "Order: ${payment.razorpayOrderId}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            GymFormatter.formatInr(payment.totalAmountInr),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        StatusPill(payment.status, payment.status)
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { selectedInvoice = payment }) {
                                        Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Receipt")
                                    }
                                    if (payment.status == "VERIFIED") {
                                        TextButton(onClick = { onRefundPayment(payment) }) {
                                            Text("Request Refund", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeCheckout = checkoutPlan
    if (activeCheckout != null && tenant != null && branch != null) {
        RazorpaySandboxSheet(
            tenant = tenant,
            branch = branch,
            plan = activeCheckout,
            isBusy = isBusy,
            onDismiss = { checkoutPlan = null },
            onConfirmPayment = { coupon, method, simulateFail ->
                onCheckoutPlan(activeCheckout, coupon, method, simulateFail)
                checkoutPlan = null
            },
        )
    }

    val invoice = selectedInvoice
    if (invoice != null) {
        DigitalInvoiceDialog(
            receipt = invoice,
            onDismiss = { selectedInvoice = null },
        )
    }
}
