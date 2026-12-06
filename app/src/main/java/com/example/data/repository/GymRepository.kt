package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.CouponCalculator
import com.example.core.OperationType
import com.example.core.RotatingQrEngine
import com.example.core.handleFirestoreError
import com.example.data.model.AppRole
import com.example.data.model.AttendanceRecord
import com.example.data.model.AuditLog
import com.example.data.model.BookingRecord
import com.example.data.model.ExerciseCatalogItem
import com.example.data.model.FitnessLog
import com.example.data.model.GymBranch
import com.example.data.model.GymSession
import com.example.data.model.MembershipPlan
import com.example.data.model.PaymentRecord
import com.example.data.model.SupportTicket
import com.example.data.model.Tenant
import com.example.data.model.TenantMemberRecord
import com.example.data.model.TenantStaff
import com.example.data.model.UserMembership
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class GymRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun isVerifiedSuperAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == "ry6615258@gmail.com"
    }

    private fun <T> Flow<T>.handleFirestoreErrors(path: String, uid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.LIST, path)
            }
            throw error
        }

    // --- Real-time Streams ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    fun observeTenants(userId: String): Flow<List<Tenant>> = flow {
        val query = if (isVerifiedSuperAdmin()) {
            db.collection("tenants")
        } else {
            db.collection("tenants").whereEqualTo("ownerUid", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Tenant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .handleFirestoreErrors("tenants", userId)
        )
    }

    fun observeBranches(userId: String, tenantId: String): Flow<List<GymBranch>> = flow {
        if (tenantId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "tenants/$tenantId/branches"
        val query = if (isVerifiedSuperAdmin()) {
            db.collection("tenants").document(tenantId).collection("branches")
        } else {
            db.collection("tenants").document(tenantId).collection("branches")
                .whereEqualTo("ownerUid", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(GymBranch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    fun observePlans(userId: String, tenantId: String): Flow<List<MembershipPlan>> = flow {
        if (tenantId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "tenants/$tenantId/plans"
        val query = if (isVerifiedSuperAdmin()) {
            db.collection("tenants").document(tenantId).collection("plans")
        } else {
            db.collection("tenants").document(tenantId).collection("plans")
                .whereEqualTo("ownerUid", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(MembershipPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.priceInr }
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    fun observeSessions(userId: String, tenantId: String): Flow<List<GymSession>> = flow {
        if (tenantId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "tenants/$tenantId/sessions"
        val query = if (isVerifiedSuperAdmin()) {
            db.collection("tenants").document(tenantId).collection("sessions")
        } else {
            db.collection("tenants").document(tenantId).collection("sessions")
                .whereEqualTo("ownerUid", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(GymSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.scheduleLabel }
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    fun observeStaff(userId: String, tenantId: String): Flow<List<TenantStaff>> = flow {
        if (tenantId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "tenants/$tenantId/staff"
        val query = if (isVerifiedSuperAdmin()) {
            db.collection("tenants").document(tenantId).collection("staff")
        } else {
            db.collection("tenants").document(tenantId).collection("staff")
                .whereEqualTo("ownerUid", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(TenantStaff::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    fun observeTenantMembers(userId: String, tenantId: String): Flow<List<TenantMemberRecord>> = flow {
        if (tenantId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "tenants/$tenantId/members"
        val query = if (isVerifiedSuperAdmin()) {
            db.collection("tenants").document(tenantId).collection("members")
        } else {
            db.collection("tenants").document(tenantId).collection("members")
                .whereEqualTo("ownerUid", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(TenantMemberRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName }
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    fun observeAuditLogs(userId: String, tenantId: String): Flow<List<AuditLog>> = flow {
        if (tenantId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "tenants/$tenantId/auditLogs"
        val query = if (isVerifiedSuperAdmin()) {
            db.collection("tenants").document(tenantId).collection("auditLogs")
        } else {
            db.collection("tenants").document(tenantId).collection("auditLogs")
                .whereEqualTo("ownerUid", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    fun observeUserMemberships(userId: String): Flow<List<UserMembership>> = flow {
        val path = "users/$userId/memberships"
        emitAll(
            db.collection("users").document(userId).collection("memberships")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserMembership::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.endEpochMillis }
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    fun observePayments(userId: String): Flow<List<PaymentRecord>> = flow {
        val path = "users/$userId/payments"
        emitAll(
            db.collection("users").document(userId).collection("payments")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    fun observeAttendance(userId: String): Flow<List<AttendanceRecord>> = flow {
        val path = "users/$userId/attendance"
        emitAll(
            db.collection("users").document(userId).collection("attendance")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.checkedInEpochMillis }
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    fun observeBookings(userId: String): Flow<List<BookingRecord>> = flow {
        val path = "users/$userId/bookings"
        emitAll(
            db.collection("users").document(userId).collection("bookings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BookingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    fun observeFitnessLogs(userId: String): Flow<List<FitnessLog>> = flow {
        val path = "users/$userId/fitnessLogs"
        emitAll(
            db.collection("users").document(userId).collection("fitnessLogs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FitnessLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val path = "users/$userId/supportTickets"
        emitAll(
            db.collection("users").document(userId).collection("supportTickets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleFirestoreErrors(path, userId)
        )
    }

    // --- Initial Multi-Tenant Workspace Seeding ---

    suspend fun ensureWorkspaceInitialized(
        displayName: String,
        email: String,
    ): Result<Unit> = try {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        val existingUser = userRef.get().await()
        if (existingUser.exists()) {
            Result.success(Unit)
        } else {
            val shortUid = uid.take(8).replace(Regex("[^a-zA-Z0-9]"), "x")
            val tenant1Id = "aurelia_$shortUid"
            val tenant2Id = "copperforge_$shortUid"
            val branch1Id = "blr_indiranagar_$shortUid"
            val branch2Id = "mum_bandra_$shortUid"
            val branch3Id = "del_gk2_$shortUid"
            val nowMs = System.currentTimeMillis()
            val batch = db.batch()

            // 1. User Profile
            batch.set(
                userRef,
                mapOf(
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "Member" }.take(100),
                    "email" to email.take(180),
                    "activeTenantId" to tenant1Id,
                    "activeBranchId" to branch1Id,
                    "activeRole" to AppRole.CUSTOMER.name,
                    "darkThemeEnabled" to true,
                    "dailyWaterGoalMl" to 3000L,
                    "dailyCalorieGoal" to 2200L,
                    "dailyProteinGoalG" to 150L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )

            // 2. Tenant 1: Aurelia Iron Studio
            val t1Ref = db.collection("tenants").document(tenant1Id)
            batch.set(
                t1Ref,
                mapOf(
                    "ownerUid" to uid,
                    "name" to "Aurelia Iron Studio",
                    "tagline" to "Architectural Strength & Recovery",
                    "city" to "Bengaluru",
                    "timezone" to "Asia/Kolkata",
                    "currency" to "INR",
                    "gstin" to "29AABCA4412K1Z5",
                    "saasPlanTier" to "ENTERPRISE",
                    "status" to "ACTIVE",
                    "branchLimit" to 10L,
                    "memberLimit" to 2500L,
                    "monthlyRevenueInr" to 648500L,
                    "activeMemberCount" to 312L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )

            // Tenant 2: CopperForge Athletics
            val t2Ref = db.collection("tenants").document(tenant2Id)
            batch.set(
                t2Ref,
                mapOf(
                    "ownerUid" to uid,
                    "name" to "CopperForge Athletics",
                    "tagline" to "Olympic Lifting & Metabolic Conditioning",
                    "city" to "New Delhi",
                    "timezone" to "Asia/Kolkata",
                    "currency" to "INR",
                    "gstin" to "07AAACC9811M1Z2",
                    "saasPlanTier" to "GROWTH",
                    "status" to "TRIAL",
                    "branchLimit" to 4L,
                    "memberLimit" to 800L,
                    "monthlyRevenueInr" to 289000L,
                    "activeMemberCount" to 145L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )

            // 3. Branches
            batch.set(
                t1Ref.collection("branches").document(branch1Id),
                mapOf(
                    "tenantId" to tenant1Id,
                    "ownerUid" to uid,
                    "name" to "Indiranagar Flagship",
                    "address" to "100 Feet Road, HAL 2nd Stage, Indiranagar",
                    "city" to "Bengaluru",
                    "openingHours" to "05:30 - 22:30 IST",
                    "capacity" to 120L,
                    "activeCheckIns" to 42L,
                    "managerName" to "Rohan Kulkarni",
                    "latitude" to 12.9784,
                    "longitude" to 77.6408,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                t1Ref.collection("branches").document(branch2Id),
                mapOf(
                    "tenantId" to tenant1Id,
                    "ownerUid" to uid,
                    "name" to "Bandra West Loft",
                    "address" to "16th Road, Pali Hill, Bandra West",
                    "city" to "Mumbai",
                    "openingHours" to "06:00 - 22:00 IST",
                    "capacity" to 90L,
                    "activeCheckIns" to 29L,
                    "managerName" to "Meera Deshmukh",
                    "latitude" to 19.0607,
                    "longitude" to 72.8295,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                t2Ref.collection("branches").document(branch3Id),
                mapOf(
                    "tenantId" to tenant2Id,
                    "ownerUid" to uid,
                    "name" to "Greater Kailash II Forge",
                    "address" to "M-Block Market, GK-II",
                    "city" to "New Delhi",
                    "openingHours" to "05:30 - 22:00 IST",
                    "capacity" to 85L,
                    "activeCheckIns" to 31L,
                    "managerName" to "Kabir Malhotra",
                    "latitude" to 28.5345,
                    "longitude" to 77.2432,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )

            // 4. Plans for Tenant 1 & Tenant 2
            val starterPlanId = "plan_quarterly_$shortUid"
            val plans = listOf(
                Triple("plan_monthly_$shortUid", "Bronze Monthly", 3499L) to mapOf(
                    "tier" to "MONTHLY",
                    "description" to "Single-branch strength floor & locker access.",
                    "durationDays" to 30L,
                    "freezeDaysAllowed" to 0L,
                    "multiBranchAccess" to false,
                    "ptSessionsIncluded" to 0L,
                    "guestPasses" to 1L,
                ),
                Triple(starterPlanId, "Copper Quarterly", 8999L) to mapOf(
                    "tier" to "QUARTERLY",
                    "description" to "90-day access + 2 PT assessments & group studio classes.",
                    "durationDays" to 90L,
                    "freezeDaysAllowed" to 10L,
                    "multiBranchAccess" to false,
                    "ptSessionsIncluded" to 2L,
                    "guestPasses" to 3L,
                ),
                Triple("plan_annual_$shortUid", "Aurelia Annual Elite", 24999L) to mapOf(
                    "tier" to "ANNUAL",
                    "description" to "All-India multi-branch pass, recovery sauna & 6 PT sessions.",
                    "durationDays" to 365L,
                    "freezeDaysAllowed" to 30L,
                    "multiBranchAccess" to true,
                    "ptSessionsIncluded" to 6L,
                    "guestPasses" to 8L,
                ),
                Triple("plan_vip_$shortUid", "Founder VIP Concierge", 44999L) to mapOf(
                    "tier" to "VIP",
                    "description" to "Unlimited multi-city access, dedicated coach & bloodwork review.",
                    "durationDays" to 365L,
                    "freezeDaysAllowed" to 45L,
                    "multiBranchAccess" to true,
                    "ptSessionsIncluded" to 18L,
                    "guestPasses" to 15L,
                ),
            )
            plans.forEach { (meta, extras) ->
                val (planId, name, price) = meta
                batch.set(
                    t1Ref.collection("plans").document(planId),
                    mapOf(
                        "tenantId" to tenant1Id,
                        "ownerUid" to uid,
                        "name" to name,
                        "tier" to extras["tier"]!!,
                        "description" to extras["description"]!!,
                        "priceInr" to price,
                        "gstPercent" to 18L,
                        "durationDays" to extras["durationDays"]!!,
                        "freezeDaysAllowed" to extras["freezeDaysAllowed"]!!,
                        "multiBranchAccess" to extras["multiBranchAccess"]!!,
                        "ptSessionsIncluded" to extras["ptSessionsIncluded"]!!,
                        "guestPasses" to extras["guestPasses"]!!,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.set(
                t2Ref.collection("plans").document("cf_annual_$shortUid"),
                mapOf(
                    "tenantId" to tenant2Id,
                    "ownerUid" to uid,
                    "name" to "Forge Annual Pro",
                    "tier" to "ANNUAL",
                    "description" to "Unlimited Olympic lifting & CrossFit WOD sessions.",
                    "priceInr" to 21999L,
                    "gstPercent" to 18L,
                    "durationDays" to 365L,
                    "freezeDaysAllowed" to 21L,
                    "multiBranchAccess" to true,
                    "ptSessionsIncluded" to 4L,
                    "guestPasses" to 4L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )

            // 5. Sessions (Classes & PT)
            val sessions = listOf(
                mapOf(
                    "id" to "sess_hiit_$shortUid",
                    "tenantId" to tenant1Id,
                    "branchId" to branch1Id,
                    "branchName" to "Indiranagar Flagship",
                    "title" to "Metabolic Copper HIIT",
                    "category" to "HIIT",
                    "trainerName" to "Vikramaditya Rao",
                    "trainerSpecialty" to "CSCS Strength & Conditioning",
                    "scheduleLabel" to "Today • 07:00 PM IST",
                    "slotKey" to "2026_12_06_1900_hiit",
                    "durationMinutes" to 45L,
                    "capacity" to 18L,
                    "bookedCount" to 14L,
                    "priceInr" to 0L,
                ),
                mapOf(
                    "id" to "sess_yoga_$shortUid",
                    "tenantId" to tenant1Id,
                    "branchId" to branch1Id,
                    "branchName" to "Indiranagar Flagship",
                    "title" to "Ashtanga Mobility Flow",
                    "category" to "YOGA",
                    "trainerName" to "Ananya Iyer",
                    "trainerSpecialty" to "E-RYT 500 Mobility Coach",
                    "scheduleLabel" to "Tomorrow • 07:00 AM IST",
                    "slotKey" to "2026_12_07_0700_yoga",
                    "durationMinutes" to 60L,
                    "capacity" to 16L,
                    "bookedCount" to 11L,
                    "priceInr" to 0L,
                ),
                mapOf(
                    "id" to "sess_pt_$shortUid",
                    "tenantId" to tenant1Id,
                    "branchId" to branch1Id,
                    "branchName" to "Indiranagar Flagship",
                    "title" to "1:1 Hypertrophy & Squat Biomechanics",
                    "category" to "PERSONAL_TRAINING",
                    "trainerName" to "Vikramaditya Rao",
                    "trainerSpecialty" to "CSCS & Powerlifting Coach",
                    "scheduleLabel" to "Tomorrow • 06:00 PM IST",
                    "slotKey" to "2026_12_07_1800_pt",
                    "durationMinutes" to 60L,
                    "capacity" to 1L,
                    "bookedCount" to 0L,
                    "priceInr" to 1499L,
                ),
                mapOf(
                    "id" to "sess_crossfit_$shortUid",
                    "tenantId" to tenant1Id,
                    "branchId" to branch2Id,
                    "branchName" to "Bandra West Loft",
                    "title" to "Barbell Club & CrossFit WOD",
                    "category" to "CROSSFIT",
                    "trainerName" to "Zoya Merchant",
                    "trainerSpecialty" to "CrossFit L2 & Olympic Lifting",
                    "scheduleLabel" to "Tomorrow • 08:00 AM IST",
                    "slotKey" to "2026_12_07_0800_cf",
                    "durationMinutes" to 60L,
                    "capacity" to 14L,
                    "bookedCount" to 14L, // Full to demonstrate waitlist!
                    "priceInr" to 0L,
                ),
                mapOf(
                    "id" to "sess_cf_gk2_$shortUid",
                    "tenantId" to tenant2Id,
                    "branchId" to branch3Id,
                    "branchName" to "Greater Kailash II Forge",
                    "title" to "Heavy Snatch & Clean Clinic",
                    "category" to "STRENGTH",
                    "trainerName" to "Arjun Bedi",
                    "trainerSpecialty" to "National Weightlifting Coach",
                    "scheduleLabel" to "Tomorrow • 05:30 PM IST",
                    "slotKey" to "2026_12_07_1730_oly",
                    "durationMinutes" to 75L,
                    "capacity" to 12L,
                    "bookedCount" to 7L,
                    "priceInr" to 799L,
                ),
            )
            sessions.forEach { s ->
                val tRef = if (s["tenantId"] == tenant1Id) t1Ref else t2Ref
                batch.set(
                    tRef.collection("sessions").document(s["id"] as String),
                    mapOf(
                        "tenantId" to s["tenantId"]!!,
                        "ownerUid" to uid,
                        "branchId" to s["branchId"]!!,
                        "branchName" to s["branchName"]!!,
                        "title" to s["title"]!!,
                        "category" to s["category"]!!,
                        "trainerName" to s["trainerName"]!!,
                        "trainerSpecialty" to s["trainerSpecialty"]!!,
                        "scheduleLabel" to s["scheduleLabel"]!!,
                        "slotKey" to s["slotKey"]!!,
                        "durationMinutes" to s["durationMinutes"]!!,
                        "capacity" to s["capacity"]!!,
                        "bookedCount" to s["bookedCount"]!!,
                        "priceInr" to s["priceInr"]!!,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            // 6. Staff & CRM Member Records for Tenant 1
            val staffSeed = listOf(
                Triple("Vikramaditya Rao", "TRAINER", "CSCS Hypertrophy & Barbell") to branch1Id,
                Triple("Ananya Iyer", "NUTRITIONIST", "Sports Macros & Mobility") to branch1Id,
                Triple("Rohan Kulkarni", "BRANCH_MANAGER", "Indiranagar Operations") to branch1Id,
                Triple("Zoya Merchant", "TRAINER", "CrossFit L2 & Conditioning") to branch2Id,
            )
            staffSeed.forEachIndexed { idx, (meta, brId) ->
                val (name, role, spec) = meta
                val brName = if (brId == branch1Id) "Indiranagar Flagship" else "Bandra West Loft"
                batch.set(
                    t1Ref.collection("staff").document("staff_${idx}_$shortUid"),
                    mapOf(
                        "tenantId" to tenant1Id,
                        "ownerUid" to uid,
                        "fullName" to name,
                        "roleTitle" to role,
                        "branchId" to brId,
                        "branchName" to brName,
                        "specialty" to spec,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            val crmMembers = listOf(
                Triple("Siddharth Nair", "Aurelia Annual Elite", "ACTIVE") to 29499L,
                Triple("Priya Menon", "Copper Quarterly", "EXPIRING") to 10619L,
                Triple("Karan Malhotra", "Founder VIP Concierge", "ACTIVE") to 53099L,
                Triple("Neha Kapoor", "Bronze Monthly", "FROZEN") to 4129L,
            )
            crmMembers.forEachIndexed { idx, (meta, paid) ->
                val (name, planName, status) = meta
                batch.set(
                    t1Ref.collection("members").document("mem_${idx}_$shortUid"),
                    mapOf(
                        "tenantId" to tenant1Id,
                        "ownerUid" to uid,
                        "fullName" to name,
                        "phoneMasked" to "+91 98*** **4${idx}2",
                        "branchId" to branch1Id,
                        "branchName" to "Indiranagar Flagship",
                        "planName" to planName,
                        "status" to status,
                        "totalPaidInr" to paid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            // 7. Starter Active Membership + Payment Receipt + Fitness Logs + Audit Log
            batch.set(
                userRef.collection("memberships").document("mem_active_$shortUid"),
                mapOf(
                    "userId" to uid,
                    "tenantId" to tenant1Id,
                    "tenantName" to "Aurelia Iron Studio",
                    "planId" to starterPlanId,
                    "planName" to "Copper Quarterly",
                    "tier" to "QUARTERLY",
                    "homeBranchId" to branch1Id,
                    "homeBranchName" to "Indiranagar Flagship",
                    "multiBranchAccess" to false,
                    "status" to "ACTIVE",
                    "pricePaidInr" to 10619L,
                    "freezeDaysRemaining" to 10L,
                    "startEpochMillis" to (nowMs - 14L * 86_400_000L),
                    "endEpochMillis" to (nowMs + 76L * 86_400_000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )

            batch.set(
                userRef.collection("payments").document("pay_seed_$shortUid"),
                mapOf(
                    "userId" to uid,
                    "tenantId" to tenant1Id,
                    "tenantName" to "Aurelia Iron Studio",
                    "razorpayOrderId" to "order_rzp_GV8821",
                    "razorpayPaymentId" to "pay_rzp_UPI99410",
                    "purpose" to "Copper Quarterly Membership",
                    "method" to "UPI",
                    "baseAmountInr" to 8999L,
                    "discountInr" to 0L,
                    "gstInr" to 1620L,
                    "totalAmountInr" to 10619L,
                    "status" to "VERIFIED",
                    "invoiceNumber" to "GV-2026-1042",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )

            batch.set(
                userRef.collection("fitnessLogs").document("log_w1_$shortUid"),
                mapOf(
                    "userId" to uid,
                    "logType" to "WORKOUT",
                    "title" to "Barbell Back Squat",
                    "sets" to 4L,
                    "reps" to 6L,
                    "weightKg" to 110.0,
                    "notes" to "RPE 8, 2.5 min rest between sets",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )

            batch.set(
                userRef.collection("fitnessLogs").document("log_n1_$shortUid"),
                mapOf(
                    "userId" to uid,
                    "logType" to "NUTRITION",
                    "title" to "Paneer Tikka Quinoa Bowl",
                    "calories" to 580L,
                    "proteinG" to 42L,
                    "carbsG" to 54L,
                    "fatG" to 19L,
                    "waterMl" to 750L,
                    "notes" to "Post-training recovery meal",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )

            batch.set(
                t1Ref.collection("auditLogs").document("audit_init_$shortUid"),
                mapOf(
                    "tenantId" to tenant1Id,
                    "ownerUid" to uid,
                    "actorUid" to uid,
                    "actorRole" to "SYSTEM_PROVISION",
                    "action" to "TENANT_ONBOARDED",
                    "summary" to "Provisioned Aurelia Iron Studio with 2 branches and 4 INR membership plans.",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )

            batch.commit().await()
            Result.success(Unit)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/bootstrap")
        Result.failure(e)
    }

    // --- Workspace & Preferences Mutations ---

    suspend fun updateWorkspaceContext(
        activeTenantId: String? = null,
        activeBranchId: String? = null,
        activeRole: AppRole? = null,
        darkThemeEnabled: Boolean? = null,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = buildMap<String, Any> {
                if (activeTenantId != null) put("activeTenantId", activeTenantId)
                if (activeBranchId != null) put("activeBranchId", activeBranchId)
                if (activeRole != null) put("activeRole", activeRole.name)
                if (darkThemeEnabled != null) put("darkThemeEnabled", darkThemeEnabled)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Tenant, Branch, Staff & Plan Management ---

    suspend fun createTenant(
        name: String,
        city: String,
        tagline: String,
        gstin: String,
        saasPlanTier: String,
    ): Result<String> {
        var path = "tenants"
        return try {
            val uid = requireUserId()
            require(name.trim().length >= 2) { "Gym name must be at least 2 characters." }
            require(city.trim().length >= 2) { "City must be at least 2 characters." }

            val tenantId = "tenant_${UUID.randomUUID().toString().take(8)}"
            val branchId = "branch_${UUID.randomUUID().toString().take(8)}"
            val planId = "plan_${UUID.randomUUID().toString().take(8)}"
            path = "tenants/$tenantId"

            val (branchLimit, memberLimit) = when (saasPlanTier) {
                "ENTERPRISE" -> 15L to 5000L
                "GROWTH" -> 5L to 1000L
                else -> 2L to 300L
            }

            val batch = db.batch()
            val tenantRef = db.collection("tenants").document(tenantId)
            batch.set(
                tenantRef,
                mapOf(
                    "ownerUid" to uid,
                    "name" to name.trim().take(120),
                    "tagline" to tagline.trim().ifBlank { "Strength & Wellness Studio" }.take(200),
                    "city" to city.trim().take(100),
                    "timezone" to "Asia/Kolkata",
                    "currency" to "INR",
                    "gstin" to gstin.trim().take(32),
                    "saasPlanTier" to saasPlanTier,
                    "status" to "ACTIVE",
                    "branchLimit" to branchLimit,
                    "memberLimit" to memberLimit,
                    "monthlyRevenueInr" to 0L,
                    "activeMemberCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                tenantRef.collection("branches").document(branchId),
                mapOf(
                    "tenantId" to tenantId,
                    "ownerUid" to uid,
                    "name" to "${city.trim()} Flagship".take(120),
                    "address" to "Central Studio Avenue, ${city.trim()}".take(240),
                    "city" to city.trim().take(100),
                    "openingHours" to "06:00 - 22:00 IST",
                    "capacity" to 100L,
                    "activeCheckIns" to 0L,
                    "managerName" to (auth.currentUser?.displayName ?: "Studio Manager").take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                tenantRef.collection("plans").document(planId),
                mapOf(
                    "tenantId" to tenantId,
                    "ownerUid" to uid,
                    "name" to "Signature Monthly",
                    "tier" to "MONTHLY",
                    "description" to "Full strength floor & studio access.",
                    "priceInr" to 2999L,
                    "gstPercent" to 18L,
                    "durationDays" to 30L,
                    "freezeDaysAllowed" to 5L,
                    "multiBranchAccess" to false,
                    "ptSessionsIncluded" to 1L,
                    "guestPasses" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                tenantRef.collection("auditLogs").document("audit_${UUID.randomUUID().toString().take(8)}"),
                mapOf(
                    "tenantId" to tenantId,
                    "ownerUid" to uid,
                    "actorUid" to uid,
                    "actorRole" to AppRole.GYM_OWNER.name,
                    "action" to "TENANT_CREATED",
                    "summary" to "Registered gym business '${name.trim()}' on $saasPlanTier SaaS tier.",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "activeTenantId" to tenantId,
                    "activeBranchId" to branchId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(tenantId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createBranch(
        tenantId: String,
        name: String,
        address: String,
        city: String,
        openingHours: String,
        capacity: Long,
        managerName: String,
    ): Result<Unit> {
        var path = "tenants/$tenantId/branches"
        return try {
            val uid = requireUserId()
            require(name.trim().length >= 2) { "Branch name must be at least 2 characters." }
            require(address.trim().length >= 2) { "Address must be at least 2 characters." }
            require(city.trim().length >= 2) { "City must be at least 2 characters." }
            require(capacity in 1L..10000L) { "Capacity must be between 1 and 10,000." }
            val branchId = "branch_${UUID.randomUUID().toString().take(8)}"
            path = "tenants/$tenantId/branches/$branchId"
            val batch = db.batch()
            batch.set(
                db.collection("tenants").document(tenantId).collection("branches").document(branchId),
                mapOf(
                    "tenantId" to tenantId,
                    "ownerUid" to uid,
                    "name" to name.trim().take(120),
                    "address" to address.trim().take(240),
                    "city" to city.trim().take(100),
                    "openingHours" to openingHours.trim().ifBlank { "06:00 - 22:00 IST" }.take(100),
                    "capacity" to capacity,
                    "activeCheckIns" to 0L,
                    "managerName" to managerName.trim().take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                db.collection("tenants").document(tenantId).collection("auditLogs")
                    .document("audit_${UUID.randomUUID().toString().take(8)}"),
                mapOf(
                    "tenantId" to tenantId,
                    "ownerUid" to uid,
                    "actorUid" to uid,
                    "actorRole" to AppRole.GYM_OWNER.name,
                    "action" to "BRANCH_CREATED",
                    "summary" to "Created branch '${name.trim()}' in ${city.trim()} (cap $capacity).",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createMembershipPlan(
        tenantId: String,
        name: String,
        tier: String,
        priceInr: Long,
        durationDays: Long,
        multiBranchAccess: Boolean,
        description: String,
    ): Result<Unit> {
        var path = "tenants/$tenantId/plans"
        return try {
            val uid = requireUserId()
            require(name.trim().length >= 2) { "Plan name must be at least 2 characters." }
            require(priceInr in 0L..1000000L) { "Price must be valid INR." }
            require(durationDays in 1L..3650L) { "Duration must be 1 to 3650 days." }
            val planId = "plan_${UUID.randomUUID().toString().take(8)}"
            path = "tenants/$tenantId/plans/$planId"
            db.collection("tenants").document(tenantId).collection("plans").document(planId).set(
                mapOf(
                    "tenantId" to tenantId,
                    "ownerUid" to uid,
                    "name" to name.trim().take(120),
                    "tier" to tier,
                    "description" to description.trim().take(480),
                    "priceInr" to priceInr,
                    "gstPercent" to 18L,
                    "durationDays" to durationDays,
                    "freezeDaysAllowed" to (durationDays / 12L).coerceIn(0L, 60L),
                    "multiBranchAccess" to multiBranchAccess,
                    "ptSessionsIncluded" to if (multiBranchAccess) 4L else 1L,
                    "guestPasses" to if (multiBranchAccess) 4L else 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStaffMember(
        tenantId: String,
        fullName: String,
        roleTitle: String,
        branchId: String,
        branchName: String,
        specialty: String,
    ): Result<Unit> {
        var path = "tenants/$tenantId/staff"
        return try {
            val uid = requireUserId()
            require(fullName.trim().length >= 2) { "Staff name is required." }
            val staffId = "staff_${UUID.randomUUID().toString().take(8)}"
            path = "tenants/$tenantId/staff/$staffId"
            db.collection("tenants").document(tenantId).collection("staff").document(staffId).set(
                mapOf(
                    "tenantId" to tenantId,
                    "ownerUid" to uid,
                    "fullName" to fullName.trim().take(120),
                    "roleTitle" to roleTitle,
                    "branchId" to branchId,
                    "branchName" to branchName.take(120),
                    "specialty" to specialty.trim().take(160),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addTenantMember(
        tenantId: String,
        fullName: String,
        phoneMasked: String,
        branchId: String,
        branchName: String,
        planName: String,
    ): Result<Unit> {
        var path = "tenants/$tenantId/members"
        return try {
            val uid = requireUserId()
            require(fullName.trim().length >= 2) { "Member name is required." }
            val memberId = "mem_${UUID.randomUUID().toString().take(8)}"
            path = "tenants/$tenantId/members/$memberId"
            db.collection("tenants").document(tenantId).collection("members").document(memberId).set(
                mapOf(
                    "tenantId" to tenantId,
                    "ownerUid" to uid,
                    "fullName" to fullName.trim().take(120),
                    "phoneMasked" to phoneMasked.trim().ifBlank { "+91 98*** **100" }.take(32),
                    "branchId" to branchId,
                    "branchName" to branchName.take(120),
                    "planName" to planName.take(120),
                    "status" to "ACTIVE",
                    "totalPaidInr" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTenantStatusAndPlan(
        tenantId: String,
        tenantOwnerUid: String,
        newStatus: String,
        newSaasTier: String,
    ): Result<Unit> {
        val path = "tenants/$tenantId"
        return try {
            val uid = requireUserId()
            val resolvedOwnerUid = tenantOwnerUid.ifBlank { uid }
            val (branchLimit, memberLimit) = when (newSaasTier) {
                "ENTERPRISE" -> 15L to 5000L
                "GROWTH" -> 5L to 1000L
                else -> 2L to 300L
            }
            val batch = db.batch()
            batch.update(
                db.collection("tenants").document(tenantId),
                mapOf(
                    "status" to newStatus,
                    "saasPlanTier" to newSaasTier,
                    "branchLimit" to branchLimit,
                    "memberLimit" to memberLimit,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.set(
                db.collection("tenants").document(tenantId).collection("auditLogs")
                    .document("audit_${UUID.randomUUID().toString().take(8)}"),
                mapOf(
                    "tenantId" to tenantId,
                    "ownerUid" to resolvedOwnerUid,
                    "actorUid" to uid,
                    "actorRole" to AppRole.SUPER_ADMIN.name,
                    "action" to "TENANT_SAAS_UPDATED",
                    "summary" to "Updated status to $newStatus and SaaS plan to $newSaasTier.",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Razorpay Sandbox Checkout & Membership Lifecycle ---

    suspend fun executeRazorpaySandboxCheckout(
        tenant: Tenant,
        branch: GymBranch,
        plan: MembershipPlan,
        couponCode: String,
        paymentMethod: String,
        simulateFailure: Boolean,
        existingActiveMembership: UserMembership?,
    ): Result<PaymentRecord> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val breakdown = CouponCalculator.calculate(plan.priceInr, plan.gstPercent, couponCode)
            val orderId = "order_rzp_${UUID.randomUUID().toString().take(8)}"
            val rzpPaymentId = if (simulateFailure) "" else "pay_rzp_${UUID.randomUUID().toString().take(8)}"
            val invoiceNumber = "GV-${(1000..9999).random()}"
            val paymentDocId = "pay_${UUID.randomUUID().toString().take(8)}"
            path = "users/$uid/payments/$paymentDocId"

            val status = if (simulateFailure) "FAILED" else "VERIFIED"
            val paymentRef = db.collection("users").document(uid).collection("payments").document(paymentDocId)
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("tenantId", tenant.id)
                put("tenantName", tenant.name.take(120))
                put("razorpayOrderId", orderId)
                if (rzpPaymentId.isNotEmpty()) put("razorpayPaymentId", rzpPaymentId)
                put("purpose", "${plan.name} (${plan.tier})".take(160))
                put("method", paymentMethod)
                put("baseAmountInr", breakdown.baseAmountInr)
                put("discountInr", breakdown.discountInr)
                put("gstInr", breakdown.gstInr)
                put("totalAmountInr", breakdown.totalAmountInr)
                if (breakdown.appliedCode.isNotEmpty()) put("couponCode", breakdown.appliedCode)
                put("status", status)
                put("invoiceNumber", invoiceNumber)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            if (simulateFailure) {
                paymentRef.set(payload).await()
                return Result.failure(IllegalStateException("Razorpay sandbox declined ($paymentMethod). Payment recorded as FAILED; membership not activated."))
            }

            val nowMs = System.currentTimeMillis()
            val batch = db.batch()
            batch.set(paymentRef, payload)

            // Activate, renew, or upgrade membership ONLY after verified payment
            val sameTenantExisting = existingActiveMembership?.takeIf {
                it.tenantId == tenant.id && it.status != "CANCELLED"
            }
            if (sameTenantExisting != null) {
                val baseEnd = maxOf(sameTenantExisting.endEpochMillis, nowMs)
                val newEnd = baseEnd + plan.durationDays * 86_400_000L
                batch.update(
                    db.collection("users").document(uid).collection("memberships").document(sameTenantExisting.id),
                    mapOf(
                        "planId" to plan.id,
                        "planName" to plan.name,
                        "tier" to plan.tier,
                        "homeBranchId" to branch.id,
                        "homeBranchName" to branch.name,
                        "multiBranchAccess" to plan.multiBranchAccess,
                        "status" to "ACTIVE",
                        "pricePaidInr" to (sameTenantExisting.pricePaidInr + breakdown.totalAmountInr),
                        "freezeDaysRemaining" to plan.freezeDaysAllowed,
                        "endEpochMillis" to newEnd,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                val membershipId = "mem_${UUID.randomUUID().toString().take(8)}"
                batch.set(
                    db.collection("users").document(uid).collection("memberships").document(membershipId),
                    mapOf(
                        "userId" to uid,
                        "tenantId" to tenant.id,
                        "tenantName" to tenant.name.take(120),
                        "planId" to plan.id,
                        "planName" to plan.name.take(120),
                        "tier" to plan.tier,
                        "homeBranchId" to branch.id,
                        "homeBranchName" to branch.name.take(120),
                        "multiBranchAccess" to plan.multiBranchAccess,
                        "status" to "ACTIVE",
                        "pricePaidInr" to breakdown.totalAmountInr,
                        "freezeDaysRemaining" to plan.freezeDaysAllowed,
                        "startEpochMillis" to nowMs,
                        "endEpochMillis" to (nowMs + plan.durationDays * 86_400_000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            if (tenant.ownerUid == uid) {
                batch.update(
                    db.collection("tenants").document(tenant.id),
                    mapOf(
                        "monthlyRevenueInr" to FieldValue.increment(breakdown.totalAmountInr),
                        "activeMemberCount" to FieldValue.increment(if (sameTenantExisting == null) 1L else 0L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            batch.commit().await()
            Result.success(
                PaymentRecord(
                    id = paymentDocId,
                    userId = uid,
                    tenantId = tenant.id,
                    tenantName = tenant.name,
                    razorpayOrderId = orderId,
                    razorpayPaymentId = rzpPaymentId,
                    purpose = "${plan.name} (${plan.tier})",
                    method = paymentMethod,
                    baseAmountInr = breakdown.baseAmountInr,
                    discountInr = breakdown.discountInr,
                    gstInr = breakdown.gstInr,
                    totalAmountInr = breakdown.totalAmountInr,
                    couponCode = breakdown.appliedCode,
                    status = "VERIFIED",
                    invoiceNumber = invoiceNumber,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun refundPayment(payment: PaymentRecord): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(payment.status == "VERIFIED") { "Only VERIFIED payments can be refunded." }
            path = "users/$uid/payments/${payment.id}"
            db.collection("users").document(uid).collection("payments").document(payment.id)
                .update(
                    mapOf(
                        "status" to "REFUNDED",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMembershipLifecycle(membership: UserMembership, targetStatus: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid/memberships/${membership.id}"
            val updates = buildMap<String, Any> {
                put("status", targetStatus)
                if (targetStatus == "FROZEN" && membership.freezeDaysRemaining > 0L) {
                    put("freezeDaysRemaining", (membership.freezeDaysRemaining - 7L).coerceAtLeast(0L))
                    put("endEpochMillis", membership.endEpochMillis + 7L * 86_400_000L)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).collection("memberships").document(membership.id)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Rotating QR Check-In & Attendance ---

    suspend fun validateAndPerformCheckIn(
        qrPayload: String,
        tenantId: String,
        branch: GymBranch,
        membership: UserMembership?,
        recentAttendance: List<AttendanceRecord>,
        method: String = "QR_PASS",
    ): Result<String> {
        var path = "users"
        return try {
            val uid = requireUserId()
            if (membership == null || membership.status != "ACTIVE") {
                return Result.failure(IllegalStateException("Active membership required for check-in."))
            }
            if (membership.tenantId != tenantId) {
                return Result.failure(IllegalStateException("Membership belongs to ${membership.tenantName}, not the selected gym."))
            }
            if (!membership.multiBranchAccess && membership.homeBranchId != branch.id) {
                return Result.failure(IllegalStateException("Single-branch pass is restricted to ${membership.homeBranchName}. Upgrade for All-Branch access."))
            }

            val token = if (method == "QR_PASS") {
                RotatingQrEngine.verifyToken(
                    payload = qrPayload,
                    expectedTenantId = tenantId,
                    expectedBranchId = branch.id,
                    expectedUserId = uid,
                ).getOrElse { return Result.failure(it) }
            } else {
                RotatingQrEngine.currentToken(uid, tenantId, branch.id)
            }

            // Anti-replay check: disallow duplicate check-in inside same 30s window
            if (method == "QR_PASS" && recentAttendance.any {
                    it.windowEpoch == token.windowEpoch && it.branchId == branch.id && it.status != "REJECTED"
                }
            ) {
                return Result.failure(IllegalStateException("Replay blocked: this rotating QR window was already redeemed."))
            }

            val attId = "att_${UUID.randomUUID().toString().take(8)}"
            path = "users/$uid/attendance/$attId"
            val nowMs = System.currentTimeMillis()
            val batch = db.batch()
            batch.set(
                db.collection("users").document(uid).collection("attendance").document(attId),
                mapOf(
                    "userId" to uid,
                    "tenantId" to tenantId,
                    "branchId" to branch.id,
                    "branchName" to branch.name.take(120),
                    "tokenNonce" to token.nonce,
                    "windowEpoch" to token.windowEpoch,
                    "method" to method,
                    "status" to "CHECKED_IN",
                    "checkedInEpochMillis" to nowMs,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (branch.ownerUid == uid) {
                batch.update(
                    db.collection("tenants").document(tenantId).collection("branches").document(branch.id),
                    mapOf(
                        "activeCheckIns" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success("Checked in to ${branch.name} (Token ${token.nonce.take(6)})")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun checkOutAttendance(record: AttendanceRecord): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid/attendance/${record.id}"
            val nowMs = maxOf(System.currentTimeMillis(), record.checkedInEpochMillis + 1000L)
            db.collection("users").document(uid).collection("attendance").document(record.id)
                .update(
                    mapOf(
                        "status" to "CHECKED_OUT",
                        "checkedOutEpochMillis" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Bookings & Overlap/Capacity Guard ---

    suspend fun bookSession(
        session: GymSession,
        existingBookings: List<BookingRecord>,
    ): Result<String> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val overlap = existingBookings.any {
                it.status != "CANCELLED" && it.slotKey == session.slotKey
            }
            if (overlap) {
                return Result.failure(IllegalStateException("Schedule conflict: you already have a booking for ${session.scheduleLabel}."))
            }

            val bookingId = "book_${UUID.randomUUID().toString().take(8)}"
            path = "users/$uid/bookings/$bookingId"
            val isWaitlist = session.bookedCount >= session.capacity
            val bookingStatus = if (isWaitlist) "WAITLISTED" else "CONFIRMED"

            val batch = db.batch()
            batch.set(
                db.collection("users").document(uid).collection("bookings").document(bookingId),
                mapOf(
                    "userId" to uid,
                    "tenantId" to session.tenantId,
                    "branchId" to session.branchId,
                    "branchName" to session.branchName.take(120),
                    "sessionId" to session.id,
                    "sessionTitle" to session.title.take(120),
                    "trainerName" to session.trainerName.take(120),
                    "category" to session.category,
                    "scheduleLabel" to session.scheduleLabel.take(120),
                    "slotKey" to session.slotKey.take(120),
                    "status" to bookingStatus,
                    "priceInr" to session.priceInr,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (!isWaitlist && session.ownerUid == uid) {
                batch.update(
                    db.collection("tenants").document(session.tenantId).collection("sessions").document(session.id),
                    mapOf(
                        "bookedCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(if (isWaitlist) "Added to waitlist for ${session.title}" else "Booking confirmed for ${session.title}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelBooking(booking: BookingRecord, sessionOwnerUid: String?): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid/bookings/${booking.id}"
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid).collection("bookings").document(booking.id),
                mapOf(
                    "status" to "CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (booking.status == "CONFIRMED" && sessionOwnerUid == uid) {
                batch.update(
                    db.collection("tenants").document(booking.tenantId).collection("sessions").document(booking.sessionId),
                    mapOf(
                        "bookedCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Workout, Nutrition & Support Logs ---

    suspend fun logWorkout(
        exerciseName: String,
        sets: Long,
        reps: Long,
        weightKg: Double,
        notes: String,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(exerciseName.trim().isNotEmpty()) { "Exercise name is required." }
            val logId = "log_${UUID.randomUUID().toString().take(8)}"
            path = "users/$uid/fitnessLogs/$logId"
            db.collection("users").document(uid).collection("fitnessLogs").document(logId).set(
                mapOf(
                    "userId" to uid,
                    "logType" to "WORKOUT",
                    "title" to exerciseName.trim().take(140),
                    "sets" to sets.coerceIn(1L, 50L),
                    "reps" to reps.coerceIn(1L, 300L),
                    "weightKg" to weightKg.coerceIn(0.0, 600.0),
                    "notes" to notes.trim().take(480),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun logNutrition(
        mealTitle: String,
        calories: Long,
        proteinG: Long,
        carbsG: Long,
        fatG: Long,
        waterMl: Long,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(mealTitle.trim().isNotEmpty()) { "Meal title is required." }
            val logId = "log_${UUID.randomUUID().toString().take(8)}"
            path = "users/$uid/fitnessLogs/$logId"
            db.collection("users").document(uid).collection("fitnessLogs").document(logId).set(
                mapOf(
                    "userId" to uid,
                    "logType" to "NUTRITION",
                    "title" to mealTitle.trim().take(140),
                    "calories" to calories.coerceIn(0L, 10000L),
                    "proteinG" to proteinG.coerceIn(0L, 600L),
                    "carbsG" to carbsG.coerceIn(0L, 1200L),
                    "fatG" to fatG.coerceIn(0L, 500L),
                    "waterMl" to waterMl.coerceIn(0L, 5000L),
                    "notes" to "Logged via Gymverse Fuel Tracker",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportOrReview(
        tenantId: String,
        category: String,
        title: String,
        message: String,
        rating: Long,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(title.trim().length >= 2) { "Subject is required." }
            require(message.trim().length >= 2) { "Message is required." }
            val ticketId = "tkt_${UUID.randomUUID().toString().take(8)}"
            path = "users/$uid/supportTickets/$ticketId"
            db.collection("users").document(uid).collection("supportTickets").document(ticketId).set(
                mapOf(
                    "userId" to uid,
                    "tenantId" to tenantId,
                    "category" to category,
                    "title" to title.trim().take(140),
                    "message" to message.trim().take(900),
                    "rating" to rating.coerceIn(1L, 5L),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun getBuiltInExerciseLibrary(): List<ExerciseCatalogItem> = listOf(
        ExerciseCatalogItem(
            id = "ex_squat",
            name = "Barbell Back Squat",
            category = "Lower Body • Compound",
            equipment = "Power Rack & Olympic Barbell",
            defaultSets = 4,
            defaultReps = 6,
            cues = listOf("Brace core 360° before unrack", "Track knees over mid-foot", "Drive smoothly through whole foot"),
        ),
        ExerciseCatalogItem(
            id = "ex_bench",
            name = "Incline Dumbbell Press",
            category = "Upper Push • Hypertrophy",
            equipment = "30° Bench & Dumbbells",
            defaultSets = 3,
            defaultReps = 10,
            cues = listOf("Retract scapulae into pad", "Lower elbows at 45° angle", "Control 2-second eccentric"),
        ),
        ExerciseCatalogItem(
            id = "ex_rdl",
            name = "Romanian Deadlift",
            category = "Posterior Chain",
            equipment = "Olympic Barbell",
            defaultSets = 3,
            defaultReps = 8,
            cues = listOf("Soft knee unlock", "Push hips straight back", "Keep bar grazing thighs"),
        ),
        ExerciseCatalogItem(
            id = "ex_pull",
            name = "Weighted Chest-Supported Row",
            category = "Upper Pull",
            equipment = "Chest-Supported Row",
            defaultSets = 4,
            defaultReps = 10,
            cues = listOf("Pause 1s at peak contraction", "Depress shoulders away from ears"),
        ),
    )
}
