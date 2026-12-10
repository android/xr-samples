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
package com.example.museumguide.data

import android.content.ContentResolver
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.texttospeech.SpeechSynthesis
import com.google.mlkit.genai.texttospeech.SpeechSynthesizer
import com.google.mlkit.genai.texttospeech.SpeechSynthesizerOptions
import com.google.mlkit.genai.texttospeech.SpeechSynthesizerRequest
import com.google.mlkit.genai.texttospeech.SpeechSynthesizerResponse
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Indicates which Text-to-Speech engine is currently active or being used.
 */
enum class TtsEngineMode {
    /** Initial state before engine availability has been checked. */
    UNKNOWN,

    /** Probing on-device ML Kit GenAI TTS support or downloading a voice model. */
    CHECKING,

    /** On-device ML Kit GenAI Text-to-Speech is working and active. */
    ML_KIT_GENAI,

    /** ML Kit GenAI TTS is unavailable or failed; falling back to Android System TextToSpeech. */
    SYSTEM_TTS_FALLBACK,

    /** Neither ML Kit TTS nor Android System TextToSpeech is available on this device. */
    UNAVAILABLE,
}

/**
 * Snapshot of the active TTS engine and diagnostic details for UI display.
 */
data class TtsEngineStatus(
    val mode: TtsEngineMode = TtsEngineMode.UNKNOWN,
    val voiceOrEngineName: String? = null,
    val detail: String = "Checking TTS engine...",
)

/**
 * Contract for Text-to-Speech synthesis and live engine status observation.
 */
interface TtsEngine : AutoCloseable {
    val engineStatus: StateFlow<TtsEngineStatus>
    suspend fun checkAvailability(): TtsEngineStatus
    suspend fun speak(text: String, onPlaybackStatus: ((String) -> Unit)? = null): Boolean
    fun stop()
    override fun close()
}

/**
 * Minimal, self-contained helper that speaks text using **ML Kit GenAI Text-to-Speech** and
 * automatically falls back to **Android System Text-to-Speech
 * (`android.speech.tts.TextToSpeech`)** whenever on-device GenAI voices are unavailable or fail at
 * runtime.
 *
 * ### Quick Usage (e.g., in an Activity or ViewModel)
 * ```kotlin
 * val ttsHelper = MlKitTtsHelper(context)
 *
 * // Observe ttsHelper.engineStatus to see whether ML Kit TTS or System TTS fallback is active.
 * // Inside a coroutine (e.g., lifecycleScope.launch or viewModelScope.launch):
 * ttsHelper.speak("Hello from ML Kit Text to Speech!")
 *
 * // When done (e.g., in Activity.onDestroy() or ViewModel.onCleared()):
 * ttsHelper.close()
 * ```
 */
class MlKitTtsHelper internal constructor(
    context: Context,
    private val locale: Locale,
    private val mlKitClientFactory: (Locale) -> SpeechSynthesizer,
    private val textToSpeechInitializer: suspend (Context, String?) -> TextToSpeech?,
    // Earcons that playEarcon() can play, by name, as raw resource IDs.
    private val earcons: Map<String, Int> = emptyMap(),
) : TtsEngine {

    constructor(
        context: Context,
        locale: Locale = Locale.US,
        earcons: Map<String, Int> = emptyMap(),
    ) : this(
        context = context,
        locale = locale,
        mlKitClientFactory = { targetLocale ->
            SpeechSynthesis.getClient(
                SpeechSynthesizerOptions.Builder(targetLocale)
                    .setVoiceFallbackEnabled(false)
                    .apply {
                        earcons.forEach { (name, resId) ->
                            addEarcon(name, rawResourceUri(context, resId))
                        }
                    }
                    .build(),
            )
        },
        textToSpeechInitializer = ::initPlatformTextToSpeech,
        earcons = earcons,
    )

    private class UtteranceCallbacks(
        val onDone: () -> Unit,
        val onError: (Int?) -> Unit,
        val onStopped: () -> Unit,
    )

    // Hold applicationContext to avoid leaking an Activity reference.
    private val appContext = context.applicationContext ?: context

    // Lazy references to the ML Kit and Android System TTS engines.
    private var mlKitClient: SpeechSynthesizer? = null
    private var systemTts: TextToSpeech? = null
    private var googleTtsInspector: TextToSpeech? = null

    private val systemTtsMutex = Mutex()
    private val googleTtsMutex = Mutex()
    private val pendingUtterances = ConcurrentHashMap<String, UtteranceCallbacks>()

    private val _engineStatus = MutableStateFlow(TtsEngineStatus())
    override val engineStatus: StateFlow<TtsEngineStatus> = _engineStatus.asStateFlow()

    /**
     * Checks whether on-device **ML Kit GenAI TTS** is available or whether this device
     * will fall back to **Android System TTS**, updating [engineStatus].
     */
    override suspend fun checkAvailability(): TtsEngineStatus {
        _engineStatus.value = TtsEngineStatus(
            mode = TtsEngineMode.CHECKING,
            detail = "Checking on-device ML Kit TTS support...",
        )

        val status = try {
            try {
                val client = getOrCreateMlKitClient()
                val voice = client.getSupportedVoices(locale).firstOrNull()
                if (voice == null) {
                    buildFallbackOrUnavailableStatus(
                        fallbackReason = "No ML Kit GenAI voices supported on this device",
                    )
                } else {
                    when (client.checkStatus(voice).status) {
                        FeatureStatus.UNAVAILABLE -> buildFallbackOrUnavailableStatus(
                            fallbackReason = "ML Kit GenAI TTS model is unavailable on this device",
                        )

                        FeatureStatus.DOWNLOADABLE -> TtsEngineStatus(
                            mode = TtsEngineMode.ML_KIT_GENAI,
                            voiceOrEngineName = voice.name,
                            detail = "ML Kit voice (${voice.name}) ready to download on Speak",
                        )

                        FeatureStatus.DOWNLOADING -> TtsEngineStatus(
                            mode = TtsEngineMode.ML_KIT_GENAI,
                            voiceOrEngineName = voice.name,
                            detail = "ML Kit voice model (${voice.name}) is downloading",
                        )

                        FeatureStatus.AVAILABLE -> {
                            if (isVoiceExposedInGoogleTts(voice.name)) {
                                TtsEngineStatus(
                                    mode = TtsEngineMode.ML_KIT_GENAI,
                                    voiceOrEngineName = voice.name,
                                    detail =
                                        "On-device ML Kit GenAI TTS model (${voice.name}) " +
                                            "installed and ready",
                                )
                            } else {
                                buildFallbackOrUnavailableStatus(
                                    fallbackReason =
                                        "Voice '${voice.name}' is not active in Google TTS",
                                )
                            }
                        }

                        else -> buildFallbackOrUnavailableStatus(
                            fallbackReason = "Unknown ML Kit feature status",
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "ML Kit availability check failed", e)
                buildFallbackOrUnavailableStatus(
                    fallbackReason = "ML Kit check failed (${e.message ?: e.javaClass.simpleName})",
                )
            }
        } catch (e: CancellationException) {
            if (_engineStatus.value.mode == TtsEngineMode.CHECKING) {
                _engineStatus.value = TtsEngineStatus()
            }
            throw e
        }

        _engineStatus.value = status
        return status
    }

    /**
     * Speaks [text] aloud.
     *
     * Tries ML Kit's on-device generative AI voice first. If the device does not support ML Kit
     * TTS, the model download fails, or synthesis returns an error, it seamlessly falls back to the
     * standard Android OS [TextToSpeech] engine and updates [engineStatus].
     *
     * @param text Text to synthesize and play.
     * @param onPlaybackStatus Optional callback invoked with human-readable playback progress
     *        messages.
     * @return `true` if speech was completed by either engine, `false` if both failed.
     */
    override suspend fun speak(text: String, onPlaybackStatus: ((String) -> Unit)?): Boolean =
        speak(text, onPlaybackStatus, interrupt = true)

    /**
     * Speaks [text] after an earcon from [playEarcon] instead of interrupting it. ML Kit reports
     * an earcon done as soon as it's queued, so the speech waits behind it in ML Kit's queue.
     */
    suspend fun speakAfterEarcon(text: String): Boolean = speak(text, null, interrupt = false)

    private suspend fun speak(
        text: String,
        onPlaybackStatus: ((String) -> Unit)?,
        interrupt: Boolean,
    ): Boolean {
        if (text.isBlank()) return false

        // Stops any in-progress speech before starting a new utterance, unless it follows an
        // earcon that's still playing.
        if (interrupt) stop()

        // Step A: Try speaking with ML Kit GenAI TTS first.
        val mlKitAttempt = trySpeakWithMlKit(
            text,
            onPlaybackStatus,
            queueMode = if (interrupt) {
                SpeechSynthesizerRequest.QueueMode.QUEUE_FLUSH
            } else {
                SpeechSynthesizerRequest.QueueMode.QUEUE_ADD
            },
        )
        if (mlKitAttempt.succeeded) {
            return true
        }

        // Step B: Fall back to standard Android System TTS if ML Kit is unavailable or failed.
        val fallbackReason = mlKitAttempt.fallbackReason ?: "ML Kit TTS unavailable"
        Log.i(TAG, "Falling back to Android System TextToSpeech: $fallbackReason")
        return speakWithSystemTts(text, fallbackReason, onPlaybackStatus)
    }

    private data class MlKitAttemptResult(
        val succeeded: Boolean,
        val fallbackReason: String? = null,
    )

    /**
     * Plays the earcon registered as [name] with ML Kit, or with Android's [TextToSpeech] if ML Kit
     * can't. Returns whether it played. With ML Kit, this returns once the earcon is queued, so
     * speak what follows with [speakAfterEarcon]; with the system voice, it returns once the
     * earcon finishes.
     */
    suspend fun playEarcon(name: String): Boolean {
        val resId = earcons[name] ?: return false
        stop()
        val playedWithMlKit = try {
            val request = SpeechSynthesizerRequest(
                input = SpeechSynthesizerRequest.Input.Earcon(name),
                // Earcons are short sounds, so they play as sonification rather than speech.
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
                queueMode = SpeechSynthesizerRequest.QueueMode.QUEUE_FLUSH,
            )
            // ML Kit reports DONE as soon as the earcon is queued, without a START.
            val errorCode = synthesizeWithMlKit(getOrCreateMlKitClient(), request)
            if (errorCode != null) Log.w(TAG, "ML Kit couldn't play earcon $name (code $errorCode)")
            errorCode == null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "ML Kit couldn't play earcon $name", e)
            false
        }
        if (playedWithMlKit) return true

        val tts = getOrInitSystemTts() ?: return false
        tts.addEarcon(name, appContext.packageName, resId)
        val end = awaitSystemUtterance(tts) { utteranceId ->
            tts.playEarcon(name, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
        return end == UtteranceEnd.Done
    }

    /**
     * Attempts to synthesize and play [text] using ML Kit's on-device model.
     */
    private suspend fun trySpeakWithMlKit(
        text: String,
        onPlaybackStatus: ((String) -> Unit)?,
        queueMode: Int,
    ): MlKitAttemptResult = try {
        onPlaybackStatus?.invoke("Checking ML Kit TTS...")

        // 1. Get or create the ML Kit SpeechSynthesizer client for the target locale.
        val client = getOrCreateMlKitClient()

        // 2. Query supported GenAI voices on this device. Note: Use firstOrNull() instead of
        //    first() because unsupported devices return an empty list.
        val voice = client.getSupportedVoices(locale).firstOrNull()
            ?: return MlKitAttemptResult(
                succeeded = false,
                fallbackReason = "No ML Kit GenAI voices supported on this device",
            )

        // 3. Check if the voice model is ready, needs downloading, or is unsupported on this
        //    hardware.
        when (client.checkStatus(voice).status) {
            FeatureStatus.UNAVAILABLE -> return MlKitAttemptResult(
                succeeded = false,
                fallbackReason = "ML Kit GenAI TTS model is unavailable on this device",
            )

            FeatureStatus.DOWNLOADABLE, FeatureStatus.DOWNLOADING -> {
                // GenAI voice models are downloaded on-demand via Google Play Services / AICore.
                // Collect the download Flow until the model finishes downloading.
                _engineStatus.value = TtsEngineStatus(
                    mode = TtsEngineMode.CHECKING,
                    voiceOrEngineName = voice.name,
                    detail = "Downloading ML Kit voice model (${voice.name})...",
                )
                onPlaybackStatus?.invoke("Downloading ML Kit voice model (${voice.name})...")

                var downloadSucceeded = false
                var downloadError: String? = null
                client.download(voice).collect { status ->
                    when (status) {
                        is DownloadStatus.DownloadProgress -> {
                            val megabytes = String.format(
                                Locale.US,
                                "%.1f MB",
                                status.totalBytesDownloaded / (1024.0 * 1024.0),
                            )
                            Log.d(TAG, "Downloading voice model: $megabytes")
                            onPlaybackStatus?.invoke(
                                "Downloading ML Kit voice model ($megabytes)...",
                            )
                        }

                        is DownloadStatus.DownloadCompleted -> downloadSucceeded = true

                        is DownloadStatus.DownloadFailed -> {
                            Log.w(TAG, "Voice model download failed", status.e)
                            downloadError = status.e.message ?: status.e.javaClass.simpleName
                        }

                        else -> Unit
                    }
                }
                if (!downloadSucceeded) {
                    return MlKitAttemptResult(
                        succeeded = false,
                        fallbackReason =
                            "Voice model download failed" +
                                downloadError?.let { ": $it" }.orEmpty(),
                    )
                }
            }

            FeatureStatus.AVAILABLE -> Unit

            // Model is already installed on-device!
            else -> return MlKitAttemptResult(
                succeeded = false,
                fallbackReason = "Unknown ML Kit feature status",
            )
        }

        if (!isVoiceExposedInGoogleTts(voice.name)) {
            return MlKitAttemptResult(
                succeeded = false,
                fallbackReason =
                    "Voice '${voice.name}' is not active in Google TTS",
            )
        }

        _engineStatus.value = TtsEngineStatus(
            mode = TtsEngineMode.ML_KIT_GENAI,
            voiceOrEngineName = voice.name,
            detail = "Working — using on-device ML Kit GenAI TTS (${voice.name})",
        )
        onPlaybackStatus?.invoke("Speaking with ML Kit TTS (${voice.name})...")

        // 4. Build the synthesis request.
        //    - AudioAttributes tells Android to route audio through the media volume stream
        //      optimized for speech.
        //    - QUEUE_FLUSH interrupts any queued speech so this text plays immediately; QUEUE_ADD
        //      waits behind an earcon that's still playing.
        val request = SpeechSynthesizerRequest(
            input = SpeechSynthesizerRequest.Input.Text(text, voice),
            audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
            queueMode = queueMode,
        )

        // 5. Start synthesis and monitor the response stream. ML Kit plays the audio automatically
        //    and emits StatusUpdate / Error events along the way.
        var errorCode = synthesizeWithMlKit(client, request)
        if (errorCode == TextToSpeech.ERROR_SYNTHESIS) {
            delay(SYNTHESIS_RETRY_DELAY)
            errorCode = synthesizeWithMlKit(client, request)
        }

        if (errorCode != null) {
            MlKitAttemptResult(
                succeeded = false,
                fallbackReason = "ML Kit synthesis error (code $errorCode)",
            )
        } else {
            MlKitAttemptResult(succeeded = true)
        }
    } catch (e: CancellationException) {
        if (_engineStatus.value.mode == TtsEngineMode.CHECKING) {
            _engineStatus.value = TtsEngineStatus()
        }
        throw e // Never swallow coroutine cancellation!
    } catch (e: Exception) {
        Log.w(TAG, "ML Kit TTS failed", e)
        MlKitAttemptResult(
            succeeded = false,
            fallbackReason = "ML Kit error (${e.message ?: e.javaClass.simpleName})",
        )
    }

    private val mlKitClientLock = Any()
    private fun getOrCreateMlKitClient(): SpeechSynthesizer {
        return synchronized(mlKitClientLock) {
            mlKitClient ?: mlKitClientFactory(locale).also { mlKitClient = it }
        }
    }

    private suspend fun synthesizeWithMlKit(
        client: SpeechSynthesizer,
        request: SpeechSynthesizerRequest,
    ): Int? {
        var errorCode: Int? = null
        client.synthesize(request).collect { response ->
            when (response) {
                is SpeechSynthesizerResponse.StatusUpdate -> {
                    Log.d(TAG, "ML Kit TTS status: ${response.status}")
                }

                is SpeechSynthesizerResponse.Error -> {
                    // Synthesis errors (e.g., ERROR_NOT_INSTALLED_YET = -9) are emitted as events
                    // rather than thrown.
                    Log.w(TAG, "ML Kit TTS error code: ${response.errorCode}")
                    errorCode = response.errorCode
                }

                else -> Unit
            }
        }
        return errorCode
    }

    /**
     * Checks whether `com.google.android.tts` (the engine bound by ML Kit's [SpeechSynthesizer])
     * actually exposes the local voice matching [voiceName].
     */
    private suspend fun isVoiceExposedInGoogleTts(voiceName: String): Boolean {
        val googleTts = getOrInitGoogleTtsInspector() ?: return false
        val voices = runCatching { googleTts.voices }.getOrNull() ?: return false
        val targetName = voiceName.removeSuffix("-local")
        return voices.any { ttsVoice ->
            ttsVoice.name?.removeSuffix("-local")?.equals(targetName, ignoreCase = true) == true
        }
    }

    private suspend fun buildFallbackOrUnavailableStatus(fallbackReason: String): TtsEngineStatus {
        val tts = getOrInitSystemTts()
        return if (tts != null) {
            val engineName = tts.defaultEngine ?: "Android System TTS"
            TtsEngineStatus(
                mode = TtsEngineMode.SYSTEM_TTS_FALLBACK,
                voiceOrEngineName = "$engineName (${locale.toLanguageTag()})",
                detail = fallbackReason,
            )
        } else {
            TtsEngineStatus(
                mode = TtsEngineMode.UNAVAILABLE,
                detail = "$fallbackReason; Android System TTS is also unavailable",
            )
        }
    }

    /**
     * Speaks [text] using Android's standard built-in [TextToSpeech] engine and suspends until
     * playback finishes so UI status accurately reflects System TTS fallback playback.
     */
    private suspend fun speakWithSystemTts(
        text: String,
        fallbackReason: String,
        onPlaybackStatus: ((String) -> Unit)?,
    ): Boolean {
        val tts = getOrInitSystemTts()
        if (tts == null) {
            _engineStatus.value = TtsEngineStatus(
                mode = TtsEngineMode.UNAVAILABLE,
                detail = "$fallbackReason; Android System TTS failed to initialize",
            )
            return false
        }

        val engineName = tts.defaultEngine ?: "Android System TTS"
        val engineLabel = "$engineName (${locale.toLanguageTag()})"
        _engineStatus.value = TtsEngineStatus(
            mode = TtsEngineMode.SYSTEM_TTS_FALLBACK,
            voiceOrEngineName = engineLabel,
            detail = fallbackReason,
        )
        onPlaybackStatus?.invoke("Speaking with System TTS (Fallback)...")

        tts.language = locale
        return when (
            val end = awaitSystemUtterance(tts) { utteranceId ->
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            }
        ) {
            UtteranceEnd.Done -> true

            UtteranceEnd.Stopped -> false

            is UtteranceEnd.Failed -> {
                val errorSuffix = end.errorCode?.let { " (code $it)" }.orEmpty()
                _engineStatus.value = TtsEngineStatus(
                    mode = TtsEngineMode.UNAVAILABLE,
                    voiceOrEngineName = engineLabel,
                    detail = "$fallbackReason; Android System TTS playback failed$errorSuffix",
                )
                false
            }
        }
    }

    // How a platform TextToSpeech utterance ended.
    private sealed interface UtteranceEnd {
        data object Done : UtteranceEnd

        data object Stopped : UtteranceEnd

        data class Failed(val errorCode: Int?) : UtteranceEnd
    }

    /**
     * Starts an utterance on [tts] with [start], which returns the engine's result code, and
     * suspends until the utterance ends.
     */
    private suspend fun awaitSystemUtterance(
        tts: TextToSpeech,
        start: (utteranceId: String) -> Int,
    ): UtteranceEnd {
        val utteranceId = "fallback_${UUID.randomUUID()}"

        return suspendCancellableCoroutine { continuation ->
            val end = { result: UtteranceEnd ->
                if (continuation.isActive) continuation.resume(result)
            }

            // QUEUE_FLUSH replaces any prior utterance, so complete any pending fallback coroutines
            // even if the platform engine flushes queued items without firing onStop().
            cancelPendingUtterances()

            pendingUtterances[utteranceId] = UtteranceCallbacks(
                onDone = { end(UtteranceEnd.Done) },
                onError = { errorCode -> end(UtteranceEnd.Failed(errorCode)) },
                onStopped = { end(UtteranceEnd.Stopped) },
            )

            continuation.invokeOnCancellation {
                val removed = pendingUtterances.remove(utteranceId)
                if (removed != null && pendingUtterances.isEmpty()) {
                    runCatching { tts.stop() }
                }
            }

            // utteranceId routes callbacks via the shared listener.
            if (start(utteranceId) != TextToSpeech.SUCCESS) {
                if (pendingUtterances.remove(utteranceId) != null) end(UtteranceEnd.Failed(null))
            }
        }
    }

    private fun registerSystemTtsListener(tts: TextToSpeech) {
        tts.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    utteranceId?.let { pendingUtterances.remove(it)?.onDone() }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    utteranceId?.let { pendingUtterances.remove(it)?.onError(null) }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    utteranceId?.let { pendingUtterances.remove(it)?.onError(errorCode) }
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    utteranceId?.let { pendingUtterances.remove(it)?.onStopped() }
                }
            },
        )
    }

    private fun cancelPendingUtterances() {
        val iterator = pendingUtterances.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            iterator.remove()
            entry.value.onStopped()
        }
    }

    /**
     * Initializes Android's [TextToSpeech] engine once and suspends until it is ready.
     *
     * Classic Android [TextToSpeech] is callback-based: calling `tts.speak()` before
     * [TextToSpeech.OnInitListener] fires with [TextToSpeech.SUCCESS] will silently fail. Wrapping
     * it in [suspendCancellableCoroutine] makes it safe and sequential inside coroutines.
     */
    private suspend fun getOrInitSystemTts(): TextToSpeech? {
        systemTts?.let { return it }
        return systemTtsMutex.withLock {
            systemTts?.let { return@withLock it }
            val initialized = textToSpeechInitializer(appContext, null)
            if (initialized != null) {
                registerSystemTtsListener(initialized)
                systemTts = initialized
            } else {
                Log.e(TAG, "System TextToSpeech initialization failed.")
            }
            initialized
        }
    }

    private suspend fun getOrInitGoogleTtsInspector(): TextToSpeech? {
        googleTtsInspector?.let { return it }
        return googleTtsMutex.withLock {
            googleTtsInspector?.let { return@withLock it }
            val initialized = textToSpeechInitializer(appContext, GOOGLE_TTS_PACKAGE)
            if (initialized != null) {
                googleTtsInspector = initialized
            }
            initialized
        }
    }

    /**
     * Immediately stops any ongoing speech playback on both ML Kit and System TTS.
     */
    override fun stop() {
        runCatching { mlKitClient?.stop() }
        runCatching { systemTts?.stop() }
        cancelPendingUtterances()
    }

    /**
     * Releases underlying native and service connections for all TTS engines. Always call this in
     * `Activity.onDestroy()` or `ViewModel.onCleared()` to prevent resource leaks.
     */
    override fun close() {
        stop()
        runCatching { mlKitClient?.close() }
        runCatching { systemTts?.shutdown() }
        runCatching { googleTtsInspector?.shutdown() }
        mlKitClient = null
        systemTts = null
        googleTtsInspector = null
    }

    private companion object {
        private const val TAG = "MlKitTtsHelper"
        private const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
        private val SYNTHESIS_RETRY_DELAY = 500.milliseconds

        // Returns an android.resource:// URI for a raw resource, for ML Kit to read an earcon from.
        private fun rawResourceUri(context: Context, resId: Int): Uri = Uri.Builder()
            .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(context.packageName)
            .appendPath(resId.toString())
            .build()

        private suspend fun initPlatformTextToSpeech(
            appContext: Context,
            enginePackage: String?,
        ): TextToSpeech? {
            var engine: TextToSpeech? = null
            val isReady = suspendCancellableCoroutine { continuation ->
                val listener = TextToSpeech.OnInitListener { status ->
                    if (continuation.isActive) {
                        continuation.resume(status == TextToSpeech.SUCCESS)
                    }
                }
                engine = if (enginePackage != null) {
                    TextToSpeech(appContext, listener, enginePackage)
                } else {
                    TextToSpeech(appContext, listener)
                }
                continuation.invokeOnCancellation {
                    runCatching { engine?.shutdown() }
                }
            }

            return if (isReady) {
                engine
            } else {
                runCatching { engine?.shutdown() }
                null
            }
        }
    }
}
