package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AiStreamState
import com.example.core.UiState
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
import com.example.data.model.safeEnum
import com.example.data.repository.GymAiRepository
import com.example.data.repository.GymRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActionBanner(
    val message: String,
    val isError: Boolean = false,
)

data class TenantScopeData(
    val branches: List<GymBranch> = emptyList(),
    val plans: List<MembershipPlan> = emptyList(),
    val sessions: List<GymSession> = emptyList(),
    val staff: List<TenantStaff> = emptyList(),
    val crmMembers: List<TenantMemberRecord> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
)

data class WorkspaceBundle(
    val profile: UserProfile?,
    val tenants: List<Tenant>,
    val activeTenant: Tenant?,
    val activeBranch: GymBranch?,
    val activeRole: AppRole,
    val branches: List<GymBranch>,
    val plans: List<MembershipPlan>,
    val sessions: List<GymSession>,
    val staff: List<TenantStaff>,
    val crmMembers: List<TenantMemberRecord>,
    val auditLogs: List<AuditLog>,
    val userMemberships: List<UserMembership>,
    val activeMembership: UserMembership?,
    val payments: List<PaymentRecord>,
    val attendance: List<AttendanceRecord>,
    val bookings: List<BookingRecord>,
    val fitnessLogs: List<FitnessLog>,
    val supportTickets: List<SupportTicket>,
    val exerciseLibrary: List<ExerciseCatalogItem>,
)

private data class UserCollectionsSnapshot(
    val profile: UserProfile?,
    val tenants: List<Tenant>,
    val memberships: List<UserMembership>,
    val payments: List<PaymentRecord>,
    val attendance: List<AttendanceRecord>,
    val bookings: List<BookingRecord>,
    val fitnessLogs: List<FitnessLog>,
    val tickets: List<SupportTicket>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class GymViewModel(
    private val repository: GymRepository,
    private val aiRepository: GymAiRepository,
    private val currentUserId: String,
    displayName: String,
    email: String,
) : ViewModel() {

    private val _actionBanner = MutableStateFlow<ActionBanner?>(null)
    val actionBanner: StateFlow<ActionBanner?> = _actionBanner.asStateFlow()

    private val _latestReceipt = MutableStateFlow<PaymentRecord?>(null)
    val latestReceipt: StateFlow<PaymentRecord?> = _latestReceipt.asStateFlow()

    private val _deepPlannerState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val deepPlannerState: StateFlow<AiStreamState> = _deepPlannerState.asStateFlow()

    private val _mapsSearchState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val mapsSearchState: StateFlow<AiStreamState> = _mapsSearchState.asStateFlow()

    private val _visionState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val visionState: StateFlow<AiStreamState> = _visionState.asStateFlow()

    private val _ownerInsightsState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val ownerInsightsState: StateFlow<AiStreamState> = _ownerInsightsState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            val seedResult = repository.ensureWorkspaceInitialized(displayName, email)
            seedResult.onFailure { err ->
                _actionBanner.value = ActionBanner(
                    err.localizedMessage ?: "Failed to initialize workspace.",
                    isError = true,
                )
            }
        }
    }

    private val userSnapshotFlow: Flow<UserCollectionsSnapshot> = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeTenants(currentUserId),
        repository.observeUserMemberships(currentUserId),
        repository.observePayments(currentUserId),
        repository.observeAttendance(currentUserId),
        repository.observeBookings(currentUserId),
        repository.observeFitnessLogs(currentUserId),
        repository.observeSupportTickets(currentUserId),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        UserCollectionsSnapshot(
            profile = values[0] as UserProfile?,
            tenants = values[1] as List<Tenant>,
            memberships = values[2] as List<UserMembership>,
            payments = values[3] as List<PaymentRecord>,
            attendance = values[4] as List<AttendanceRecord>,
            bookings = values[5] as List<BookingRecord>,
            fitnessLogs = values[6] as List<FitnessLog>,
            tickets = values[7] as List<SupportTicket>,
        )
    }

    private val tenantScopeFlow: Flow<TenantScopeData> = userSnapshotFlow
        .map { snap ->
            val resolvedTenantId = snap.profile?.activeTenantId
                ?.takeIf { id -> snap.tenants.any { it.id == id } }
                ?: snap.tenants.firstOrNull()?.id.orEmpty()
            resolvedTenantId
        }
        .distinctUntilChanged()
        .flatMapLatest { tenantId ->
            combine(
                repository.observeBranches(currentUserId, tenantId),
                repository.observePlans(currentUserId, tenantId),
                repository.observeSessions(currentUserId, tenantId),
                repository.observeStaff(currentUserId, tenantId),
                repository.observeTenantMembers(currentUserId, tenantId),
                repository.observeAuditLogs(currentUserId, tenantId),
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                TenantScopeData(
                    branches = values[0] as List<GymBranch>,
                    plans = values[1] as List<MembershipPlan>,
                    sessions = values[2] as List<GymSession>,
                    staff = values[3] as List<TenantStaff>,
                    crmMembers = values[4] as List<TenantMemberRecord>,
                    auditLogs = values[5] as List<AuditLog>,
                )
            }
        }

    val workspaceState: StateFlow<UiState<WorkspaceBundle>> = combine(
        userSnapshotFlow,
        tenantScopeFlow,
    ) { userSnap, tenantScope ->
        val activeTenant = userSnap.tenants.firstOrNull { it.id == userSnap.profile?.activeTenantId }
            ?: userSnap.tenants.firstOrNull()
        val activeBranch = tenantScope.branches.firstOrNull { it.id == userSnap.profile?.activeBranchId }
            ?: tenantScope.branches.firstOrNull()
        val activeRole = safeEnum(userSnap.profile?.activeRole, AppRole.CUSTOMER)
        val activeMembership = userSnap.memberships
            .firstOrNull { it.tenantId == activeTenant?.id && it.status != "CANCELLED" }
            ?: userSnap.memberships.firstOrNull { it.status == "ACTIVE" }

        UiState.Success(
            WorkspaceBundle(
                profile = userSnap.profile,
                tenants = userSnap.tenants,
                activeTenant = activeTenant,
                activeBranch = activeBranch,
                activeRole = activeRole,
                branches = tenantScope.branches,
                plans = tenantScope.plans,
                sessions = tenantScope.sessions,
                staff = tenantScope.staff,
                crmMembers = tenantScope.crmMembers,
                auditLogs = tenantScope.auditLogs,
                userMemberships = userSnap.memberships,
                activeMembership = activeMembership,
                payments = userSnap.payments,
                attendance = userSnap.attendance,
                bookings = userSnap.bookings,
                fitnessLogs = userSnap.fitnessLogs,
                supportTickets = userSnap.tickets,
                exerciseLibrary = repository.getBuiltInExerciseLibrary(),
            )
        ) as UiState<WorkspaceBundle>
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing workspace", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load Gymverse workspace."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading,
        )

    fun dismissBanner() {
        _actionBanner.value = null
    }

    fun dismissReceipt() {
        _latestReceipt.value = null
    }

    fun selectTenant(tenantId: String) {
        viewModelScope.launch {
            repository.updateWorkspaceContext(activeTenantId = tenantId, activeBranchId = "")
                .onFailure { showError(it) }
        }
    }

    fun selectBranch(branchId: String) {
        viewModelScope.launch {
            repository.updateWorkspaceContext(activeBranchId = branchId)
                .onFailure { showError(it) }
        }
    }

    fun switchRole(role: AppRole) {
        viewModelScope.launch {
            repository.updateWorkspaceContext(activeRole = role)
                .onSuccess {
                    _actionBanner.value = ActionBanner("Switched workspace to ${role.label} mode")
                }
                .onFailure { showError(it) }
        }
    }

    fun toggleDarkTheme(darkEnabled: Boolean) {
        viewModelScope.launch {
            repository.updateWorkspaceContext(darkThemeEnabled = darkEnabled)
                .onFailure { showError(it) }
        }
    }

    fun performQrCheckIn(
        qrPayload: String,
        tenantId: String,
        branch: GymBranch,
        membership: UserMembership?,
        recentAttendance: List<AttendanceRecord>,
        method: String = "QR_PASS",
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.validateAndPerformCheckIn(
                qrPayload = qrPayload,
                tenantId = tenantId,
                branch = branch,
                membership = membership,
                recentAttendance = recentAttendance,
                method = method,
            ).onSuccess { msg ->
                _actionBanner.value = ActionBanner(msg)
            }.onFailure { showError(it) }
            _isBusy.value = false
        }
    }

    fun checkOut(record: AttendanceRecord) {
        viewModelScope.launch {
            repository.checkOutAttendance(record)
                .onSuccess { _actionBanner.value = ActionBanner("Checked out of ${record.branchName}") }
                .onFailure { showError(it) }
        }
    }

    fun checkoutWithRazorpaySandbox(
        tenant: Tenant,
        branch: GymBranch,
        plan: MembershipPlan,
        couponCode: String,
        paymentMethod: String,
        simulateFailure: Boolean,
        existingActiveMembership: UserMembership?,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.executeRazorpaySandboxCheckout(
                tenant = tenant,
                branch = branch,
                plan = plan,
                couponCode = couponCode,
                paymentMethod = paymentMethod,
                simulateFailure = simulateFailure,
                existingActiveMembership = existingActiveMembership,
            ).onSuccess { receipt ->
                _latestReceipt.value = receipt
                _actionBanner.value = ActionBanner("Payment verified & ${plan.name} activated!")
            }.onFailure { showError(it) }
            _isBusy.value = false
        }
    }

    fun refundPayment(payment: PaymentRecord) {
        viewModelScope.launch {
            repository.refundPayment(payment)
                .onSuccess { _actionBanner.value = ActionBanner("Refund processed for ${payment.invoiceNumber}") }
                .onFailure { showError(it) }
        }
    }

    fun updateMembershipStatus(membership: UserMembership, targetStatus: String) {
        viewModelScope.launch {
            repository.updateMembershipLifecycle(membership, targetStatus)
                .onSuccess { _actionBanner.value = ActionBanner("Membership updated to $targetStatus") }
                .onFailure { showError(it) }
        }
    }

    fun bookSession(session: GymSession, existingBookings: List<BookingRecord>) {
        viewModelScope.launch {
            repository.bookSession(session, existingBookings)
                .onSuccess { msg -> _actionBanner.value = ActionBanner(msg) }
                .onFailure { showError(it) }
        }
    }

    fun cancelBooking(booking: BookingRecord, sessionOwnerUid: String?) {
        viewModelScope.launch {
            repository.cancelBooking(booking, sessionOwnerUid)
                .onSuccess { _actionBanner.value = ActionBanner("Booking cancelled") }
                .onFailure { showError(it) }
        }
    }

    fun logWorkout(exercise: String, sets: Long, reps: Long, weightKg: Double, notes: String) {
        viewModelScope.launch {
            repository.logWorkout(exercise, sets, reps, weightKg, notes)
                .onSuccess { _actionBanner.value = ActionBanner("Logged $exercise ($sets×$reps @ ${weightKg}kg)") }
                .onFailure { showError(it) }
        }
    }

    fun logNutrition(mealTitle: String, calories: Long, proteinG: Long, carbsG: Long, fatG: Long, waterMl: Long) {
        viewModelScope.launch {
            repository.logNutrition(mealTitle, calories, proteinG, carbsG, fatG, waterMl)
                .onSuccess { _actionBanner.value = ActionBanner("Logged $mealTitle ($calories kcal)") }
                .onFailure { showError(it) }
        }
    }

    fun submitSupport(tenantId: String, category: String, title: String, message: String, rating: Long) {
        viewModelScope.launch {
            repository.submitSupportOrReview(tenantId, category, title, message, rating)
                .onSuccess { _actionBanner.value = ActionBanner("Submitted $category entry") }
                .onFailure { showError(it) }
        }
    }

    fun createTenant(name: String, city: String, tagline: String, gstin: String, tier: String) {
        viewModelScope.launch {
            repository.createTenant(name, city, tagline, gstin, tier)
                .onSuccess { _actionBanner.value = ActionBanner("Gym '$name' onboarded & isolated!") }
                .onFailure { showError(it) }
        }
    }

    fun createBranch(tenantId: String, name: String, address: String, city: String, hours: String, cap: Long, manager: String) {
        viewModelScope.launch {
            repository.createBranch(tenantId, name, address, city, hours, cap, manager)
                .onSuccess { _actionBanner.value = ActionBanner("Branch '$name' created") }
                .onFailure { showError(it) }
        }
    }

    fun createPlan(tenantId: String, name: String, tier: String, priceInr: Long, days: Long, multiBranch: Boolean, desc: String) {
        viewModelScope.launch {
            repository.createMembershipPlan(tenantId, name, tier, priceInr, days, multiBranch, desc)
                .onSuccess { _actionBanner.value = ActionBanner("Plan '$name' published") }
                .onFailure { showError(it) }
        }
    }

    fun addStaff(tenantId: String, fullName: String, roleTitle: String, branchId: String, branchName: String, specialty: String) {
        viewModelScope.launch {
            repository.addStaffMember(tenantId, fullName, roleTitle, branchId, branchName, specialty)
                .onSuccess { _actionBanner.value = ActionBanner("Added $fullName ($roleTitle)") }
                .onFailure { showError(it) }
        }
    }

    fun addTenantMember(tenantId: String, fullName: String, phone: String, branchId: String, branchName: String, planName: String) {
        viewModelScope.launch {
            repository.addTenantMember(tenantId, fullName, phone, branchId, branchName, planName)
                .onSuccess { _actionBanner.value = ActionBanner("Member '$fullName' added to CRM") }
                .onFailure { showError(it) }
        }
    }

    fun updateTenantStatusAndTier(tenantId: String, tenantOwnerUid: String, status: String, tier: String) {
        viewModelScope.launch {
            repository.updateTenantStatusAndPlan(tenantId, tenantOwnerUid, status, tier)
                .onSuccess { _actionBanner.value = ActionBanner("Tenant updated: $status / $tier") }
                .onFailure { showError(it) }
        }
    }

    // --- Gemini AI & Maps Grounding ---

    fun runDeepWorkoutNutritionPlanner(prompt: String, bundle: WorkspaceBundle) {
        viewModelScope.launch {
            val contextHeader = buildString {
                append("Active Gym: ${bundle.activeTenant?.name ?: "Gymverse Studio"} (${bundle.activeBranch?.city ?: "Bengaluru"}), ")
                append("Timezone: ${bundle.activeTenant?.timezone ?: "Asia/Kolkata"}, ")
                append("User calorie goal: ${bundle.profile?.dailyCalorieGoal ?: 2200} kcal, ")
                append("Protein goal: ${bundle.profile?.dailyProteinGoalG ?: 150}g, ")
                append("Recent workouts logged: ${bundle.fitnessLogs.count { it.logType == "WORKOUT" }}.")
            }
            aiRepository.streamDeepThinking(prompt, contextHeader).collect { state ->
                _deepPlannerState.value = state
            }
        }
    }

    fun runMapsFitnessSearch(query: String, cityContext: String, latitude: Double?, longitude: Double?) {
        viewModelScope.launch {
            _mapsSearchState.value = AiStreamState.Loading
            _mapsSearchState.value = aiRepository.queryMapsGrounded(query, cityContext, latitude, longitude)
        }
    }

    fun analyzePhoto(bitmap: Bitmap, mode: String, note: String) {
        viewModelScope.launch {
            aiRepository.streamVisionAnalysis(bitmap, mode, note).collect { state ->
                _visionState.value = state
            }
        }
    }

    fun runOwnerOpsInsights(bundle: WorkspaceBundle, customQuestion: String) {
        viewModelScope.launch {
            val tenant = bundle.activeTenant
            val summary = buildString {
                append("Tenant: ${tenant?.name ?: "Gym"} (${tenant?.city ?: "India"}), ")
                append("SaaS Tier: ${tenant?.saasPlanTier ?: "GROWTH"}, Status: ${tenant?.status ?: "ACTIVE"}, ")
                append("Branches: ${bundle.branches.size}/${tenant?.branchLimit ?: 5}, ")
                append("CRM Members: ${bundle.crmMembers.size}, Active Revenue: ₹${tenant?.monthlyRevenueInr ?: 0}, ")
                append("Sessions offered: ${bundle.sessions.size}, Staff count: ${bundle.staff.size}.")
            }
            val prompt = customQuestion.ifBlank {
                "Analyze branch capacity utilization, membership churn risk, pricing optimization in INR, and PT upsell levers for this studio."
            }
            aiRepository.streamDeepThinking(prompt, summary).collect { state ->
                _ownerInsightsState.value = state
            }
        }
    }

    private fun showError(throwable: Throwable) {
        _actionBanner.value = ActionBanner(
            message = throwable.localizedMessage ?: "Action failed.",
            isError = true,
        )
    }

    private companion object {
        const val TAG = "GymViewModel"
    }
}
