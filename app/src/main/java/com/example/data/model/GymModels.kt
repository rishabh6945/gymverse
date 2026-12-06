package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppRole(val label: String, val subtitle: String) {
    CUSTOMER("Customer", "Member Pass, Bookings & AI Coach"),
    TRAINER("Trainer", "PT & Class Rosters, Client Plans"),
    BRANCH_MANAGER("Branch Manager", "Branch Ops, Check-In & Capacity"),
    GYM_OWNER("Gym Owner", "Multi-Branch, Staff, Revenue & Ops AI"),
    SUPER_ADMIN("Super Admin", "SaaS Tenants, Tiers & Platform Audit"),
}

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val activeTenantId: String = "",
    val activeBranchId: String = "",
    val activeRole: String = AppRole.CUSTOMER.name,
    val darkThemeEnabled: Boolean = true,
    val dailyWaterGoalMl: Long = 3000L,
    val dailyCalorieGoal: Long = 2200L,
    val dailyProteinGoalG: Long = 150L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Tenant(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val tagline: String = "",
    val city: String = "",
    val timezone: String = "Asia/Kolkata",
    val currency: String = "INR",
    val gstin: String = "",
    val saasPlanTier: String = "GROWTH",
    val status: String = "ACTIVE",
    val branchLimit: Long = 5L,
    val memberLimit: Long = 1000L,
    val monthlyRevenueInr: Long = 0L,
    val activeMemberCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GymBranch(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val address: String = "",
    val city: String = "",
    val openingHours: String = "05:30 - 22:30 IST",
    val capacity: Long = 100L,
    val activeCheckIns: Long = 0L,
    val managerName: String = "",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MembershipPlan(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val tier: String = "MONTHLY",
    val description: String = "",
    val priceInr: Long = 0L,
    val gstPercent: Long = 18L,
    val durationDays: Long = 30L,
    val freezeDaysAllowed: Long = 7L,
    val multiBranchAccess: Boolean = false,
    val ptSessionsIncluded: Long = 0L,
    val guestPasses: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GymSession(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val ownerUid: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val title: String = "",
    val category: String = "HIIT",
    val trainerName: String = "",
    val trainerSpecialty: String = "",
    val scheduleLabel: String = "",
    val slotKey: String = "",
    val durationMinutes: Long = 60L,
    val capacity: Long = 20L,
    val bookedCount: Long = 0L,
    val priceInr: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TenantStaff(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val ownerUid: String = "",
    val fullName: String = "",
    val roleTitle: String = "TRAINER",
    val branchId: String = "",
    val branchName: String = "",
    val specialty: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TenantMemberRecord(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val ownerUid: String = "",
    val fullName: String = "",
    val phoneMasked: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val planName: String = "",
    val status: String = "ACTIVE",
    val totalPaidInr: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val ownerUid: String = "",
    val actorUid: String = "",
    val actorRole: String = "",
    val action: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserMembership(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val planId: String = "",
    val planName: String = "",
    val tier: String = "MONTHLY",
    val homeBranchId: String = "",
    val homeBranchName: String = "",
    val multiBranchAccess: Boolean = false,
    val status: String = "ACTIVE",
    val pricePaidInr: Long = 0L,
    val freezeDaysRemaining: Long = 7L,
    val startEpochMillis: Long = 0L,
    val endEpochMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val razorpayOrderId: String = "",
    val razorpayPaymentId: String = "",
    val purpose: String = "",
    val method: String = "UPI",
    val baseAmountInr: Long = 0L,
    val discountInr: Long = 0L,
    val gstInr: Long = 0L,
    val totalAmountInr: Long = 0L,
    val couponCode: String = "",
    val status: String = "VERIFIED",
    val invoiceNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tenantId: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val tokenNonce: String = "",
    val windowEpoch: Long = 0L,
    val method: String = "QR_PASS",
    val status: String = "CHECKED_IN",
    val checkedInEpochMillis: Long = 0L,
    val checkedOutEpochMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BookingRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tenantId: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val sessionId: String = "",
    val sessionTitle: String = "",
    val trainerName: String = "",
    val category: String = "",
    val scheduleLabel: String = "",
    val slotKey: String = "",
    val status: String = "CONFIRMED",
    val priceInr: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FitnessLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val logType: String = "WORKOUT",
    val title: String = "",
    val sets: Long = 0L,
    val reps: Long = 0L,
    val weightKg: Double = 0.0,
    val calories: Long = 0L,
    val proteinG: Long = 0L,
    val carbsG: Long = 0L,
    val fatG: Long = 0L,
    val waterMl: Long = 0L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tenantId: String = "",
    val category: String = "SUPPORT",
    val title: String = "",
    val message: String = "",
    val rating: Long = 5L,
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class ExerciseCatalogItem(
    val id: String,
    val name: String,
    val category: String,
    val equipment: String,
    val defaultSets: Int,
    val defaultReps: Int,
    val cues: List<String>,
)
