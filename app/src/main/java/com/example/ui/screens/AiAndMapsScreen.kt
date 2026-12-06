package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.AiStreamState
import com.example.ui.components.CopperSurfaceCard
import com.example.ui.components.GymSectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.WorkspaceBundle
import com.google.android.gms.location.LocationServices

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AiAndMapsScreen(
    bundle: WorkspaceBundle,
    deepPlannerState: AiStreamState,
    mapsSearchState: AiStreamState,
    visionState: AiStreamState,
    onRunDeepPlanner: (String) -> Unit,
    onRunMapsSearch: (query: String, cityContext: String, lat: Double?, lng: Double?) -> Unit,
    onAnalyzePhoto: (bitmap: Bitmap, mode: String, note: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
        ) {
            listOf("Deep Coach", "Maps Finder", "Photo Vision").forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title) },
                )
            }
        }

        when (selectedTab) {
            0 -> DeepCoachTab(
                bundle = bundle,
                state = deepPlannerState,
                onGenerate = onRunDeepPlanner,
            )
            1 -> MapsFinderTab(
                bundle = bundle,
                state = mapsSearchState,
                onSearch = onRunMapsSearch,
            )
            else -> PhotoVisionTab(
                state = visionState,
                onAnalyze = onAnalyzePhoto,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeepCoachTab(
    bundle: WorkspaceBundle,
    state: AiStreamState,
    onGenerate: (String) -> Unit,
) {
    var prompt by remember {
        mutableStateOf(
            "Design a 4-day Upper/Lower strength + hypertrophy split with progressive overload and an Indian high-protein (145g/day) vegetarian + egg nutrition schedule."
        )
    }
    val presets = listOf(
        "4-Day Strength + 145g Protein Indian Meal Plan",
        "8-Week Fat Loss Recomp & HIIT Recovery Protocol",
        "Knee-Safe Posterior Chain & Mobility Routine",
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            CopperSurfaceCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Default.Psychology,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("High-Thinking Performance Coach", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Powered by Gemini 4 Carbon • ThinkingLevel.HIGH",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    StatusPill("THINKING HIGH", "ACTIVE")
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = prompt == preset,
                            onClick = { prompt = preset },
                            label = { Text(preset) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Training & Nutrition Goal") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deep_planner_prompt_input"),
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { if (prompt.isNotBlank()) onGenerate(prompt) },
                    enabled = state !is AiStreamState.Loading && state !is AiStreamState.Streaming,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("run_deep_planner_button"),
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Deep Plan")
                }
            }
        }

        item {
            AiResponseCard(
                state = state,
                emptyTitle = "Ready for Deep Periodization",
                emptyBody = "Ask for multi-week training blocks, macro splits tailored to Indian meals, or plateau diagnostics.",
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MapsFinderTab(
    bundle: WorkspaceBundle,
    state: AiStreamState,
    onSearch: (query: String, cityContext: String, lat: Double?, lng: Double?) -> Unit,
) {
    val context = LocalContext.current
    val branch = bundle.activeBranch
    var query by remember { mutableStateOf("Best outdoor running tracks, calisthenics parks, and high-protein cafes nearby") }
    var userLat by remember { mutableStateOf(branch?.latitude) }
    var userLng by remember { mutableStateOf(branch?.longitude) }
    var locationStatus by remember {
        mutableStateOf(
            branch?.let { "Using ${it.name} (${it.city}) coordinates" } ?: "Using city context"
        )
    }

    @SuppressLint("MissingPermission")
    fun fetchCoarseLocation() {
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                userLat = loc.latitude
                userLng = loc.longitude
                locationStatus = "Device GPS locked (${"%.3f".format(loc.latitude)}, ${"%.3f".format(loc.longitude)})"
            } else {
                locationStatus = "GPS unavailable in emulator; using ${branch?.city ?: "Bengaluru"} branch coordinates"
            }
        }.addOnFailureListener {
            locationStatus = "Using ${branch?.city ?: "Bengaluru"} branch coordinates"
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            fetchCoarseLocation()
        } else {
            locationStatus = "Location denied; grounded to ${branch?.city ?: "Bengaluru"}"
        }
    }

    val quickQueries = listOf(
        "Running tracks and outdoor calisthenics parks near Indiranagar Bengaluru",
        "Top Olympic weightlifting & CrossFit gyms in Bandra West Mumbai",
        "High-protein healthy dining spots near Greater Kailash II New Delhi",
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            CopperSurfaceCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Default.Map,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Google Maps Grounded Finder", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Gemini 4 Hydrogen + Google Maps Tool",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    StatusPill("MAPS TOOL", "ACTIVE")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    locationStatus,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickQueries.forEach { preset ->
                        FilterChip(
                            selected = query == preset,
                            onClick = { query = preset },
                            label = { Text(preset) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search gyms, parks, tracks, or nutrition spots") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("maps_query_input"),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                fetchCoarseLocation()
                            } else {
                                locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Use GPS")
                    }
                    Button(
                        onClick = {
                            if (query.isNotBlank()) {
                                onSearch(
                                    query,
                                    "${branch?.name ?: "Studio"}, ${branch?.city ?: "Bengaluru"}, India",
                                    userLat,
                                    userLng,
                                )
                            }
                        },
                        enabled = state !is AiStreamState.Loading,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("maps_search_button"),
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Search Maps")
                    }
                }
            }
        }

        item {
            AiResponseCard(
                state = state,
                emptyTitle = "Live Google Maps Grounding",
                emptyBody = "Search real gyms, running tracks, and healthy dining options grounded via Google Maps place metadata.",
                onOpenMapUri = { uri ->
                    if (uri.isNotBlank()) {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri))
                        context.startActivity(intent)
                    }
                },
            )
        }
    }
}

@Composable
private fun PhotoVisionTab(
    state: AiStreamState,
    onAnalyze: (bitmap: Bitmap, mode: String, note: String) -> Unit,
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf("MEAL") }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var note by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.isMutableRequired = true
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
            }
            selectedBitmap = bitmap
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            CopperSurfaceCard(highlighted = true) {
                GymSectionHeader(
                    title = "AI Meal & Form Photo Analyzer",
                    subtitle = "Zero-permission Photo Picker • Gemini 4 Hydrogen Vision",
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == "MEAL",
                        onClick = { mode = "MEAL" },
                        label = { Text("Meal Macro Estimate") },
                    )
                    FilterChip(
                        selected = mode == "FORM",
                        onClick = { mode = "FORM" },
                        label = { Text("Exercise Form & Setup") },
                    )
                }
                Spacer(Modifier.height(10.dp))
                selectedBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected fitness or meal photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Optional context (e.g., Post-workout lunch or Deadlift setup)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_photo_button"),
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                    Button(
                        onClick = { selectedBitmap?.let { onAnalyze(it, mode, note) } },
                        enabled = selectedBitmap != null && state !is AiStreamState.Loading && state !is AiStreamState.Streaming,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("analyze_photo_button"),
                    ) {
                        Text("Analyze Photo")
                    }
                }
            }
        }

        item {
            AiResponseCard(
                state = state,
                emptyTitle = "Upload a Meal or Gym Photo",
                emptyBody = "Pick any photo from your device gallery using Android's privacy-preserving Photo Picker for instant Gemini analysis.",
            )
        }
    }
}

@Composable
fun AiResponseCard(
    state: AiStreamState,
    emptyTitle: String,
    emptyBody: String,
    onOpenMapUri: ((String) -> Unit)? = null,
) {
    when (state) {
        AiStreamState.Idle -> {
            CopperSurfaceCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_coach_art),
                        contentDescription = null,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(MaterialTheme.shapes.small),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(emptyTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            emptyBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        AiStreamState.Loading -> {
            CopperSurfaceCard(highlighted = true) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                    Text("Thinking & streaming via Firebase AI Logic...", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        is AiStreamState.Streaming -> {
            CopperSurfaceCard(highlighted = true) {
                Text("Streaming Response...", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text(state.text, style = MaterialTheme.typography.bodyLarge)
            }
        }

        is AiStreamState.Success -> {
            CopperSurfaceCard(highlighted = true) {
                if (state.modelLabel.isNotBlank()) {
                    StatusPill(state.modelLabel, "ACTIVE")
                    Spacer(Modifier.height(10.dp))
                }
                Text(state.text, style = MaterialTheme.typography.bodyLarge)

                if (state.mapSources.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Google Maps Grounded Places",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.mapSources.forEach { place ->
                            CopperSurfaceCard(
                                onClick = if (place.uri.isNotBlank() && onOpenMapUri != null) {
                                    { onOpenMapUri(place.uri) }
                                } else null,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(place.title, style = MaterialTheme.typography.titleMedium)
                                        if (place.placeId.isNotBlank()) {
                                            Text(
                                                "Place ID: ${place.placeId}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    if (place.uri.isNotBlank()) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "Open in Google Maps",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        is AiStreamState.Error -> {
            CopperSurfaceCard {
                Text("AI Request Error", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(6.dp))
                Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
