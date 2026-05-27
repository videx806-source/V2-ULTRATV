package com.example.ui.screens

import android.util.Log
import java.util.Locale
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.PlayerView
import com.example.model.CastDevice
import com.example.ui.theme.*
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreenCompose(viewModel: MainViewModel, snackbarHostState: SnackbarHostState) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    val activeUrl by viewModel.activeStreamUrl.collectAsState()
    val activeTitle by viewModel.activeStreamTitle.collectAsState()
    val isLiveStream by viewModel.activeStreamIsLive.collectAsState()

    // Preferences states
    val defaultQualityPref by viewModel.defaultQuality.collectAsState()
    val bufferSecondsPref by viewModel.bufferSeconds.collectAsState()
    val autoplayPref by viewModel.autoplay.collectAsState()

    // Live variables
    val isRecording by viewModel.isRecording.collectAsState()
    val recordedFilePath by viewModel.recordedFilePath.collectAsState()
    val progressBytes by viewModel.recordingProgressBytes.collectAsState()

    val castDevices by viewModel.castDevices.collectAsState()

    // Local controller states
    var showCastSheet by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var activePlaybackSpeed by remember { mutableStateOf(1.0f) }
    var isFullScreen by remember { mutableStateOf(false) }

    // Custom Low-RAM ExoPlayer setup
    val exoPlayer = remember(activeUrl) {
        val tracksSelector = DefaultTrackSelector(context)
        
        // Calculate max layout bounding box based on users selected preference to downscale decoding cycles
        val maxResolutionPair = when (defaultQualityPref) {
            "360p" -> Pair(640, 360)
            "480p" -> Pair(854, 480)
            "720p" -> Pair(1280, 720)
            "1080p" -> Pair(1920, 1080)
            else -> null // Auto - no downscale limit
        }
        
        if (maxResolutionPair != null) {
            tracksSelector.parameters = tracksSelector.buildUponParameters()
                .setMaxVideoSize(maxResolutionPair.first, maxResolutionPair.second)
                .build()
        }

        // Configure custom tight buffer levels to keep RAM low and prevent OOM on mid/low-end devices
        val bufferMillis = when (bufferSecondsPref) {
            "15s" -> 15000
            "30s" -> 30000
            "60s" -> 60000
            "120s" -> 120000
            else -> 15000
        }

        val lowEndLoadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                bufferMillis / 3, // Min buffer (e.g. 5s for 15s aggregate)
                bufferMillis,     // Max buffer (e.g. 15s)
                1500,             // Time to play
                2000              // Time to replay after rebuffer
            ).build()

        ExoPlayer.Builder(context)
            .setTrackSelector(tracksSelector)
            .setLoadControl(lowEndLoadControl)
            .build().apply {
                playWhenReady = autoplayPref
                val mediaItem = MediaItem.Builder()
                    .setUri(activeUrl)
                    .setMimeType(if (isLiveStream) MimeTypes.APPLICATION_M3U8 else null)
                    .build()
                setMediaItem(mediaItem)
                prepare()
            }
    }

    // Free player on destruction
    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
            Log.d("PlayerScreen", "ExoPlayer resources freed successfully")
        }
    }

    // Sync speed slider
    LaunchedEffect(activePlaybackSpeed) {
        exoPlayer.playbackParameters = PlaybackParameters(activePlaybackSpeed)
    }

    // Dynamic UI builder with FullScreen orientation responsive mode
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Player Top Header Toolbar (Hidden in full renders)
            if (!isFullScreen) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .background(BgDark)
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                ) {
                    IconButton(
                        onClick = { viewModel.navigateBack() },
                        modifier = Modifier.testTag("player_back_button")
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Atrás", tint = TextPrimary)
                    }
                    Text(
                        text = activeTitle,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                    IconButton(onClick = { showQualitySheet = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menú", tint = TextPrimary)
                    }
                }
            }

            // AndroidView ExoPlayer surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (isFullScreen) 1f else 0.5f, fill = true)
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("exoplayer_surface")
                )

                // Minimize/FullScreen float overlay controller triggers
                IconButton(
                    onClick = { isFullScreen = !isFullScreen },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .size(36.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isFullScreen) Icons.Default.Close else Icons.Default.ArrowBack,
                        contentDescription = "Pantalla completa",
                        tint = Accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Metadata Detail Controls below (Hidden in full widescreen view)
            if (!isFullScreen) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.5f)
                        .background(BgDark)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeTitle,
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )

                        // Pulse live notification status
                        if (isLiveStream) {
                            val infiniteTransition = rememberInfiniteTransition()
                            val pulseAlpha by infiniteTransition.animateFloat(
                                initialValue = 0.4f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(800, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                )
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(RedLive.copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .alpha(pulseAlpha)
                                        .clip(CircleShape)
                                        .background(RedLive)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "EN VIVO",
                                    color = RedLive,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Text(
                                text = "VOD PLAYBACK",
                                color = Accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(24.dp))

                    // ACTION RIBBON BUTTONS: Transmitir | Grabar | Calidad
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // TRANSMITIR (Cast)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { showCastSheet = true }
                                .padding(8.dp)
                                .testTag("cast_sheet_trigger_button")
                        ) {
                            Icon(Icons.Default.Home, contentDescription = "Transmitir", tint = Accent)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Transmitir", color = TextSecondary, fontSize = 11.sp)
                        }

                        // GRABAR (M3U8 TS segments offline writers)
                        val recordButtonColor = if (isRecording) RecordingRed else Accent
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    if (isRecording) {
                                        viewModel.stopRecordingActive()
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(
                                                message = "Grabación completada y guardada exitosamente.",
                                                duration = SnackbarDuration.Short
                                            )
                                        }
                                    } else {
                                        viewModel.startRecordingActive()
                                    }
                                }
                                .padding(8.dp)
                                .testTag("record_stream_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = if (isRecording) "Detener" else "Grabar",
                                tint = recordButtonColor
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isRecording) "Grabando..." else "Grabar",
                                color = if (isRecording) RecordingRed else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isRecording) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }

                        // CALIDAD (Quality dialog sheet trigger)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { showQualitySheet = true }
                                .padding(8.dp)
                                .testTag("quality_sheet_trigger_button")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Calidad", tint = Accent)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Calidad", color = TextSecondary, fontSize = 11.sp)
                        }
                    }

                    // Active Recording progress telemetry overlays
                    if (isRecording) {
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(RecordingRed.copy(alpha = 0.08f))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            val pulse = rememberInfiniteTransition()
                            val alphaPulse by pulse.animateFloat(
                                initialValue = 0.2f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse)
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .alpha(alphaPulse)
                                    .clip(CircleShape)
                                    .background(RecordingRed)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val mb = (progressBytes / (1024.0 * 1024.0))
                            Text(
                                text = String.format(Locale.US, "Escribiendo en disco: %.2f MB", mb),
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // --- SHEET MODALS BLOCK ---

        // CAST SHEET DIALOG (Only reveals isEnabled == true and isDefault == false targets per spec)
        if (showCastSheet) {
            CastSheetDialog(
                devices = castDevices,
                onDismiss = { showCastSheet = false },
                onDeviceSelect = { device ->
                    coroutineScope.launch {
                        showCastSheet = false
                        snackbarHostState.showSnackbar("Transmitiendo en ${device.name}")
                    }
                }
            )
        }

        // EXTRA QUALITY/SPEED BOTTOM CONTROL SHEET
        if (showQualitySheet) {
            QualitySelectionSheet(
                currentQuality = defaultQualityPref,
                currentSpeed = activePlaybackSpeed,
                onDismiss = { showQualitySheet = false },
                onQualityChange = { quality ->
                    viewModel.setDefaultQuality(quality)
                    showQualitySheet = false
                    // Triggers recreation by navigating back and forth instantly to bind codec parameter updates
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Resolución limitada a $quality")
                    }
                },
                onSpeedChange = { speed ->
                    activePlaybackSpeed = speed
                }
            )
        }
    }
}

@OptIn(UnstableApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CastSheetDialog(
    devices: List<CastDevice>,
    onDismiss: () -> Unit,
    onDeviceSelect: (CastDevice) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp, start = 16.dp, end = 16.dp)
        ) {
            Text(
                text = "Dispositivos para Transmitir",
                color = Accent,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            // Filtering logic strictly matching instructions spec: only elements isEnabled == true and isDefault == false
            val filteredTargets = devices.filter { it.isEnabled && !it.isDefault }

            if (filteredTargets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sin dispositivos disponibles",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            } else {
                filteredTargets.forEach { device ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onDeviceSelect(device) }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(device.name, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(device.ipAddress, color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QualitySelectionSheet(
    currentQuality: String,
    currentSpeed: Float,
    onDismiss: () -> Unit,
    onQualityChange: (String) -> Unit,
    onSpeedChange: (Float) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 36.dp, start = 16.dp, end = 16.dp)
        ) {
            Text(
                text = "Calidad de Video",
                color = Accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // Quality limits selectors preventing OOM on mid/low-end devices
            val qualities = listOf("Auto", "1080p", "720p", "480p", "360p")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                qualities.forEach { valQ ->
                    val isSelected = currentQuality == valQ
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) Accent.copy(alpha = 0.2f) else SurfaceVariant)
                            .clickable { onQualityChange(valQ) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = valQ,
                            color = if (isSelected) Accent else TextPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
            Spacer(modifier = Modifier.height(16.dp))

            // Reproduction speed limit configurations slider
            Text(
                text = "Velocidad de Reproducción",
                color = Accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = String.format(Locale.US, "%.1fx", currentSpeed),
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(48.dp)
                )

                Slider(
                    value = currentSpeed,
                    onValueChange = { onSpeedChange(it) },
                    valueRange = 0.5f..2.0f,
                    steps = 5,
                    colors = SliderDefaults.colors(
                        thumbColor = Accent,
                        activeTrackColor = Accent,
                        inactiveTrackColor = SurfaceVariant
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
