package com.example.video

import android.content.Context
import android.media.AudioManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RendererCommon
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoCapturer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack

class WebRtcCallController(
    private val context: Context,
    private val onLocalOfferCreated: (String) -> Unit,
    private val onLocalAnswerCreated: (String) -> Unit,
    private val onLocalIceCandidate: (sdpMid: String, sdpMLineIndex: Int, candidate: String) -> Unit,
    private val onPeerConnected: () -> Unit,
    private val onPeerDisconnected: () -> Unit
) {
    companion object {
        private const val TAG = "WebRtcCallController"
        private const val LOCAL_STREAM_ID = "local_lemon_stream"
        private const val AUDIO_TRACK_ID = "local_audio_track"
        private const val VIDEO_TRACK_ID = "local_video_track"
        private const val VIDEO_WIDTH = 640
        private const val VIDEO_HEIGHT = 480
        private const val VIDEO_FPS = 24
    }

    private var eglBase: EglBase? = null
    private var peerConnectionFactory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var videoCapturer: VideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null
    private var localVideoSource: VideoSource? = null
    private var localAudioSource: AudioSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var localAudioTrack: AudioTrack? = null
    private var remoteVideoTrack: VideoTrack? = null

    private var localRenderer: SurfaceViewRenderer? = null
    private var remoteRenderer: SurfaceViewRenderer? = null

    private var isInitialized = false
    private var isRemoteDescriptionSet = false
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()
    private var isDisposed = false

    private val _isMicMuted = MutableStateFlow(false)
    val isMicMuted: StateFlow<Boolean> = _isMicMuted.asStateFlow()

    private val _isCameraOff = MutableStateFlow(false)
    val isCameraOff: StateFlow<Boolean> = _isCameraOff.asStateFlow()

    private val _isFrontCamera = MutableStateFlow(true)
    val isFrontCamera: StateFlow<Boolean> = _isFrontCamera.asStateFlow()

    private val _isSpeakerOn = MutableStateFlow(true)
    val isSpeakerOn: StateFlow<Boolean> = _isSpeakerOn.asStateFlow()

    private val _hasRemoteVideo = MutableStateFlow(false)
    val hasRemoteVideo: StateFlow<Boolean> = _hasRemoteVideo.asStateFlow()

    private val _mediaStatusNote = MutableStateFlow<String?>(null)
    val mediaStatusNote: StateFlow<String?> = _mediaStatusNote.asStateFlow()

    fun start(enableVideo: Boolean, enableAudio: Boolean, createOfferImmediately: Boolean) {
        if (isInitialized || isDisposed) return
        try {
            eglBase = EglBase.create()
            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(context.applicationContext)
                    .setEnableInternalTracer(false)
                    .createInitializationOptions()
            )
            val rootContext = eglBase?.eglBaseContext
            peerConnectionFactory = PeerConnectionFactory.builder()
                .setVideoEncoderFactory(DefaultVideoEncoderFactory(rootContext, true, true))
                .setVideoDecoderFactory(DefaultVideoDecoderFactory(rootContext))
                .createPeerConnectionFactory()

            val iceServers = listOf(
                PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
                PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()
            )
            val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
                sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
                continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            }

            peerConnection = peerConnectionFactory?.createPeerConnection(
                rtcConfig,
                object : PeerConnection.Observer {
                    override fun onSignalingChange(state: PeerConnection.SignalingState?) {}

                    override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                        when (state) {
                            PeerConnection.IceConnectionState.CONNECTED,
                            PeerConnection.IceConnectionState.COMPLETED -> onPeerConnected()
                            PeerConnection.IceConnectionState.DISCONNECTED,
                            PeerConnection.IceConnectionState.FAILED,
                            PeerConnection.IceConnectionState.CLOSED -> onPeerDisconnected()
                            else -> Unit
                        }
                    }

                    override fun onIceConnectionReceivingChange(receiving: Boolean) {}

                    override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}

                    override fun onIceCandidate(candidate: IceCandidate?) {
                        if (candidate != null && !isDisposed) {
                            onLocalIceCandidate(
                                candidate.sdpMid ?: "0",
                                candidate.sdpMLineIndex,
                                candidate.sdp
                            )
                        }
                    }

                    override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}

                    override fun onAddStream(stream: MediaStream?) {
                        val track = stream?.videoTracks?.firstOrNull() ?: return
                        attachRemoteTrack(track)
                    }

                    override fun onRemoveStream(stream: MediaStream?) {
                        _hasRemoteVideo.value = false
                    }

                    override fun onDataChannel(channel: DataChannel?) {}

                    override fun onRenegotiationNeeded() {}

                    override fun onAddTrack(
                        receiver: RtpReceiver?,
                        mediaStreams: Array<out MediaStream>?
                    ) {
                        val track = receiver?.track() as? VideoTrack ?: return
                        attachRemoteTrack(track)
                    }
                }
            )

            if (enableAudio) {
                setupLocalAudio()
            } else {
                _isMicMuted.value = true
            }

            if (enableVideo) {
                setupLocalVideo()
            } else {
                _isCameraOff.value = true
            }

            configureSpeakerphone(true)
            isInitialized = true

            localRenderer?.let { initAndBindLocalRenderer(it) }
            remoteRenderer?.let { initAndBindRemoteRenderer(it) }

            if (createOfferImmediately) {
                createOffer()
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to initialize WebRTC", t)
            _mediaStatusNote.value = "Camera or WebRTC unavailable on this device; audio/signaling fallback active."
        }
    }

    private fun setupLocalAudio() {
        try {
            val factory = peerConnectionFactory ?: return
            val constraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            }
            localAudioSource = factory.createAudioSource(constraints)
            localAudioTrack = factory.createAudioTrack(AUDIO_TRACK_ID, localAudioSource)?.apply {
                setEnabled(true)
            }
            localAudioTrack?.let { peerConnection?.addTrack(it, listOf(LOCAL_STREAM_ID)) }
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to open local audio track", t)
            _isMicMuted.value = true
        }
    }

    private fun setupLocalVideo() {
        try {
            val factory = peerConnectionFactory ?: return
            val egl = eglBase ?: return
            val capturer = createCameraCapturer(preferFront = true)
            if (capturer == null) {
                _isCameraOff.value = true
                _mediaStatusNote.value = "No device camera detected — continuing with audio."
                return
            }
            videoCapturer = capturer
            surfaceTextureHelper = SurfaceTextureHelper.create("WebRtcCaptureThread", egl.eglBaseContext)
            localVideoSource = factory.createVideoSource(capturer.isScreencast)
            capturer.initialize(surfaceTextureHelper, context.applicationContext, localVideoSource?.capturerObserver)
            capturer.startCapture(VIDEO_WIDTH, VIDEO_HEIGHT, VIDEO_FPS)

            localVideoTrack = factory.createVideoTrack(VIDEO_TRACK_ID, localVideoSource)?.apply {
                setEnabled(true)
            }
            localVideoTrack?.let { peerConnection?.addTrack(it, listOf(LOCAL_STREAM_ID)) }
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to start camera capture", t)
            _isCameraOff.value = true
            _mediaStatusNote.value = "Camera preview unavailable on this device."
        }
    }

    private fun createCameraCapturer(preferFront: Boolean): VideoCapturer? {
        val enumerator = Camera2Enumerator(context)
        val deviceNames = enumerator.deviceNames
        val preferred = deviceNames.firstOrNull {
            if (preferFront) enumerator.isFrontFacing(it) else enumerator.isBackFacing(it)
        } ?: deviceNames.firstOrNull() ?: return null
        _isFrontCamera.value = enumerator.isFrontFacing(preferred)
        return enumerator.createCapturer(preferred, null)
    }

    fun attachLocalRenderer(renderer: SurfaceViewRenderer) {
        if (localRenderer === renderer) return
        localRenderer = renderer
        if (isInitialized) {
            initAndBindLocalRenderer(renderer)
        }
    }

    fun attachRemoteRenderer(renderer: SurfaceViewRenderer) {
        if (remoteRenderer === renderer) return
        remoteRenderer = renderer
        if (isInitialized) {
            initAndBindRemoteRenderer(renderer)
        }
    }

    private fun initAndBindLocalRenderer(renderer: SurfaceViewRenderer) {
        val egl = eglBase ?: return
        try {
            renderer.init(egl.eglBaseContext, null)
            renderer.setMirror(_isFrontCamera.value)
            renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            renderer.setZOrderMediaOverlay(true)
            localVideoTrack?.addSink(renderer)
        } catch (t: Throwable) {
            Log.w(TAG, "Local renderer init skipped", t)
        }
    }

    private fun initAndBindRemoteRenderer(renderer: SurfaceViewRenderer) {
        val egl = eglBase ?: return
        try {
            renderer.init(egl.eglBaseContext, null)
            renderer.setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            remoteVideoTrack?.addSink(renderer)
        } catch (t: Throwable) {
            Log.w(TAG, "Remote renderer init skipped", t)
        }
    }

    private fun attachRemoteTrack(track: VideoTrack) {
        remoteVideoTrack = track
        track.setEnabled(true)
        remoteRenderer?.let { renderer ->
            try {
                track.addSink(renderer)
            } catch (t: Throwable) {
                Log.w(TAG, "Remote track sink attach failed", t)
            }
        }
        _hasRemoteVideo.value = true
    }

    fun createOffer() {
        val pc = peerConnection ?: return
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
        }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null || isDisposed) return
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        if (!isDisposed) {
                            onLocalOfferCreated(desc.description)
                        }
                    }
                }, desc)
            }
        }, constraints)
    }

    fun handleRemoteOfferAndCreateAnswer(offerSdp: String) {
        val pc = peerConnection ?: return
        if (isRemoteDescriptionSet || isDisposed) return
        val remoteOffer = SessionDescription(SessionDescription.Type.OFFER, offerSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                if (isDisposed) return
                isRemoteDescriptionSet = true
                flushPendingCandidates()
                val constraints = MediaConstraints().apply {
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
                }
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(answerDesc: SessionDescription?) {
                        if (answerDesc == null || isDisposed) return
                        pc.setLocalDescription(object : SimpleSdpObserver() {
                            override fun onSetSuccess() {
                                if (!isDisposed) {
                                    onLocalAnswerCreated(answerDesc.description)
                                }
                            }
                        }, answerDesc)
                    }
                }, constraints)
            }
        }, remoteOffer)
    }

    fun handleRemoteAnswer(answerSdp: String) {
        val pc = peerConnection ?: return
        if (isRemoteDescriptionSet || isDisposed) return
        val remoteAnswer = SessionDescription(SessionDescription.Type.ANSWER, answerSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                if (isDisposed) return
                isRemoteDescriptionSet = true
                flushPendingCandidates()
            }
        }, remoteAnswer)
    }

    fun addRemoteIceCandidate(sdpMid: String, sdpMLineIndex: Int, candidate: String) {
        if (candidate.isBlank() || isDisposed) return
        val ice = IceCandidate(sdpMid, sdpMLineIndex, candidate)
        if (!isRemoteDescriptionSet || peerConnection == null) {
            pendingRemoteCandidates.add(ice)
        } else {
            peerConnection?.addIceCandidate(ice)
        }
    }

    private fun flushPendingCandidates() {
        val pc = peerConnection ?: return
        val queued = pendingRemoteCandidates.toList()
        pendingRemoteCandidates.clear()
        queued.forEach { pc.addIceCandidate(it) }
    }

    fun toggleMic() {
        val nextMuted = !_isMicMuted.value
        _isMicMuted.value = nextMuted
        localAudioTrack?.setEnabled(!nextMuted)
    }

    fun toggleCamera() {
        val nextOff = !_isCameraOff.value
        _isCameraOff.value = nextOff
        localVideoTrack?.setEnabled(!nextOff)
    }

    fun switchCamera() {
        val capturer = videoCapturer as? CameraVideoCapturer ?: return
        capturer.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
            override fun onCameraSwitchDone(isFrontCamera: Boolean) {
                _isFrontCamera.value = isFrontCamera
                localRenderer?.setMirror(isFrontCamera)
            }

            override fun onCameraSwitchError(errorDescription: String?) {
                Log.w(TAG, "Switch camera failed: $errorDescription")
            }
        })
    }

    fun toggleSpeaker() {
        val next = !_isSpeakerOn.value
        configureSpeakerphone(next)
    }

    private fun configureSpeakerphone(enabled: Boolean) {
        _isSpeakerOn.value = enabled
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
            @Suppress("DEPRECATION")
            audioManager?.isSpeakerphoneOn = enabled
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to set speakerphone state", t)
        }
    }

    fun dispose() {
        if (isDisposed) return
        isDisposed = true
        try {
            localVideoTrack?.let { track ->
                localRenderer?.let { track.removeSink(it) }
            }
            remoteVideoTrack?.let { track ->
                remoteRenderer?.let { track.removeSink(it) }
            }
            localRenderer?.release()
            remoteRenderer?.release()
            localRenderer = null
            remoteRenderer = null

            videoCapturer?.stopCapture()
            videoCapturer?.dispose()
            videoCapturer = null

            surfaceTextureHelper?.dispose()
            surfaceTextureHelper = null

            localVideoTrack?.dispose()
            localAudioTrack?.dispose()
            localVideoSource?.dispose()
            localAudioSource?.dispose()
            peerConnection?.close()
            peerConnection?.dispose()
            peerConnection = null

            peerConnectionFactory?.dispose()
            peerConnectionFactory = null

            eglBase?.release()
            eglBase = null

            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            @Suppress("DEPRECATION")
            audioManager?.isSpeakerphoneOn = false
            audioManager?.mode = AudioManager.MODE_NORMAL
        } catch (t: Throwable) {
            Log.w(TAG, "Error during WebRTC disposal", t)
        }
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {
            Log.w(TAG, "SDP create failure: $error")
        }

        override fun onSetFailure(error: String?) {
            Log.w(TAG, "SDP set failure: $error")
        }
    }
}
