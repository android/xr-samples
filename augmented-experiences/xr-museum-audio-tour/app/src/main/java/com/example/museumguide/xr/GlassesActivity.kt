/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.example.museumguide.xr

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Display
import android.view.InputDevice
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.camera.lifecycle.ExperimentalCameraProviderConfiguration
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.xr.projected.ProjectedActivityCompat
import androidx.xr.projected.ProjectedContext
import androidx.xr.projected.experimental.ExperimentalProjectedApi
import com.example.museumguide.MainActivity
import com.example.museumguide.MuseumAudioTourApplication
import com.example.museumguide.R
import com.example.museumguide.xr.data.GlassesRepository
import com.example.museumguide.xr.data.ListenResult
import com.example.museumguide.xr.data.MlKitSpeechRecognitionRepository
import com.example.museumguide.xr.data.SpeechRecognitionRepository
import com.example.museumguide.xr.data.XrTourRepository
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

val PHONE_TOUR_PERMISSIONS: List<String> = phoneTourPermissionsForSdk()

/**
 * Projected activity for the audio tour. A touchpad tap sends the latest glasses camera frame to
 * the phone's conversation, and a forward swipe asks a spoken follow-up question. Works while the
 * phone is locked.
 */
@ExperimentalCameraProviderConfiguration
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@OptIn(ExperimentalProjectedApi::class)
class GlassesActivity : ComponentActivity() {

    // Answers the glasses' photos and questions. It belongs to the app, so it also works when
    // Gemini opens this activity by voice and the phone app isn't running.
    private lateinit var xrTourRepository: XrTourRepository
    val glassesRepository: GlassesRepository
        get() = xrTourRepository.glassesRepository
    private lateinit var audioInterface: AudioInterface
    private lateinit var gestureDetector: TouchpadGestureDetector

    // Copies of the current touchpad stroke's events, replayed to the system if it's not a gesture.
    private val bufferedStroke = mutableListOf<MotionEvent>()
    private lateinit var cameraStream: GlassesCameraStream
    private var isRequestingCameraPermission = false
    private var isRequestingPhoneCameraPermission = false
    private var wasLaunchedFromPhone = false

    // The phone's context, for phone-managed resources such as audio focus and permissions.
    private val hostDeviceContext: Context? by lazy {
        try {
            ProjectedContext.createHostDeviceContext(this)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Couldn't create the phone's device context", e)
            null
        }
    }

    // A tap that interrupts the guide while it's identifying a photo also skips that reply
    // (glassesRepository.onSkipReplyChanged), so the phone doesn't speak it.
    private var isAwaitingReply = false

    // Listens for the visitor's spoken follow-up questions, after a forward swipe. Records with the
    // phone's context, where the microphone permission is granted.
    private val speechRecognition: SpeechRecognitionRepository by lazy {
        MlKitSpeechRecognitionRepository(hostDeviceContext ?: applicationContext)
    }
    private var listeningJob: Job? = null

    // Holds the phone's audio focus while the tour is in front.
    private val audioFocusController by lazy { AudioFocusController(this) {} }

    // Kept for the activity's lifetime so the input receiver can be cleared and the connection
    // closed in onDestroy().
    private var projectedActivity: ProjectedActivityCompat? = null

    // Lets the system bring this activity back and route touchpad input to it when the tour regains
    // user awareness, for example after another app's audio interrupts it:
    // https://developer.android.com/develop/xr/jetpack-xr-sdk/glasses/input-routing-audio#let-system-relaunch
    private val pendingIntent: PendingIntent by lazy {
        val intent = Intent(this, GlassesActivity::class.java).apply {
            // Route to the running instance instead of stacking a duplicate.
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        xrTourRepository = (application as MuseumAudioTourApplication).xrTourRepository
        wasLaunchedFromPhone = intent?.getBooleanExtra(EXTRA_LAUNCHED_FROM_PHONE, false) == true
        // This activity's context is a projected context, so speech plays on the glasses. The
        // app-open earcon plays right away to confirm the tour opened, but the guide only says
        // it's ready once the glasses' camera is streaming, so it doesn't speak over the system's
        // permission prompt or its camera notice.
        val hasCameraPermissionAtLaunch = hasGlassesCameraPermission()

        lifecycleScope.launch {
            try {
                val compat = ProjectedActivityCompat.create(this@GlassesActivity)
                if (lifecycle.currentState == Lifecycle.State.DESTROYED) {
                    compat.close()
                    return@launch
                }
                projectedActivity = compat
                compat.setActivityAsInputReceiver(pendingIntent)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Thrown if the projected service is unavailable or this isn't a projected
                // activity; touchpad input then only reaches the activity while it's in front.
                Log.w(TAG, "Couldn't register as the input receiver", e)
            }
        }

        audioInterface = AudioInterface(context = this)

        lifecycle.addObserver(audioInterface)
        lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                // Holding the phone's audio focus while the tour is in front routes touchpad taps
                // to it on intelligent eyewear.
                override fun onResume(owner: LifecycleOwner) {
                    audioFocusController.requestAudioFocus()
                }

                // Stops listening when the glasses come off, so the mic isn't left on.
                override fun onStop(owner: LifecycleOwner) {
                    listeningJob?.cancel()
                    audioFocusController.abandonAudioFocus()
                }
            },
        )
        // Downloads the speech model now if needed, so the first spoken question isn't lost to it.
        lifecycleScope.launch { speechRecognition.prepare() }
        gestureDetector = TouchpadGestureDetector()

        cameraStream = GlassesCameraStream(this, glassesRepository::onGlassesFrame)

        trackTourState()
        speakGuideReplies()
        // Starting the tour switches the camera to the glasses, so ask for permissions first.
        if (hasCameraPermissionAtLaunch) {
            startCamera()
            speakReadyPromptOnFirstFrame()
            if (!wasLaunchedFromPhone) requestPhoneCameraPermissionOnHostIfNeeded()
        } else {
            requestGlassesCameraPermission()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_LAUNCHED_FROM_PHONE, false)) {
            wasLaunchedFromPhone = true
        }
    }

    override fun onDestroy() {
        clearBufferedStroke()
        // Stops any listening before closing the recognizer it uses.
        listeningJob?.cancel()
        speechRecognition.close()
        // Clear the input receiver and close the connection here, synchronously: lifecycleScope is
        // canceled once the activity is destroyed, so a coroutine launched now wouldn't run.
        projectedActivity?.let { compat ->
            try {
                compat.clearActivityAsInputReceiver()
            } catch (e: Exception) {
                Log.w(TAG, "Couldn't clear the input receiver", e)
            } finally {
                compat.close()
            }
        }
        projectedActivity = null
        super.onDestroy()
    }

    // Touchpad taps and swipes arrive as generic motion events; anything else goes to the system.
    // https://developer.android.com/develop/xr/jetpack-xr-sdk/glasses/physical-input#inspect-generic-motion-events
    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean =
        if (ev.isFromSource(InputDevice.SOURCE_TOUCH_NAVIGATION)) {
            handleTouchpadMotion(ev) { super.dispatchGenericMotionEvent(it) }
        } else {
            super.dispatchGenericMotionEvent(ev)
        }

    /**
     * Holds back each touchpad stroke until it ends, because its gesture is only known at
     * `ACTION_UP`. A tap or forward swipe is handled here; any other stroke, such as a vertical
     * volume swipe or the backward (Back) swipe, is replayed in full to [dispatchToSuper] so the
     * system still receives it.
     */
    fun handleTouchpadMotion(
        ev: MotionEvent,
        dispatchToSuper: (MotionEvent) -> Boolean,
    ): Boolean {
        // Every event updates the detector; it only reports Tap or SwipeForward on ACTION_UP.
        val gesture = gestureDetector.onMotionEvent(ev.actionMasked, ev.x, ev.y)
        return when (ev.actionMasked) {
            // A new stroke: drop anything left over and start holding this stroke's events.
            // obtain() copies the event, because Android reuses the original after this returns.
            MotionEvent.ACTION_DOWN -> {
                clearBufferedStroke()
                bufferedStroke += MotionEvent.obtain(ev)
                true
            }

            // An empty buffer means this stroke's ACTION_DOWN wasn't seen here, so it isn't ours.
            MotionEvent.ACTION_MOVE ->
                if (bufferedStroke.isEmpty()) {
                    dispatchToSuper(ev)
                } else {
                    bufferedStroke += MotionEvent.obtain(ev)
                    true
                }

            // The system aborted the stroke: nothing to act on or replay.
            MotionEvent.ACTION_CANCEL -> {
                clearBufferedStroke()
                true
            }

            MotionEvent.ACTION_UP ->
                when {
                    // Not a stroke tracked here.
                    bufferedStroke.isEmpty() -> dispatchToSuper(ev)

                    // Not a tap or forward swipe: give the whole stroke back to the system.
                    gesture == TouchpadGesture.None -> replayBufferedStroke(ev, dispatchToSuper)

                    // A tap or forward swipe: handle it, and the system never sees the stroke.
                    else -> {
                        clearBufferedStroke()
                        onGesture(gesture)
                        true
                    }
                }

            // Anything else, such as hover or multi-finger events, isn't a touchpad gesture.
            else -> dispatchToSuper(ev)
        }
    }

    fun onGesture(gesture: TouchpadGesture) {
        when (gesture) {
            TouchpadGesture.Tap -> requestPhoto()
            TouchpadGesture.SwipeForward -> askNextFollowUp()
            TouchpadGesture.None -> Unit
        }
    }

    /** Replays the buffered stroke and then [upEvent] to [dispatchToSuper]. */
    fun replayBufferedStroke(
        upEvent: MotionEvent,
        dispatchToSuper: (MotionEvent) -> Boolean,
    ): Boolean {
        var isHandled = false
        try {
            for (event in bufferedStroke) isHandled = dispatchToSuper(event) || isHandled
        } finally {
            clearBufferedStroke()
        }
        return dispatchToSuper(upEvent) || isHandled
    }

    /** Recycles the copies of the current stroke's events. */
    fun clearBufferedStroke() {
        bufferedStroke.forEach(MotionEvent::recycle)
        bufferedStroke.clear()
    }

    /**
     * Asks the visitor for a follow-up question about the current photo and listens for it. A
     * second swipe while listening cancels it. Without microphone access, it asks "Tell me more."
     * instead.
     */
    fun askNextFollowUp() {
        audioInterface.stop()
        glassesRepository.requestStopSpeaking()
        when {
            // The photo may have been taken on the glasses or with the phone's camera.
            !glassesRepository.getHasPhotoStream().value ->
                audioInterface.speak(getString(R.string.glasses_take_photo_first))

            // The guide is still answering; asking now would be ignored.
            isAwaitingReply -> Unit

            listeningJob?.isActive == true -> listeningJob?.cancel()

            // The microphone permission is asked when the tour is started on the phone.
            !hasPhoneMicPermission() -> askTellMeMore()

            else -> listenForQuestion()
        }
    }

    /** Says "Tell me more." and sends it to the guide as the follow-up question. */
    fun askTellMeMore() {
        val question = getString(R.string.glasses_question_more)
        isAwaitingReply = true
        glassesRepository.onSkipReplyChanged(false)
        audioInterface.speak(question)
        glassesRepository.askFollowUp(question)
    }

    /** Asks "What would you like to know?", listens, and sends the question to the guide. */
    fun listenForQuestion() {
        listeningJob =
            lifecycleScope.launch {
                // The model is prepared when the tour starts, but may still be downloading.
                if (!speechRecognition.isReady) {
                    audioInterface.speak(getString(R.string.glasses_preparing_to_listen))
                }
                if (!speechRecognition.prepare()) {
                    audioInterface.speak(
                        getString(R.string.glasses_voice_questions_unavailable),
                        Earcon.Announcement,
                    )
                    return@launch
                }
                audioInterface.speak(getString(R.string.glasses_ask_question))
                // Waits for the prompt to finish, so the microphone doesn't hear it.
                audioInterface.awaitSpeechDone()
                when (val result = speechRecognition.listenForQuestion()) {
                    is ListenResult.Heard -> {
                        isAwaitingReply = true
                        glassesRepository.onSkipReplyChanged(false)
                        // Fills the wait for the reply, as after a photo.
                        audioInterface.playLoadingSound()
                        glassesRepository.askFollowUp(result.text)
                    }

                    ListenResult.NotHeard ->
                        audioInterface.speak(
                            getString(R.string.glasses_question_not_heard),
                            Earcon.Announcement,
                        )

                    ListenResult.Unavailable ->
                        audioInterface.speak(
                            getString(R.string.glasses_voice_questions_unavailable),
                            Earcon.Announcement,
                        )
                }
            }
    }

    fun requestPhoto() {
        when (
            resolveGlassesTapAction(
                isListeningForQuestion = listeningJob?.isActive == true,
                // The phone speaks the guide's replies; the glasses speak their own prompts.
                isSpeaking =
                    glassesRepository.getGuideSpeakingStream().value || audioInterface.isSpeaking,
                isAwaitingReply = isAwaitingReply && !glassesRepository.getSkipReplyStream().value,
            )
        ) {
            GlassesTapAction.StopListening -> {
                listeningJob?.cancel()
                audioInterface.stop()
            }

            GlassesTapAction.StopGuide -> {
                audioInterface.stop()
                glassesRepository.requestStopSpeaking()
                if (isAwaitingReply) glassesRepository.onSkipReplyChanged(true)
            }

            GlassesTapAction.CapturePhoto -> capturePhoto()
        }
    }

    fun capturePhoto() {
        when {
            !hasGlassesCameraPermission() -> requestGlassesCameraPermission()

            glassesRepository.takePhoto() -> {
                isAwaitingReply = true
                glassesRepository.onSkipReplyChanged(false)
                audioInterface.playLoadingSound()
            }

            else -> audioInterface.speak(getString(R.string.glasses_camera_starting))
        }
    }

    fun startCamera() {
        lifecycleScope.launch { cameraStream.start() }
    }

    // Checked against this projected context, so it's the glasses' permission, not the phone's.
    fun hasGlassesCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Brings [MainActivity] up on the phone's display to request the phone's camera permission when
     * the tour was launched from the glasses. Without it, the system can interrupt the glasses'
     * camera stream:
     * https://developer.android.com/develop/xr/jetpack-xr-sdk/access-hardware-projected-context
     *
     * Calling [requestPermissions] on this projected activity for the phone's device ID would open
     * the glasses' blocking permission overlay without showing a dialog on the phone.
     */
    fun requestPhoneCameraPermissionOnHostIfNeeded() {
        val phoneContext = hostDeviceContext ?: return
        val hasPhoneCameraPermission =
            ContextCompat.checkSelfPermission(phoneContext, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        if (hasPhoneCameraPermission || isRequestingPhoneCameraPermission) return
        isRequestingPhoneCameraPermission = true
        try {
            val hostIntent =
                Intent(this, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_REQUEST_PHONE_TOUR_PERMISSIONS, true)
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP,
                    )
                }
            val hostOptions =
                ActivityOptions.makeBasic()
                    .setLaunchDisplayId(Display.DEFAULT_DISPLAY)
                    .toBundle()
            startActivity(hostIntent, hostOptions)
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't launch phone permission prompt on host display", e)
            isRequestingPhoneCameraPermission = false
        }
    }

    // Spoken questions are recorded with the phone's microphone, so it's the phone's permission.
    fun hasPhoneMicPermission(): Boolean {
        val phoneContext = hostDeviceContext ?: applicationContext
        return ContextCompat.checkSelfPermission(phoneContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun requestGlassesCameraPermission() {
        if (isRequestingCameraPermission) return
        isRequestingCameraPermission = true
        // No speech here: the system itself says to check the phone.
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // Shows the system dialog on the phone, labeled as a glasses permission.
                ProjectedActivityCompat.requestPermissions(
                    this@GlassesActivity,
                    arrayOf(Manifest.permission.CAMERA),
                    CAMERA_PERMISSION_REQUEST_CODE,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Any failure must clear the flag, or later taps could never ask again.
                Log.e(TAG, "Camera permission request failed", e)
                withContext(Dispatchers.Main) { isRequestingCameraPermission = false }
            }
        }
    }

    // Activity's 4-arg (..., deviceId) overload delegates to this 3-arg method, so overriding
    // this handles both device-scoped and standard permission callbacks.
    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != CAMERA_PERMISSION_REQUEST_CODE) return
        isRequestingCameraPermission = false
        val isCameraGranted =
            grantResults.getOrNull(permissions.indexOf(Manifest.permission.CAMERA)) ==
                PackageManager.PERMISSION_GRANTED || hasGlassesCameraPermission()
        if (isCameraGranted) {
            startCamera()
            if (!wasLaunchedFromPhone) requestPhoneCameraPermissionOnHostIfNeeded()
            // Also waits for the system's permission voice to finish, so the two don't speak over
            // each other.
            speakReadyPromptOnFirstFrame(minDelay = READY_PROMPT_DELAY_AFTER_GRANT)
        }
    }

    /**
     * Says the tour is ready once the glasses' camera sends its first frame, and no sooner than
     * [minDelay], so the greeting doesn't play over the system's camera notice.
     */
    fun speakReadyPromptOnFirstFrame(minDelay: Duration = Duration.ZERO) {
        lifecycleScope.launch {
            delay(minDelay)
            // Speaks anyway if no frame arrives, so the visitor isn't left in silence.
            withTimeoutOrNull(FIRST_FRAME_TIMEOUT) {
                glassesRepository.getGlassesFrameStream().first { it != null }
            }
            audioInterface.speak(getString(R.string.glasses_activity_started))
        }
    }

    /** Tells the phone the tour is running, and ends it when the phone asks. */
    fun trackTourState() {
        glassesRepository.onTourStarted()
        lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) {
                    if (!isChangingConfigurations) glassesRepository.onTourEnded()
                }
            },
        )
        lifecycleScope.launch {
            glassesRepository.getEndTourRequestedStream().first { it }
            finish()
        }
    }

    fun speakGuideReplies() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                glassesRepository.getAnnouncementStream().collect { text ->
                    isAwaitingReply = false
                    // The reply is ready, so the loading sound shouldn't play over it.
                    audioInterface.stopLoadingSound()
                    when {
                        // The visitor tapped to stop the guide before the reply arrived; the phone
                        // already skipped speaking it.
                        glassesRepository.getSkipReplyStream().value ->
                            glassesRepository.onSkipReplyChanged(false)

                        // The phone app speaks the reply itself; only a failure is spoken here.
                        text.isNullOrBlank() ->
                            audioInterface.speak(
                                getString(R.string.glasses_identify_failed),
                                Earcon.Announcement,
                            )
                    }
                }
            }
        }
    }

    companion object {
        const val TAG = "GlassesActivity"
        const val CAMERA_PERMISSION_REQUEST_CODE = 1001

        // Long enough for the system's spoken permission confirmation to finish after a grant.
        val READY_PROMPT_DELAY_AFTER_GRANT: Duration = 5.seconds

        // Longest wait for the glasses' camera before the guide says it's ready anyway.
        val FIRST_FRAME_TIMEOUT: Duration = 10.seconds

        const val EXTRA_LAUNCHED_FROM_PHONE = "com.example.museumguide.xr.EXTRA_LAUNCHED_FROM_PHONE"
    }
}

/** Action taken when the visitor taps the glasses' touchpad. */
enum class GlassesTapAction { StopListening, StopGuide, CapturePhoto }

/**
 * Returns the tap action: a tap cancels listening for a question, stops anything being said or a
 * reply on its way, and only takes a photo during silence.
 */
fun resolveGlassesTapAction(
    isListeningForQuestion: Boolean,
    isSpeaking: Boolean,
    isAwaitingReply: Boolean,
): GlassesTapAction = when {
    isListeningForQuestion -> GlassesTapAction.StopListening
    isSpeaking || isAwaitingReply -> GlassesTapAction.StopGuide
    else -> GlassesTapAction.CapturePhoto
}

/**
 * Returns the phone permissions requested before the glasses audio tour starts:
 * - [Manifest.permission.CAMERA] keeps the system from interrupting the glasses' camera stream.
 * - [Manifest.permission.RECORD_AUDIO] and, where it exists,
 *   [Manifest.permission.BLUETOOTH_CONNECT] record spoken questions from the glasses' microphone
 *   over Bluetooth.
 */
@SuppressLint("InlinedApi") // Guarded by sdkInt
fun phoneTourPermissionsForSdk(sdkInt: Int = Build.VERSION.SDK_INT): List<String> =
    if (sdkInt >= Build.VERSION_CODES.S) {
        listOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.BLUETOOTH_CONNECT,
        )
    } else {
        listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
    }

/** Returns whether the phone [context] has all of [PHONE_TOUR_PERMISSIONS]. */
fun hasPhoneTourPermissions(context: Context): Boolean = PHONE_TOUR_PERMISSIONS.all {
    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
}

/**
 * Returns the connected glasses' device ID if their `CAMERA` permission isn't granted yet, or
 * `null` if it is or no projected device context is available.
 */
@SuppressLint("NewApi", "InlinedApi") // Guarded by sdkInt
@OptIn(ExperimentalProjectedApi::class)
fun missingGlassesCameraDeviceId(
    context: Context,
    sdkInt: Int = Build.VERSION.SDK_INT,
    projectedContextResolver: ((Context) -> Context?)? = null,
): Int? {
    if (sdkInt < Build.VERSION_CODES.BAKLAVA) return null
    val resolver =
        projectedContextResolver ?: { ctx ->
            runCatching { ProjectedContext.createProjectedDeviceContext(ctx) }.getOrNull()
        }
    val projectedContext =
        resolver(context)?.takeIf { it.deviceId != Context.DEVICE_ID_DEFAULT } ?: return null
    val isGranted =
        ContextCompat.checkSelfPermission(projectedContext, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    return if (isGranted) null else projectedContext.deviceId
}

/**
 * Launches the audio tour on the connected glasses from a phone [context] (an Activity, not
 * the application context). Returns false if glasses aren't supported or available.
 */
@androidx.annotation.OptIn(ExperimentalCameraProviderConfiguration::class)
@OptIn(ExperimentalProjectedApi::class)
fun launchGlassesTour(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && try {
        val options = ProjectedContext.createProjectedActivityOptions(context)
        val intent = Intent(context, GlassesActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(GlassesActivity.EXTRA_LAUNCHED_FROM_PHONE, true)
        }
        context.startActivity(intent, options.toBundle())
        true
    } catch (e: Exception) {
        Log.w(GlassesActivity.TAG, "Couldn't launch the glasses tour", e)
        false
    }
