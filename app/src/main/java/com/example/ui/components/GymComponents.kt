package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CouponCalculator
import com.example.core.GymFormatter
import com.example.data.model.GymBranch
import com.example.data.model.MembershipPlan
import com.example.data.model.PaymentRecord
import com.example.data.model.Tenant
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrushedCopper
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageVitality
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.TerracottaError
import java.security.MessageDigest

@Composable
fun GymSectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            TextButton(onClick = onActionClick) {
                Text(actionLabel, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun CopperSurfaceCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val borderColor = if (highlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    }
    val containerColor = if (highlighted) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surface
    }
    val clickableModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }

    Card(
        modifier = clickableModifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (highlighted) 4.dp else 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    tone: String = "NEUTRAL",
    modifier: Modifier = Modifier,
) {
    val (bg, fg) = when (tone.uppercase()) {
        "ACTIVE", "VERIFIED", "CONFIRMED", "CHECKED_IN", "SUCCESS" -> SageContainer to SageVitality
        "TRIAL", "FROZEN", "WAITLISTED", "EXPIRING", "OPEN", "PENDING" -> AmberContainer to AmberGold
        "SUSPENDED", "EXPIRED", "FAILED", "CANCELLED", "REJECTED", "REFUNDED" -> TerracottaContainer to TerracottaError
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    caption: String = "",
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (caption.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun DeterministicQrMatrix(
    payload: String,
    modifier: Modifier = Modifier,
) {
    val digest = remember(payload) {
        MessageDigest.getInstance("SHA-256").digest(payload.toByteArray())
    }
    Box(
        modifier = modifier
            .size(196.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(Color(0xFFF9F4EC))
            .border(2.dp, BrushedCopper, MaterialTheme.shapes.medium)
            .padding(14.dp)
            .semantics { contentDescription = "Rotating Gymverse QR check-in code" },
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val grid = 15
            val cell = size.width / grid
            val dark = Color(0xFF1A1613)

            fun drawFinder(topRow: Int, leftCol: Int) {
                drawRect(
                    color = dark,
                    topLeft = Offset(leftCol * cell, topRow * cell),
                    size = Size(cell * 5f, cell * 5f),
                )
                drawRect(
                    color = Color(0xFFF9F4EC),
                    topLeft = Offset((leftCol + 1) * cell, (topRow + 1) * cell),
                    size = Size(cell * 3f, cell * 3f),
                )
                drawRect(
                    color = BrushedCopper,
                    topLeft = Offset((leftCol + 2) * cell, (topRow + 2) * cell),
                    size = Size(cell, cell),
                )
            }

            drawFinder(0, 0)
            drawFinder(0, grid - 5)
            drawFinder(grid - 5, 0)

            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    val inTopLeft = r < 6 && c < 6
                    val inTopRight = r < 6 && c >= grid - 6
                    val inBottomLeft = r >= grid - 6 && c < 6
                    if (inTopLeft || inTopRight || inBottomLeft) continue
                    val idx = (r * grid + c)
                    val byteVal = digest[idx % digest.size].toInt() and 0xFF
                    val bit = (byteVal shr (idx % 8)) and 1
                    if (bit == 1) {
                        drawRect(
                            color = dark,
                            topLeft = Offset(c * cell + 0.5f, r * cell + 0.5f),
                            size = Size(cell - 1f, cell - 1f),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RazorpaySandboxSheet(
    tenant: Tenant,
    branch: GymBranch,
    plan: MembershipPlan,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmPayment: (couponCode: String, method: String, simulateFailure: Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var couponCode by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf("UPI (GPay / PhonePe)") }
    val methods = listOf("UPI (GPay / PhonePe)", "RuPay / Visa Card", "HDFC / ICICI Netbanking")
    val breakdown = remember(plan, couponCode) {
        CouponCalculator.calculate(plan.priceInr, plan.gstPercent, couponCode)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(BrushedCopper, MaterialTheme.colorScheme.secondary)
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Razorpay India Sandbox", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${tenant.name} • ${branch.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Default.Close, contentDescription = "Close checkout")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(plan.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${plan.durationDays} days • ${if (plan.multiBranchAccess) "All-India Multi-Branch" else "Home Branch Only"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    PriceRow("Base Plan Price", GymFormatter.formatInr(breakdown.baseAmountInr))
                    if (breakdown.discountInr > 0L) {
                        PriceRow(
                            "Coupon (${breakdown.appliedCode})",
                            "- ${GymFormatter.formatInr(breakdown.discountInr)}",
                            highlight = SageVitality,
                        )
                    }
                    PriceRow("GST (${plan.gstPercent}%)", GymFormatter.formatInr(breakdown.gstInr))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    PriceRow(
                        "Total Payable (INR)",
                        GymFormatter.formatInr(breakdown.totalAmountInr),
                        bold = true,
                    )
                }
            }

            OutlinedTextField(
                value = couponCode,
                onValueChange = { couponCode = it },
                label = { Text("Promo Coupon (try COPPER15, WELCOME10, ANNUAL500)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("coupon_input"),
            )

            Text("Select Payment Instrument", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                methods.forEach { method ->
                    FilterChip(
                        selected = selectedMethod == method,
                        onClick = { selectedMethod = method },
                        label = { Text(method) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Sandbox order creation & server-side verification gate (no card data stored).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Button(
                onClick = { onConfirmPayment(couponCode, selectedMethod, false) },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("razorpay_pay_success_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(
                    if (isBusy) "Verifying Payment..." else "Pay ${GymFormatter.formatInr(breakdown.totalAmountInr)} (Verify)",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            OutlinedButton(
                onClick = { onConfirmPayment(couponCode, selectedMethod, true) },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("razorpay_simulate_failure_button"),
            ) {
                Text("Simulate Bank Decline (Test Failure Guard)")
            }
        }
    }
}

@Composable
private fun PriceRow(
    label: String,
    value: String,
    bold: Boolean = false,
    highlight: Color? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = highlight ?: MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
            color = highlight ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun DigitalInvoiceDialog(
    receipt: PaymentRecord,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.AutoMirrored.Filled.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
        },
        title = { Text("Tax Invoice • ${receipt.invoiceNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = SageVitality,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Status: ${receipt.status}", style = MaterialTheme.typography.labelLarge, color = SageVitality)
                }
                Text("Gym: ${receipt.tenantName}", style = MaterialTheme.typography.bodyMedium)
                Text("Purpose: ${receipt.purpose}", style = MaterialTheme.typography.bodyMedium)
                Text("Order ID: ${receipt.razorpayOrderId}", style = MaterialTheme.typography.labelMedium)
                if (receipt.razorpayPaymentId.isNotBlank()) {
                    Text("Payment ID: ${receipt.razorpayPaymentId}", style = MaterialTheme.typography.labelMedium)
                }
                HorizontalDivider()
                PriceRow("Base Amount", GymFormatter.formatInr(receipt.baseAmountInr))
                if (receipt.discountInr > 0L) {
                    PriceRow("Discount (${receipt.couponCode})", "- ${GymFormatter.formatInr(receipt.discountInr)}", highlight = SageVitality)
                }
                PriceRow("GST (18%)", GymFormatter.formatInr(receipt.gstInr))
                PriceRow("Total Paid", GymFormatter.formatInr(receipt.totalAmountInr), bold = true)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        },
    )
}
