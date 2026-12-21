package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.VideoCallHelpers
import com.example.data.model.VideoCallSession
import com.example.data.model.VideoCallStatus
import com.example.data.repository.VideoCallRepository
import com.example.ui.components.Formatters
import com.example.video.WebRtcCallController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.webrtc.SurfaceViewRenderer

@Composable
fun VideoCallScreen(
    callId: String,
    currentUserId: String,
    videoCallRepository: VideoCallRepository,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionPromptCompleted by remember {
        mutableStateOf(hasCameraPermission && hasAudioPermission)
    }
    var allowAudioOnlyFallback by remember { mutableStateOf(false) }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasCameraPermission = results[Manifest.permission.CAMERA] ?: hasCameraPermission
        hasAudioPermission = results[Manifest.permission.RECORD_AUDIO] ?: hasAudioPermission
        permissionPromptCompleted = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission || !hasAudioPermission) {
            permissionsLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    var loadError by remember { mutableStateOf<String?>(null) }
    val sessionState by remember(callId) {
        videoCallRepository.observeCall(callId)
            .catch { err -> loadError = err.localizedMessage ?: "Unable to connect call" }
    }.collectAsStateWithLifecycle(initialValue = null)

    val session = sessionState
    var hasLeftCall by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var isPeerIceConnected by remember { mutableStateOf(false) }

    val handledCandidates = remember(callId) { mutableSetOf<String>() }

    val controller = remember(callId) {
        WebRtcCallController(
            context = context.applicationContext,
            onLocalOfferCreated = { sdp ->
                coroutineScope.launch {
                    videoCallRepository.publishOffer(callId, sdp)
                }
            },
            onLocalAnswerCreated = { sdp ->
                coroutineScope.launch {
                    videoCallRepository.publishAnswer(callId, sdp)
                }
            },
            onLocalIceCandidate = { sdpMid, sdpMLineIndex, candidate ->
                val activeSession = sessionState ?: return@WebRtcCallController
                val isCaller = activeSession.callerId == currentUserId
                coroutineScope.launch {
                    videoCallRepository.addIceCandidate(
                        callId = callId,
                        isCaller = isCaller,
                        participantIds = activeSession.participantIds,
                        sdpMid = sdpMid,
                        sdpMLineIndex = sdpMLineIndex,
                        candidate = candidate
                    )
                }
            },
            onPeerConnected = { isPeerIceConnected = true },
            onPeerDisconnected = { isPeerIceConnected = false }
        )
    }

    DisposableEffect(callId) {
        onDispose {
            controller.dispose()
        }
    }

    val hangUpAndExit: () -> Unit = {
        if (!hasLeftCall) {
            hasLeftCall = true
            coroutineScope.launch {
                val activeStatus = session?.status
                if (activeStatus != null && !VideoCallHelpers.isTerminalStatus(activeStatus)) {
                    videoCallRepository.updateCallStatus(callId, VideoCallStatus.ENDED)
                }
                controller.dispose()
                onBack()
            }
        }
    }

    BackHandler {
        hangUpAndExit()
    }

    // Start WebRTC once permissions are resolved (or audio-only chosen) and session exists
    val canStartMedia = (hasCameraPermission || hasAudioPermission || allowAudioOnlyFallback) &&
        session != null &&
        !VideoCallHelpers.isTerminalStatus(session.status)

    LaunchedEffect(canStartMedia, session?.id, hasCameraPermission, hasAudioPermission) {
        val current = session ?: return@LaunchedEffect
        if (!canStartMedia) return@LaunchedEffect
        val isCaller = current.callerId == currentUserId
        controller.start(
            enableVideo = hasCameraPermission,
            enableAudio = hasAudioPermission,
            createOfferImmediately = isCaller && current.offerSdp.isNullOrBlank()
        )
    }

    // Exchange SDP offer / answer as Firestore updates arrive
    LaunchedEffect(canStartMedia, session?.offerSdp, session?.answerSdp) {
        val current = session ?: return@LaunchedEffect
        if (!canStartMedia) return@LaunchedEffect
        val isCaller = current.callerId == currentUserId
        if (!isCaller && !current.offerSdp.isNullOrBlank() && current.answerSdp.isNullOrBlank()) {
            controller.handleRemoteOfferAndCreateAnswer(current.offerSdp)
        } else if (isCaller && !current.answerSdp.isNullOrBlank()) {
            controller.handleRemoteAnswer(current.answerSdp)
        }
    }

    // Collect remote ICE candidates
    val isCallerRole = session?.callerId == currentUserId
    val remoteCandidates by remember(callId, currentUserId, isCallerRole, session != null) {
        if (session == null) kotlinx.coroutines.flow.flowOf(emptyList())
        else videoCallRepository.observeIceCandidates(
            callId = callId,
            currentUserId = currentUserId,
            observeCallerCandidates = !isCallerRole
        ).catch { emit(emptyList()) }
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(remoteCandidates, canStartMedia) {
        if (!canStartMedia) return@LaunchedEffect
        remoteCandidates.forEach { item ->
            if (handledCandidates.add(item.id)) {
                controller.addRemoteIceCandidate(item.sdpMid, item.sdpMLineIndex, item.candidate)
            }
        }
    }

    // Call timer ticks once connected
    LaunchedEffect(session?.status, isPeerIceConnected) {
        if (session?.status == VideoCallStatus.CONNECTED || isPeerIceConnected) {
            while (true) {
                delay(1000L)
                elapsedSeconds += 1L
            }
        }
    }

    val isMicMuted by controller.isMicMuted.collectAsStateWithLifecycle()
    val isCameraOff by controller.isCameraOff.collectAsStateWithLifecycle()
    val isSpeakerOn by controller.isSpeakerOn.collectAsStateWithLifecycle()
    val hasRemoteVideo by controller.hasRemoteVideo.collectAsStateWithLifecycle()
    val mediaStatusNote by controller.mediaStatusNote.collectAsStateWithLifecycle()

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("video_call_screen"),
        color = Color(0xFF0E141A),
        contentColor = Color.White
    ) {
        when {
            loadError != null -> {
                CallCenteredStatusCard(
                    title = "Call Connection Failed",
                    subtitle = loadError ?: "Unable to open call room.",
                    primaryLabel = "Go Back",
                    onPrimary = onBack
                )
            }

            session == null -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = stringResource(R.string.video_call_connecting),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            VideoCallHelpers.isTerminalStatus(session.status) -> {
                val (_, remoteName) = VideoCallHelpers.resolveRemoteParty(session, currentUserId)
                CallCenteredStatusCard(
                    title = if (session.status == VideoCallStatus.DECLINED) {
                        "$remoteName declined the call"
                    } else {
                        stringResource(R.string.video_call_ended)
                    },
                    subtitle = "Vehicle: ${session.listingTitle} · Duration ${VideoCallHelpers.formatCallDuration(elapsedSeconds)}",
                    primaryLabel = "Return to App",
                    onPrimary = {
                        controller.dispose()
                        onBack()
                    }
                )
            }

            permissionPromptCompleted && !hasCameraPermission && !hasAudioPermission && !allowAudioOnlyFallback -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ElevatedCard(
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = Color(0xFF1A232C),
                            contentColor = Color.White
                        ),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.widthIn(max = 420.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = stringResource(R.string.video_call_permissions_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.video_call_permissions_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Button(
                                onClick = {
                                    permissionsLauncher.launch(
                                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("video_call_grant_permissions_button")
                            ) {
                                Text(stringResource(R.string.video_call_grant_permissions))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { allowAudioOnlyFallback = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Join Anyway", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = hangUpAndExit,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Cancel", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val (_, remoteName) = VideoCallHelpers.resolveRemoteParty(session, currentUserId)
                val statusLabel = when {
                    isPeerIceConnected || session.status == VideoCallStatus.CONNECTED ->
                        "${stringResource(R.string.video_call_connected)} · ${VideoCallHelpers.formatCallDuration(elapsedSeconds)}"
                    session.callerId == currentUserId -> stringResource(R.string.video_call_ringing)
                    else -> stringResource(R.string.video_call_connecting)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Remote full-screen video stage
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).also { renderer ->
                                controller.attachRemoteRenderer(renderer)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("video_call_remote_renderer")
                    )

                    // Remote waiting / camera-off overlay
                    AnimatedVisibility(
                        visible = !hasRemoteVideo,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF0E141A)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    modifier = Modifier.size(96.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(48.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = remoteName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.08f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DirectionsCar,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${session.listingTitle} · ${Formatters.price(session.listingPrice)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (mediaStatusNote != null) {
                                    Text(
                                        text = mediaStatusNote!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }

                    // Top call header bar
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = hangUpAndExit,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.45f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("video_call_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Leave call"
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = Color.Black.copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = remoteName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Spacer(Modifier.size(48.dp))
                    }

                    // Corner Picture-in-Picture Local Camera Preview
                    if (hasCameraPermission && !isCameraOff) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF1A232C),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .navigationBarsPadding()
                                .padding(end = 16.dp, bottom = 108.dp)
                                .size(width = 112.dp, height = 156.dp)
                                .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .testTag("video_call_local_pip")
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    SurfaceViewRenderer(ctx).also { renderer ->
                                        controller.attachLocalRenderer(renderer)
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Bottom Control Dock
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xFF1A232C).copy(alpha = 0.92f),
                        tonalElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 18.dp)
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CallControlButton(
                                icon = if (isMicMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                label = stringResource(if (isMicMuted) R.string.video_call_unmute else R.string.video_call_mute),
                                active = isMicMuted,
                                onClick = { controller.toggleMic() },
                                testTag = "video_call_mute_button"
                            )
                            CallControlButton(
                                icon = if (isCameraOff) Icons.Rounded.VideocamOff else Icons.Rounded.Videocam,
                                label = stringResource(if (isCameraOff) R.string.video_call_camera_on else R.string.video_call_camera_off),
                                active = isCameraOff,
                                onClick = { controller.toggleCamera() },
                                testTag = "video_call_camera_button"
                            )
                            CallControlButton(
                                icon = Icons.Rounded.FlipCameraAndroid,
                                label = stringResource(R.string.video_call_flip_camera),
                                active = false,
                                onClick = { controller.switchCamera() },
                                testTag = "video_call_flip_button"
                            )
                            CallControlButton(
                                icon = if (isSpeakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.PhoneInTalk,
                                label = stringResource(R.string.video_call_speaker),
                                active = isSpeakerOn,
                                onClick = { controller.toggleSpeaker() },
                                testTag = "video_call_speaker_button"
                            )
                            FilledIconButton(
                                onClick = hangUpAndExit,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = Color(0xFFD93829),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .size(54.dp)
                                    .testTag("video_call_end_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CallEnd,
                                    contentDescription = stringResource(R.string.video_call_end)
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
private fun CallControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FilledTonalIconButton(
            onClick = onClick,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (active) Color.White else Color.White.copy(alpha = 0.14f),
                contentColor = if (active) Color(0xFF0E141A) else Color.White
            ),
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag)
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

@Composable
private fun CallCenteredStatusCard(
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimary: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        ElevatedCard(
            colors = CardDefaults.elevatedCardColors(
                containerColor = Color(0xFF1A232C),
                contentColor = Color.White
            ),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideocamOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Button(
                    onClick = onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_call_return_button")
                ) {
                    Text(primaryLabel)
                }
            }
        }
    }
}

@Composable
fun IncomingVideoCallBanner(
    call: VideoCallSession,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .widthIn(max = 560.dp)
            .testTag("incoming_video_call_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${stringResource(R.string.video_call_incoming_title)} · ${call.callerName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${call.listingTitle} · ${Formatters.price(call.listingPrice)}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDecline,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("incoming_call_decline_button")
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.video_call_decline))
                }
                Button(
                    onClick = onAccept,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("incoming_call_accept_button")
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.video_call_accept))
                }
            }
        }
    }
}
