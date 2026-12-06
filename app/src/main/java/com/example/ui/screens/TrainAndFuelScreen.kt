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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.GymFormatter
import com.example.data.model.BookingRecord
import com.example.data.model.GymSession
import com.example.ui.components.CopperSurfaceCard
import com.example.ui.components.GymSectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.WorkspaceBundle

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TrainAndFuelScreen(
    bundle: WorkspaceBundle,
    onBookSession: (GymSession) -> Unit,
    onCancelBooking: (BookingRecord, String?) -> Unit,
    onLogWorkout: (exercise: String, sets: Long, reps: Long, weightKg: Double, notes: String) -> Unit,
    onLogNutrition: (meal: String, kcal: Long, protein: Long, carbs: Long, fat: Long, waterMl: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf("ALL") }

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            listOf("Classes & PT", "Workouts", "Nutrition").forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title) },
                )
            }
        }

        when (selectedTab) {
            0 -> {
                val categories = listOf("ALL", "PERSONAL_TRAINING", "HIIT", "YOGA", "CROSSFIT", "STRENGTH")
                val filteredSessions = remember(bundle.sessions, selectedCategory) {
                    if (selectedCategory == "ALL") bundle.sessions
                    else bundle.sessions.filter { it.category == selectedCategory }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            categories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat.replace("_", " ")) },
                                )
                            }
                        }
                    }

                    if (bundle.bookings.any { it.status != "CANCELLED" }) {
                        item {
                            GymSectionHeader(
                                title = "My Upcoming Bookings",
                                subtitle = "Overlap & capacity guarded",
                            )
                        }
                        items(
                            bundle.bookings.filter { it.status != "CANCELLED" },
                            key = { it.id },
                        ) { booking ->
                            CopperSurfaceCard(highlighted = true) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(booking.sessionTitle, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${booking.trainerName} • ${booking.scheduleLabel}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    StatusPill(booking.status, booking.status)
                                }
                                Spacer(Modifier.height(8.dp))
                                TextButton(
                                    onClick = {
                                        val sessOwner = bundle.sessions.firstOrNull { it.id == booking.sessionId }?.ownerUid
                                        onCancelBooking(booking, sessOwner)
                                    },
                                ) {
                                    Text("Cancel Booking", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    item {
                        GymSectionHeader(
                            title = "Studio Schedule & Personal Training",
                            subtitle = bundle.activeTenant?.name ?: "Active Gym",
                        )
                    }

                    items(filteredSessions, key = { it.id }) { session ->
                        val isFull = session.bookedCount >= session.capacity
                        val spotsLeft = (session.capacity - session.bookedCount).coerceAtLeast(0L)
                        CopperSurfaceCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(session.title, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "${session.trainerName} • ${session.trainerSpecialty}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        "${session.branchName} • ${session.scheduleLabel} (${session.durationMinutes}m)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                StatusPill(
                                    label = if (session.priceInr == 0L) "INCLUDED" else GymFormatter.formatInr(session.priceInr),
                                    tone = if (session.priceInr == 0L) "ACTIVE" else "NEUTRAL",
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = {
                                    (session.bookedCount.toFloat() / session.capacity.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                                },
                                modifier = Modifier.fillMaxWidth().height(5.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isFull) "Class full (${session.bookedCount}/${session.capacity})" else "$spotsLeft spots remaining",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = { onBookSession(session) },
                                    modifier = Modifier.testTag("book_session_${session.id}"),
                                ) {
                                    Text(if (isFull) "Join Waitlist" else "Reserve Slot")
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                var exerciseName by remember { mutableStateOf("Barbell Back Squat") }
                var setsText by remember { mutableStateOf("4") }
                var repsText by remember { mutableStateOf("8") }
                var weightText by remember { mutableStateOf("100") }
                var notesText by remember { mutableStateOf("") }
                val workoutLogs = remember(bundle.fitnessLogs) {
                    bundle.fitnessLogs.filter { it.logType == "WORKOUT" }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        CopperSurfaceCard(highlighted = true) {
                            GymSectionHeader(
                                title = "Log Strength Set",
                                subtitle = "Synced to your personal progress timeline",
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = exerciseName,
                                onValueChange = { exerciseName = it },
                                label = { Text("Exercise") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("workout_exercise_input"),
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = setsText,
                                    onValueChange = { setsText = it.filter(Char::isDigit) },
                                    label = { Text("Sets") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = repsText,
                                    onValueChange = { repsText = it.filter(Char::isDigit) },
                                    label = { Text("Reps") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = weightText,
                                    onValueChange = { weightText = it },
                                    label = { Text("Weight kg") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = notesText,
                                onValueChange = { notesText = it },
                                label = { Text("RPE / Technique Notes") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    onLogWorkout(
                                        exerciseName,
                                        setsText.toLongOrNull() ?: 3L,
                                        repsText.toLongOrNull() ?: 10L,
                                        weightText.toDoubleOrNull() ?: 0.0,
                                        notesText,
                                    )
                                    notesText = ""
                                },
                                modifier = Modifier.fillMaxWidth().testTag("log_workout_button"),
                            ) {
                                Icon(Icons.Default.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Save Workout Entry")
                            }
                        }
                    }

                    item {
                        GymSectionHeader(
                            title = "Exercise Library",
                            subtitle = "Tap Use to prefill logger with form cues",
                        )
                    }

                    items(bundle.exerciseLibrary, key = { it.id }) { ex ->
                        CopperSurfaceCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ex.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${ex.category} • ${ex.equipment}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        exerciseName = ex.name
                                        setsText = ex.defaultSets.toString()
                                        repsText = ex.defaultReps.toString()
                                    },
                                ) {
                                    Text("Use")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            ex.cues.forEach { cue ->
                                Text(
                                    "• $cue",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    item {
                        GymSectionHeader(title = "Recent Workout History")
                    }
                    items(workoutLogs, key = { it.id }) { log ->
                        CopperSurfaceCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.title, style = MaterialTheme.typography.titleMedium)
                                    if (log.notes.isNotBlank()) {
                                        Text(
                                            log.notes,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Text(
                                    "${log.sets}×${log.reps} @ ${log.weightKg} kg",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                var mealTitle by remember { mutableStateOf("") }
                var kcalText by remember { mutableStateOf("450") }
                var proteinText by remember { mutableStateOf("35") }
                var carbsText by remember { mutableStateOf("48") }
                var fatText by remember { mutableStateOf("12") }

                val nutritionLogs = remember(bundle.fitnessLogs) {
                    bundle.fitnessLogs.filter { it.logType == "NUTRITION" }
                }
                val totalKcal = nutritionLogs.sumOf { it.calories }
                val totalProtein = nutritionLogs.sumOf { it.proteinG }
                val totalWater = nutritionLogs.sumOf { it.waterMl }
                val kcalGoal = (bundle.profile?.dailyCalorieGoal ?: 2200L).coerceAtLeast(1L)
                val proteinGoal = (bundle.profile?.dailyProteinGoalG ?: 150L).coerceAtLeast(1L)
                val waterGoal = (bundle.profile?.dailyWaterGoalMl ?: 3000L).coerceAtLeast(1L)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        CopperSurfaceCard(highlighted = true) {
                            GymSectionHeader(
                                title = "Daily Macros & Hydration",
                                subtitle = "Estimates for training optimization (non-medical)",
                            )
                            Spacer(Modifier.height(10.dp))
                            MacroProgress("Calories", totalKcal, kcalGoal, "kcal")
                            Spacer(Modifier.height(8.dp))
                            MacroProgress("Protein", totalProtein, proteinGoal, "g")
                            Spacer(Modifier.height(8.dp))
                            MacroProgress("Water", totalWater, waterGoal, "ml")
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onLogNutrition("Hydration +250ml", 0, 0, 0, 0, 250) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.LocalDrink, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+250 ml")
                                }
                                OutlinedButton(
                                    onClick = { onLogNutrition("Hydration +500ml", 0, 0, 0, 0, 500) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+500 ml")
                                }
                            }
                        }
                    }

                    item {
                        CopperSurfaceCard {
                            GymSectionHeader(title = "Log Meal")
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = mealTitle,
                                onValueChange = { mealTitle = it },
                                label = { Text("Meal (e.g., Dal Tadka + Tandoori Chicken)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("meal_title_input"),
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = kcalText,
                                    onValueChange = { kcalText = it.filter(Char::isDigit) },
                                    label = { Text("Kcal") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = proteinText,
                                    onValueChange = { proteinText = it.filter(Char::isDigit) },
                                    label = { Text("Prot g") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = carbsText,
                                    onValueChange = { carbsText = it.filter(Char::isDigit) },
                                    label = { Text("Carb g") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = fatText,
                                    onValueChange = { fatText = it.filter(Char::isDigit) },
                                    label = { Text("Fat g") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    if (mealTitle.isNotBlank()) {
                                        onLogNutrition(
                                            mealTitle,
                                            kcalText.toLongOrNull() ?: 0L,
                                            proteinText.toLongOrNull() ?: 0L,
                                            carbsText.toLongOrNull() ?: 0L,
                                            fatText.toLongOrNull() ?: 0L,
                                            0L,
                                        )
                                        mealTitle = ""
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("log_meal_button"),
                            ) {
                                Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Log Meal")
                            }
                        }
                    }

                    items(nutritionLogs, key = { it.id }) { log ->
                        CopperSurfaceCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "P: ${log.proteinG}g • C: ${log.carbsG}g • F: ${log.fatG}g • Water: ${log.waterMl}ml",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    "${log.calories} kcal",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroProgress(label: String, current: Long, target: Long, unit: String) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text("$current / $target $unit", style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (current.toFloat() / target.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
