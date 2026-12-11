package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.TransitTwinViewModel
import com.example.viewmodel.TransitUiState

@Composable
fun VerifyAiScreen(
    uiState: TransitUiState,
    viewModel: TransitTwinViewModel,
    initialRouteId: String,
    initialStopId: String,
    onViewMapAfterRecalibration: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedRouteId by remember(initialRouteId) { mutableStateOf(initialRouteId) }
    var selectedStopId by remember(initialStopId) { mutableStateOf(initialStopId) }
    var busColorType by remember { mutableStateOf("Gillig Low-Floor (Blue/White)") }
    var passengerLoad by remember { mutableStateOf(PassengerLoad.MODERATE) }
    var sightingNotes by remember { mutableStateOf("") }
    var alertInputText by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.loadPhotoForVision(uri)
        }
    }

    // Native Camera Capture via FileProvider URI
    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.loadPhotoForVision(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = PhotoMetadataHelper.createCameraCaptureUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            viewModel.showMessage("Camera permission declined — use Pick Photo to upload from gallery.")
        }
    }

    val selectedRoute = HeleOnNetworkDataset.routesById[selectedRouteId] ?: HeleOnNetworkDataset.routes.first()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. AI Vision Verification Module (Gemini Multimodal)
            AlohaGlassCard(
                borderColor = LavaOrange.copy(alpha = 0.62f),
                modifier = Modifier.testTag("vision_verification_card")
            ) {
                HeritageAccentPill(
                    text = "ISLAND INTELLIGENCE • GEMINI VISION",
                    accentColor = SunsetGold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.btn_upload_bus_photo),
                        contentDescription = "Upload bus photo for Gemini AI Vision",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(60.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Vision Bus Verification", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Text(
                            text = "Upload or capture a bus photo to verify route ID, EXIF metadata & recalibrate live position.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }

                // Route & Stop Target Selectors
                RouteDropdownField(
                    label = "Observed Hele-On Route",
                    selectedRouteId = selectedRouteId,
                    onRouteSelected = {
                        selectedRouteId = it
                        val firstStop = HeleOnNetworkDataset.routesById[it]?.stopIds?.firstOrNull()
                        if (firstStop != null) selectedStopId = firstStop
                    },
                    testTagName = "verify_route_selector"
                )
                StopDropdownField(
                    label = "Observed Bus Stop / Hub",
                    selectedStopId = selectedStopId,
                    onStopSelected = { selectedStopId = it },
                    testTagName = "verify_stop_selector"
                )

                // Photo Picker & Camera Capture Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("vision_pick_photo_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = "Pick bus photo", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                val uri = PhotoMetadataHelper.createCameraCaptureUri(context)
                                pendingCameraUri = uri
                                takePictureLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("vision_capture_camera_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = "Capture bus photo", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Photo Preview + EXIF Metadata Readout (or illustrated AI Vision Empty State)
                val photoBmp = uiState.selectedPhotoBitmap
                if (photoBmp == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianSub.copy(alpha = 0.90f),
                            border = BorderStroke(1.2.dp, LagoonBlue.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 22.dp, top = 14.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 88.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text("Ready for AI Vision Scan", style = MaterialTheme.typography.titleSmall, color = PacificCyan)
                                Text(
                                    text = "Pick a photo or snap a Hele-On bus to detect livery, route headsign, EXIF GPS, and auto-snap the live map marker.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        ExplosiveBusBadge(
                            drawableRes = R.drawable.bus_status_verified,
                            contentDescription = "AI Vision verified bus scan example",
                            glowColor = FernGreen,
                            size = 108.dp,
                            testTagName = "verify_vision_example_badge",
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = (-10).dp, y = (-8).dp)
                        )
                    }
                } else {
                    Image(
                        bitmap = photoBmp.asImageBitmap(),
                        contentDescription = "Uploaded bus observation preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    uiState.selectedPhotoExif?.let { exif ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianSub,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "EXIF Time: ${exif.capturedTimestamp ?: "None embedded"} • Camera: ${exif.cameraModel ?: "Unknown"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PacificSky
                                )
                                Text(
                                    text = "EXIF GPS: ${exif.gpsLatLon?.let { "${"%.4f".format(it.lat)}, ${"%.4f".format(it.lon)}" } ?: "Not embedded — using reported stop coords"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                        }
                    }
                }

                // Primary Gemini Vision Verify CTA (Volcanic AI Gradient)
                AlohaGradientButton(
                    text = "Verify Photo & Recalibrate Twin",
                    onClick = {
                        viewModel.runGeminiVisionVerification(
                            routeId = selectedRouteId,
                            stopId = selectedStopId,
                            passengerLoad = passengerLoad
                        )
                    },
                    style = AlohaButtonStyle.AI,
                    icon = Icons.Filled.Verified,
                    enabled = uiState.selectedPhotoBitmap != null && uiState.visionTaskState !is AiTaskState.Loading,
                    isLoading = uiState.visionTaskState is AiTaskState.Loading,
                    testTagName = "run_gemini_vision_button",
                    modifier = Modifier.fillMaxWidth()
                )

                // Vision AI State Output (Loading / Error / Success)
                when (val state = uiState.visionTaskState) {
                    is AiTaskState.Idle -> Unit
                    is AiTaskState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = PacificCyan)
                            Text(state.status, style = MaterialTheme.typography.bodySmall, color = PacificSky)
                        }
                    }
                    is AiTaskState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CrimsonContainer,
                            border = BorderStroke(1.dp, SafetyCrimson),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Vision Error: ${state.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SafetyCrimson,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    is AiTaskState.Success -> {
                        val res = state.data
                        val statusColor = when (res.verificationStatus) {
                            VerificationStatus.VERIFIED -> TropicalEmerald
                            VerificationStatus.PARTIAL -> LavaAmber
                            VerificationStatus.MISMATCH -> SafetyCrimson
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSub,
                            border = BorderStroke(1.2.dp, statusColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vision_result_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(res.verificationStatus.label, style = MaterialTheme.typography.labelMedium, color = statusColor)
                                    Text("Confidence ${res.confidenceScore}%", style = MaterialTheme.typography.labelMedium, color = PacificCyan)
                                }
                                Text(
                                    text = "Bus Detected: ${if (res.busDetected) "Yes" else "No"} • Headsign: ${res.detectedRouteCode} • ${res.busColorAndType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkPrimary
                                )
                                Text(
                                    text = "Correction: ${res.estimatedCorrectionMeters}m • Delay Adj: ${res.delayAdjustmentMinutes}m • EXIF OK: ${res.timestampConsistent && res.gpsConsistent}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PacificSky
                                )
                                Text(res.routeConsistencyAnalysis, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                TextButton(
                                    onClick = onViewMapAfterRecalibration,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("View Recalibrated Bus on Live Map ->", color = PacificTeal)
                                }
                            }
                        }
                    }
                }
            }

        // 2. Quick Community Bus Sighting Submission (No Photo Required)
        AlohaGlassCard(
            borderColor = FernGreen.copy(alpha = 0.62f),
            modifier = Modifier.testTag("community_sighting_form_card")
        ) {
            HeritageAccentPill(
                text = "MAHALO • COMMUNITY SIGHTING",
                accentColor = LightTropical
            )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.btn_community_sighting),
                        contentDescription = "Community bus sighting report",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(60.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Community Bus Sighting Report", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                        Text(
                            text = "Spotted Route ${selectedRoute.shortCode} (${selectedRoute.directionLabel})? Submit to validate duplicates and snap the live bus position.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                }

                // Bus Type / Color Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Gillig Low-Floor (Blue/White)",
                        "Highway Motorcoach",
                        "Cutaway Shuttle",
                        "Red / Green Line Bus"
                    ).forEach { livery ->
                        FilterChip(
                            selected = busColorType == livery,
                            onClick = { busColorType = livery },
                            label = { Text(livery, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // Passenger Load Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PassengerLoad.entries.forEach { load ->
                        FilterChip(
                            selected = passengerLoad == load,
                            onClick = { passengerLoad = load },
                            label = { Text(load.label.substringBefore(" ("), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = sightingNotes,
                    onValueChange = { sightingNotes = it },
                    label = { Text("Service Observation (e.g., stuck in Hwy 130 merge)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sighting_notes_input")
                )

                AlohaGradientButton(
                    text = "Submit Sighting & Recalibrate Bus",
                    onClick = {
                        viewModel.submitCommunitySighting(
                            routeId = selectedRouteId,
                            stopId = selectedStopId,
                            direction = selectedRoute.directionLabel,
                            busTypeColor = busColorType,
                            passengerLoad = passengerLoad,
                            notes = sightingNotes
                        )
                        sightingNotes = ""
                    },
                    style = AlohaButtonStyle.COMMUNITY,
                    icon = Icons.Filled.Send,
                    testTagName = "submit_sighting_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }

        // 3. @heleon X / Website Service Alert Parser (Gemini)
        AlohaGlassCard(
            borderColor = EmberYellow.copy(alpha = 0.55f),
            modifier = Modifier.testTag("heleon_alert_parser_card")
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.btn_safety_alerts),
                            contentDescription = "Service and safety alert parser",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(56.dp)
                        )
                        Text("@heleon & Website Alert Parser", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    }
                    TextButton(
                        onClick = {
                            alertInputText = "@heleon Service Alert: Route 40 & Route 11 experiencing 15 min delays due to Hwy 130 roundabout paving near Orchidland & Keaʻau."
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Load Sample", color = PacificSky, style = MaterialTheme.typography.labelSmall)
                    }
                }
                OutlinedTextField(
                    value = alertInputText,
                    onValueChange = { alertInputText = it },
                    label = { Text("Paste @heleon X post or heleonbus.gov detour notice") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heleon_alert_input")
                )
                AlohaGradientButton(
                    text = "Parse Alert & Apply to Live Twin",
                    onClick = { viewModel.parseAndApplyServiceAlert(alertInputText) },
                    style = AlohaButtonStyle.AI,
                    icon = Icons.Filled.Campaign,
                    enabled = alertInputText.isNotBlank() && uiState.alertParseState !is AiTaskState.Loading,
                    isLoading = uiState.alertParseState is AiTaskState.Loading,
                    testTagName = "parse_alert_button",
                    modifier = Modifier.fillMaxWidth()
                )

                when (val aState = uiState.alertParseState) {
                    is AiTaskState.Loading -> Text(aState.status, style = MaterialTheme.typography.bodySmall, color = SunsetGold)
                    is AiTaskState.Error -> Text("Alert Parse Error: ${aState.message}", style = MaterialTheme.typography.bodySmall, color = VolcanoRed)
                    is AiTaskState.Success -> {
                        Text(
                            text = "Applied [${aState.data.severity}] to ${aState.data.affectedRouteIds.joinToString(", ")} (+${aState.data.estimatedDelayMin}m): ${aState.data.headline}",
                            style = MaterialTheme.typography.bodySmall,
                            color = LightTropical
                        )
                    }
                    is AiTaskState.Idle -> Unit
                }
            }

        // 4. Community Validation Feed (Persisted in Room)
        AlohaGlassCard(borderColor = GlassBorder) {
                Text("Verified Sightings & Audit Log (${uiState.sightings.size})", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                if (uiState.sightings.isEmpty()) {
                    Text(
                        text = "No community sightings saved yet. Submit a sighting or verify a bus photo above to recalibrate the Hawaiʻi Island fleet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                } else {
                    uiState.sightings.take(8).forEach { s ->
                        val sightingAccent = if (s.hasPhotoVerified) FernGreen else LagoonBlue
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianSub.copy(alpha = 0.90f),
                                border = BorderStroke(1.dp, sightingAccent.copy(alpha = 0.36f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, top = 12.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 76.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${s.routeId} @ ${s.stopName}" + if (s.hasPhotoVerified) " [PHOTO AI]" else "",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (s.hasPhotoVerified) PacificCyan else PacificTeal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "${s.confidenceScore}% conf",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TropicalEmerald
                                        )
                                    }
                                    Text(
                                        text = "${s.busTypeColor} • ${s.passengerLoad}" + if (s.isDuplicateMerged) " • Corroborated" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                    Text(
                                        text = s.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            ExplosiveBusBadge(
                                drawableRes = if (s.hasPhotoVerified) R.drawable.bus_status_verified else R.drawable.bus_status_active,
                                contentDescription = "Sighting verification badge",
                                glowColor = sightingAccent,
                                size = 94.dp,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .offset(x = (-8).dp, y = (-8).dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
